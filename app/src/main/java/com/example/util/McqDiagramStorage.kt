package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

/**
 * Manages app-private storage, cropping, and smart non-text diagram region detection
 * for NEET MCQ question figures.
 */
object McqDiagramStorage {
  private const val DIAGRAMS_DIR = "neet_diagrams"
  private const val SOURCES_DIR = "neet_page_sources"

  private fun dir(context: Context, name: String): File {
    val f = File(context.filesDir, name)
    if (!f.exists()) f.mkdirs()
    return f
  }

  fun saveBitmap(
    context: Context,
    bitmap: Bitmap,
    prefix: String = "diag",
    quality: Int = 88
  ): String {
    val file = File(dir(context, DIAGRAMS_DIR), "${prefix}_${UUID.randomUUID().toString().take(10)}.jpg")
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    }
    return file.absolutePath
  }

  fun saveSourcePageBitmap(context: Context, bitmap: Bitmap): String {
    val file = File(dir(context, SOURCES_DIR), "page_${UUID.randomUUID().toString().take(10)}.jpg")
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
    }
    return file.absolutePath
  }

  fun copyUriToInternal(context: Context, uri: Uri): String? {
    return try {
      val bitmap = decodeScaledBitmap(context, uri, maxDim = 1800) ?: return null
      val path = saveBitmap(context, bitmap, prefix = "img", quality = 90)
      bitmap.recycle()
      path
    } catch (_: Exception) {
      null
    }
  }

  fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1800): Bitmap? {
    return try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
      var sample = 1
      while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
        sample *= 2
      }
      val opts = BitmapFactory.Options().apply { inSampleSize = sample }
      context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (_: Exception) {
      null
    }
  }

  fun decodeFileBitmap(path: String?, maxDim: Int = 1600): Bitmap? {
    if (path.isNullOrBlank()) return null
    val f = File(path)
    if (!f.exists()) return null
    return try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(path, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
      var sample = 1
      while ((bounds.outWidth / sample) > maxDim || (bounds.outHeight / sample) > maxDim) {
        sample *= 2
      }
      BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    } catch (_: Exception) {
      null
    }
  }

  fun cropBitmap(
    source: Bitmap,
    leftFrac: Float,
    topFrac: Float,
    rightFrac: Float,
    bottomFrac: Float
  ): Bitmap {
    val l = (leftFrac.coerceIn(0f, 0.95f) * source.width).toInt()
    val t = (topFrac.coerceIn(0f, 0.95f) * source.height).toInt()
    val r = (rightFrac.coerceIn(leftFrac + 0.05f, 1f) * source.width).toInt()
    val b = (bottomFrac.coerceIn(topFrac + 0.05f, 1f) * source.height).toInt()
    val w = (r - l).coerceAtLeast(16)
    val h = (b - t).coerceAtLeast(16)
    return Bitmap.createBitmap(source, l, t, min(w, source.width - l), min(h, source.height - t))
  }

  fun cropAndSave(context: Context, sourcePath: String, rect: Rect, padPx: Int = 14): String? {
    val bmp = decodeFileBitmap(sourcePath, maxDim = 2200) ?: return null
    return try {
      val l = (rect.left - padPx).coerceIn(0, bmp.width - 1)
      val t = (rect.top - padPx).coerceIn(0, bmp.height - 1)
      val r = (rect.right + padPx).coerceIn(l + 16, bmp.width)
      val b = (rect.bottom + padPx).coerceIn(t + 16, bmp.height)
      val cropped = Bitmap.createBitmap(bmp, l, t, r - l, b - t)
      val path = saveBitmap(context, cropped, prefix = "crop", quality = 90)
      if (cropped !== bmp) cropped.recycle()
      path
    } catch (_: Exception) {
      null
    } finally {
      bmp.recycle()
    }
  }

  fun deleteFileQuietly(path: String?) {
    if (path.isNullOrBlank()) return
    try {
      val f = File(path)
      if (f.exists() && f.absolutePath.contains(DIAGRAMS_DIR)) {
        f.delete()
      }
    } catch (_: Exception) {}
  }

  fun clearTempSources(context: Context) {
    try {
      val f = File(context.filesDir, SOURCES_DIR)
      if (f.exists()) f.listFiles()?.forEach { it.delete() }
    } catch (_: Exception) {}
  }

  /**
   * Smart offline diagram detector:
   * Downsamples the page onto a coarse grid, masks out ML Kit OCR text bounding boxes,
   * identifies dense dark/non-white ink clusters (lines, curves, circuits, graphs, anatomy figures),
   * and returns merged bounding rectangles in original page pixel coordinates.
   */
  fun detectDiagramRegions(
    pageBitmap: Bitmap,
    textRects: List<Rect>,
    bandTopPx: Int = 0,
    bandBottomPx: Int = pageBitmap.height
  ): List<Rect> {
    val w = pageBitmap.width
    val h = pageBitmap.height
    if (w < 120 || h < 120) return emptyList()

    val safeTop = bandTopPx.coerceIn(0, h - 1)
    val safeBottom = bandBottomPx.coerceIn(safeTop + 1, h)
    if (safeBottom - safeTop < 48) return emptyList()

    val cellSize = max(8, w / 90)
    val cols = (w + cellSize - 1) / cellSize
    val rows = (h + cellSize - 1) / cellSize
    val mask = Array(rows) { BooleanArray(cols) }

    // Mark OCR text bounding boxes (with small vertical padding) so regular text is ignored
    val paddedTextRects = textRects.map { r ->
      Rect(
        (r.left - 4).coerceAtLeast(0),
        (r.top - 4).coerceAtLeast(0),
        (r.right + 4).coerceAtMost(w),
        (r.bottom + 4).coerceAtMost(h)
      )
    }

    val sampleStep = max(2, cellSize / 4)
    val inkGrid = Array(rows) { BooleanArray(cols) }

    val topRow = (safeTop / cellSize).coerceIn(0, rows - 1)
    val botRow = (safeBottom / cellSize).coerceIn(topRow, rows - 1)

    for (ry in topRow..botRow) {
      val pyStart = ry * cellSize
      val pyEnd = min(safeBottom, pyStart + cellSize)
      for (cx in 1 until cols - 1) { // ignore thin page border edges
        val pxStart = cx * cellSize
        val pxEnd = min(w, pxStart + cellSize)
        val centerX = (pxStart + pxEnd) / 2
        val centerY = (pyStart + pyEnd) / 2

        val insideText = paddedTextRects.any { it.contains(centerX, centerY) }
        if (insideText) {
          mask[ry][cx] = true
          continue
        }

        var darkPixels = 0
        var totalSamples = 0
        var y = pyStart
        while (y < pyEnd) {
          var x = pxStart
          while (x < pxEnd) {
            val px = pageBitmap.getPixel(x, y)
            val lum = (Color.red(px) * 299 + Color.green(px) * 587 + Color.blue(px) * 114) / 1000
            if (lum < 210) darkPixels++
            totalSamples++
            x += sampleStep
          }
          y += sampleStep
        }
        if (totalSamples > 0 && darkPixels.toFloat() / totalSamples >= 0.08f) {
          inkGrid[ry][cx] = true
        }
      }
    }

    // Connected-component grouping with 2-cell bridge tolerance to merge diagram parts
    val visited = Array(rows) { BooleanArray(cols) }
    val candidates = mutableListOf<Rect>()

    for (ry in topRow..botRow) {
      for (cx in 1 until cols - 1) {
        if (!inkGrid[ry][cx] || visited[ry][cx]) continue
        var minR = ry
        var maxR = ry
        var minC = cx
        var maxC = cx
        var inkCells = 0
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(ry to cx)
        visited[ry][cx] = true

        while (queue.isNotEmpty()) {
          val (cr, cc) = queue.removeFirst()
          inkCells++
          minR = min(minR, cr)
          maxR = max(maxR, cr)
          minC = min(minC, cc)
          maxC = max(maxC, cc)
          for (dr in -2..2) {
            for (dc in -2..2) {
              val nr = cr + dr
              val nc = cc + dc
              if (nr in topRow..botRow && nc in 1 until cols - 1 &&
                !visited[nr][nc] && inkGrid[nr][nc]
              ) {
                visited[nr][nc] = true
                queue.add(nr to nc)
              }
            }
          }
        }

        val rectW = (maxC - minC + 1) * cellSize
        val rectH = (maxR - minR + 1) * cellSize
        val minAreaPx = (w * h) * 0.0045f
        val isBorderLine = rectW > w * 0.85f && rectH < 30
        val isTinyNoise = inkCells < 5 || rectW < 64 || rectH < 48 || (rectW * rectH) < minAreaPx
        if (!isBorderLine && !isTinyNoise && rectH < h * 0.65f) {
          candidates.add(
            Rect(
              (minC * cellSize).coerceAtLeast(0),
              (minR * cellSize).coerceAtLeast(safeTop),
              ((maxC + 1) * cellSize).coerceAtMost(w),
              ((maxR + 1) * cellSize).coerceAtMost(safeBottom)
            )
          )
        }
      }
    }

    return mergeNearbyRects(candidates, gapPx = cellSize * 2)
  }

  private fun mergeNearbyRects(rects: List<Rect>, gapPx: Int): List<Rect> {
    if (rects.size <= 1) return rects
    val working = rects.map { Rect(it) }.toMutableList()
    var merged = true
    while (merged) {
      merged = false
      var i = 0
      while (i < working.size) {
        var j = i + 1
        while (j < working.size) {
          val a = working[i]
          val b = working[j]
          val close = a.left - gapPx <= b.right &&
            a.right + gapPx >= b.left &&
            a.top - gapPx <= b.bottom &&
            a.bottom + gapPx >= b.top
          if (close) {
            a.union(b)
            working.removeAt(j)
            merged = true
          } else {
            j++
          }
        }
        i++
      }
    }
    return working.sortedBy { it.top }
  }
}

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

data class DetectedVisualCrop(
  val rect: Rect,
  val kind: String // "TABLE", "DIAGRAM"
)

/**
 * Manages app-private storage, aspect-preserving cropping, watermark-free
 * table/matching grid detection, and column-scoped diagram extraction for NEET MCQs.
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
    quality: Int = 92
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
      bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
    }
    return file.absolutePath
  }

  fun copyUriToInternal(context: Context, uri: Uri): String? {
    return try {
      val bitmap = decodeScaledBitmap(context, uri, maxDim = 2000) ?: return null
      val path = saveBitmap(context, bitmap, prefix = "img", quality = 92)
      bitmap.recycle()
      path
    } catch (_: Exception) {
      null
    }
  }

  fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int = 2000): Bitmap? {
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

  fun decodeFileBitmap(path: String?, maxDim: Int = 1800): Bitmap? {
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
    val l = (leftFrac.coerceIn(0f, 0.96f) * source.width).toInt()
    val t = (topFrac.coerceIn(0f, 0.96f) * source.height).toInt()
    val r = (rightFrac.coerceIn(leftFrac + 0.04f, 1f) * source.width).toInt()
    val b = (bottomFrac.coerceIn(topFrac + 0.04f, 1f) * source.height).toInt()
    val w = (r - l).coerceAtLeast(16)
    val h = (b - t).coerceAtLeast(16)
    return Bitmap.createBitmap(source, l, t, min(w, source.width - l), min(h, source.height - t))
  }

  fun cropAndSave(context: Context, sourcePath: String, rect: Rect, padPx: Int = 10): String? {
    val bmp = decodeFileBitmap(sourcePath, maxDim = 2400) ?: return null
    return try {
      val l = (rect.left - padPx).coerceIn(0, bmp.width - 1)
      val t = (rect.top - padPx).coerceIn(0, bmp.height - 1)
      val r = (rect.right + padPx).coerceIn(l + 16, bmp.width)
      val b = (rect.bottom + padPx).coerceIn(t + 16, bmp.height)
      val cropped = Bitmap.createBitmap(bmp, l, t, r - l, b - t)
      val path = saveBitmap(context, cropped, prefix = "crop", quality = 92)
      if (cropped !== bmp) cropped.recycle()
      path
    } catch (_: Exception) {
      null
    } finally {
      bmp.recycle()
    }
  }

  fun cropAndSaveFromBitmap(
    context: Context,
    source: Bitmap,
    rect: Rect,
    padPx: Int = 10
  ): String? {
    return try {
      val l = (rect.left - padPx).coerceIn(0, source.width - 1)
      val t = (rect.top - padPx).coerceIn(0, source.height - 1)
      val r = (rect.right + padPx).coerceIn(l + 16, source.width)
      val b = (rect.bottom + padPx).coerceIn(t + 16, source.height)
      val cropped = Bitmap.createBitmap(source, l, t, r - l, b - t)
      val path = saveBitmap(context, cropped, prefix = "crop", quality = 92)
      if (cropped !== source) cropped.recycle()
      path
    } catch (_: Exception) {
      null
    }
  }

  fun deleteFileQuietly(path: String?) {
    if (path.isNullOrBlank()) return
    try {
      val f = File(path)
      if (f.exists() && (f.absolutePath.contains(DIAGRAMS_DIR) || f.absolutePath.contains(SOURCES_DIR))) {
        f.delete()
      }
    } catch (_: Exception) {}
  }

  /**
   * Pure helper returning candidate file paths that are no longer referenced by any remaining question.
   */
  fun findUnreferencedPaths(
    candidatePaths: Collection<String?>,
    remainingReferencedPaths: Set<String>
  ): List<String> {
    return candidatePaths
      .asSequence()
      .filterNotNull()
      .filter { it.isNotBlank() }
      .distinct()
      .filterNot { it in remainingReferencedPaths }
      .toList()
  }

  fun deletePathsIfUnreferenced(
    candidatePaths: Collection<String?>,
    remainingReferencedPaths: Set<String>
  ) {
    findUnreferencedPaths(candidatePaths, remainingReferencedPaths).forEach { path ->
      deleteFileQuietly(path)
    }
  }

  fun clearTempSources(context: Context) {
    try {
      val f = File(context.filesDir, SOURCES_DIR)
      if (f.exists()) f.listFiles()?.forEach { it.delete() }
    } catch (_: Exception) {}
  }

  /** Returns true if pixel is strong foreground ink/color (ignoring pale grey watermarks). */
  private fun isStrongInk(px: Int): Boolean {
    val r = Color.red(px)
    val g = Color.green(px)
    val b = Color.blue(px)
    val lum = (r * 299 + g * 587 + b * 114) / 1000
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val sat = maxC - minC
    // Real diagrams/table borders/black ink have lum < 165 OR clear color saturation.
    // Faint watermarks (~195-242 grey) are cleanly ignored!
    return lum < 165 || (sat > 34 && lum < 228)
  }

  /**
   * Detects crisp horizontal & vertical table grid lines inside a single question's column slice.
   * Returns the tight bounding box of the bordered Match-the-Column / Table if found.
   */
  fun detectTableRectInBand(
    pageBitmap: Bitmap,
    colLeftPx: Int,
    colRightPx: Int,
    bandTopPx: Int,
    bandBottomPx: Int
  ): Rect? {
    val w = pageBitmap.width
    val h = pageBitmap.height
    val l = colLeftPx.coerceIn(0, w - 1)
    val r = colRightPx.coerceIn(l + 60, w)
    val t = bandTopPx.coerceIn(0, h - 1)
    val b = bandBottomPx.coerceIn(t + 40, h)
    val bandW = r - l
    val minLineRun = (bandW * 0.58f).toInt()

    // Scan horizontal dark rule lines spanning >= 58% of column width
    val ruleYs = mutableListOf<Int>()
    var y = t
    var minLineX = r
    var maxLineX = l
    while (y < b) {
      var darkCount = 0
      var firstX = -1
      var lastX = -1
      var x = l
      while (x < r) {
        if (isStrongInk(pageBitmap.getPixel(x, y))) {
          darkCount++
          if (firstX == -1) firstX = x
          lastX = x
        }
        x += 2
      }
      val effectiveSpan = darkCount * 2
      if (effectiveSpan >= minLineRun && firstX >= 0 && lastX > firstX) {
        if (ruleYs.isEmpty() || y - ruleYs.last() > 4) {
          ruleYs.add(y)
        }
        minLineX = min(minLineX, firstX)
        maxLineX = max(maxLineX, lastX)
      }
      y += 2
    }

    // A real Match/Table box has at least 3 horizontal border lines spanning the column
    if (ruleYs.size < 3) return null
    val topY = ruleYs.first()
    val botY = ruleYs.last()
    if (botY - topY < 50) return null

    // Confirm at least 2 vertical border strokes inside [topY, botY] so paragraph underlines don't trigger
    var verticalRuleCols = 0
    var x = minLineX
    while (x <= maxLineX) {
      var darkRun = 0
      var yy = topY
      while (yy <= botY) {
        if (isStrongInk(pageBitmap.getPixel(x, yy))) darkRun++
        yy += 3
      }
      val totalSteps = ((botY - topY) / 3).coerceAtLeast(1)
      if (darkRun.toFloat() / totalSteps >= 0.55f) {
        verticalRuleCols++
        x += 12 // skip rule thickness
      } else {
        x += 3
      }
    }
    if (verticalRuleCols < 2) return null

    return Rect(
      (minLineX - 8).coerceAtLeast(l),
      (topY - 8).coerceAtLeast(t),
      (maxLineX + 8).coerceAtMost(r),
      (botY + 8).coerceAtMost(b)
    )
  }

  /**
   * Column-scoped, watermark-free non-text diagram detector.
   * Strictly searches ONLY inside `[colLeftPx, colRightPx]` × `[bandTopPx, bandBottomPx]`,
   * masks out OCR text bounding boxes belonging to that exact column, and rejects faint grey
   * watermarks & section header bars.
   */
  fun detectDiagramInQuestionBand(
    pageBitmap: Bitmap,
    textRects: List<Rect>,
    colLeftPx: Int,
    colRightPx: Int,
    bandTopPx: Int,
    bandBottomPx: Int
  ): Rect? {
    val w = pageBitmap.width
    val h = pageBitmap.height
    val safeL = colLeftPx.coerceIn(0, w - 1)
    val safeR = colRightPx.coerceIn(safeL + 40, w)
    val safeT = bandTopPx.coerceIn(0, h - 1)
    val safeB = bandBottomPx.coerceIn(safeT + 40, h)
    val bandW = safeR - safeL
    val bandH = safeB - safeT
    if (bandW < 64 || bandH < 56) return null

    val cellSize = max(6, min(bandW, w / 2) / 55)
    val cols = (bandW + cellSize - 1) / cellSize
    val rows = (bandH + cellSize - 1) / cellSize
    if (cols < 4 || rows < 4) return null

    // Pad OCR text rects generously inside this column so stray letters/descenders never trigger a crop
    val paddedTextRects = textRects.mapNotNull { r ->
      if (r.right < safeL || r.left > safeR || r.bottom < safeT || r.top > safeB) null
      else Rect(
        (r.left - 8).coerceAtLeast(safeL),
        (r.top - 6).coerceAtLeast(safeT),
        (r.right + 8).coerceAtMost(safeR),
        (r.bottom + 6).coerceAtMost(safeB)
      )
    }

    val sampleStep = max(2, cellSize / 3)
    val inkGrid = Array(rows) { BooleanArray(cols) }

    for (ry in 0 until rows) {
      val pyStart = safeT + ry * cellSize
      val pyEnd = min(safeB, pyStart + cellSize)
      for (cx in 0 until cols) {
        val pxStart = safeL + cx * cellSize
        val pxEnd = min(safeR, pxStart + cellSize)
        val centerX = (pxStart + pxEnd) / 2
        val centerY = (pyStart + pyEnd) / 2

        if (paddedTextRects.any { it.contains(centerX, centerY) }) continue

        var strongInkCount = 0
        var totalSamples = 0
        var y = pyStart
        while (y < pyEnd) {
          var x = pxStart
          while (x < pxEnd) {
            if (isStrongInk(pageBitmap.getPixel(x, y))) strongInkCount++
            totalSamples++
            x += sampleStep
          }
          y += sampleStep
        }
        // Require solid ink density (>= 14%) to avoid sparse noise or dotted lines
        if (totalSamples > 0 && strongInkCount.toFloat() / totalSamples >= 0.14f) {
          inkGrid[ry][cx] = true
        }
      }
    }

    // Connected-component clustering inside this exact question band
    val visited = Array(rows) { BooleanArray(cols) }
    val candidates = mutableListOf<Rect>()

    for (ry in 0 until rows) {
      for (cx in 0 until cols) {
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
              if (nr in 0 until rows && nc in 0 until cols && !visited[nr][nc] && inkGrid[nr][nc]) {
                visited[nr][nc] = true
                queue.add(nr to nc)
              }
            }
          }
        }

        val rectW = (maxC - minC + 1) * cellSize
        val rectH = (maxR - minR + 1) * cellSize
        val area = rectW * rectH
        val isThinRule = rectH < 24 || rectW < 36
        val isTooSmall = inkCells < 8 || rectW < 58 || rectH < 52 || area < 4200
        // Reject full-width solid dark header bars (like grey sub-topic dividers)
        val isHeaderBar = rectW > bandW * 0.78f && rectH < 56
        if (!isThinRule && !isTooSmall && !isHeaderBar) {
          candidates.add(
            Rect(
              (safeL + minC * cellSize).coerceAtLeast(safeL),
              (safeT + minR * cellSize).coerceAtLeast(safeT),
              (safeL + (maxC + 1) * cellSize).coerceAtMost(safeR),
              (safeT + (maxR + 1) * cellSize).coerceAtMost(safeB)
            )
          )
        }
      }
    }

    if (candidates.isEmpty()) return null
    val merged = mergeNearbyRects(candidates, gapPx = cellSize * 3)
    val best = merged.maxByOrNull { it.width() * it.height() } ?: return null

    // Final safety check: ensure this blob doesn't overlap >= 40% with OCR text boxes (stray text fallback)
    var overlappingArea = 0L
    val bestArea = (best.width().toLong() * best.height().toLong()).coerceAtLeast(1L)
    for (tr in paddedTextRects) {
      val inter = Rect()
      if (inter.setIntersect(best, tr)) {
        overlappingArea += inter.width().toLong() * inter.height().toLong()
      }
    }
    if (overlappingArea.toFloat() / bestArea.toFloat() > 0.35f) return null
    return best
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

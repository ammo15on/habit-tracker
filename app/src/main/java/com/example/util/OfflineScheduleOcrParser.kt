package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ParsedTestScheduleDraft(
  val testName: String,
  val testDate: String, // YYYY-MM-DD
  val matchedChapters: List<ChapterWeightage>,
  val rawSnippet: String
)

/**
 * Fully offline OCR & text-extraction helper for test syllabus schedules.
 * Supports images (zero-permission Photo Picker), PDFs (native PdfRenderer + OCR),
 * and pasted plain text.
 */
object OfflineScheduleOcrParser {

  private suspend fun recognizeBitmap(bitmap: Bitmap): String {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val image = InputImage.fromBitmap(bitmap, 0)
    return try {
      suspendCancellableCoroutine { cont ->
        recognizer.process(image)
          .addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result.text.orEmpty())
          }
          .addOnFailureListener { exc ->
            if (cont.isActive) cont.resumeWithException(exc)
          }
      }
    } finally {
      try {
        recognizer.close()
      } catch (_: Exception) {}
    }
  }

  suspend fun extractTextFromImageUri(context: Context, uri: Uri): Result<String> {
    return withContext(Dispatchers.IO) {
      try {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val image = InputImage.fromFilePath(context, uri)
        val text = try {
          suspendCancellableCoroutine { cont ->
            recognizer.process(image)
              .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result.text.orEmpty())
              }
              .addOnFailureListener { exc ->
                if (cont.isActive) cont.resumeWithException(exc)
              }
          }
        } finally {
          try {
            recognizer.close()
          } catch (_: Exception) {}
        }
        if (text.isBlank()) {
          Result.failure(IllegalStateException("No readable text found in image."))
        } else {
          Result.success(text.trim())
        }
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
  }

  suspend fun extractTextFromPdfUri(
    context: Context,
    uri: Uri,
    maxPages: Int = 6
  ): Result<String> {
    return withContext(Dispatchers.IO) {
      var descriptor = try {
        context.contentResolver.openFileDescriptor(uri, "r")
      } catch (e: Exception) {
        return@withContext Result.failure(e)
      }
      if (descriptor == null) {
        return@withContext Result.failure(IllegalStateException("Could not open PDF document."))
      }

      var renderer: PdfRenderer? = null
      val builder = StringBuilder()
      try {
        renderer = PdfRenderer(descriptor)
        val pagesToScan = renderer.pageCount.coerceAtMost(maxPages)
        for (i in 0 until pagesToScan) {
          val page = renderer.openPage(i)
          val scale = 2.0f
          val width = (page.width * scale).toInt().coerceIn(720, 2200)
          val height = (page.height * scale).toInt().coerceIn(960, 3000)
          val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
          try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
          } finally {
            page.close()
          }
          try {
            val pageText = recognizeBitmap(bitmap).trim()
            if (pageText.isNotBlank()) {
              if (builder.isNotEmpty()) builder.append("\n\n")
              builder.append(pageText)
            }
          } finally {
            bitmap.recycle()
          }
        }
        val combined = builder.toString().trim()
        if (combined.isBlank()) {
          Result.failure(IllegalStateException("No readable text detected in the selected PDF."))
        } else {
          Result.success(combined)
        }
      } catch (e: Exception) {
        Result.failure(e)
      } finally {
        try {
          renderer?.close()
        } catch (_: Exception) {}
        try {
          descriptor.close()
        } catch (_: Exception) {}
        descriptor = null
      }
    }
  }

  private val DATE_PATTERNS = listOf(
    Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b"""),
    Regex("""\b(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{2,4})\b"""),
    Regex(
      """\b(\d{1,2})(?:st|nd|rd|th)?\s+(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\b(?:\s*,?\s*(\d{2,4}))?""",
      RegexOption.IGNORE_CASE
    ),
    Regex(
      """\b(jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|sep(?:t(?:ember)?)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?)\s+(\d{1,2})(?:st|nd|rd|th)?(?:\s*,?\s*(\d{2,4}))?\b""",
      RegexOption.IGNORE_CASE
    )
  )

  private val TEST_TITLE_HINT = Regex(
    """((?:major|minor|part|unit|mock|full[\s\-]*syllabus|aiats|fts|nbts|phase|module|practice|weekly|fortnightly|grand)\s*(?:test|exam)?[\s\-#:\d]*[A-Za-z0-9\s\-]{0,24})""",
    RegexOption.IGNORE_CASE
  )

  private fun monthNumber(raw: String): Int? {
    return when (raw.lowercase(Locale.ROOT).take(3)) {
      "jan" -> 1
      "feb" -> 2
      "mar" -> 3
      "apr" -> 4
      "may" -> 5
      "jun" -> 6
      "jul" -> 7
      "aug" -> 8
      "sep" -> 9
      "oct" -> 10
      "nov" -> 11
      "dec" -> 12
      else -> null
    }
  }

  private fun normalizeDate(year: Int, month: Int, day: Int): String? {
    if (month !in 1..12 || day !in 1..31) return null
    val fullYear = when {
      year < 100 -> 2000 + year
      else -> year
    }
    if (fullYear !in 2020..2035) return null
    val cal = Calendar.getInstance()
    cal.isLenient = false
    return try {
      cal.set(fullYear, month - 1, day)
      SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    } catch (_: Exception) {
      null
    }
  }

  private fun inferFutureYear(month: Int, day: Int, todayIso: String): Int {
    val parts = todayIso.split("-")
    val curYear = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val curMonth = parts.getOrNull(1)?.toIntOrNull() ?: 1
    val curDay = parts.getOrNull(2)?.toIntOrNull() ?: 1
    return if (month < curMonth || (month == curMonth && day < curDay)) curYear + 1 else curYear
  }

  fun extractDatesWithPositions(text: String, todayIso: String): List<Pair<Int, String>> {
    val hits = mutableListOf<Pair<Int, String>>()

    // YYYY-MM-DD
    DATE_PATTERNS[0].findAll(text).forEach { m ->
      val d = normalizeDate(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
      if (d != null) hits.add(m.range.first to d)
    }
    // DD/MM/YYYY or DD-MM-YY
    DATE_PATTERNS[1].findAll(text).forEach { m ->
      val p1 = m.groupValues[1].toInt()
      val p2 = m.groupValues[2].toInt()
      val y = m.groupValues[3].toInt()
      val d = normalizeDate(y, p2, p1)
      if (d != null) hits.add(m.range.first to d)
    }
    // DD MMM [YYYY]
    DATE_PATTERNS[2].findAll(text).forEach { m ->
      val day = m.groupValues[1].toInt()
      val mon = monthNumber(m.groupValues[2]) ?: return@forEach
      val yr = m.groupValues[3].toIntOrNull() ?: inferFutureYear(mon, day, todayIso)
      val d = normalizeDate(yr, mon, day)
      if (d != null) hits.add(m.range.first to d)
    }
    // MMM DD [YYYY]
    DATE_PATTERNS[3].findAll(text).forEach { m ->
      val mon = monthNumber(m.groupValues[1]) ?: return@forEach
      val day = m.groupValues[2].toInt()
      val yr = m.groupValues[3].toIntOrNull() ?: inferFutureYear(mon, day, todayIso)
      val d = normalizeDate(yr, mon, day)
      if (d != null) hits.add(m.range.first to d)
    }

    // Deduplicate overlapping matches
    return hits.sortedBy { it.first }.fold(mutableListOf()) { acc, item ->
      if (acc.isEmpty() || item.first - acc.last().first > 6) {
        acc.add(item)
      }
      acc
    }
  }

  private fun guessTestName(snippet: String, fallbackDate: String): String {
    val firstLine = snippet.lines().map { it.trim() }.firstOrNull { it.length in 4..48 }
    val regexHit = TEST_TITLE_HINT.find(snippet)?.groupValues?.getOrNull(1)
      ?.replace(Regex("""\s+"""), " ")
      ?.trim()
      ?.take(40)
    return when {
      !regexHit.isNullOrBlank() -> regexHit
      !firstLine.isNullOrBlank() && !firstLine.contains(",") -> firstLine
      else -> "NEET Test ($fallbackDate)"
    }
  }

  fun parseScheduleDrafts(rawText: String, todayIso: String = DateUtils.today()): List<ParsedTestScheduleDraft> {
    val cleaned = rawText.trim()
    if (cleaned.isBlank()) return emptyList()

    val defaultFutureDate = addDays(todayIso, 14)
    val dateHits = extractDatesWithPositions(cleaned, todayIso)

    if (dateHits.isEmpty()) {
      val chapters = NeetWeightageKnowledge.findChaptersInText(cleaned)
      return listOf(
        ParsedTestScheduleDraft(
          testName = guessTestName(cleaned, defaultFutureDate),
          testDate = defaultFutureDate,
          matchedChapters = chapters,
          rawSnippet = cleaned.take(220)
        )
      )
    }

    val allChaptersAllText = NeetWeightageKnowledge.findChaptersInText(cleaned)
    val drafts = mutableListOf<ParsedTestScheduleDraft>()
    for (i in dateHits.indices) {
      val start = if (i == 0) 0 else dateHits[i].first
      val end = if (i < dateHits.lastIndex) dateHits[i + 1].first else cleaned.length
      val segment = cleaned.substring(start, end).trim()
      val testDate = dateHits[i].second
      var matched = NeetWeightageKnowledge.findChaptersInText(segment)
      if (matched.isEmpty()) {
        matched = allChaptersAllText
      }
      drafts.add(
        ParsedTestScheduleDraft(
          testName = guessTestName(segment, testDate),
          testDate = testDate,
          matchedChapters = matched,
          rawSnippet = segment.take(200)
        )
      )
    }

    if (drafts.all { it.matchedChapters.isEmpty() }) {
      return listOf(drafts.first().copy(matchedChapters = allChaptersAllText))
    }
    return drafts
  }

  fun addDays(isoDate: String, days: Int): String {
    return try {
      val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
      val cal = Calendar.getInstance()
      cal.time = sdf.parse(isoDate) ?: cal.time
      cal.add(Calendar.DAY_OF_YEAR, days)
      sdf.format(cal.time)
    } catch (_: Exception) {
      isoDate
    }
  }
}

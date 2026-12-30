package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.example.data.model.NeetChapter
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ExtractedMcqDraft(
  val tempId: String = UUID.randomUUID().toString(),
  val questionNumber: Int = 0,
  val chapterId: Long = 0L,
  val chapterName: String,
  val subject: String,
  val questionText: String,
  val optionA: String,
  val optionB: String,
  val optionC: String,
  val optionD: String,
  val correctOption: String? = null,
  val diagramPath: String? = null,
  val sourcePagePath: String? = null,
  val hasDiagramHint: Boolean = false,
  val visualKind: String = "NONE", // "DIAGRAM", "TABLE", "QUESTION", "NONE"
  val suggestedCropLeft: Float = 0.04f,
  val suggestedCropTop: Float = 0.08f,
  val suggestedCropRight: Float = 0.96f,
  val suggestedCropBottom: Float = 0.45f,
  val chapterMatchSource: String = "AUTO", // "MANUAL", "DOC_HEADER", "AUTO", "FALLBACK"
  val hasWholePageOption: Boolean = false,
  val showWholePage: Boolean = false
)

data class McqImportResult(
  val drafts: List<ExtractedMcqDraft>,
  val pagesProcessed: Int,
  val diagramsDetected: Int,
  val tablesDetected: Int = 0,
  val answersMapped: Int,
  val detectedDocumentChapter: String? = null,
  val chapterBreakdown: Map<String, Int> = emptyMap()
)

data class OcrLineBox(
  val text: String,
  val left: Int,
  val top: Int,
  val right: Int,
  val bottom: Int,
  val columnTag: Int = 0 // -1 = top banner, 0 = left/single, 1 = right, 2 = bottom full-width (e.g. Answer Key)
) {
  val centerX: Int get() = (left + right) / 2
  val centerY: Int get() = (top + bottom) / 2
  val width: Int get() = (right - left).coerceAtLeast(1)
  val height: Int get() = (bottom - top).coerceAtLeast(1)
  fun toAndroidRect(): Rect = Rect(left, top, right, bottom)
}

data class OrderedPageLayout(
  val topBanners: List<OcrLineBox>,
  val leftColumn: List<OcrLineBox>,
  val rightColumn: List<OcrLineBox>,
  val bottomSection: List<OcrLineBox>,
  val isTwoColumn: Boolean,
  val splitX: Int,
  val pageWidth: Int,
  val pageHeight: Int
)

private data class OcrPageData(
  val pageIndex: Int,
  val sourcePagePath: String,
  val pageBitmap: Bitmap,
  val rawLines: List<OcrLineBox>,
  val layout: OrderedPageLayout
)

/**
 * 100% offline MCQ question extractor supporting single- and two-column NEET PYQ PDFs & images.
 * Handles:
 * - Automatic vertical gutter detection (Left column → Right column reading order)
 * - Cross-column question continuation (e.g. stem in left col, options in right col)
 * - Inline multi-option rows (a. ... b. ... / c. ... d. ...)
 * - Column-scoped, watermark-free Diagram AND Table/Match-the-Column cropping
 * - Document header/banner chapter auto-lock + optional manual chapter override
 * - Multi-column bottom Answer Key grids (e.g. 1.(a) ... 65.(a))
 */
object OfflineMcqParser {

  private val QUESTION_START_REGEX = Regex(
    """^\s*(?:Q(?:uestion)?\.?\s*)?(\d{1,3})\s*[.)\]:\-]\s+(.+)$""",
    RegexOption.IGNORE_CASE
  )
  private val LOWER_OPTION_START_REGEX = Regex(
    """^\s*\(?\s*([a-d])\s*[.)\]:]\s+(.+)$"""
  )
  private val ANY_OPTION_START_REGEX = Regex(
    """^\s*\(?\s*([A-Da-d1-4])\s*[.)\]:]\s+(.+)$"""
  )
  private val INLINE_OPTION_SPLIT_REGEX = Regex(
    """(?=\s+\([A-Da-d]\)\s+|\s{2,}[A-Da-d][.)]\s+|\s+[a-d]\.\s+(?=[A-Z0-9(\-"']))"""
  )
  private val INLINE_ANSWER_REGEX = Regex(
    """(?:Ans(?:wer)?|Correct\s*(?:Option|Ans(?:wer)?)|Key)\s*[:=\-]?\s*\(?\s*([A-Da-d1-4])\s*\)?""",
    RegexOption.IGNORE_CASE
  )
  private val ANSWER_KEY_PAIR_REGEX = Regex(
    """(?<!\d)(\d{1,3})\s*[.):\-]?\s*\(\s*([A-Da-d])\s*\)|(?<!\d)(\d{1,3})\s*[\-.:=]\s*([A-Da-d])(?=$|[\s,;|])"""
  )
  private val ANSWER_SECTION_HEADER_REGEX = Regex(
    """^\s*(?:answer\s*key|answers?\s*key|hints?\s*(?:&|and)\s*solutions?|solutions?)\s*$|\banswer\s*key\b""",
    RegexOption.IGNORE_CASE
  )
  private val YEAR_TAG_REGEX = Regex(
    """\(\s*(?:19|20)\d{2}(?:\s*[\-–/]\s*(?:Re|Covid|Manipur|Delhi|Mains|NEET|AIPMT|[IVX]+|I|II|III|Phase\s*\d))*\s*\)|\((?:19|20)\d{2}\s*(?:Re|Covid|Manipur|Delhi)\)""",
    RegexOption.IGNORE_CASE
  )
  private val RUNNING_HEADER_NOISE_REGEX = Regex(
    """chapter\s*(?:&|and)\s*topicwise|neet\s*pyq'?s?""",
    RegexOption.IGNORE_CASE
  )
  private val DIAGRAM_KEYWORD_REGEX = Regex(
    """\b(?:fig(?:ure)?\.?|diagram|shown\s+(?:in|below)|in\s+the\s+figure|graph|circuit|chart|adjacent|following\s+figure)\b""",
    RegexOption.IGNORE_CASE
  )
  private val TABLE_KEYWORD_REGEX = Regex(
    """\b(?:match\s+(?:list|the\s+column|the\s+following|column)|list[\s\-]*i\b|column[\s\-]*i\b)\b""",
    RegexOption.IGNORE_CASE
  )
  private val ASSERTION_REASON_REGEX = Regex(
    """\b(?:assertion|reason\s*\(?\s*r\s*\)?|statement[\s\-]*i\b|statement[\s\-]*ii\b|statement[\s\-]*1\b|statement[\s\-]*2\b|given\s+below\s+are\s+two\s+statements|correct\s+explanation\s+of\s+a)\b""",
    RegexOption.IGNORE_CASE
  )

  /**
   * Pure helper: returns true when a question contains a diagram/image, table,
   * Match-the-Column block, or Assertion-Reason / Statement-I/II structure.
   */
  fun shouldFlagWholePage(
    questionText: String,
    hasVisualCrop: Boolean,
    isTableLike: Boolean = false
  ): Boolean {
    return hasVisualCrop ||
      isTableLike ||
      DIAGRAM_KEYWORD_REGEX.containsMatchIn(questionText) ||
      TABLE_KEYWORD_REGEX.containsMatchIn(questionText) ||
      ASSERTION_REASON_REGEX.containsMatchIn(questionText)
  }
  private val CHOOSE_CORRECT_REGEX = Regex(
    """choose\s+the\s+(?:correct|most\s+appropriate)\s+answer|which\s+(?:one\s+)?of\s+the\s+following\s+options\s+is\s+correct""",
    RegexOption.IGNORE_CASE
  )
  private val SUBJECT_HEADING_REGEX = Regex(
    """^\s*(PHYSICS|CHEMISTRY|BOTANY|ZOOLOGY|BIOLOGY)\s*$""",
    RegexOption.IGNORE_CASE
  )
  private val CHAPTER_NUMBER_ONLY_REGEX = Regex(
    """^\s*(?:chapter\s*)?\d{1,2}\s*$""",
    RegexOption.IGNORE_CASE
  )
  private val OPTION_HEADER_GRID_REGEX = Regex(
    """^\s*A\s+B\s+C\s+D(?:\s+A\s+B\s+C\s+D)?\s*$""",
    RegexOption.IGNORE_CASE
  )

  private suspend fun recognizeWithLayout(bitmap: Bitmap): Text {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val image = InputImage.fromBitmap(bitmap, 0)
    return try {
      suspendCancellableCoroutine { cont ->
        recognizer.process(image)
          .addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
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

  private fun extractRawLineBoxes(result: Text): List<OcrLineBox> {
    val out = mutableListOf<OcrLineBox>()
    for (block in result.textBlocks) {
      for (line in block.lines) {
        val t = line.text.trim()
        val box = line.boundingBox
        if (t.isNotBlank() && box != null) {
          out.add(OcrLineBox(t, box.left, box.top, box.right, box.bottom))
        }
      }
    }
    return out
  }

  /**
   * Pure-Kotlin column detector & reading-order sorter (safe to test directly on JVM!).
   * Splits a page into:
   *  - topBanners (full-width headers / Chapter title banner)
   *  - leftColumn (strictly left of the clearest vertical gutter)
   *  - rightColumn (strictly right of the vertical gutter)
   *  - bottomSection (full-width footer such as "Answer Key" banner + table)
   */
  fun orderLinesByColumnLayout(
    rawLines: List<OcrLineBox>,
    pageWidth: Int,
    pageHeight: Int
  ): OrderedPageLayout {
    if (rawLines.isEmpty() || pageWidth <= 0 || pageHeight <= 0) {
      return OrderedPageLayout(emptyList(), emptyList(), emptyList(), emptyList(), false, pageWidth / 2, pageWidth, pageHeight)
    }

    val topHeaderCutoffY = (pageHeight * 0.085f).toInt()

    // 1. Check if page has an explicit full-width "Answer Key" banner dividing bottom section
    val answerBannerY = rawLines
      .filter { ANSWER_SECTION_HEADER_REGEX.containsMatchIn(it.text) && it.top > pageHeight * 0.25f }
      .minByOrNull { it.top }
      ?.top

    val bottomSection = if (answerBannerY != null) {
      rawLines
        .filter { it.top >= answerBannerY - 12 }
        .sortedWith(compareBy<OcrLineBox> { it.top / 16 }.thenBy { it.left })
        .map { it.copy(columnTag = 2) }
    } else emptyList()

    val aboveAnswer = if (answerBannerY != null) {
      rawLines.filter { it.top < answerBannerY - 12 }
    } else rawLines

    // 2. Detect vertical column gutter inside [0.38W, 0.62W] using horizontal occupancy
    val searchLeft = (pageWidth * 0.38f).toInt()
    val searchRight = (pageWidth * 0.62f).toInt()
    val bodyCandidates = aboveAnswer.filter {
      it.top > topHeaderCutoffY &&
        it.bottom < (pageHeight * 0.96f).toInt() &&
        it.width < (pageWidth * 0.56f).toInt()
    }

    val bins = 24
    val binWidth = ((searchRight - searchLeft).coerceAtLeast(1)) / bins.toFloat()
    val crossingCounts = IntArray(bins)
    for (line in bodyCandidates) {
      for (b in 0 until bins) {
        val bx = searchLeft + (b + 0.5f) * binWidth
        if (line.left < bx && line.right > bx) {
          crossingCounts[b]++
        }
      }
    }

    var bestBin = bins / 2
    var minCross = Int.MAX_VALUE
    for (b in 0 until bins) {
      if (crossingCounts[b] < minCross) {
        minCross = crossingCounts[b]
        bestBin = b
      }
    }
    val splitX = (searchLeft + (bestBin + 0.5f) * binWidth).toInt()
    val gutterTol = (pageWidth * 0.025f).toInt()

    val strictlyLeft = bodyCandidates.filter { it.right <= splitX + gutterTol }
    val strictlyRight = bodyCandidates.filter { it.left >= splitX - gutterTol }

    val isTwoColumn = strictlyLeft.size >= 4 && strictlyRight.size >= 4 && minCross <= maxOf(3, bodyCandidates.size / 14)

    if (!isTwoColumn) {
      val topBanners = aboveAnswer
        .filter { it.top <= topHeaderCutoffY }
        .sortedWith(compareBy<OcrLineBox> { it.top / 16 }.thenBy { it.left })
        .map { it.copy(columnTag = -1) }
      val bodyLines = aboveAnswer
        .filter { it.top > topHeaderCutoffY }
        .sortedWith(compareBy<OcrLineBox> { it.top / 14 }.thenBy { it.left })
        .map { it.copy(columnTag = 0) }
      return OrderedPageLayout(
        topBanners = topBanners,
        leftColumn = mergeSideBySideInColumn(bodyLines),
        rightColumn = emptyList(),
        bottomSection = bottomSection,
        isTwoColumn = false,
        splitX = pageWidth,
        pageWidth = pageWidth,
        pageHeight = pageHeight
      )
    }

    // 3. Separate full-width top banners (e.g. Page 1 CHAPTER 8 + Cell: The Unit of Life, or running headers)
    val firstColumnContentY = minOf(
      strictlyLeft.minOfOrNull { it.top } ?: pageHeight,
      strictlyRight.minOfOrNull { it.top } ?: pageHeight
    )

    val topBanners = mutableListOf<OcrLineBox>()
    val leftRaw = mutableListOf<OcrLineBox>()
    val rightRaw = mutableListOf<OcrLineBox>()

    for (line in aboveAnswer) {
      val spansCenter = line.left < splitX - (pageWidth * 0.04f) && line.right > splitX + (pageWidth * 0.04f)
      val inTopHeader = line.top <= topHeaderCutoffY || (spansCenter && line.top <= firstColumnContentY + 24)
      when {
        inTopHeader || (spansCenter && line.top < pageHeight * 0.30f) -> {
          topBanners.add(line.copy(columnTag = -1))
        }
        line.centerX < splitX -> leftRaw.add(line.copy(columnTag = 0))
        else -> rightRaw.add(line.copy(columnTag = 1))
      }
    }

    return OrderedPageLayout(
      topBanners = topBanners.sortedWith(compareBy<OcrLineBox> { it.top / 16 }.thenBy { it.left }),
      leftColumn = mergeSideBySideInColumn(leftRaw.sortedWith(compareBy<OcrLineBox> { it.top / 12 }.thenBy { it.left })),
      rightColumn = mergeSideBySideInColumn(rightRaw.sortedWith(compareBy<OcrLineBox> { it.top / 12 }.thenBy { it.left })),
      bottomSection = bottomSection,
      isTwoColumn = true,
      splitX = splitX,
      pageWidth = pageWidth,
      pageHeight = pageHeight
    )
  }

  /**
   * Merges separate OCR Text.Line boxes sitting on the SAME horizontal baseline inside ONE column
   * (e.g. "a. Rudolf Virchow" at x=80 and "b. Theodor Schwann" at x=255) into a single structured line
   * separated by 3 spaces so our inline-option splitter cleanly parses both A and B.
   */
  private fun mergeSideBySideInColumn(lines: List<OcrLineBox>): List<OcrLineBox> {
    if (lines.size <= 1) return lines
    val sorted = lines.sortedWith(compareBy<OcrLineBox> { it.centerY / 10 }.thenBy { it.left })
    val merged = mutableListOf<OcrLineBox>()
    for (line in sorted) {
      val prev = merged.lastOrNull()
      val avgH = if (prev != null) (prev.height + line.height) / 2f else line.height.toFloat()
      val sameRow = prev != null &&
        kotlin.math.abs(line.centerY - prev.centerY) <= (avgH * 0.58f).coerceAtLeast(8f) &&
        line.left >= prev.left - 6
      if (prev != null && sameRow) {
        val gap = (line.left - prev.right).coerceAtLeast(0)
        val sep = if (gap > avgH * 0.9f || ANY_OPTION_START_REGEX.matches(line.text)) "   " else " "
        merged[merged.lastIndex] = prev.copy(
          text = "${prev.text}$sep${line.text}".trim(),
          left = minOf(prev.left, line.left),
          top = minOf(prev.top, line.top),
          right = maxOf(prev.right, line.right),
          bottom = maxOf(prev.bottom, line.bottom)
        )
      } else {
        merged.add(line)
      }
    }
    return merged
  }

  suspend fun extractFromPdfUri(
    context: Context,
    pdfUri: Uri,
    chapters: List<NeetChapter>,
    externalAnswerKeyText: String = "",
    manualChapter: NeetChapter? = null,
    maxPages: Int = 25,
    onProgress: (Int, Int, String) -> Unit = { _, _, _ -> }
  ): Result<McqImportResult> = withContext(Dispatchers.IO) {
    val descriptor = try {
      context.contentResolver.openFileDescriptor(pdfUri, "r")
    } catch (e: Exception) {
      return@withContext Result.failure(e)
    } ?: return@withContext Result.failure(IllegalStateException("Unable to open PDF file."))

    var renderer: PdfRenderer? = null
    val pages = mutableListOf<OcrPageData>()
    try {
      renderer = PdfRenderer(descriptor)
      val count = renderer.pageCount.coerceAtMost(maxPages)
      for (i in 0 until count) {
        onProgress(i + 1, count, "Scanning PDF page ${i + 1} of $count...")
        val page = renderer.openPage(i)
        val scale = 2.4f
        val width = (page.width * scale).toInt().coerceIn(1000, 1950)
        val height = (page.height * scale).toInt().coerceIn(1200, 2650)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
          val canvas = Canvas(bmp)
          canvas.drawColor(Color.WHITE)
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        } finally {
          page.close()
        }
        val text = recognizeWithLayout(bmp)
        val rawLines = extractRawLineBoxes(text)
        val layout = orderLinesByColumnLayout(rawLines, bmp.width, bmp.height)
        val pagePath = McqDiagramStorage.saveSourcePageBitmap(context, bmp)
        pages.add(OcrPageData(i, pagePath, bmp, rawLines, layout))
      }
      val result = parsePagesToDrafts(context, pages, chapters, externalAnswerKeyText, manualChapter, onProgress)
      pages.forEach { try { it.pageBitmap.recycle() } catch (_: Exception) {} }
      Result.success(result)
    } catch (e: Exception) {
      pages.forEach { try { it.pageBitmap.recycle() } catch (_: Exception) {} }
      Result.failure(e)
    } finally {
      try { renderer?.close() } catch (_: Exception) {}
      try { descriptor.close() } catch (_: Exception) {}
    }
  }

  suspend fun extractFromImageUris(
    context: Context,
    uris: List<Uri>,
    chapters: List<NeetChapter>,
    externalAnswerKeyText: String = "",
    manualChapter: NeetChapter? = null,
    onProgress: (Int, Int, String) -> Unit = { _, _, _ -> }
  ): Result<McqImportResult> = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext Result.failure(IllegalArgumentException("No images selected."))
    val pages = mutableListOf<OcrPageData>()
    try {
      uris.forEachIndexed { i, uri ->
        onProgress(i + 1, uris.size, "Scanning image ${i + 1} of ${uris.size}...")
        val bmp = McqDiagramStorage.decodeScaledBitmap(context, uri, maxDim = 1950) ?: return@forEachIndexed
        val text = recognizeWithLayout(bmp)
        val rawLines = extractRawLineBoxes(text)
        val layout = orderLinesByColumnLayout(rawLines, bmp.width, bmp.height)
        val pagePath = McqDiagramStorage.saveSourcePageBitmap(context, bmp)
        pages.add(OcrPageData(i, pagePath, bmp, rawLines, layout))
      }
      val result = parsePagesToDrafts(context, pages, chapters, externalAnswerKeyText, manualChapter, onProgress)
      pages.forEach { try { it.pageBitmap.recycle() } catch (_: Exception) {} }
      Result.success(result)
    } catch (e: Exception) {
      pages.forEach { try { it.pageBitmap.recycle() } catch (_: Exception) {} }
      Result.failure(e)
    }
  }

  suspend fun extractAnswerKeyFromDocument(
    context: Context,
    uri: Uri,
    isPdf: Boolean
  ): Result<Map<Int, String>> = withContext(Dispatchers.IO) {
    try {
      val text = if (isPdf) {
        OfflineScheduleOcrParser.extractTextFromPdfUri(context, uri, maxPages = 6).getOrThrow()
      } else {
        OfflineScheduleOcrParser.extractTextFromImageUri(context, uri).getOrThrow()
      }
      Result.success(parseAnswerKeyText(text))
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  fun parseAnswerKeyText(raw: String): Map<Int, String> {
    val map = mutableMapOf<Int, String>()
    if (raw.isBlank()) return map
    val normalized = raw.replace('\n', ' ')
    ANSWER_KEY_PAIR_REGEX.findAll(normalized).forEach { m ->
      val qNum = (m.groupValues[1].ifBlank { m.groupValues[3] }).toIntOrNull() ?: return@forEach
      val ans = (m.groupValues[2].ifBlank { m.groupValues[4] }).uppercase(Locale.US)
      if (qNum in 1..400 && ans in setOf("A", "B", "C", "D")) {
        map[qNum] = ans
      }
    }
    return map
  }

  private fun digitOrLetterToOption(token: String): String? = when (token.uppercase(Locale.US)) {
    "A", "1" -> "A"
    "B", "2" -> "B"
    "C", "3" -> "C"
    "D", "4" -> "D"
    else -> null
  }

  private fun stripYearTag(s: String): String =
    YEAR_TAG_REGEX.replace(s, "").replace(Regex("\\s+"), " ").trim()

  /**
   * Detects if an entire document clearly belongs to a SINGLE NEET chapter using its
   * Page 1 chapter banner and repeated top running headers (e.g. "Cell: The Unit of Life").
   */
  fun detectDocumentHeaderChapter(
    headerTexts: List<String>,
    chapters: List<NeetChapter>
  ): NeetChapter? {
    if (headerTexts.isEmpty() || chapters.isEmpty()) return null
    val scores = mutableMapOf<String, Int>()
    for (raw in headerTexts) {
      val clean = raw.replace(Regex("""^\s*\d+\s+|\s+\d+\s*$"""), " ")
        .replace(RUNNING_HEADER_NOISE_REGEX, " ")
        .trim()
      if (clean.length < 6) continue
      val lower = clean.lowercase(Locale.US)
      // Strong exact chapter-name match in a banner/header
      val exactMatch = chapters.filter { lower.contains(it.name.lowercase(Locale.US)) }
        .maxByOrNull { it.name.length }
      if (exactMatch != null) {
        scores[exactMatch.name] = (scores[exactMatch.name] ?: 0) + 10
        continue
      }
      // Also accept strong match via core words if banner splits across lines (e.g. "Unit of Life")
      val kb = matchKnownChapter(clean, chapters, "General")
      if (kb != null && clean.length <= 60) {
        val overlap = kb.name.lowercase(Locale.US)
          .split(Regex("[^a-z0-9]+"))
          .filter { it.length >= 4 }
          .count { lower.contains(it) }
        if (overlap >= 2) {
          scores[kb.name] = (scores[kb.name] ?: 0) + 6
        }
      }
    }
    val winner = scores.maxByOrNull { it.value } ?: return null
    return if (winner.value >= 10) {
      chapters.firstOrNull { it.name.equals(winner.key, ignoreCase = true) }
    } else null
  }

  private fun parsePagesToDrafts(
    context: Context,
    pages: List<OcrPageData>,
    chapters: List<NeetChapter>,
    externalAnswerKeyText: String,
    manualChapter: NeetChapter?,
    onProgress: (Int, Int, String) -> Unit
  ): McqImportResult {
    onProgress(pages.size, pages.size, "Splitting columns, mapping answers & cropping visuals...")

    // 1. Collect all document headers & banners across pages for single-chapter lock
    val allBannerTexts = pages.flatMap { p -> p.layout.topBanners.map { it.text } }
    val docChapterLock = if (manualChapter != null) null else detectDocumentHeaderChapter(allBannerTexts, chapters)

    // 2. Collect ALL embedded Answer Key sections (bottom full-width sections + dedicated key-only pages)
    val combinedAnswerKey = mutableMapOf<Int, String>()
    val questionPages = mutableListOf<OcrPageData>()
    for (p in pages) {
      // Bottom full-width Answer Key grid on a mixed page (like page 5 of cell.pdf!)
      if (p.layout.bottomSection.isNotEmpty()) {
        val keyText = p.layout.bottomSection.joinToString(" ") { it.text }
        combinedAnswerKey.putAll(parseAnswerKeyText(keyText))
      }

      val bodyLines = p.layout.leftColumn + p.layout.rightColumn
      val bodyText = bodyLines.joinToString("\n") { it.text }
      val qStarts = bodyLines.count { QUESTION_START_REGEX.matches(it.text) }
      val keyPairs = ANSWER_KEY_PAIR_REGEX.findAll(bodyText).count()
      val isKeyOnlyPage = qStarts <= 1 && keyPairs >= 5 &&
        (ANSWER_SECTION_HEADER_REGEX.containsMatchIn(bodyText) || p.layout.topBanners.any { ANSWER_SECTION_HEADER_REGEX.containsMatchIn(it.text) })

      if (isKeyOnlyPage) {
        combinedAnswerKey.putAll(parseAnswerKeyText(bodyText))
      } else {
        questionPages.add(p)
      }
    }

    // External user-provided key takes highest priority
    if (externalAnswerKeyText.isNotBlank()) {
      combinedAnswerKey.putAll(parseAnswerKeyText(externalAnswerKeyText))
    }

    data class WorkingDraft(
      var number: Int,
      var stem: StringBuilder,
      var options: MutableMap<String, String>,
      var inlineAnswer: String?,
      var subjectHint: String,
      var chapterHeading: String,
      val pageIndex: Int,
      val pagePath: String,
      val pageWidth: Int,
      val pageHeight: Int,
      var colLeft: Int,
      var colRight: Int,
      var topY: Int,
      var bottomY: Int,
      var firstOptionTopY: Int = -1,
      var isTableLike: Boolean = false
    )

    val workingList = mutableListOf<WorkingDraft>()
    var current: WorkingDraft? = null
    var activeSubject = manualChapter?.subject ?: docChapterLock?.subject ?: "General"
    var activeChapterHeading = manualChapter?.name ?: docChapterLock?.name ?: ""

    fun flushCurrent() {
      current?.let { workingList.add(it) }
      current = null
    }

    fun isTopicSubheading(line: OcrLineBox, colWidth: Int): Boolean {
      val t = line.text.trim()
      if (t.length !in 6..72) return false
      if (t.endsWith("?") || t.endsWith(".")) return false
      if (QUESTION_START_REGEX.matches(t) || LOWER_OPTION_START_REGEX.matches(t)) return false
      if (ANY_OPTION_START_REGEX.matches(t)) return false
      if (RUNNING_HEADER_NOISE_REGEX.containsMatchIn(t)) return true
      if (CHAPTER_NUMBER_ONLY_REGEX.matches(t)) return true
      // Short centered title-case bar headers (like "Prokaryotic Cells", "Endomembrane System")
      val words = t.split(Regex("\\s+"))
      val titleCaseCount = words.count { w ->
        w.isNotEmpty() && (w[0].isUpperCase() || w.lowercase(Locale.US) in setOf("of", "and", "in", "the", "to", "for", "&"))
      }
      val looksLikeBar = words.size in 2..9 && titleCaseCount >= words.size - 1 &&
        !t.contains("Statement", true) && !t.contains("List", true) && !t.contains("Column", true) &&
        !t.contains("Choose", true) && !t.contains("Select", true) && !t.contains("Following", true) &&
        !t.contains("(", true) && !t.contains(":", true) && line.width < (colWidth * 0.96f).toInt()
      return looksLikeBar && words.none { it.equals("is", true) || it.equals("are", true) || it.equals("which", true) }
    }

    for (page in questionPages) {
      val w = page.layout.pageWidth
      val h = page.layout.pageHeight
      val splitX = page.layout.splitX
      val colStreams = if (page.layout.isTwoColumn) {
        listOf(
          Triple(page.layout.leftColumn, 0, splitX),
          Triple(page.layout.rightColumn, splitX, w)
        )
      } else {
        listOf(Triple(page.layout.leftColumn, 0, w))
      }

      for ((colLines, colLeft, colRight) in colStreams) {
        val colWidth = (colRight - colLeft).coerceAtLeast(100)
        for (line in colLines) {
          val t = line.text.trim()
          if (t.isBlank()) continue
          if (RUNNING_HEADER_NOISE_REGEX.containsMatchIn(t)) continue
          if (OPTION_HEADER_GRID_REGEX.matches(t)) continue

          // Subject heading
          val sm = SUBJECT_HEADING_REGEX.find(t)
          if (sm != null) {
            activeSubject = sm.groupValues[1].lowercase(Locale.US).replaceFirstChar { it.uppercase() }
              .let { if (it == "Biology") "Botany" else it }
            continue
          }

          // Skip sub-topic grey divider bars cleanly (so they never bleed into previous Option D!)
          if (isTopicSubheading(line, colWidth)) {
            if (current != null && current!!.options.size >= 4) {
              flushCurrent()
            }
            if (manualChapter == null && docChapterLock == null) {
              matchKnownChapter(t, chapters, activeSubject)?.let {
                activeChapterHeading = it.name
                activeSubject = it.subject
              }
            }
            continue
          }

          // Inline answer markers inside a question
          val inlineAnsMatch = INLINE_ANSWER_REGEX.find(t)
          if (inlineAnsMatch != null && current != null) {
            current!!.inlineAnswer = digitOrLetterToOption(inlineAnsMatch.groupValues[1])
            current!!.bottomY = maxOf(current!!.bottomY, line.bottom)
            val stripped = INLINE_ANSWER_REGEX.replace(t, "").trim()
            if (stripped.isBlank()) continue
          }

          // New question start: "1. ...", "Q.1 ...", "33. Which one..."
          val qMatch = QUESTION_START_REGEX.find(t)
          if (qMatch != null && !LOWER_OPTION_START_REGEX.matches(t)) {
            val qNum = qMatch.groupValues[1].toIntOrNull() ?: 0
            val restRaw = qMatch.groupValues[2].trim()
            // Guard against table row labels like "1. ...", "2. ..." inside an un-finished Match question
            val isExpectedSequential = current == null ||
              qNum == current!!.number + 1 ||
              qNum > current!!.number ||
              current!!.options.size >= 2
            if (qNum in 1..400 && isExpectedSequential) {
              flushCurrent()
              val cleanRest = stripYearTag(restRaw)
              val draft = WorkingDraft(
                number = qNum,
                stem = StringBuilder(cleanRest),
                options = mutableMapOf(),
                inlineAnswer = null,
                subjectHint = activeSubject,
                chapterHeading = activeChapterHeading,
                pageIndex = page.pageIndex,
                pagePath = page.sourcePagePath,
                pageWidth = w,
                pageHeight = h,
                colLeft = colLeft,
                colRight = colRight,
                topY = line.top,
                bottomY = line.bottom,
                isTableLike = TABLE_KEYWORD_REGEX.containsMatchIn(cleanRest)
              )
              extractInlineOptionsFromText(cleanRest, draft.options)?.let { stemOnly ->
                draft.stem = StringBuilder(stemOnly)
                draft.firstOptionTopY = line.top
              }
              current = draft
              continue
            }
          }

          val active = current ?: continue
          if (TABLE_KEYWORD_REGEX.containsMatchIn(t)) {
            active.isTableLike = true
          }

          // Update bounding Y only when staying on the same page & column
          if (active.pageIndex == page.pageIndex && active.colLeft == colLeft) {
            active.bottomY = maxOf(active.bottomY, line.bottom)
          }

          // Strip trailing exam year tags cleanly before option/stem parsing
          val cleanedLine = stripYearTag(t)
          if (cleanedLine.isBlank()) continue

          // In Match-the-Column / Table questions, ignore uppercase row labels (A)/(B)/(C)/(D)
          // before "Choose the correct answer" so they don't overwrite real lowercase a./b./c./d. options!
          val isInsideMatchTable = active.isTableLike &&
            !CHOOSE_CORRECT_REGEX.containsMatchIn(cleanedLine) &&
            !LOWER_OPTION_START_REGEX.matches(cleanedLine) &&
            Regex("""^\s*\(?[A-D]\)?[.)\s]""").containsMatchIn(cleanedLine) &&
            !cleanedLine.contains("A-", ignoreCase = false) &&
            !cleanedLine.contains("A -", ignoreCase = false) &&
            !Regex("""\bA[\-\s]+(?:i|ii|iii|iv|I|II|III|IV)\b""").containsMatchIn(cleanedLine)
          if (isInsideMatchTable) {
            active.stem.append(" ").append(cleanedLine)
            continue
          }

          // Split multiple inline options on same line (e.g. "a. Rudolf Virchow   b. Theodor Schwann")
          val inlineOpts = splitMultipleOptionsOnLine(cleanedLine)
          if (inlineOpts.isNotEmpty()) {
            if (active.firstOptionTopY < 0 && active.pageIndex == page.pageIndex && active.colLeft == colLeft) {
              active.firstOptionTopY = line.top
            }
            inlineOpts.forEach { (k, v) -> active.options[k] = stripYearTag(v) }
            continue
          }

          // Single option line (prefer lowercase a/b/c/d for table questions, allow A-D / 1-4 otherwise)
          val optMatch = if (active.isTableLike) LOWER_OPTION_START_REGEX.find(cleanedLine)
          else ANY_OPTION_START_REGEX.find(cleanedLine)
          if (optMatch != null) {
            val key = digitOrLetterToOption(optMatch.groupValues[1])
            if (key != null) {
              if (active.firstOptionTopY < 0 && active.pageIndex == page.pageIndex && active.colLeft == colLeft) {
                active.firstOptionTopY = line.top
              }
              active.options[key] = stripYearTag(INLINE_ANSWER_REGEX.replace(optMatch.groupValues[2], "").trim())
              continue
            }
          }

          // Continuation line: append to open option or stem
          if (active.options.isNotEmpty()) {
            val lastKey = active.options.keys.last()
            active.options[lastKey] = "${active.options[lastKey]} $cleanedLine".trim()
          } else {
            active.stem.append(" ").append(cleanedLine)
          }
        }
      }
    }
    flushCurrent()

    // 3. Build final drafts with column-scoped exact crops & reliable chapter assignment
    val pageByIndex = questionPages.associateBy { it.pageIndex }
    var diagramsDetected = 0
    var tablesDetected = 0

    val drafts = workingList.mapIndexedNotNull { idx, w ->
      val cleanStem = stripYearTag(w.stem.toString())
      if (cleanStem.length < 4) return@mapIndexedNotNull null

      val mappedKey = combinedAnswerKey[w.number] ?: w.inlineAnswer
      val combinedText = "$cleanStem ${w.options.values.joinToString(" ")}"

      // Chapter resolution priority: Manual Lock > Document Header Lock > Auto Per-Question Classifier
      val (resolvedChapter, matchSource) = when {
        manualChapter != null -> manualChapter to "MANUAL"
        docChapterLock != null -> docChapterLock to "DOC_HEADER"
        else -> {
          val guessed = matchKnownChapter(
            text = if (w.chapterHeading.isNotBlank()) "${w.chapterHeading} $combinedText" else combinedText,
            chapters = chapters,
            subjectHint = w.subjectHint
          )
          if (guessed != null) guessed to "AUTO"
          else chapters.firstOrNull() to "FALLBACK"
        }
      }

      val page = pageByIndex[w.pageIndex]
      var visualKind = "NONE"
      var croppedPath: String? = null

      val qBandTop = (w.topY - 12).coerceAtLeast(0)
      val qBandBottom = (w.bottomY + 14).coerceAtMost(w.pageHeight)
      val visualTop = w.topY.coerceAtLeast(0)
      val visualBottom = if (w.firstOptionTopY > w.topY + 45) (w.firstOptionTopY - 4) else qBandBottom

      if (page != null) {
        val textRectsInCol = page.rawLines
          .filter { it.centerX in w.colLeft..w.colRight }
          .map { it.toAndroidRect() }

        // A. Table / Match-the-Column crisp full grid crop!
        val tableRect = if (w.isTableLike || TABLE_KEYWORD_REGEX.containsMatchIn(cleanStem)) {
          McqDiagramStorage.detectTableRectInBand(
            pageBitmap = page.pageBitmap,
            colLeftPx = w.colLeft,
            colRightPx = w.colRight,
            bandTopPx = visualTop,
            bandBottomPx = visualBottom
          )
        } else null

        if (tableRect != null) {
          croppedPath = McqDiagramStorage.cropAndSaveFromBitmap(context, page.pageBitmap, tableRect, padPx = 10)
          if (croppedPath != null) {
            visualKind = "TABLE"
            tablesDetected++
          }
        } else {
          // B. Non-text Diagram figure strictly inside this question's own column & [stemTop..optionsTop]
          val diagramRect = McqDiagramStorage.detectDiagramInQuestionBand(
            pageBitmap = page.pageBitmap,
            textRects = textRectsInCol,
            colLeftPx = w.colLeft,
            colRightPx = w.colRight,
            bandTopPx = visualTop,
            bandBottomPx = visualBottom
          )
          if (diagramRect != null) {
            croppedPath = McqDiagramStorage.cropAndSaveFromBitmap(context, page.pageBitmap, diagramRect, padPx = 12)
            if (croppedPath != null) {
              visualKind = "DIAGRAM"
              diagramsDetected++
            }
          }
        }
      }

      // Exact normalized crop frame of THIS question so manual Crop/Recrop opens tightly aligned!
      val padX = (w.pageWidth * 0.01f).coerceAtLeast(6f)
      val normL = ((w.colLeft + padX) / w.pageWidth.toFloat()).coerceIn(0f, 0.9f)
      val normR = ((w.colRight - padX) / w.pageWidth.toFloat()).coerceIn(normL + 0.08f, 1f)
      val normT = (qBandTop / w.pageHeight.toFloat()).coerceIn(0f, 0.9f)
      val normB = (qBandBottom / w.pageHeight.toFloat()).coerceIn(normT + 0.06f, 1f)

      val isArOrStatement = ASSERTION_REASON_REGEX.containsMatchIn(cleanStem)
      val allowWholePage = shouldFlagWholePage(
        questionText = cleanStem,
        hasVisualCrop = croppedPath != null,
        isTableLike = w.isTableLike
      )
      if (visualKind == "NONE" && isArOrStatement) {
        visualKind = "AR"
      } else if (visualKind == "NONE" && (w.isTableLike || TABLE_KEYWORD_REGEX.containsMatchIn(cleanStem))) {
        visualKind = "TABLE"
      }

      val qNum = if (w.number > 0) w.number else idx + 1
      ExtractedMcqDraft(
        questionNumber = qNum,
        chapterId = resolvedChapter?.id ?: 0L,
        chapterName = resolvedChapter?.name ?: w.chapterHeading.ifBlank {
          chapters.firstOrNull()?.name ?: "General"
        },
        subject = resolvedChapter?.subject ?: w.subjectHint.ifBlank { "General" },
        questionText = cleanStem,
        optionA = w.options["A"].orEmpty().ifBlank { "Option A" },
        optionB = w.options["B"].orEmpty().ifBlank { "Option B" },
        optionC = w.options["C"].orEmpty().ifBlank { "Option C" },
        optionD = w.options["D"].orEmpty().ifBlank { "Option D" },
        correctOption = mappedKey,
        diagramPath = croppedPath,
        sourcePagePath = if (allowWholePage) w.pagePath else null,
        hasDiagramHint = allowWholePage,
        visualKind = visualKind,
        suggestedCropLeft = normL,
        suggestedCropTop = normT,
        suggestedCropRight = normR,
        suggestedCropBottom = normB,
        chapterMatchSource = matchSource,
        hasWholePageOption = allowWholePage,
        showWholePage = false
      )
    }

    val answersMapped = drafts.count { !it.correctOption.isNullOrBlank() }
    val breakdown = drafts.groupingBy { it.chapterName }.eachCount()
    return McqImportResult(
      drafts = drafts,
      pagesProcessed = pages.size,
      diagramsDetected = diagramsDetected,
      tablesDetected = tablesDetected,
      answersMapped = answersMapped,
      detectedDocumentChapter = manualChapter?.name ?: docChapterLock?.name,
      chapterBreakdown = breakdown
    )
  }

  private fun splitMultipleOptionsOnLine(line: String): List<Pair<String, String>> {
    val parts = line.split(INLINE_OPTION_SPLIT_REGEX).map { it.trim() }.filter { it.isNotBlank() }
    if (parts.size < 2) return emptyList()
    val found = mutableListOf<Pair<String, String>>()
    for (p in parts) {
      val m = ANY_OPTION_START_REGEX.find(p) ?: continue
      val key = digitOrLetterToOption(m.groupValues[1]) ?: continue
      found.add(key to m.groupValues[2].trim())
    }
    return if (found.size >= 2) found else emptyList()
  }

  private fun extractInlineOptionsFromText(
    line: String,
    target: MutableMap<String, String>
  ): String? {
    val idx = Regex("""\s+(?:\([Aa]\)|a\.)\s+""").find(line)?.range?.first ?: return null
    val stemOnly = line.substring(0, idx).trim()
    val optsTail = line.substring(idx).trim()
    val split = splitMultipleOptionsOnLine(optsTail)
    if (split.isEmpty()) return null
    split.forEach { (k, v) -> target[k] = v }
    return stemOnly
  }

  internal fun matchKnownChapter(
    text: String,
    chapters: List<NeetChapter>,
    subjectHint: String
  ): NeetChapter? {
    if (chapters.isEmpty() || text.isBlank()) return null
    val lower = text.lowercase(Locale.US)

    // 1. Direct full chapter name match (longest wins)
    val direct = chapters
      .filter { lower.contains(it.name.lowercase(Locale.US)) }
      .maxByOrNull { it.name.length }
    if (direct != null) return direct

    // 2. Weighted keyword match via NeetWeightageKnowledge (word-boundary safe)
    val kbMatch = NeetWeightageKnowledge.matchChapter(text, subjectHint.takeIf { it != "General" })
    if (kbMatch != null) {
      val exact = chapters.firstOrNull {
        it.name.equals(kbMatch.chapterName, ignoreCase = true)
      }
      if (exact != null) return exact
    }

    // 3. Token overlap scoring (preferring matching subject hint)
    val stopWords = setOf(
      "the", "and", "for", "with", "from", "into", "that", "this", "which", "following",
      "correct", "incorrect", "statement", "given", "below", "option", "units", "value",
      "find", "calculate", "when", "where", "what", "will", "then", "also", "have", "are"
    )
    val tokens = lower.split(Regex("[^a-z0-9]+"))
      .filter { it.length >= 4 && it !in stopWords }
      .toSet()

    var bestChapter: NeetChapter? = null
    var bestScore = 0
    for (ch in chapters) {
      val chTokens = ch.name.lowercase(Locale.US)
        .split(Regex("[^a-z0-9]+"))
        .filter { it.length >= 4 && it !in stopWords }
      if (chTokens.isEmpty()) continue
      var score = 0
      for (ct in chTokens) {
        if (ct in tokens) score += 2
      }
      if (subjectHint != "General" && ch.subject.equals(subjectHint, ignoreCase = true) && score > 0) {
        score += 1
      }
      if (score > bestScore && score >= 4) {
        bestScore = score
        bestChapter = ch
      }
    }
    return bestChapter
  }
}

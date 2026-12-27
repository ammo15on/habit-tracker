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
  val hasDiagramHint: Boolean = false
)

data class McqImportResult(
  val drafts: List<ExtractedMcqDraft>,
  val pagesProcessed: Int,
  val diagramsDetected: Int,
  val answersMapped: Int
)

private data class OcrLine(
  val text: String,
  val rect: Rect
)

private data class OcrPageData(
  val pageIndex: Int,
  val sourcePagePath: String,
  val pageBitmap: Bitmap,
  val lines: List<OcrLine>
)

/**
 * 100% offline MCQ question extractor supporting multi-page PDFs and images.
 * Uses ML Kit OCR bounding boxes to parse question stems, A-D options, inline or
 * end-of-document answer keys, auto-segregates chapters, and smart-crops diagrams.
 */
object OfflineMcqParser {

  private val QUESTION_START_REGEX = Regex(
    """^\s*(?:Q(?:uestion)?\.?\s*)?(\d{1,3})\s*[.)\]:\-]\s+(.+)$""",
    RegexOption.IGNORE_CASE
  )
  private val OPTION_START_REGEX = Regex(
    """^\s*\(?\s*([A-Da-d1-4])\s*[.)\]:]\s+(.+)$"""
  )
  private val INLINE_OPTION_SPLIT_REGEX = Regex(
    """(?=\s*\([A-Da-d]\)\s+|\s+[A-Da-d][.)]\s+)"""
  )
  private val INLINE_ANSWER_REGEX = Regex(
    """(?:Ans(?:wer)?|Correct\s*(?:Option|Ans(?:wer)?)|Key)\s*[:=\-]?\s*\(?\s*([A-Da-d1-4])\s*\)?""",
    RegexOption.IGNORE_CASE
  )
  private val ANSWER_KEY_PAIR_REGEX = Regex(
    """(?<!\d)(\d{1,3})\s*[\-.:=\s)]*\s*\(?\s*([A-Da-d])\s*\)?(?=$|[\s,;|\n])"""
  )
  private val ANSWER_SECTION_HEADER_REGEX = Regex(
    """\b(?:answer\s*key|answers|hints?\s*(?:&|and)\s*solutions?|solutions?)\b""",
    RegexOption.IGNORE_CASE
  )
  private val DIAGRAM_KEYWORD_REGEX = Regex(
    """\b(?:fig(?:ure)?\.?|diagram|shown\s+(?:in|below)|graph|circuit|chart|image|given\s+below|adjacent|following\s+structure)\b""",
    RegexOption.IGNORE_CASE
  )
  private val SUBJECT_HEADING_REGEX = Regex(
    """^\s*(PHYSICS|CHEMISTRY|BOTANY|ZOOLOGY|BIOLOGY)\s*$""",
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

  private fun extractSortedLines(result: Text): List<OcrLine> {
    val lines = mutableListOf<OcrLine>()
    for (block in result.textBlocks) {
      for (line in block.lines) {
        val t = line.text.trim()
        val box = line.boundingBox
        if (t.isNotBlank() && box != null) {
          lines.add(OcrLine(t, box))
        }
      }
    }
    return lines.sortedWith(compareBy<OcrLine> { it.rect.top / 16 }.thenBy { it.rect.left })
  }

  suspend fun extractFromPdfUri(
    context: Context,
    pdfUri: Uri,
    chapters: List<NeetChapter>,
    externalAnswerKeyText: String = "",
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
        val scale = 2.0f
        val width = (page.width * scale).toInt().coerceIn(800, 1900)
        val height = (page.height * scale).toInt().coerceIn(1000, 2600)
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
          val canvas = Canvas(bmp)
          canvas.drawColor(Color.WHITE)
          page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        } finally {
          page.close()
        }
        val text = recognizeWithLayout(bmp)
        val lines = extractSortedLines(text)
        val pagePath = McqDiagramStorage.saveSourcePageBitmap(context, bmp)
        pages.add(OcrPageData(i, pagePath, bmp, lines))
      }
      val result = parsePagesToDrafts(context, pages, chapters, externalAnswerKeyText, onProgress)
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
    onProgress: (Int, Int, String) -> Unit = { _, _, _ -> }
  ): Result<McqImportResult> = withContext(Dispatchers.IO) {
    if (uris.isEmpty()) return@withContext Result.failure(IllegalArgumentException("No images selected."))
    val pages = mutableListOf<OcrPageData>()
    try {
      uris.forEachIndexed { i, uri ->
        onProgress(i + 1, uris.size, "Scanning image ${i + 1} of ${uris.size}...")
        val bmp = McqDiagramStorage.decodeScaledBitmap(context, uri, maxDim = 1850) ?: return@forEachIndexed
        val text = recognizeWithLayout(bmp)
        val lines = extractSortedLines(text)
        val pagePath = McqDiagramStorage.saveSourcePageBitmap(context, bmp)
        pages.add(OcrPageData(i, pagePath, bmp, lines))
      }
      val result = parsePagesToDrafts(context, pages, chapters, externalAnswerKeyText, onProgress)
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
      val qNum = m.groupValues[1].toIntOrNull() ?: return@forEach
      val ans = m.groupValues[2].uppercase(Locale.US)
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

  private fun parsePagesToDrafts(
    context: Context,
    pages: List<OcrPageData>,
    chapters: List<NeetChapter>,
    externalAnswerKeyText: String,
    onProgress: (Int, Int, String) -> Unit
  ): McqImportResult {
    onProgress(pages.size, pages.size, "Extracting questions, answers & diagrams...")

    val combinedAnswerKey = mutableMapOf<Int, String>()
    // Extract embedded answer-key sections first (usually last pages or bottom sections)
    val questionPages = mutableListOf<OcrPageData>()
    var inAnswerKeySection = false
    for (p in pages) {
      val pageText = p.lines.joinToString("\n") { it.text }
      val looksLikeKeyOnlyPage = ANSWER_SECTION_HEADER_REGEX.containsMatchIn(pageText) &&
        p.lines.count { QUESTION_START_REGEX.matches(it.text) } <= 1 &&
        ANSWER_KEY_PAIR_REGEX.findAll(pageText).count() >= 4
      if (looksLikeKeyOnlyPage) {
        combinedAnswerKey.putAll(parseAnswerKeyText(pageText))
        inAnswerKeySection = true
      } else {
        if (inAnswerKeySection && ANSWER_KEY_PAIR_REGEX.findAll(pageText).count() >= 4) {
          combinedAnswerKey.putAll(parseAnswerKeyText(pageText))
        } else {
          questionPages.add(p)
        }
      }
    }

    // External key overrides inline/guessed keys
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
      var topY: Int,
      var bottomY: Int
    )

    val workingList = mutableListOf<WorkingDraft>()
    var current: WorkingDraft? = null
    var activeSubject = "General"
    var activeChapterHeading = ""
    var diagramsDetected = 0

    val allDiagramsByPage = mutableMapOf<Int, List<Rect>>()

    for (page in questionPages) {
      // Detect any non-text diagram regions on this page once
      val textRects = page.lines.map { it.rect }
      val regions = McqDiagramStorage.detectDiagramRegions(
        pageBitmap = page.pageBitmap,
        textRects = textRects
      )
      allDiagramsByPage[page.pageIndex] = regions

      // Start fresh line scan per page (close out previous page's active question if complete)
      if (current != null && current.options.size >= 2) {
        workingList.add(current)
        current = null
      }

      var sawAnswerKeyBannerOnPage = false
      for (line in page.lines) {
        val t = line.text.trim()
        if (t.isBlank()) continue

        // Skip embedded answer key footer at bottom of a question page
        if (ANSWER_SECTION_HEADER_REGEX.matches(t) ||
          (ANSWER_SECTION_HEADER_REGEX.containsMatchIn(t) && t.length < 28)
        ) {
          sawAnswerKeyBannerOnPage = true
          continue
        }
        if (sawAnswerKeyBannerOnPage) {
          combinedAnswerKey.putAll(parseAnswerKeyText(t))
          continue
        }

        // Track subject headings
        val sm = SUBJECT_HEADING_REGEX.find(t)
        if (sm != null) {
          activeSubject = sm.groupValues[1].lowercase(Locale.US).replaceFirstChar { it.uppercase() }
            .let { if (it == "Biology") "Botany" else it }
          continue
        }

        // Check if line looks like a chapter heading (matches known NEET chapter name strongly)
        val headingMatch = if (t.length in 5..70 && !QUESTION_START_REGEX.matches(t) && !OPTION_START_REGEX.matches(t)) {
          matchKnownChapter(t, chapters, activeSubject)
        } else null
        if (headingMatch != null && current == null) {
          activeChapterHeading = headingMatch.name
          activeSubject = headingMatch.subject
        }

        // Check for inline answer markers inside current question
        val inlineAnsMatch = INLINE_ANSWER_REGEX.find(t)
        if (inlineAnsMatch != null && current != null) {
          current.inlineAnswer = digitOrLetterToOption(inlineAnsMatch.groupValues[1])
          current.bottomY = line.rect.bottom
          val stripped = INLINE_ANSWER_REGEX.replace(t, "").trim()
          if (stripped.isBlank()) continue
        }

        // Check for new question start
        val qMatch = QUESTION_START_REGEX.find(t)
        val looksLikeNewQuestion = qMatch != null &&
          !OPTION_START_REGEX.matches(t) &&
          (qMatch.groupValues[1].toIntOrNull() ?: 0) in 1..400
        if (looksLikeNewQuestion && qMatch != null) {
          val qNum = qMatch.groupValues[1].toInt()
          val rest = qMatch.groupValues[2].trim()
          // Avoid falsely treating numbered options (1)/(2)/(3)/(4) as new questions when inside a stem
          val isNumberedOption = current != null && current.options.size < 4 &&
            qNum in 1..4 && current.number != qNum &&
            (qNum == 1 && current.options.isEmpty() && !t.trimStart().startsWith("Q", true))
          if (!isNumberedOption) {
            if (current != null) {
              workingList.add(current)
            }
            current = WorkingDraft(
              number = qNum,
              stem = StringBuilder(rest),
              options = mutableMapOf(),
              inlineAnswer = null,
              subjectHint = activeSubject,
              chapterHeading = activeChapterHeading,
              pageIndex = page.pageIndex,
              pagePath = page.sourcePagePath,
              topY = line.rect.top,
              bottomY = line.rect.bottom
            )
            // Extract inline options placed on the same line as question
            extractInlineOptionsFromText(rest, current.options)?.let { stemOnly ->
              current.stem = StringBuilder(stemOnly)
            }
            continue
          }
        }

        val active = current ?: continue
        active.bottomY = maxOf(active.bottomY, line.rect.bottom)

        // Try splitting multiple options on one line e.g. "(A) 10 m   (B) 20 m"
        val inlineOpts = splitMultipleOptionsOnLine(t)
        if (inlineOpts.isNotEmpty()) {
          inlineOpts.forEach { (k, v) -> active.options[k] = v }
          continue
        }

        // Single option line
        val optMatch = OPTION_START_REGEX.find(t)
        if (optMatch != null) {
          val key = digitOrLetterToOption(optMatch.groupValues[1])
          if (key != null) {
            active.options[key] = INLINE_ANSWER_REGEX.replace(optMatch.groupValues[2], "").trim()
            continue
          }
        }

        // Otherwise append to last open option or question stem
        if (active.options.isNotEmpty()) {
          val lastKey = active.options.keys.last()
          active.options[lastKey] = "${active.options[lastKey]} $t".trim()
        } else {
          active.stem.append(" ").append(t)
        }
      }
    }

    if (current != null) {
      workingList.add(current)
    }

    // Build final drafts with smart diagram association + auto chapter segregation
    val drafts = workingList.mapIndexedNotNull { idx, w ->
      val cleanStem = w.stem.toString().replace(Regex("\\s+"), " ").trim()
      if (cleanStem.length < 4) return@mapIndexedNotNull null

      val mappedKey = combinedAnswerKey[w.number] ?: w.inlineAnswer
      val combinedText = "$cleanStem ${w.options.values.joinToString(" ")}"
      val matchedChapter = matchKnownChapter(
        text = if (w.chapterHeading.isNotBlank()) "${w.chapterHeading} $combinedText" else combinedText,
        chapters = chapters,
        subjectHint = w.subjectHint
      )

      // Associate nearest non-text diagram region inside this question's vertical band
      val pageRegions = allDiagramsByPage[w.pageIndex].orEmpty()
      val matchedDiagramRect = pageRegions.firstOrNull { r ->
        val center = (r.top + r.bottom) / 2
        center in (w.topY - 30)..(w.bottomY + 140)
      }
      val croppedPath = if (matchedDiagramRect != null) {
        val path = McqDiagramStorage.cropAndSave(context, w.pagePath, matchedDiagramRect, padPx = 16)
        if (path != null) diagramsDetected++
        path
      } else null

      val qNum = if (w.number > 0) w.number else idx + 1
      ExtractedMcqDraft(
        questionNumber = qNum,
        chapterId = matchedChapter?.id ?: 0L,
        chapterName = matchedChapter?.name ?: w.chapterHeading.ifBlank {
          chapters.firstOrNull()?.name ?: "General"
        },
        subject = matchedChapter?.subject ?: w.subjectHint.ifBlank { "General" },
        questionText = cleanStem,
        optionA = w.options["A"].orEmpty().ifBlank { "Option A" },
        optionB = w.options["B"].orEmpty().ifBlank { "Option B" },
        optionC = w.options["C"].orEmpty().ifBlank { "Option C" },
        optionD = w.options["D"].orEmpty().ifBlank { "Option D" },
        correctOption = mappedKey,
        diagramPath = croppedPath,
        sourcePagePath = w.pagePath,
        hasDiagramHint = croppedPath != null || DIAGRAM_KEYWORD_REGEX.containsMatchIn(cleanStem)
      )
    }

    val answersMapped = drafts.count { !it.correctOption.isNullOrBlank() }
    return McqImportResult(
      drafts = drafts,
      pagesProcessed = pages.size,
      diagramsDetected = diagramsDetected,
      answersMapped = answersMapped
    )
  }

  private fun splitMultipleOptionsOnLine(line: String): List<Pair<String, String>> {
    val parts = line.split(INLINE_OPTION_SPLIT_REGEX).map { it.trim() }.filter { it.isNotBlank() }
    if (parts.size < 2) return emptyList()
    val found = mutableListOf<Pair<String, String>>()
    for (p in parts) {
      val m = OPTION_START_REGEX.find(p) ?: continue
      val key = digitOrLetterToOption(m.groupValues[1]) ?: continue
      found.add(key to m.groupValues[2].trim())
    }
    return if (found.size >= 2) found else emptyList()
  }

  private fun extractInlineOptionsFromText(
    line: String,
    target: MutableMap<String, String>
  ): String? {
    val idx = Regex("""\s+\([Aa]\)\s+""").find(line)?.range?.first ?: return null
    val stemOnly = line.substring(0, idx).trim()
    val optsTail = line.substring(idx).trim()
    val split = splitMultipleOptionsOnLine(optsTail)
    if (split.isEmpty()) return null
    split.forEach { (k, v) -> target[k] = v }
    return stemOnly
  }

  private fun matchKnownChapter(
    text: String,
    chapters: List<NeetChapter>,
    subjectHint: String
  ): NeetChapter? {
    if (chapters.isEmpty() || text.isBlank()) return null
    val lower = text.lowercase(Locale.US)

    // 1. Direct NEET Weightage Knowledge abbreviation/keyword hit
    val kbMatch = NeetWeightageKnowledge.matchChapter(text, subjectHint.takeIf { it != "General" })
    if (kbMatch != null) {
      val exact = chapters.firstOrNull {
        it.name.equals(kbMatch.chapterName, ignoreCase = true)
      }
      if (exact != null) return exact
    }

    // 2. Direct chapter name substring match (longest match wins)
    val direct = chapters
      .filter { lower.contains(it.name.lowercase(Locale.US)) }
      .maxByOrNull { it.name.length }
    if (direct != null) return direct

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

package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.NoteEntity
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class NoteMatchTier {
  EXACT,
  FUZZY
}

data class NoteHighlightSpan(
  val start: Int,
  val endExclusive: Int,
  val isExact: Boolean
)

data class NoteSearchResult(
  val note: NoteEntity,
  val matchTier: NoteMatchTier,
  val score: Double,
  val titleSpans: List<NoteHighlightSpan>,
  val contentSnippet: String,
  val contentSpans: List<NoteHighlightSpan>,
  val folderSpans: List<NoteHighlightSpan>,
  val folderLabel: String
)

object NotesFuzzySearch {

  private val WORD_REGEX = Regex("[\\p{L}\\p{N}]+")

  /**
   * Computes bounded Damerau-Levenshtein distance (insert, delete, substitute, adjacent transposition)
   * with early exit if the distance exceeds [maxDistance].
   */
  fun boundedDamerauLevenshtein(a: String, b: String, maxDistance: Int): Int {
    if (a == b) return 0
    val lenA = a.length
    val lenB = b.length
    if (abs(lenA - lenB) > maxDistance) return maxDistance + 1
    if (lenA == 0) return lenB
    if (lenB == 0) return lenA

    val prev2 = IntArray(lenB + 1)
    val prev1 = IntArray(lenB + 1) { it }
    val curr = IntArray(lenB + 1)

    for (i in 1..lenA) {
      curr[0] = i
      var rowMin = curr[0]
      val ca = a[i - 1]
      for (j in 1..lenB) {
        val cb = b[j - 1]
        val cost = if (ca == cb) 0 else 1
        var best = min(
          min(prev1[j] + 1, curr[j - 1] + 1),
          prev1[j - 1] + cost
        )
        if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
          best = min(best, prev2[j - 2] + 1)
        }
        curr[j] = best
        if (best < rowMin) rowMin = best
      }
      if (rowMin > maxDistance) return maxDistance + 1
      System.arraycopy(prev1, 0, prev2, 0, lenB + 1)
      System.arraycopy(curr, 0, prev1, 0, lenB + 1)
    }
    return prev1[lenB]
  }

  private fun maxAllowedTypos(tokenLength: Int): Int = when {
    tokenLength <= 2 -> 0
    tokenLength <= 5 -> 1
    else -> 2
  }

  fun search(notes: List<NoteEntity>, rawQuery: String): List<NoteSearchResult> {
    val trimmed = rawQuery.trim()
    if (trimmed.isEmpty()) return emptyList()
    val queryLower = trimmed.lowercase(Locale.ROOT)
    val queryTokens = queryLower
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
      .distinct()
    if (queryTokens.isEmpty()) return emptyList()

    val results = ArrayList<NoteSearchResult>(notes.size)
    for (note in notes) {
      val folderLabel = buildString {
        if (note.subject.isNotBlank()) append(note.subject)
        if (note.chapterName.isNotBlank()) {
          if (isNotEmpty()) append(" • ")
          append(note.chapterName)
        }
      }
      val titleMatch = matchField(note.title, queryLower, queryTokens)
      val folderMatch = matchField(folderLabel, queryLower, queryTokens)
      val contentMatch = matchField(note.content, queryLower, queryTokens)

      val matchedTokenCount = (0 until queryTokens.size).count { idx ->
        titleMatch.matchedTokenIndices.contains(idx) ||
          folderMatch.matchedTokenIndices.contains(idx) ||
          contentMatch.matchedTokenIndices.contains(idx)
      }

      if (matchedTokenCount == 0) continue
      // For multi-word queries, require all tokens to match if any token is longer than 2 chars,
      // unless there's a strong exact phrase match in one field.
      val hasFullPhraseExact = titleMatch.hasFullPhraseExact ||
        folderMatch.hasFullPhraseExact ||
        contentMatch.hasFullPhraseExact
      if (!hasFullPhraseExact && queryTokens.size > 1 && matchedTokenCount < queryTokens.size) {
        // Still allow partial match when most tokens match (e.g. >= ceil(2/3))
        val minRequired = ((queryTokens.size * 2) + 2) / 3
        if (matchedTokenCount < minRequired) continue
      }

      val hasAnyExact = titleMatch.hasExact || folderMatch.hasExact || contentMatch.hasExact
      val hasAllTokensExact = (0 until queryTokens.size).all { idx ->
        titleMatch.exactTokenIndices.contains(idx) ||
          folderMatch.exactTokenIndices.contains(idx) ||
          contentMatch.exactTokenIndices.contains(idx)
      }
      val tier = if (hasFullPhraseExact || (hasAnyExact && hasAllTokensExact)) {
        NoteMatchTier.EXACT
      } else {
        NoteMatchTier.FUZZY
      }

      val score = buildScore(
        hasFullPhraseExact = hasFullPhraseExact,
        tier = tier,
        matchedTokenCount = matchedTokenCount,
        totalTokens = queryTokens.size,
        titleMatch = titleMatch,
        folderMatch = folderMatch,
        contentMatch = contentMatch,
        updatedAt = note.updatedAt
      )

      val (snippet, snippetSpans) = buildContentSnippet(note.content, contentMatch.spans)

      results.add(
        NoteSearchResult(
          note = note,
          matchTier = tier,
          score = score,
          titleSpans = titleMatch.spans,
          contentSnippet = snippet,
          contentSpans = snippetSpans,
          folderSpans = folderMatch.spans,
          folderLabel = folderLabel
        )
      )
    }

    return results.sortedWith(
      compareBy<NoteSearchResult> { if (it.matchTier == NoteMatchTier.EXACT) 0 else 1 }
        .thenByDescending { it.score }
        .thenByDescending { it.note.updatedAt }
    )
  }

  private data class FieldMatch(
    val spans: List<NoteHighlightSpan>,
    val exactTokenIndices: Set<Int>,
    val matchedTokenIndices: Set<Int>,
    val hasFullPhraseExact: Boolean,
    val fuzzyPenalty: Int
  ) {
    val hasExact: Boolean get() = exactTokenIndices.isNotEmpty() || hasFullPhraseExact
  }

  private fun matchField(
    rawText: String,
    fullQueryLower: String,
    queryTokens: List<String>
  ): FieldMatch {
    if (rawText.isBlank()) {
      return FieldMatch(emptyList(), emptySet(), emptySet(), false, 0)
    }
    val textLower = rawText.lowercase(Locale.ROOT)
    val spans = mutableListOf<NoteHighlightSpan>()
    val exactTokens = mutableSetOf<Int>()
    val matchedTokens = mutableSetOf<Int>()
    var fuzzyPenalty = 0

    // 1. Full phrase exact matches first
    var hasPhraseExact = false
    if (fullQueryLower.isNotBlank()) {
      var fromIdx = 0
      while (fromIdx < textLower.length) {
        val found = textLower.indexOf(fullQueryLower, fromIdx)
        if (found < 0) break
        hasPhraseExact = true
        spans.add(NoteHighlightSpan(found, found + fullQueryLower.length, isExact = true))
        fromIdx = found + fullQueryLower.length.coerceAtLeast(1)
      }
      if (hasPhraseExact) {
        queryTokens.indices.forEach {
          exactTokens.add(it)
          matchedTokens.add(it)
        }
      }
    }

    // 2. Per-token exact substring matches
    val words = WORD_REGEX.findAll(textLower).toList()
    for ((idx, token) in queryTokens.withIndex()) {
      var tokenFoundExact = false
      var fromIdx = 0
      while (fromIdx < textLower.length) {
        val found = textLower.indexOf(token, fromIdx)
        if (found < 0) break
        tokenFoundExact = true
        spans.add(NoteHighlightSpan(found, found + token.length, isExact = true))
        fromIdx = found + token.length.coerceAtLeast(1)
      }
      if (tokenFoundExact) {
        exactTokens.add(idx)
        matchedTokens.add(idx)
      } else {
        // 3. Fuzzy match against words (1 typo for 3-5 chars, 2 typos for 6+ chars)
        val allowed = maxAllowedTypos(token.length)
        if (allowed > 0) {
          var bestDist = allowed + 1
          for (w in words) {
            val wordText = w.value
            val dist = if (wordText.length > token.length + allowed && token.length >= 4) {
              // Allow fuzzy prefix match for longer words (e.g., "photsyn" vs "photosynthesis")
              val prefixEnd = min(wordText.length, token.length + 1)
              val prefix = wordText.substring(0, prefixEnd)
              boundedDamerauLevenshtein(token, prefix, allowed)
            } else {
              boundedDamerauLevenshtein(token, wordText, allowed)
            }
            if (dist <= allowed) {
              spans.add(NoteHighlightSpan(w.range.first, w.range.last + 1, isExact = false))
              if (dist < bestDist) bestDist = dist
            }
          }
          if (bestDist <= allowed) {
            matchedTokens.add(idx)
            fuzzyPenalty += bestDist
          }
        }
      }
    }

    return FieldMatch(
      spans = mergeSpans(spans, rawText.length),
      exactTokenIndices = exactTokens,
      matchedTokenIndices = matchedTokens,
      hasFullPhraseExact = hasPhraseExact,
      fuzzyPenalty = fuzzyPenalty
    )
  }

  private fun mergeSpans(raw: List<NoteHighlightSpan>, maxLen: Int): List<NoteHighlightSpan> {
    if (raw.isEmpty()) return emptyList()
    val clamped = raw
      .mapNotNull { span ->
        val s = span.start.coerceIn(0, maxLen)
        val e = span.endExclusive.coerceIn(0, maxLen)
        if (e > s) NoteHighlightSpan(s, e, span.isExact) else null
      }
      .sortedWith(compareBy<NoteHighlightSpan> { it.start }.thenByDescending { it.isExact }.thenByDescending { it.endExclusive })

    val merged = mutableListOf<NoteHighlightSpan>()
    for (span in clamped) {
      if (merged.isEmpty()) {
        merged.add(span)
      } else {
        val last = merged.last()
        if (span.start < last.endExclusive) {
          // Prefer exact highlight when overlapping
          if (span.isExact == last.isExact) {
            merged[merged.lastIndex] = last.copy(endExclusive = max(last.endExclusive, span.endExclusive))
          } else if (span.isExact && !last.isExact) {
            merged[merged.lastIndex] = last.copy(endExclusive = max(last.endExclusive, span.endExclusive), isExact = true)
          } else {
            if (span.endExclusive > last.endExclusive) {
              merged.add(span.copy(start = last.endExclusive))
            }
          }
        } else {
          merged.add(span)
        }
      }
    }
    return merged
  }

  private fun buildContentSnippet(
    content: String,
    contentSpans: List<NoteHighlightSpan>
  ): Pair<String, List<NoteHighlightSpan>> {
    val clean = content.trim()
    if (clean.isEmpty()) return "" to emptyList()
    val leadTrimmed = content.indexOfFirst { !it.isWhitespace() }.coerceAtLeast(0)
    val adjustedSpans = contentSpans.mapNotNull { sp ->
      val s = (sp.start - leadTrimmed).coerceAtLeast(0)
      val e = (sp.endExclusive - leadTrimmed).coerceAtMost(clean.length)
      if (e > s) sp.copy(start = s, endExclusive = e) else null
    }
    val singleLine = clean.replace('\n', ' ')
    if (singleLine.length <= 160 || adjustedSpans.isEmpty()) {
      val trimmedLen = min(singleLine.length, 160)
      val visibleSpans = adjustedSpans.filter { it.start < trimmedLen }
        .map { it.copy(endExclusive = min(it.endExclusive, trimmedLen)) }
      return singleLine.substring(0, trimmedLen) to visibleSpans
    }
    val first = adjustedSpans.firstOrNull { it.isExact } ?: adjustedSpans.first()
    val windowStart = (first.start - 48).coerceAtLeast(0)
    val windowEnd = (windowStart + 160).coerceAtMost(singleLine.length)
    val prefix = if (windowStart > 0) "…" else ""
    val suffix = if (windowEnd < singleLine.length) "…" else ""
    val shift = prefix.length - windowStart
    val snippet = prefix + singleLine.substring(windowStart, windowEnd) + suffix
    val shiftedSpans = adjustedSpans.mapNotNull { sp ->
      if (sp.endExclusive <= windowStart || sp.start >= windowEnd) return@mapNotNull null
      val s = (sp.start + shift).coerceIn(prefix.length, prefix.length + (windowEnd - windowStart))
      val e = (sp.endExclusive + shift).coerceIn(s, prefix.length + (windowEnd - windowStart))
      if (e > s) NoteHighlightSpan(s, e, sp.isExact) else null
    }
    return snippet to shiftedSpans
  }

  private fun buildScore(
    hasFullPhraseExact: Boolean,
    tier: NoteMatchTier,
    matchedTokenCount: Int,
    totalTokens: Int,
    titleMatch: FieldMatch,
    folderMatch: FieldMatch,
    contentMatch: FieldMatch,
    updatedAt: Long
  ): Double {
    var score = 0.0
    if (tier == NoteMatchTier.EXACT) score += 1000.0
    if (hasFullPhraseExact) score += 350.0
    score += (matchedTokenCount.toDouble() / totalTokens.coerceAtLeast(1)) * 220.0
    score += titleMatch.exactTokenIndices.size * 110.0
    score += folderMatch.exactTokenIndices.size * 70.0
    score += contentMatch.exactTokenIndices.size * 45.0
    score += (titleMatch.matchedTokenIndices.size - titleMatch.exactTokenIndices.size) * 45.0
    score += (folderMatch.matchedTokenIndices.size - folderMatch.exactTokenIndices.size) * 28.0
    score += (contentMatch.matchedTokenIndices.size - contentMatch.exactTokenIndices.size) * 18.0
    score -= (titleMatch.fuzzyPenalty + folderMatch.fuzzyPenalty + contentMatch.fuzzyPenalty) * 12.0
    // Slight tie-breaker toward newer notes
    score += (updatedAt / 1_000_000_000_000.0) * 5.0
    return score
  }

  fun buildHighlightedAnnotatedString(
    text: String,
    spans: List<NoteHighlightSpan>,
    exactBackgroundColor: Color,
    exactTextColor: Color,
    fuzzyBackgroundColor: Color,
    fuzzyTextColor: Color
  ): AnnotatedString {
    if (text.isEmpty() || spans.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
      append(text)
      for (span in spans) {
        val start = span.start.coerceIn(0, text.length)
        val end = span.endExclusive.coerceIn(start, text.length)
        if (end <= start) continue
        if (span.isExact) {
          addStyle(
            style = SpanStyle(
              background = exactBackgroundColor,
              color = exactTextColor,
              fontWeight = FontWeight.Bold
            ),
            start = start,
            end = end
          )
        } else {
          addStyle(
            style = SpanStyle(
              background = fuzzyBackgroundColor,
              color = fuzzyTextColor,
              fontWeight = FontWeight.SemiBold
            ),
            start = start,
            end = end
          )
        }
      }
    }
  }
}

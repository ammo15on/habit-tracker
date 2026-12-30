package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlin.math.ceil

enum class McqStatus {
  NEW,
  CORRECT,
  WRONG,
  SKIPPED
}

data class McqAttemptOutcome(
  val updatedQuestion: McqQuestion,
  val scoreDelta: Int, // +4, -1, or 0
  val resultType: String, // "CORRECT", "WRONG", "SKIPPED", "UNMAPPED"
  val graduatedFromWrong: Boolean = false,
  val advancedWrongStreak: Boolean = false
)

@Entity(tableName = "mcq_questions")
data class McqQuestion(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val chapterId: Long = 0L,
  val chapterName: String,
  val subject: String = "General",
  val questionText: String,
  val optionA: String,
  val optionB: String,
  val optionC: String,
  val optionD: String,
  val correctOption: String? = null, // "A", "B", "C", "D", or null if unmapped
  val diagramPath: String? = null, // App-private file path in filesDir/neet_diagrams
  val isBookmarked: Boolean = false,
  val status: String = McqStatus.NEW.name,
  val wrongStreakCorrectCount: Int = 0, // Needs 2 consecutive correct attempts >= 7 days apart
  val lastWrongCorrectTimestampMs: Long = 0L,
  val lastAttemptTimestampMs: Long = 0L,
  val createdAt: Long = System.currentTimeMillis(),
  val sourceType: String = SOURCE_USER_UPLOAD, // SOURCE_USER_UPLOAD or SOURCE_PYQ_BANK
  val pyqTag: String = "", // e.g., "NEET 2010–2024 Pattern"
  val sourcePagePath: String? = null, // Persistent full page image path for table/image/match/AR questions
  val showWholePage: Boolean = false // When true and sourcePagePath exists, show full page instead of crop
) {
  fun statusEnum(): McqStatus = try {
    McqStatus.valueOf(status)
  } catch (_: Exception) {
    McqStatus.NEW
  }

  fun optionText(letter: String): String = when (letter.uppercase()) {
    "A" -> optionA
    "B" -> optionB
    "C" -> optionC
    "D" -> optionD
    else -> ""
  }

  fun isWrong(): Boolean = statusEnum() == McqStatus.WRONG

  fun isCorrect(): Boolean = statusEnum() == McqStatus.CORRECT

  fun isSkipped(): Boolean = statusEnum() == McqStatus.SKIPPED

  fun isBuiltInPyq(): Boolean = sourceType == SOURCE_PYQ_BANK

  fun isUserUploaded(): Boolean = sourceType != SOURCE_PYQ_BANK

  fun sourceBadgeLabel(): String = if (isBuiltInPyq()) {
    pyqTag.ifBlank { "PYQ Pattern" }
  } else {
    "My File"
  }

  fun isUnmapped(): Boolean = correctOption.isNullOrBlank() ||
    correctOption.uppercase() !in VALID_OPTIONS

  fun hasWholePageOption(): Boolean = !sourcePagePath.isNullOrBlank()

  fun displayVisualPath(): String? = when {
    showWholePage && !sourcePagePath.isNullOrBlank() -> sourcePagePath
    !diagramPath.isNullOrBlank() -> diagramPath
    showWholePage -> sourcePagePath
    else -> null
  }

  fun daysUntilNextSpacedRetry(nowMs: Long = System.currentTimeMillis()): Int {
    if (!isWrong() || wrongStreakCorrectCount < 1 || lastWrongCorrectTimestampMs <= 0L) return 0
    val remainingMs = (lastWrongCorrectTimestampMs + SPACED_WEEK_MS) - nowMs
    if (remainingMs <= 0L) return 0
    return ceil(remainingMs.toDouble() / DAY_MS.toDouble()).toInt().coerceAtLeast(1)
  }

  fun isSpacedRetryReady(nowMs: Long = System.currentTimeMillis()): Boolean {
    return isWrong() && wrongStreakCorrectCount >= 1 &&
      lastWrongCorrectTimestampMs > 0L &&
      (nowMs - lastWrongCorrectTimestampMs) >= SPACED_WEEK_MS
  }

  fun wrongProgressLabel(nowMs: Long = System.currentTimeMillis()): String {
    if (!isWrong()) return ""
    return when {
      wrongStreakCorrectCount <= 0 || lastWrongCorrectTimestampMs <= 0L -> "Wrong • 0/2"
      isSpacedRetryReady(nowMs) -> "Wrong • 1/2 (2nd try ready)"
      else -> "Wrong • 1/2 (${daysUntilNextSpacedRetry(nowMs)}d left)"
    }
  }

  /**
   * Evaluates a test attempt using NEET scoring (+4 / -1 / 0) and enforces the
   * 2-consecutive-correct-attempts-at-least-7-days-apart rule for WRONG questions.
   */
  fun applyAttemptOutcome(
    selectedOption: String?,
    nowMs: Long = System.currentTimeMillis()
  ): McqAttemptOutcome {
    val cleanPick = selectedOption?.trim()?.uppercase()?.takeIf { it in VALID_OPTIONS }
    val cleanKey = correctOption?.trim()?.uppercase()?.takeIf { it in VALID_OPTIONS }

    if (cleanPick == null) {
      val nextStatus = if (isWrong()) McqStatus.WRONG.name else McqStatus.SKIPPED.name
      return McqAttemptOutcome(
        updatedQuestion = copy(
          status = nextStatus,
          lastAttemptTimestampMs = nowMs
        ),
        scoreDelta = 0,
        resultType = "SKIPPED"
      )
    }

    if (cleanKey == null) {
      return McqAttemptOutcome(
        updatedQuestion = copy(
          lastAttemptTimestampMs = nowMs
        ),
        scoreDelta = 0,
        resultType = "UNMAPPED"
      )
    }

    return if (cleanPick == cleanKey) {
      if (isWrong()) {
        if (wrongStreakCorrectCount <= 0 || lastWrongCorrectTimestampMs <= 0L) {
          McqAttemptOutcome(
            updatedQuestion = copy(
              status = McqStatus.WRONG.name,
              wrongStreakCorrectCount = 1,
              lastWrongCorrectTimestampMs = nowMs,
              lastAttemptTimestampMs = nowMs
            ),
            scoreDelta = 4,
            resultType = "CORRECT",
            advancedWrongStreak = true
          )
        } else if ((nowMs - lastWrongCorrectTimestampMs) >= SPACED_WEEK_MS) {
          McqAttemptOutcome(
            updatedQuestion = copy(
              status = McqStatus.CORRECT.name,
              wrongStreakCorrectCount = 2,
              lastWrongCorrectTimestampMs = nowMs,
              lastAttemptTimestampMs = nowMs
            ),
            scoreDelta = 4,
            resultType = "CORRECT",
            graduatedFromWrong = true
          )
        } else {
          // Correct retry arrived less than 7 days after the 1st spaced correct try:
          // award +4 marks for this test, keep in WRONG at 1/2 preserving original timestamp.
          McqAttemptOutcome(
            updatedQuestion = copy(
              status = McqStatus.WRONG.name,
              wrongStreakCorrectCount = 1,
              lastAttemptTimestampMs = nowMs
            ),
            scoreDelta = 4,
            resultType = "CORRECT"
          )
        }
      } else {
        McqAttemptOutcome(
          updatedQuestion = copy(
            status = McqStatus.CORRECT.name,
            wrongStreakCorrectCount = 0,
            lastWrongCorrectTimestampMs = 0L,
            lastAttemptTimestampMs = nowMs
          ),
          scoreDelta = 4,
          resultType = "CORRECT"
        )
      }
    } else {
      McqAttemptOutcome(
        updatedQuestion = copy(
          status = McqStatus.WRONG.name,
          wrongStreakCorrectCount = 0,
          lastWrongCorrectTimestampMs = 0L,
          lastAttemptTimestampMs = nowMs
        ),
        scoreDelta = -1,
        resultType = "WRONG"
      )
    }
  }

  companion object {
    const val SOURCE_USER_UPLOAD = "USER_UPLOAD"
    const val SOURCE_PYQ_BANK = "PYQ_BANK"
    val VALID_OPTIONS = setOf("A", "B", "C", "D")
    const val DAY_MS = 24L * 60L * 60L * 1000L
    const val SPACED_WEEK_MS = 7L * DAY_MS
  }
}

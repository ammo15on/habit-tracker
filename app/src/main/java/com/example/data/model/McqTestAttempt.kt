package com.example.data.model

import android.content.Context
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject

enum class McqTimerMode {
  COUNT_UP,
  COUNTDOWN
}

data class AttemptQuestionSnapshot(
  val questionId: Long,
  val chapterName: String,
  val questionPreview: String,
  val selectedOption: String?,
  val correctOption: String?,
  val resultType: String, // "CORRECT", "WRONG", "SKIPPED", "UNMAPPED"
  val isBookmarked: Boolean,
  val scoreDelta: Int
)

@Entity(tableName = "mcq_test_attempts")
data class McqTestAttempt(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val timestamp: Long = System.currentTimeMillis(),
  val chapterSummary: String,
  val timerMode: String = McqTimerMode.COUNT_UP.name,
  val durationSeconds: Long = 0L,
  val totalQuestions: Int = 0,
  val correctCount: Int = 0,
  val wrongCount: Int = 0,
  val skippedCount: Int = 0,
  val bookmarkedCount: Int = 0,
  val unmappedCount: Int = 0,
  val score: Int = 0,
  val maxScore: Int = 0,
  val itemsJson: String = "[]"
) {
  fun getSnapshots(): List<AttemptQuestionSnapshot> = try {
    val arr = JSONArray(itemsJson)
    val list = mutableListOf<AttemptQuestionSnapshot>()
    for (i in 0 until arr.length()) {
      val o = arr.getJSONObject(i)
      list.add(
        AttemptQuestionSnapshot(
          questionId = o.optLong("questionId", 0L),
          chapterName = o.optString("chapterName", ""),
          questionPreview = o.optString("questionPreview", ""),
          selectedOption = o.optString("selectedOption", "").takeIf { it.isNotBlank() },
          correctOption = o.optString("correctOption", "").takeIf { it.isNotBlank() },
          resultType = o.optString("resultType", "SKIPPED"),
          isBookmarked = o.optBoolean("isBookmarked", false),
          scoreDelta = o.optInt("scoreDelta", 0)
        )
      )
    }
    list
  } catch (_: Exception) {
    emptyList()
  }

  fun accuracyPercent(): Int {
    val attempted = correctCount + wrongCount
    return if (attempted == 0) 0 else ((correctCount * 100f) / attempted).toInt()
  }

  companion object {
    fun serializeSnapshots(list: List<AttemptQuestionSnapshot>): String {
      val arr = JSONArray()
      list.forEach { s ->
        arr.put(
          JSONObject().apply {
            put("questionId", s.questionId)
            put("chapterName", s.chapterName)
            put("questionPreview", s.questionPreview)
            if (!s.selectedOption.isNullOrBlank()) put("selectedOption", s.selectedOption)
            if (!s.correctOption.isNullOrBlank()) put("correctOption", s.correctOption)
            put("resultType", s.resultType)
            put("isBookmarked", s.isBookmarked)
            put("scoreDelta", s.scoreDelta)
          }
        )
      }
      return arr.toString()
    }
  }
}

data class PausedMcqSession(
  val questionIds: List<Long>,
  val answers: Map<Long, String>,
  val visitedIds: Set<Long>,
  val bookmarkedIds: Set<Long>,
  val currentIndex: Int,
  val timerMode: McqTimerMode,
  val elapsedSeconds: Long,
  val countdownTotalSeconds: Long,
  val chapterSummary: String,
  val savedAtMs: Long = System.currentTimeMillis()
)

object PausedMcqSessionStore {
  private const val PREFS_NAME = "mcq_paused_session_prefs"
  private const val KEY_JSON = "paused_session_json"

  fun save(context: Context, session: PausedMcqSession) {
    try {
      val obj = JSONObject().apply {
        put("questionIds", JSONArray(session.questionIds))
        val ansObj = JSONObject()
        session.answers.forEach { (k, v) -> ansObj.put(k.toString(), v) }
        put("answers", ansObj)
        put("visitedIds", JSONArray(session.visitedIds.toList()))
        put("bookmarkedIds", JSONArray(session.bookmarkedIds.toList()))
        put("currentIndex", session.currentIndex)
        put("timerMode", session.timerMode.name)
        put("elapsedSeconds", session.elapsedSeconds)
        put("countdownTotalSeconds", session.countdownTotalSeconds)
        put("chapterSummary", session.chapterSummary)
        put("savedAtMs", session.savedAtMs)
      }
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_JSON, obj.toString())
        .apply()
    } catch (_: Exception) {}
  }

  fun load(context: Context): PausedMcqSession? {
    return try {
      val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getString(KEY_JSON, null) ?: return null
      val obj = JSONObject(raw)
      val qIdsArr = obj.optJSONArray("questionIds") ?: return null
      val qIds = buildList {
        for (i in 0 until qIdsArr.length()) add(qIdsArr.getLong(i))
      }
      if (qIds.isEmpty()) return null

      val answers = mutableMapOf<Long, String>()
      val ansObj = obj.optJSONObject("answers")
      if (ansObj != null) {
        val keys = ansObj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val id = k.toLongOrNull() ?: continue
          val v = ansObj.optString(k, "")
          if (v.isNotBlank()) answers[id] = v
        }
      }

      val visited = mutableSetOf<Long>()
      val visArr = obj.optJSONArray("visitedIds")
      if (visArr != null) {
        for (i in 0 until visArr.length()) visited.add(visArr.getLong(i))
      }

      val bookmarked = mutableSetOf<Long>()
      val bmArr = obj.optJSONArray("bookmarkedIds")
      if (bmArr != null) {
        for (i in 0 until bmArr.length()) bookmarked.add(bmArr.getLong(i))
      }

      val timerMode = try {
        McqTimerMode.valueOf(obj.optString("timerMode", McqTimerMode.COUNT_UP.name))
      } catch (_: Exception) {
        McqTimerMode.COUNT_UP
      }

      PausedMcqSession(
        questionIds = qIds,
        answers = answers,
        visitedIds = visited,
        bookmarkedIds = bookmarked,
        currentIndex = obj.optInt("currentIndex", 0).coerceIn(0, qIds.lastIndex),
        timerMode = timerMode,
        elapsedSeconds = obj.optLong("elapsedSeconds", 0L).coerceAtLeast(0L),
        countdownTotalSeconds = obj.optLong("countdownTotalSeconds", 0L).coerceAtLeast(0L),
        chapterSummary = obj.optString("chapterSummary", "MCQ Test"),
        savedAtMs = obj.optLong("savedAtMs", System.currentTimeMillis())
      )
    } catch (_: Exception) {
      null
    }
  }

  fun clear(context: Context) {
    try {
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .remove(KEY_JSON)
        .apply()
    } catch (_: Exception) {}
  }
}

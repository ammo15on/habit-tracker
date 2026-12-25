package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs

data class PlanSubtask(
  val id: String = java.util.UUID.randomUUID().toString(),
  val title: String,
  val isCompleted: Boolean = false,
  val targetDate: String? = null, // Specific date if tied to day
  val assignedDates: String = "", // Comma-separated dates e.g. "2026-09-24,2026-09-25"
  val startMinutes: Int? = null, // 0..1439 scheduled start time on 24h timeline
  val durationMinutes: Int = 30, // Target duration in minutes
  val noteText: String = "", // Structured note (test name, time window, chapter, priority, reason)
  val timeSpentSeconds: Long = 0L // Elapsed timer seconds persisted on the subtask itself
)

typealias EventSubtask = PlanSubtask

@Entity(tableName = "plan_events")
data class PlanEvent(
  @PrimaryKey(autoGenerate = true)
  val id: Long = 0,
  val title: String,
  val startDate: String, // YYYY-MM-DD
  val endDate: String, // YYYY-MM-DD
  val taskTitle: String = "",
  val taskTargetMinutes: Int = 0,
  val notes: String = "",
  val subtasksJson: String = "[]" // Serialized JSON list of PlanSubtask
) {
  fun getSubtasks(): List<PlanSubtask> {
    return try {
      val list = mutableListOf<PlanSubtask>()
      val arr = JSONArray(subtasksJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val parsedStart = if (obj.has("startMinutes") && !obj.isNull("startMinutes")) {
          obj.optInt("startMinutes", -1).takeIf { it in 0..1439 }
        } else {
          null
        }
        val parsedDuration = obj.optInt("durationMinutes", 30).let { if (it > 0) it else 30 }
        list.add(
          PlanSubtask(
            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
            title = obj.optString("title", ""),
            isCompleted = obj.optBoolean("isCompleted", false),
            targetDate = obj.optString("targetDate", null).takeIf { !it.isNullOrBlank() },
            assignedDates = obj.optString("assignedDates", ""),
            startMinutes = parsedStart,
            durationMinutes = parsedDuration,
            noteText = obj.optString("noteText", ""),
            timeSpentSeconds = obj.optLong("timeSpentSeconds", 0L).coerceAtLeast(0L)
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun isSubtaskApplicableForDate(subtask: PlanSubtask, date: String): Boolean {
    if (subtask.assignedDates.isNotBlank()) {
      val datesList = subtask.assignedDates.split(",").map { it.trim() }
      return datesList.contains(date)
    }
    if (subtask.targetDate != null) {
      return subtask.targetDate == date
    }
    return date >= startDate && date <= endDate
  }

  companion object {
    private val LEADING_TIME_REGEX = Regex("""^\s*(\d{1,2}):(\d{2})\s*(AM|PM|am|pm)?\s*[•·\-–|:]\s*""")
    private val TIME_CAPTURE_REGEX = Regex("""^\s*(\d{1,2}):(\d{2})\s*(AM|PM|am|pm)?\b""")
    private val LEADING_PRIORITY_TAG_REGEX = Regex("""^\s*\[(High|Medium|Low|Coverage)\]\s*""", RegexOption.IGNORE_CASE)
    private val LEGACY_TEST_PREFIX_REGEX = Regex(
      """^\s*(?:unit|minor|major|part|mock|full|aiats|ft)\s*test[^:•·]{0,20}[:•·]\s*""",
      RegexOption.IGNORE_CASE
    )
    private val TRAILING_TEST_SUFFIX_REGEX = Regex(
      """\s*[:\-–•·]\s*(?:unit|minor|major|part|mock|full|aiats|ft)\s*test.*$""",
      RegexOption.IGNORE_CASE
    )

    fun syntheticTaskIdForSubtask(subtaskId: String): Long {
      return -(abs(subtaskId.hashCode().toLong()) + 100000L)
    }

    fun formatMinutesShort(minutes: Int): String {
      val clamped = minutes.coerceIn(0, 1439)
      val h24 = clamped / 60
      val m = clamped % 60
      val amPm = if (h24 < 12) "AM" else "PM"
      val h12 = if (h24 % 12 == 0) 12 else h24 % 12
      return String.format(Locale.getDefault(), "%d:%02d %s", h12, m, amPm)
    }

    fun formatTimeRange(startMinutes: Int, durationMinutes: Int): String {
      val safeDur = durationMinutes.coerceAtLeast(5)
      val endMin = (startMinutes + safeDur).coerceAtMost(1439)
      return "${formatMinutesShort(startMinutes)} – ${formatMinutesShort(endMin)} (${safeDur}m)"
    }

    private val EXPLICIT_MERIDIEM_TIME_REGEX = Regex("""\b(\d{1,2}):(\d{2})\s*(AM|PM|am|pm)\b""")

    fun parseLegacyStartMinutes(rawTitle: String): Int? {
      val match = TIME_CAPTURE_REGEX.find(rawTitle) ?: EXPLICIT_MERIDIEM_TIME_REGEX.find(rawTitle) ?: return null
      val rawHour = match.groupValues[1].toIntOrNull() ?: return null
      val minute = match.groupValues[2].toIntOrNull() ?: return null
      if (minute !in 0..59) return null
      val meridiem = match.groupValues[3].uppercase(Locale.US)
      val h24 = when {
        meridiem == "AM" -> if (rawHour == 12) 0 else rawHour.coerceIn(0, 11)
        meridiem == "PM" -> if (rawHour == 12) 12 else (rawHour + 12).coerceIn(12, 23)
        rawHour in 0..23 -> rawHour
        else -> return null
      }
      return (h24 * 60 + minute).coerceIn(0, 1439)
    }

    fun cleanSubtaskTitle(rawTitle: String, eventTitle: String = ""): String {
      var cleaned = rawTitle.trim()
      val trimmedEvent = eventTitle.trim()
      // Repeatedly strip test name prefix, time prefix, and priority tags regardless of nesting order
      repeat(4) {
        val before = cleaned
        if (trimmedEvent.isNotBlank()) {
          if (cleaned.startsWith("$trimmedEvent:", ignoreCase = true)) {
            cleaned = cleaned.substring(trimmedEvent.length + 1).trim()
          } else if (cleaned.startsWith("$trimmedEvent •", ignoreCase = true) ||
            cleaned.startsWith("$trimmedEvent -", ignoreCase = true) ||
            cleaned.startsWith("$trimmedEvent ·", ignoreCase = true)
          ) {
            cleaned = cleaned.substring(trimmedEvent.length + 2).trim()
          }
          if (cleaned.endsWith(": $trimmedEvent", ignoreCase = true)) {
            cleaned = cleaned.substring(0, cleaned.length - trimmedEvent.length - 2).trim()
          }
        }
        cleaned = LEGACY_TEST_PREFIX_REGEX.replaceFirst(cleaned, "").trim()
        cleaned = LEADING_TIME_REGEX.replaceFirst(cleaned, "").trim()
        cleaned = LEADING_PRIORITY_TAG_REGEX.replaceFirst(cleaned, "").trim()
        if (cleaned == before) return@repeat
      }
      if (trimmedEvent.isNotBlank() && cleaned.endsWith(trimmedEvent, ignoreCase = true) && cleaned.length > trimmedEvent.length + 3) {
        val candidate = cleaned.dropLast(trimmedEvent.length).trimEnd(':', '-', '–', '•', '·', ' ')
        if (candidate.isNotBlank()) cleaned = candidate
      }
      cleaned = TRAILING_TEST_SUFFIX_REGEX.replaceFirst(cleaned, "").trim()
      return cleaned.ifBlank { rawTitle.trim() }
    }

    fun isLegacyGeneratedNote(notes: String): Boolean {
      val trimmed = notes.trim()
      return trimmed.startsWith("Generated offline", ignoreCase = true) ||
        trimmed.contains("chapters covered •", ignoreCase = true) && trimmed.contains("high-priority blocks", ignoreCase = true)
    }

    fun buildSubtaskFallbackNote(
      event: PlanEvent,
      subtask: PlanSubtask,
      resolvedStartMinutes: Int?,
      resolvedDurationMinutes: Int
    ): String {
      val parts = mutableListOf<String>()
      val header = buildString {
        if (event.title.isNotBlank()) append(event.title.trim())
        if (resolvedStartMinutes != null) {
          if (isNotEmpty()) append(" • ")
          append(formatTimeRange(resolvedStartMinutes, resolvedDurationMinutes))
        } else if (resolvedDurationMinutes > 0) {
          if (isNotEmpty()) append(" • ")
          append("${resolvedDurationMinutes}m")
        }
      }
      if (header.isNotBlank()) parts.add(header)

      val cleanTitle = cleanSubtaskTitle(subtask.title, event.title)
      if (cleanTitle.isNotBlank()) {
        val chapterPart = cleanTitle.substringBefore(":").trim()
        if (chapterPart.isNotBlank() && !chapterPart.equals(event.title.trim(), ignoreCase = true)) {
          parts.add(chapterPart)
        }
      }

      if (event.notes.isNotBlank() && !isLegacyGeneratedNote(event.notes)) {
        parts.add(event.notes.trim())
      }

      return parts.joinToString("\n").ifBlank { "Scheduled study task" }
    }

    fun serializeSubtasks(subtasks: List<PlanSubtask>): String {
      val arr = JSONArray()
      subtasks.forEach { st ->
        val obj = JSONObject().apply {
          put("id", st.id)
          put("title", st.title)
          put("isCompleted", st.isCompleted)
          if (st.targetDate != null) put("targetDate", st.targetDate)
          if (st.assignedDates.isNotBlank()) put("assignedDates", st.assignedDates)
          if (st.startMinutes != null) put("startMinutes", st.startMinutes)
          if (st.durationMinutes > 0) put("durationMinutes", st.durationMinutes)
          if (st.noteText.isNotBlank()) put("noteText", st.noteText)
          if (st.timeSpentSeconds > 0L) put("timeSpentSeconds", st.timeSpentSeconds)
        }
        arr.put(obj)
      }
      return arr.toString()
    }
  }
}

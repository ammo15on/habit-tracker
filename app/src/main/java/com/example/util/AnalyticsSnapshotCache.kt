package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.PlanEvent
import com.example.data.model.PlannedTask
import com.example.data.model.RatingType
import com.example.ui.DaySummary
import com.example.ui.MonthSummary
import com.example.ui.SubjectTimeBreakdown
import com.example.ui.TaskSubjectAttribution
import com.example.ui.WeekSummary
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight on-disk snapshot cache for Timeline, Planner, and AI Subject Analytics.
 * Allows the first rendered frame after a cold start to hydrate instantly with real
 * cached data instead of flashing blank/zeroed states, while live Room updates refresh
 * the cache strictly when source data signatures change.
 */
class AnalyticsSnapshotCache(context: Context) {
  private val prefs: SharedPreferences =
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun loadDays(): List<DaySummary> = safeRead(KEY_DAYS) { parseDayList(it) }
  fun saveDays(items: List<DaySummary>) = saveJson(KEY_DAYS, serializeDayList(items))

  fun loadYearDays(): List<DaySummary> = safeRead(KEY_YEAR_DAYS) { parseDayList(it) }
  fun saveYearDays(items: List<DaySummary>) = saveJson(KEY_YEAR_DAYS, serializeDayList(items))

  fun loadWeeks(): List<WeekSummary> = safeRead(KEY_WEEKS) { raw ->
    val arr = JSONArray(raw)
    buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          WeekSummary(
            weekLabel = o.optString("weekLabel"),
            startDate = o.optString("startDate"),
            endDate = o.optString("endDate"),
            days = parseDayArray(o.optJSONArray("days") ?: JSONArray()),
            bestCount = o.optInt("bestCount"),
            averageCount = o.optInt("averageCount"),
            worstCount = o.optInt("worstCount"),
            totalTimeSeconds = o.optLong("totalTimeSeconds"),
            completedTasksCount = o.optInt("completedTasksCount"),
            totalTasksCount = o.optInt("totalTasksCount")
          )
        )
      }
    }
  }

  fun saveWeeks(items: List<WeekSummary>) {
    val arr = JSONArray()
    items.forEach { w ->
      arr.put(
        JSONObject().apply {
          put("weekLabel", w.weekLabel)
          put("startDate", w.startDate)
          put("endDate", w.endDate)
          put("days", serializeDayArray(w.days))
          put("bestCount", w.bestCount)
          put("averageCount", w.averageCount)
          put("worstCount", w.worstCount)
          put("totalTimeSeconds", w.totalTimeSeconds)
          put("completedTasksCount", w.completedTasksCount)
          put("totalTasksCount", w.totalTasksCount)
        }
      )
    }
    saveJson(KEY_WEEKS, arr.toString())
  }

  fun loadMonths(): List<MonthSummary> = safeRead(KEY_MONTHS) { raw ->
    val arr = JSONArray(raw)
    buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          MonthSummary(
            monthLabel = o.optString("monthLabel"),
            yearMonth = o.optString("yearMonth"),
            days = parseDayArray(o.optJSONArray("days") ?: JSONArray()),
            bestCount = o.optInt("bestCount"),
            averageCount = o.optInt("averageCount"),
            worstCount = o.optInt("worstCount"),
            totalTimeSeconds = o.optLong("totalTimeSeconds"),
            completedTasksCount = o.optInt("completedTasksCount"),
            totalTasksCount = o.optInt("totalTasksCount")
          )
        )
      }
    }
  }

  fun saveMonths(items: List<MonthSummary>) {
    val arr = JSONArray()
    items.forEach { m ->
      arr.put(
        JSONObject().apply {
          put("monthLabel", m.monthLabel)
          put("yearMonth", m.yearMonth)
          put("days", serializeDayArray(m.days))
          put("bestCount", m.bestCount)
          put("averageCount", m.averageCount)
          put("worstCount", m.worstCount)
          put("totalTimeSeconds", m.totalTimeSeconds)
          put("completedTasksCount", m.completedTasksCount)
          put("totalTasksCount", m.totalTasksCount)
        }
      )
    }
    saveJson(KEY_MONTHS, arr.toString())
  }

  fun loadSubjectBreakdown(): List<SubjectTimeBreakdown> = safeRead(KEY_SUBJECT_BREAKDOWN) { raw ->
    val arr = JSONArray(raw)
    buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          SubjectTimeBreakdown(
            name = o.optString("name"),
            seconds = o.optLong("seconds"),
            formattedTime = o.optString("formattedTime"),
            percentage = o.optDouble("percentage", 0.0).toFloat()
          )
        )
      }
    }
  }

  fun saveSubjectBreakdown(items: List<SubjectTimeBreakdown>) {
    val arr = JSONArray()
    items.forEach { s ->
      arr.put(
        JSONObject().apply {
          put("name", s.name)
          put("seconds", s.seconds)
          put("formattedTime", s.formattedTime)
          put("percentage", s.percentage.toDouble())
        }
      )
    }
    saveJson(KEY_SUBJECT_BREAKDOWN, arr.toString())
  }

  fun loadTaskAttributions(): List<TaskSubjectAttribution> = safeRead(KEY_TASK_ATTRIBUTIONS) { raw ->
    val arr = JSONArray(raw)
    buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          TaskSubjectAttribution(
            taskId = o.optLong("taskId"),
            taskName = o.optString("taskName"),
            subject = o.optString("subject"),
            timeSpentSeconds = o.optLong("timeSpentSeconds"),
            formattedTime = o.optString("formattedTime"),
            colorHex = o.optLong("colorHex"),
            taskDate = o.optString("taskDate", "")
          )
        )
      }
    }
  }

  fun saveTaskAttributions(items: List<TaskSubjectAttribution>) {
    val arr = JSONArray()
    items.forEach { t ->
      arr.put(
        JSONObject().apply {
          put("taskId", t.taskId)
          put("taskName", t.taskName)
          put("subject", t.subject)
          put("timeSpentSeconds", t.timeSpentSeconds)
          put("formattedTime", t.formattedTime)
          put("colorHex", t.colorHex)
          put("taskDate", t.taskDate)
        }
      )
    }
    saveJson(KEY_TASK_ATTRIBUTIONS, arr.toString())
  }

  fun loadPlannedTasks(): List<PlannedTask> = safeRead(KEY_PLANNED_TASKS) { raw ->
    val arr = JSONArray(raw)
    buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          PlannedTask(
            id = o.optLong("id"),
            title = o.optString("title"),
            date = o.optString("date"),
            targetTimeMinutes = o.optInt("targetTimeMinutes"),
            notes = o.optString("notes"),
            isStarred = o.optBoolean("isStarred"),
            isArchived = o.optBoolean("isArchived"),
            isCompleted = o.optBoolean("isCompleted")
          )
        )
      }
    }
  }

  fun savePlannedTasks(items: List<PlannedTask>) {
    val arr = JSONArray()
    items.forEach { t ->
      arr.put(
        JSONObject().apply {
          put("id", t.id)
          put("title", t.title)
          put("date", t.date)
          put("targetTimeMinutes", t.targetTimeMinutes)
          put("notes", t.notes)
          put("isStarred", t.isStarred)
          put("isArchived", t.isArchived)
          put("isCompleted", t.isCompleted)
        }
      )
    }
    saveJson(KEY_PLANNED_TASKS, arr.toString())
  }

  fun loadPlanEvents(): List<PlanEvent> = safeRead(KEY_PLAN_EVENTS) { raw ->
    val arr = JSONArray(raw)
    buildList(arr.length()) {
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        add(
          PlanEvent(
            id = o.optLong("id"),
            title = o.optString("title"),
            startDate = o.optString("startDate"),
            endDate = o.optString("endDate"),
            taskTitle = o.optString("taskTitle"),
            taskTargetMinutes = o.optInt("taskTargetMinutes"),
            notes = o.optString("notes"),
            subtasksJson = o.optString("subtasksJson", "[]")
          )
        )
      }
    }
  }

  fun savePlanEvents(items: List<PlanEvent>) {
    val arr = JSONArray()
    items.forEach { e ->
      arr.put(
        JSONObject().apply {
          put("id", e.id)
          put("title", e.title)
          put("startDate", e.startDate)
          put("endDate", e.endDate)
          put("taskTitle", e.taskTitle)
          put("taskTargetMinutes", e.taskTargetMinutes)
          put("notes", e.notes)
          put("subtasksJson", e.subtasksJson)
        }
      )
    }
    saveJson(KEY_PLAN_EVENTS, arr.toString())
  }

  fun hasPlannerSnapshot(): Boolean = prefs.contains(KEY_PLANNED_TASKS) || prefs.contains(KEY_PLAN_EVENTS)
  fun hasTimelineSnapshot(): Boolean = prefs.contains(KEY_YEAR_DAYS) || prefs.contains(KEY_MONTHS)

  private fun parseDayList(raw: String): List<DaySummary> = parseDayArray(JSONArray(raw))

  private fun parseDayArray(arr: JSONArray): List<DaySummary> = buildList(arr.length()) {
    for (i in 0 until arr.length()) {
      val o = arr.getJSONObject(i)
      val ratingName = o.optString("rating", "")
      val rating = if (ratingName.isBlank()) null else runCatching { RatingType.valueOf(ratingName) }.getOrNull()
      add(
        DaySummary(
          date = o.optString("date"),
          dayOfWeekAbbr = o.optString("dayOfWeekAbbr"),
          dayOfWeekIndex = o.optInt("dayOfWeekIndex"),
          rating = rating,
          totalTimeSeconds = o.optLong("totalTimeSeconds"),
          completedTasksCount = o.optInt("completedTasksCount"),
          totalTasksCount = o.optInt("totalTasksCount")
        )
      )
    }
  }

  private fun serializeDayList(items: List<DaySummary>): String = serializeDayArray(items).toString()

  private fun serializeDayArray(items: List<DaySummary>): JSONArray {
    val arr = JSONArray()
    items.forEach { d ->
      arr.put(
        JSONObject().apply {
          put("date", d.date)
          put("dayOfWeekAbbr", d.dayOfWeekAbbr)
          put("dayOfWeekIndex", d.dayOfWeekIndex)
          put("rating", d.rating?.name ?: "")
          put("totalTimeSeconds", d.totalTimeSeconds)
          put("completedTasksCount", d.completedTasksCount)
          put("totalTasksCount", d.totalTasksCount)
        }
      )
    }
    return arr
  }

  private fun saveJson(key: String, json: String) {
    prefs.edit().putString(key, json).apply()
  }

  private fun <T> safeRead(key: String, parser: (String) -> List<T>): List<T> {
    val raw = prefs.getString(key, null) ?: return emptyList()
    return try {
      parser(raw)
    } catch (_: Exception) {
      emptyList()
    }
  }

  companion object {
    private const val PREFS_NAME = "analytics_snapshot_cache"
    private const val KEY_DAYS = "days_v1"
    private const val KEY_YEAR_DAYS = "year_days_v1"
    private const val KEY_WEEKS = "weeks_v1"
    private const val KEY_MONTHS = "months_v1"
    private const val KEY_SUBJECT_BREAKDOWN = "subject_breakdown_v1"
    private const val KEY_TASK_ATTRIBUTIONS = "task_attributions_v1"
    private const val KEY_PLANNED_TASKS = "planned_tasks_v1"
    private const val KEY_PLAN_EVENTS = "plan_events_v1"
  }
}

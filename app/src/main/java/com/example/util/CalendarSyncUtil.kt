package com.example.util

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.provider.CalendarContract
import java.util.TimeZone

object CalendarSyncUtil {

  const val APP_EVENT_TAG = "[StudyTrackerApp]"

  fun getDefaultCalendarId(context: Context): Long {
    val projection = arrayOf(
      CalendarContract.Calendars._ID,
      CalendarContract.Calendars.IS_PRIMARY
    )
    try {
      val cursor = context.contentResolver.query(
        CalendarContract.Calendars.CONTENT_URI,
        projection,
        null,
        null,
        null
      )
      cursor?.use {
        if (it.moveToFirst()) {
          val idCol = it.getColumnIndex(CalendarContract.Calendars._ID)
          val primaryCol = it.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
          
          while (!it.isAfterLast) {
            val id = it.getLong(idCol)
            val isPrimary = if (primaryCol >= 0) it.getInt(primaryCol) == 1 else false
            if (isPrimary) {
              return id
            }
            it.moveToNext()
          }
          // Fallback to first calendar
          it.moveToFirst()
          return it.getLong(idCol)
        }
      }
    } catch (_: Exception) {}
    return 1L
  }

  fun syncEventToDeviceCalendar(
    context: Context,
    title: String,
    description: String,
    startDateStr: String, // "YYYY-MM-DD"
    endDateStr: String,   // "YYYY-MM-DD"
    targetTimeMinutes: Int = 0
  ): Boolean {
    try {
      val calendarId = getDefaultCalendarId(context)
      
      val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
      val startParsed = sdf.parse(startDateStr) ?: return false
      val endParsed = sdf.parse(endDateStr) ?: startParsed
      
      val calendar = java.util.Calendar.getInstance()
      calendar.time = startParsed
      calendar.set(java.util.Calendar.HOUR_OF_DAY, 9)
      calendar.set(java.util.Calendar.MINUTE, 0)
      val eventStartMillis = calendar.timeInMillis
      
      val durationMinutes = if (targetTimeMinutes > 0) targetTimeMinutes else 60
      
      // Calculate end time on the end date
      val endCalendar = java.util.Calendar.getInstance()
      endCalendar.time = endParsed
      endCalendar.set(java.util.Calendar.HOUR_OF_DAY, 9)
      endCalendar.set(java.util.Calendar.MINUTE, 0)
      val eventEndMillis = endCalendar.timeInMillis + (durationMinutes * 60 * 1000L)

      val fullDescription = if (description.contains(APP_EVENT_TAG)) {
        description
      } else if (description.isBlank()) {
        "Study Tracker Task\n$APP_EVENT_TAG"
      } else {
        "$description\n$APP_EVENT_TAG"
      }

      val values = ContentValues().apply {
        put(CalendarContract.Events.DTSTART, eventStartMillis)
        put(CalendarContract.Events.DTEND, eventEndMillis)
        put(CalendarContract.Events.TITLE, title)
        put(CalendarContract.Events.DESCRIPTION, fullDescription)
        put(CalendarContract.Events.CALENDAR_ID, calendarId)
        put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
      }

      // Deduplicate: check if event with matching title exists on this day in this calendar
      val dayStartMillis = eventStartMillis - (9 * 60 * 60 * 1000L)
      val dayEndMillis = dayStartMillis + (24 * 60 * 60 * 1000L)

      val projection = arrayOf(CalendarContract.Events._ID)
      val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.TITLE} = ? AND ${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} < ?"
      val selectionArgs = arrayOf(calendarId.toString(), title, dayStartMillis.toString(), dayEndMillis.toString())

      val cursor = context.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        projection,
        selection,
        selectionArgs,
        null
      )

      cursor?.use {
        if (it.moveToFirst()) {
          val idCol = it.getColumnIndex(CalendarContract.Events._ID)
          if (idCol >= 0) {
            val existingId = it.getLong(idCol)
            val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existingId)
            val updated = context.contentResolver.update(updateUri, values, null, null)
            return updated > 0
          }
        }
      }
      
      val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
      return uri != null
    } catch (e: Exception) {
      e.printStackTrace()
      return false
    }
  }

  fun syncAllTasksToDeviceCalendar(context: Context, tasks: List<com.example.data.model.HabitTask>): Int {
    var count = 0
    for (task in tasks) {
      if (task.isFromCalendar || task.isDeleted) continue
      val date = task.targetDate ?: task.targetDates?.split(",")?.firstOrNull() ?: DateUtils.today()
      val success = syncEventToDeviceCalendar(
        context = context,
        title = task.name,
        description = task.noteText.ifBlank { "Study Tracker Task" },
        startDateStr = date,
        endDateStr = date,
        targetTimeMinutes = task.targetTimeMinutes
      )
      if (success) count++
    }
    return count
  }

  fun removeAllSyncedEventsFromDeviceCalendar(context: Context): Int {
    try {
      val calendarId = getDefaultCalendarId(context)
      val selection = "${CalendarContract.Events.CALENDAR_ID} = ? AND ${CalendarContract.Events.DESCRIPTION} LIKE ?"
      val selectionArgs = arrayOf(calendarId.toString(), "%$APP_EVENT_TAG%")
      return context.contentResolver.delete(
        CalendarContract.Events.CONTENT_URI,
        selection,
        selectionArgs
      )
    } catch (e: Exception) {
      e.printStackTrace()
      return 0
    }
  }

  fun queryAllDeviceCalendarEventKeys(context: Context): Set<Pair<String, String>> {
    val keys = mutableSetOf<Pair<String, String>>()
    val projection = arrayOf(
      CalendarContract.Events.TITLE,
      CalendarContract.Events.DESCRIPTION,
      CalendarContract.Events.DTSTART
    )
    try {
      val cursor = context.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        projection,
        null,
        null,
        CalendarContract.Events.DTSTART + " DESC LIMIT 500"
      )
      cursor?.use {
        val titleIdx = it.getColumnIndex(CalendarContract.Events.TITLE)
        val descIdx = it.getColumnIndex(CalendarContract.Events.DESCRIPTION)
        val startIdx = it.getColumnIndex(CalendarContract.Events.DTSTART)
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        while (it.moveToNext()) {
          val desc = if (descIdx >= 0) it.getString(descIdx) ?: "" else ""
          if (desc.contains(APP_EVENT_TAG)) continue
          val title = (if (titleIdx >= 0) it.getString(titleIdx) ?: "" else "").trim().lowercase(java.util.Locale.US)
          if (title.isBlank()) continue
          val startMillis = if (startIdx >= 0) it.getLong(startIdx) else continue
          keys.add(title to sdf.format(java.util.Date(startMillis)))
        }
      }
    } catch (_: Exception) {}
    return keys
  }

  fun importEventsFromDeviceCalendar(context: Context): List<com.example.data.model.HabitTask> {
    val importedList = mutableListOf<com.example.data.model.HabitTask>()
    val projection = arrayOf(
      CalendarContract.Events.TITLE,
      CalendarContract.Events.DESCRIPTION,
      CalendarContract.Events.DTSTART,
      CalendarContract.Events.DTEND
    )
    try {
      val cursor = context.contentResolver.query(
        CalendarContract.Events.CONTENT_URI,
        projection,
        null,
        null,
        CalendarContract.Events.DTSTART + " DESC LIMIT 100"
      )
      cursor?.use {
        val titleIdx = it.getColumnIndex(CalendarContract.Events.TITLE)
        val descIdx = it.getColumnIndex(CalendarContract.Events.DESCRIPTION)
        val startIdx = it.getColumnIndex(CalendarContract.Events.DTSTART)

        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)

        while (it.moveToNext()) {
          val title = (if (titleIdx >= 0) it.getString(titleIdx) ?: "Imported Event" else "Imported Event").trim()
          val desc = if (descIdx >= 0) it.getString(descIdx) ?: "" else ""

          // Skip events exported by our app to prevent re-importing duplicates
          if (desc.contains(APP_EVENT_TAG)) {
            continue
          }

          val startMillis = if (startIdx >= 0) it.getLong(startIdx) else System.currentTimeMillis()
          val dateStr = sdf.format(java.util.Date(startMillis))

          importedList.add(
            com.example.data.model.HabitTask(
              name = title.ifBlank { "Imported Event" },
              targetDate = dateStr,
              noteText = desc.replace(APP_EVENT_TAG, "").trim(),
              isDefault = false,
              isFromCalendar = true
            )
          )
        }
      }
    } catch (e: Exception) {
      e.printStackTrace()
    }
    return importedList
  }
}

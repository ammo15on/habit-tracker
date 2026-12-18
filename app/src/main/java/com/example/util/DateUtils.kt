package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
  private const val DATE_FORMAT = "yyyy-MM-dd"

  private val isoDateFormat = ThreadLocal.withInitial {
    SimpleDateFormat(DATE_FORMAT, Locale.getDefault())
  }
  private val shortDateFormat = ThreadLocal.withInitial {
    SimpleDateFormat("MMM d", Locale.getDefault())
  }
  private val dowAbbrFormat = ThreadLocal.withInitial {
    SimpleDateFormat("EEE", Locale.getDefault())
  }
  private val fullDateFormat = ThreadLocal.withInitial {
    SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
  }
  private val yearMonthFormat = ThreadLocal.withInitial {
    SimpleDateFormat("yyyy-MM", Locale.getDefault())
  }
  private val time12hFormat = ThreadLocal.withInitial {
    SimpleDateFormat("h:mm a", Locale.getDefault())
  }
  private val dateTime12hFormat = ThreadLocal.withInitial {
    SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
  }
  private val reusableCalendar = ThreadLocal.withInitial {
    Calendar.getInstance()
  }

  fun today(): String {
    return isoDateFormat.get()!!.format(Date())
  }

  fun tomorrow(): String {
    return getNextDay(today())
  }

  fun yesterday(): String {
    return getPreviousDay(today())
  }

  fun getPreviousDay(dateStr: String): String {
    return offsetDay(dateStr, -1)
  }

  fun getNextDay(dateStr: String): String {
    return offsetDay(dateStr, 1)
  }

  fun addDays(dateStr: String, amount: Int): String {
    return offsetDay(dateStr, amount)
  }

  fun offsetDate(dateStr: String, days: Int): String {
    return offsetDay(dateStr, days)
  }

  private fun offsetDay(dateStr: String, amount: Int): String {
    val sdf = isoDateFormat.get()!!
    val cal = reusableCalendar.get()!!
    cal.timeInMillis = System.currentTimeMillis()
    try {
      val parsed = sdf.parse(dateStr)
      if (parsed != null) cal.time = parsed
    } catch (_: Exception) {}
    cal.add(Calendar.DAY_OF_YEAR, amount)
    return sdf.format(cal.time)
  }

  fun formatShortDate(dateStr: String): String {
    val inSdf = isoDateFormat.get()!!
    val outSdf = shortDateFormat.get()!!
    return try {
      val date = inSdf.parse(dateStr)
      if (date != null) outSdf.format(date) else dateStr
    } catch (_: Exception) {
      dateStr
    }
  }

  fun formatDayOfWeekAbbr(dateStr: String): String {
    val inSdf = isoDateFormat.get()!!
    val outSdf = dowAbbrFormat.get()!!
    return try {
      val date = inSdf.parse(dateStr)
      if (date != null) outSdf.format(date) else ""
    } catch (_: Exception) {
      ""
    }
  }

  fun formatFullDate(dateStr: String): String {
    val inSdf = isoDateFormat.get()!!
    val outSdf = fullDateFormat.get()!!
    return try {
      val date = inSdf.parse(dateStr)
      if (date != null) outSdf.format(date) else dateStr
    } catch (_: Exception) {
      dateStr
    }
  }

  fun getDayOfWeekIndex(dateStr: String): Int {
    // 0 = Monday, 1 = Tuesday, ..., 6 = Sunday
    val sdf = isoDateFormat.get()!!
    val cal = reusableCalendar.get()!!
    cal.timeInMillis = System.currentTimeMillis()
    try {
      val date = sdf.parse(dateStr)
      if (date != null) cal.time = date
    } catch (_: Exception) {}
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
      Calendar.MONDAY -> 0
      Calendar.TUESDAY -> 1
      Calendar.WEDNESDAY -> 2
      Calendar.THURSDAY -> 3
      Calendar.FRIDAY -> 4
      Calendar.SATURDAY -> 5
      Calendar.SUNDAY -> 6
      else -> 0
    }
  }

  fun getDaysInCurrentMonth(yearMonthStr: String): List<String> {
    // yearMonthStr: "yyyy-MM"
    val sdf = yearMonthFormat.get()!!
    val daySdf = isoDateFormat.get()!!
    val cal = reusableCalendar.get()!!
    cal.timeInMillis = System.currentTimeMillis()
    try {
      val date = sdf.parse(yearMonthStr)
      if (date != null) cal.time = date
    } catch (_: Exception) {}
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val list = ArrayList<String>(maxDay)
    for (day in 1..maxDay) {
      cal.set(Calendar.DAY_OF_MONTH, day)
      list.add(daySdf.format(cal.time))
    }
    return list
  }

  fun getDaysInWeekForDate(dateStr: String): List<String> {
    val sdf = isoDateFormat.get()!!
    val cal = Calendar.getInstance()
    cal.firstDayOfWeek = Calendar.MONDAY
    try {
      val date = sdf.parse(dateStr)
      if (date != null) cal.time = date
    } catch (_: Exception) {}
    cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    val list = ArrayList<String>(7)
    for (i in 0..6) {
      list.add(sdf.format(cal.time))
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    return list
  }

  fun formatTime(seconds: Long): String {
    val safe = if (seconds < 0L) 0L else seconds
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val secs = safe % 60L
    return buildString(8) {
      if (hours > 0L) {
        if (hours < 10L) append('0')
        append(hours)
        append(':')
      }
      if (minutes < 10L) append('0')
      append(minutes)
      append(':')
      if (secs < 10L) append('0')
      append(secs)
    }
  }

  fun formatTimeWords(seconds: Long): String {
    val safe = if (seconds < 0L) 0L else seconds
    val hours = safe / 3600L
    val minutes = (safe % 3600L) / 60L
    val secs = safe % 60L
    return when {
      hours > 0L -> "${hours}h ${minutes}m"
      minutes > 0L -> "${minutes}m ${secs}s"
      else -> "${secs}s"
    }
  }

  fun formatTimestamp(millis: Long): String {
    val now = Calendar.getInstance()
    val msgCal = Calendar.getInstance().apply { timeInMillis = millis }
    val timeStr = time12hFormat.get()!!.format(Date(millis))
    return if (now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
      now.get(Calendar.DAY_OF_YEAR) == msgCal.get(Calendar.DAY_OF_YEAR)
    ) {
      "Today $timeStr"
    } else if (now.get(Calendar.YEAR) == msgCal.get(Calendar.YEAR) &&
      now.get(Calendar.DAY_OF_YEAR) - msgCal.get(Calendar.DAY_OF_YEAR) == 1
    ) {
      "Yesterday $timeStr"
    } else {
      dateTime12hFormat.get()!!.format(Date(millis))
    }
  }

  fun daysBetween(fromStr: String, toStr: String): Long {
    val sdf = isoDateFormat.get()!!
    return try {
      val fromDate = sdf.parse(fromStr) ?: return 0L
      val toDate = sdf.parse(toStr) ?: return 0L
      val diffMillis = toDate.time - fromDate.time
      diffMillis / (1000 * 60 * 60 * 24)
    } catch (_: Exception) {
      0L
    }
  }

  fun getDaysInCurrentYear(year: Int): List<String> {
    val sdf = isoDateFormat.get()!!
    val cal = reusableCalendar.get()!!
    cal.timeInMillis = System.currentTimeMillis()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.MONTH, Calendar.JANUARY)
    cal.set(Calendar.DAY_OF_MONTH, 1)

    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_YEAR)
    val list = ArrayList<String>(maxDays)
    for (i in 1..maxDays) {
      cal.set(Calendar.DAY_OF_YEAR, i)
      list.add(sdf.format(cal.time))
    }
    return list
  }
}

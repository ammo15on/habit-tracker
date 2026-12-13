package com.example.util

import android.content.Context
import com.example.data.repository.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ActiveTimerState(
  val taskId: Long? = null,
  val taskName: String = "",
  val date: String = "",
  val isRunning: Boolean = false,
  val elapsedSeconds: Long = 0L,
  val startEpochMs: Long = 0L
) {
  val currentTotalSeconds: Long get() = elapsedSeconds
}

object TimerManager {
  private var appContext: Context? = null
  private var repo: HabitRepository? = null
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

  private val _timerState = MutableStateFlow(ActiveTimerState())
  val activeTimerState: StateFlow<ActiveTimerState> = _timerState.asStateFlow()
  val timerState: StateFlow<ActiveTimerState> get() = activeTimerState

  val runningTaskId = MutableStateFlow<Long?>(null)
  val isTimerRunning = MutableStateFlow(false)

  private var tickerJob: Job? = null

  private const val PREFS_NAME = "timer_persistence_prefs"
  private const val KEY_TASK_ID = "key_task_id"
  private const val KEY_TASK_NAME = "key_task_name"
  private const val KEY_DATE = "key_date"
  private const val KEY_IS_RUNNING = "key_is_running"
  private const val KEY_START_EPOCH = "key_start_epoch"
  private const val KEY_ACCUMULATED_SECS = "key_accumulated_secs"
  private const val KEY_PAUSED_NOTIF_DISMISSED = "key_paused_notif_dismissed"

  @Volatile
  private var initialized = false

  fun ensureInitialized(context: Context, repository: HabitRepository? = null) {
    if (!initialized || appContext == null) {
      init(context, repository)
    } else if (repository != null && repo == null) {
      repo = repository
    }
  }

  fun init(context: Context, repository: HabitRepository? = null) {
    val alreadyInitialized = initialized && appContext != null
    appContext = context.applicationContext
    if (repository != null || repo == null) {
      repo = repository ?: com.example.data.repository.HabitRepository(
        com.example.data.db.AppDatabase.getDatabase(context).habitDao()
      )
    }
    initialized = true
    if (alreadyInitialized) return

    // Robustly restore active timer state to prevent any time loss upon app restart or process kill
    try {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val taskId = prefs.getLong(KEY_TASK_ID, -1L)
      if (taskId != -1L) {
        val taskName = prefs.getString(KEY_TASK_NAME, "Study Task") ?: "Study Task"
        val date = prefs.getString(KEY_DATE, DateUtils.today()) ?: DateUtils.today()
        val isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
        val startEpoch = prefs.getLong(KEY_START_EPOCH, System.currentTimeMillis())
        val accumulated = prefs.getLong(KEY_ACCUMULATED_SECS, 0L)
        val pausedDismissed = prefs.getBoolean(KEY_PAUSED_NOTIF_DISMISSED, false)

        if (isRunning) {
          val now = System.currentTimeMillis()
          val calculatedSeconds = ((now - startEpoch) / 1000L).coerceAtLeast(accumulated)

          _timerState.value = ActiveTimerState(
            taskId = taskId,
            taskName = taskName,
            date = date,
            isRunning = true,
            elapsedSeconds = calculatedSeconds,
            startEpochMs = startEpoch
          )
          runningTaskId.value = taskId
          isTimerRunning.value = true

          startTickerLoop(taskId, taskName, date, startEpoch)
          TimerForegroundService.start(context, taskName, startEpoch, calculatedSeconds, isPaused = false)
        } else {
          // Restored in paused state - do NOT run background foreground service
          _timerState.value = ActiveTimerState(
            taskId = taskId,
            taskName = taskName,
            date = date,
            isRunning = false,
            elapsedSeconds = accumulated,
            startEpochMs = startEpoch
          )
          runningTaskId.value = taskId
          isTimerRunning.value = false

          // Keep paused notification visible unless user explicitly dismissed it
          if (!pausedDismissed) {
            TimerForegroundService.updateNotificationDirect(context, taskName, 0L, accumulated, isPaused = true)
          }
        }
      }
    } catch (_: Exception) {}
  }

  fun markPausedNotificationDismissed(context: Context) {
    try {
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_PAUSED_NOTIF_DISMISSED, true)
        .apply()
    } catch (_: Exception) {}
  }

  fun refreshNotification() {
    val ctx = appContext ?: return
    val current = _timerState.value
    if (current.taskId == null) return
    if (current.isRunning) {
      val baseStart = if (current.startEpochMs > 0L) {
        current.startEpochMs
      } else {
        System.currentTimeMillis() - (current.elapsedSeconds * 1000L)
      }
      TimerForegroundService.updateNotificationDirect(
        context = ctx,
        taskName = current.taskName.ifBlank { "Study Task" },
        baseStartEpoch = baseStart,
        elapsedSeconds = current.elapsedSeconds,
        isPaused = false
      )
    } else {
      val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val pausedDismissed = prefs.getBoolean(KEY_PAUSED_NOTIF_DISMISSED, false)
      if (!pausedDismissed) {
        TimerForegroundService.updateNotificationDirect(
          context = ctx,
          taskName = current.taskName.ifBlank { "Study Task" },
          baseStartEpoch = 0L,
          elapsedSeconds = current.elapsedSeconds,
          isPaused = true
        )
      }
    }
  }

  private fun persistState(
    taskId: Long?,
    taskName: String,
    date: String,
    isRunning: Boolean,
    startEpochMs: Long,
    elapsedSeconds: Long,
    resetDismissedFlag: Boolean = false
  ) {
    try {
      appContext?.let { ctx ->
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
          if (taskId != null) {
            putLong(KEY_TASK_ID, taskId)
            putString(KEY_TASK_NAME, taskName)
            putString(KEY_DATE, date)
            putBoolean(KEY_IS_RUNNING, isRunning)
            putLong(KEY_START_EPOCH, startEpochMs)
            putLong(KEY_ACCUMULATED_SECS, elapsedSeconds)
            if (resetDismissedFlag) {
              putBoolean(KEY_PAUSED_NOTIF_DISMISSED, false)
            }
          } else {
            clear()
          }
          apply()
        }
        com.example.widget.TasksAppWidgetProvider.notifyDataChanged(ctx)
      }
    } catch (_: Exception) {}
  }

  fun isTimerRunning(taskId: Long): Boolean {
    val current = _timerState.value
    return current.isRunning && current.taskId == taskId
  }

  fun isTimerRunning(taskId: Long, date: String): Boolean {
    val current = _timerState.value
    return current.isRunning && current.taskId == taskId && current.date == date
  }

  fun getEffectiveTaskSeconds(taskId: Long, date: String, dbSeconds: Long): Long {
    val current = _timerState.value
    return if (current.taskId == taskId && current.date == date) {
      current.elapsedSeconds
    } else {
      dbSeconds
    }
  }


  private fun playFeedbackSound() {
    try {
      appContext?.let { ctx ->
        val ringtoneUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
        val ringtone = android.media.RingtoneManager.getRingtone(ctx, ringtoneUri)
        ringtone?.play()
      }
    } catch (_: Exception) {}
  }

  fun startTimer(taskId: Long, taskName: String, date: String, initialSeconds: Long = 0L) {
    val current = _timerState.value
    if (current.isRunning && current.taskId != taskId) {
      flushTimer()
    }

    val now = System.currentTimeMillis()
    val baseStartEpoch = now - (initialSeconds * 1000L)

    _timerState.value = ActiveTimerState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = true,
      elapsedSeconds = initialSeconds,
      startEpochMs = baseStartEpoch
    )
    runningTaskId.value = taskId
    isTimerRunning.value = true

    persistState(taskId, taskName, date, true, baseStartEpoch, initialSeconds, resetDismissedFlag = true)

    appContext?.let { ctx ->
      TimerForegroundService.start(ctx, taskName, baseStartEpoch, initialSeconds, isPaused = false)
    }

    playFeedbackSound()
    startTickerLoop(taskId, taskName, date, baseStartEpoch)
  }

  fun resumeTimer(triggerServiceStart: Boolean = true) {
    var current = _timerState.value
    // If in-memory state was cleared, recover from prefs
    if (current.taskId == null) {
      appContext?.let { ctx ->
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tid = prefs.getLong(KEY_TASK_ID, -1L)
        if (tid != -1L) {
          val tName = prefs.getString(KEY_TASK_NAME, "Study Task") ?: "Study Task"
          val dt = prefs.getString(KEY_DATE, DateUtils.today()) ?: DateUtils.today()
          val acc = prefs.getLong(KEY_ACCUMULATED_SECS, 0L)
          current = ActiveTimerState(taskId = tid, taskName = tName, date = dt, elapsedSeconds = acc)
        }
      }
    }

    val taskId = current.taskId ?: return
    val taskName = current.taskName
    val date = current.date
    val accumulated = current.elapsedSeconds

    val now = System.currentTimeMillis()
    val baseStartEpoch = now - (accumulated * 1000L)

    _timerState.value = current.copy(
      isRunning = true,
      startEpochMs = baseStartEpoch
    )
    runningTaskId.value = taskId
    isTimerRunning.value = true

    persistState(taskId, taskName, date, true, baseStartEpoch, accumulated, resetDismissedFlag = true)

    if (triggerServiceStart) {
      appContext?.let { ctx ->
        TimerForegroundService.start(ctx, taskName, baseStartEpoch, accumulated, isPaused = false)
      }
    }

    playFeedbackSound()
    startTickerLoop(taskId, taskName, date, baseStartEpoch)
  }

  private fun startTickerLoop(taskId: Long, taskName: String, date: String, baseStartEpoch: Long) {
    tickerJob?.cancel()
    tickerJob = scope.launch(Dispatchers.Default) {
      var lastSavedSecs = _timerState.value.elapsedSeconds
      while (isActive && _timerState.value.isRunning) {
        delay(1000L)
        val now = System.currentTimeMillis()
        val calculatedSeconds = ((now - baseStartEpoch) / 1000L).coerceAtLeast(0L)

        _timerState.value = _timerState.value.copy(elapsedSeconds = calculatedSeconds)

        // Persist accumulated seconds continuously to SharedPreferences every 5 seconds so time is NEVER lost
        if (calculatedSeconds % 5 == 0L) {
          persistState(taskId, taskName, date, true, baseStartEpoch, calculatedSeconds)
        }

        // Persist to Room database frequently
        if (calculatedSeconds - lastSavedSecs >= 5L) {
          lastSavedSecs = calculatedSeconds
          repo?.setTimeSpent(taskId, date, calculatedSeconds)
        }
      }
    }
  }

  fun pauseTimer(updateNotification: Boolean = true) {
    flushTimer()
    var current = _timerState.value
    if (current.taskId == null) {
      appContext?.let { ctx ->
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tid = prefs.getLong(KEY_TASK_ID, -1L)
        if (tid != -1L) {
          val tName = prefs.getString(KEY_TASK_NAME, "Study Task") ?: "Study Task"
          val dt = prefs.getString(KEY_DATE, DateUtils.today()) ?: DateUtils.today()
          val acc = prefs.getLong(KEY_ACCUMULATED_SECS, 0L)
          current = ActiveTimerState(taskId = tid, taskName = tName, date = dt, elapsedSeconds = acc)
        }
      }
    }

    val taskId = current.taskId
    val taskName = current.taskName
    val date = current.date
    val accumulated = current.elapsedSeconds

    tickerJob?.cancel()
    _timerState.value = current.copy(isRunning = false)
    isTimerRunning.value = false

    // Retain taskId and accumulated time in SharedPreferences with isRunning = false!
    if (taskId != null) {
      persistState(taskId, taskName, date, false, 0L, accumulated, resetDismissedFlag = true)
      scope.launch(Dispatchers.IO) {
        repo?.setTimeSpent(taskId, date, accumulated)
      }
    }

    if (updateNotification) {
      appContext?.let { ctx ->
        TimerForegroundService.showPausedNotification(ctx, taskName.ifBlank { "Study Task" }, accumulated)
      }
    }
    playFeedbackSound()
  }

  fun toggleTimer(taskId: Long, taskName: String = "", date: String = DateUtils.today(), initialSeconds: Long = 0L) {
    val current = _timerState.value
    if (current.taskId == taskId && current.isRunning) {
      pauseTimer()
    } else if (current.taskId == taskId && !current.isRunning) {
      resumeTimer()
    } else {
      startTimer(taskId, taskName.ifBlank { "Study Task" }, date, initialSeconds)
    }
  }

  fun stopTimer() {
    flushTimer()
    val current = _timerState.value
    val taskId = current.taskId
    val date = current.date
    val accumulated = current.elapsedSeconds

    tickerJob?.cancel()
    _timerState.value = ActiveTimerState()
    runningTaskId.value = null
    isTimerRunning.value = false

    if (taskId != null && date.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        repo?.setTimeSpent(taskId, date, accumulated)
      }
    }

    persistState(null, "", "", false, 0L, 0L)

    appContext?.let { ctx ->
      TimerForegroundService.stop(ctx)
    }
    playFeedbackSound()
  }

  fun stopAndReset() = stopTimer()

  fun flushTimer() {
    val current = _timerState.value
    if (current.taskId != null && current.date.isNotBlank()) {
      val tid = current.taskId
      val dt = current.date
      val secs = current.elapsedSeconds
      scope.launch(Dispatchers.IO) {
        repo?.setTimeSpent(tid, dt, secs)
      }
    }
  }
}

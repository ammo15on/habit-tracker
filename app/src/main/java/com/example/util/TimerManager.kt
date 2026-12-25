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
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _timerState = MutableStateFlow(ActiveTimerState())
  val activeTimerState: StateFlow<ActiveTimerState> = _timerState.asStateFlow()
  val timerState: StateFlow<ActiveTimerState> get() = activeTimerState

  val runningTaskId = MutableStateFlow<Long?>(null)
  val isTimerRunning = MutableStateFlow(false)

  private var tickerJob: Job? = null

  @Volatile
  private var stateSeq: Long = 0L

  private const val PREFS_NAME = "timer_persistence_prefs"
  private const val KEY_TASK_ID = "key_task_id"
  private const val KEY_TASK_NAME = "key_task_name"
  private const val KEY_DATE = "key_date"
  private const val KEY_IS_RUNNING = "key_is_running"
  private const val KEY_START_EPOCH = "key_start_epoch"
  private const val KEY_ACCUMULATED_SECS = "key_accumulated_secs"
  private const val KEY_PAUSED_NOTIF_DISMISSED = "key_paused_notif_dismissed"
  private const val KEY_STATE_SEQ = "key_state_seq"

  @Volatile
  private var initialized = false

  fun currentSequence(): Long = stateSeq

  fun isPausedNotificationDismissed(context: Context): Boolean {
    return try {
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .getBoolean(KEY_PAUSED_NOTIF_DISMISSED, false)
    } catch (_: Exception) {
      false
    }
  }

  /**
   * Computes exact elapsed seconds using wall-clock time whenever the timer is running,
   * so pause/stop actions never save or display a stale tick value.
   */
  fun computeLiveElapsedSeconds(state: ActiveTimerState, nowMs: Long = System.currentTimeMillis()): Long {
    return if (state.isRunning && state.startEpochMs > 0L) {
      ((nowMs - state.startEpochMs) / 1000L).coerceAtLeast(state.elapsedSeconds).coerceAtLeast(0L)
    } else {
      state.elapsedSeconds.coerceAtLeast(0L)
    }
  }

  fun readPersistedState(context: Context): ActiveTimerState {
    return try {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val taskId = prefs.getLong(KEY_TASK_ID, -1L)
      if (taskId == -1L) return ActiveTimerState()
      val taskName = prefs.getString(KEY_TASK_NAME, "Study Task") ?: "Study Task"
      val date = prefs.getString(KEY_DATE, DateUtils.today()) ?: DateUtils.today()
      val isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
      val startEpoch = prefs.getLong(KEY_START_EPOCH, 0L)
      val accumulated = prefs.getLong(KEY_ACCUMULATED_SECS, 0L).coerceAtLeast(0L)
      val elapsed = if (isRunning && startEpoch > 0L) {
        ((System.currentTimeMillis() - startEpoch) / 1000L).coerceAtLeast(accumulated)
      } else {
        accumulated
      }
      ActiveTimerState(
        taskId = taskId,
        taskName = taskName,
        date = date,
        isRunning = isRunning,
        elapsedSeconds = elapsed,
        startEpochMs = if (isRunning) startEpoch else 0L
      )
    } catch (_: Exception) {
      ActiveTimerState()
    }
  }

  fun ensureInitialized(context: Context, repository: HabitRepository? = null) {
    if (!initialized || appContext == null) {
      init(context, repository)
    } else if (repository != null && repo == null) {
      repo = repository
    }
  }

  @Synchronized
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

    try {
      val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      stateSeq = prefs.getLong(KEY_STATE_SEQ, 0L)
      val taskId = prefs.getLong(KEY_TASK_ID, -1L)
      if (taskId != -1L) {
        val taskName = prefs.getString(KEY_TASK_NAME, "Study Task") ?: "Study Task"
        val date = prefs.getString(KEY_DATE, DateUtils.today()) ?: DateUtils.today()
        val isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
        val startEpoch = prefs.getLong(KEY_START_EPOCH, 0L)
        val accumulated = prefs.getLong(KEY_ACCUMULATED_SECS, 0L).coerceAtLeast(0L)
        val pausedDismissed = prefs.getBoolean(KEY_PAUSED_NOTIF_DISMISSED, false)

        if (isRunning && startEpoch > 0L) {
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

          val seq = stateSeq
          startTickerLoop(taskId, taskName, date, startEpoch, seq)
          TimerForegroundService.start(context, taskName, startEpoch, calculatedSeconds, isPaused = false, stateSeq = seq)
        } else {
          // Restored in paused state - keep foreground service stopped
          _timerState.value = ActiveTimerState(
            taskId = taskId,
            taskName = taskName,
            date = date,
            isRunning = false,
            elapsedSeconds = accumulated,
            startEpochMs = 0L
          )
          runningTaskId.value = null
          isTimerRunning.value = false

          if (!pausedDismissed) {
            TimerForegroundService.updateNotificationDirect(context, taskName, 0L, accumulated, isPaused = true)
          }
        }
      } else {
        TimerForegroundService.stop(context)
      }
    } catch (_: Exception) {}
  }

  fun markPausedNotificationDismissed(context: Context) {
    try {
      context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_PAUSED_NOTIF_DISMISSED, true)
        .commit()
    } catch (_: Exception) {}
  }

  fun refreshNotification() {
    val ctx = appContext ?: return
    val current = _timerState.value
    if (current.taskId == null) {
      TimerForegroundService.stop(ctx)
      return
    }
    if (current.isRunning) {
      val liveElapsed = computeLiveElapsedSeconds(current)
      val baseStart = if (current.startEpochMs > 0L) {
        current.startEpochMs
      } else {
        System.currentTimeMillis() - (liveElapsed * 1000L)
      }
      TimerForegroundService.updateNotificationDirect(
        context = ctx,
        taskName = current.taskName.ifBlank { "Study Task" },
        baseStartEpoch = baseStart,
        elapsedSeconds = liveElapsed,
        isPaused = false
      )
    } else if (!isPausedNotificationDismissed(ctx)) {
      TimerForegroundService.updateNotificationDirect(
        context = ctx,
        taskName = current.taskName.ifBlank { "Study Task" },
        baseStartEpoch = 0L,
        elapsedSeconds = current.elapsedSeconds,
        isPaused = true
      )
    }
  }

  private fun persistState(
    taskId: Long?,
    taskName: String,
    date: String,
    isRunning: Boolean,
    startEpochMs: Long,
    elapsedSeconds: Long,
    seq: Long,
    resetDismissedFlag: Boolean = false,
    sync: Boolean = false
  ) {
    try {
      appContext?.let { ctx ->
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit().apply {
          if (taskId != null) {
            putLong(KEY_TASK_ID, taskId)
            putString(KEY_TASK_NAME, taskName)
            putString(KEY_DATE, date)
            putBoolean(KEY_IS_RUNNING, isRunning)
            putLong(KEY_START_EPOCH, if (isRunning) startEpochMs else 0L)
            putLong(KEY_ACCUMULATED_SECS, elapsedSeconds.coerceAtLeast(0L))
            putLong(KEY_STATE_SEQ, seq)
            if (resetDismissedFlag) {
              putBoolean(KEY_PAUSED_NOTIF_DISMISSED, false)
            }
          } else {
            clear()
            putLong(KEY_STATE_SEQ, seq)
          }
        }
        if (sync) {
          editor.commit()
        } else {
          editor.apply()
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
      computeLiveElapsedSeconds(current)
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

  @Synchronized
  fun startTimer(taskId: Long, taskName: String, date: String, initialSeconds: Long = 0L) {
    val current = _timerState.value
    if (current.taskId != null && (current.taskId != taskId || current.date != date)) {
      flushTimer()
    }

    val seq = ++stateSeq
    tickerJob?.cancel()
    tickerJob = null

    val safeInitial = initialSeconds.coerceAtLeast(0L)
    val now = System.currentTimeMillis()
    val baseStartEpoch = now - (safeInitial * 1000L)

    _timerState.value = ActiveTimerState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = true,
      elapsedSeconds = safeInitial,
      startEpochMs = baseStartEpoch
    )
    runningTaskId.value = taskId
    isTimerRunning.value = true

    persistState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = true,
      startEpochMs = baseStartEpoch,
      elapsedSeconds = safeInitial,
      seq = seq,
      resetDismissedFlag = true,
      sync = true
    )

    appContext?.let { ctx ->
      TimerForegroundService.start(ctx, taskName, baseStartEpoch, safeInitial, isPaused = false, stateSeq = seq)
    }

    playFeedbackSound()
    startTickerLoop(taskId, taskName, date, baseStartEpoch, seq)
  }

  @Synchronized
  fun resumeTimer(triggerServiceStart: Boolean = true) {
    var current = _timerState.value
    if (current.taskId == null) {
      appContext?.let { ctx ->
        current = readPersistedState(ctx)
      }
    }

    val taskId = current.taskId ?: return
    val taskName = current.taskName
    val date = current.date
    val accumulated = computeLiveElapsedSeconds(current)

    val seq = ++stateSeq
    tickerJob?.cancel()
    tickerJob = null

    val now = System.currentTimeMillis()
    val baseStartEpoch = now - (accumulated * 1000L)

    _timerState.value = ActiveTimerState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = true,
      elapsedSeconds = accumulated,
      startEpochMs = baseStartEpoch
    )
    runningTaskId.value = taskId
    isTimerRunning.value = true

    persistState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = true,
      startEpochMs = baseStartEpoch,
      elapsedSeconds = accumulated,
      seq = seq,
      resetDismissedFlag = true,
      sync = true
    )

    if (triggerServiceStart) {
      appContext?.let { ctx ->
        TimerForegroundService.start(ctx, taskName, baseStartEpoch, accumulated, isPaused = false, stateSeq = seq)
      }
    }

    playFeedbackSound()
    startTickerLoop(taskId, taskName, date, baseStartEpoch, seq)
  }

  private fun startTickerLoop(
    taskId: Long,
    taskName: String,
    date: String,
    baseStartEpoch: Long,
    seq: Long
  ) {
    tickerJob?.cancel()
    tickerJob = scope.launch(Dispatchers.Default) {
      var lastSavedSecs = _timerState.value.elapsedSeconds
      while (isActive && stateSeq == seq && _timerState.value.isRunning) {
        delay(1000L)
        if (!isActive || stateSeq != seq || !_timerState.value.isRunning) break
        val now = System.currentTimeMillis()
        val calculatedSeconds = ((now - baseStartEpoch) / 1000L).coerceAtLeast(0L)

        if (stateSeq == seq && _timerState.value.isRunning && _timerState.value.taskId == taskId) {
          _timerState.value = _timerState.value.copy(elapsedSeconds = calculatedSeconds)
        } else {
          break
        }

        if (calculatedSeconds % 5L == 0L && stateSeq == seq) {
          persistState(
            taskId = taskId,
            taskName = taskName,
            date = date,
            isRunning = true,
            startEpochMs = baseStartEpoch,
            elapsedSeconds = calculatedSeconds,
            seq = seq,
            sync = false
          )
        }

        if (calculatedSeconds - lastSavedSecs >= 5L && stateSeq == seq) {
          lastSavedSecs = calculatedSeconds
          try {
            repo?.setTimeSpent(taskId, date, calculatedSeconds)
          } catch (e: Exception) {
            android.util.Log.w("TimerManager", "Failed to save ticked time", e)
          }
        }
      }
    }
  }

  @Synchronized
  fun pauseTimer(updateNotification: Boolean = true) {
    var current = _timerState.value
    if (current.taskId == null) {
      appContext?.let { ctx ->
        current = readPersistedState(ctx)
      }
    }

    val seq = ++stateSeq
    tickerJob?.cancel()
    tickerJob = null

    val taskId = current.taskId
    if (taskId == null) {
      _timerState.value = ActiveTimerState()
      runningTaskId.value = null
      isTimerRunning.value = false
      persistState(null, "", "", false, 0L, 0L, seq = seq, sync = true)
      appContext?.let { ctx -> TimerForegroundService.stop(ctx) }
      return
    }

    val taskName = current.taskName
    val date = current.date
    val exactElapsed = computeLiveElapsedSeconds(current)

    _timerState.value = ActiveTimerState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = false,
      elapsedSeconds = exactElapsed,
      startEpochMs = 0L
    )
    runningTaskId.value = null
    isTimerRunning.value = false

    persistState(
      taskId = taskId,
      taskName = taskName,
      date = date,
      isRunning = false,
      startEpochMs = 0L,
      elapsedSeconds = exactElapsed,
      seq = seq,
      resetDismissedFlag = true,
      sync = true
    )

    scope.launch(Dispatchers.IO) {
      try {
        repo?.setTimeSpent(taskId, date, exactElapsed)
      } catch (e: Exception) {
        android.util.Log.w("TimerManager", "Failed to save paused time", e)
      }
    }

    if (updateNotification) {
      appContext?.let { ctx ->
        TimerForegroundService.showPausedNotification(ctx, taskName.ifBlank { "Study Task" }, exactElapsed)
      }
    }
    playFeedbackSound()
  }

  fun toggleTimer(taskId: Long, taskName: String = "", date: String = DateUtils.today(), initialSeconds: Long = 0L) {
    val current = _timerState.value
    if (current.taskId == taskId && current.date == date && current.isRunning) {
      pauseTimer()
    } else if (current.taskId == taskId && current.date == date && !current.isRunning) {
      resumeTimer()
    } else {
      startTimer(taskId, taskName.ifBlank { "Study Task" }, date, initialSeconds)
    }
  }

  @Synchronized
  fun stopTimer() {
    var current = _timerState.value
    if (current.taskId == null) {
      appContext?.let { ctx ->
        current = readPersistedState(ctx)
      }
    }

    val seq = ++stateSeq
    tickerJob?.cancel()
    tickerJob = null

    val taskId = current.taskId
    val date = current.date
    val exactElapsed = computeLiveElapsedSeconds(current)

    _timerState.value = ActiveTimerState()
    runningTaskId.value = null
    isTimerRunning.value = false

    if (taskId != null && date.isNotBlank()) {
      scope.launch(Dispatchers.IO) {
        try {
          repo?.setTimeSpent(taskId, date, exactElapsed)
        } catch (e: Exception) {
          android.util.Log.w("TimerManager", "Failed to save stopped time", e)
        }
      }
    }

    persistState(null, "", "", false, 0L, 0L, seq = seq, sync = true)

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
      val secs = computeLiveElapsedSeconds(current)
      scope.launch(Dispatchers.IO) {
        try {
          repo?.setTimeSpent(tid, dt, secs)
        } catch (e: Exception) {
          android.util.Log.w("TimerManager", "Failed to flush timer time", e)
        }
      }
    }
  }
}

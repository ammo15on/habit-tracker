package com.example.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class TimerForegroundService : Service() {

  private var wakeLock: PowerManager.WakeLock? = null

  override fun onBind(intent: Intent?): IBinder? = null

  private fun acquireWakeLock() {
    try {
      if (wakeLock == null) {
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        wakeLock = powerManager?.newWakeLock(
          PowerManager.PARTIAL_WAKE_LOCK,
          "HabitTracker:TimerWakeLock"
        )?.apply {
          setReferenceCounted(false)
        }
      }
      if (wakeLock?.isHeld == false) {
        wakeLock?.acquire(3 * 60 * 60 * 1000L) // Safe max timeout of 3 hours
      }
    } catch (_: Exception) {}
  }

  private fun startForegroundCompat(notification: Notification) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        try {
          startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
          )
        } catch (_: Exception) {
          try {
            startForeground(
              NOTIFICATION_ID,
              notification,
              ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
          } catch (_: Exception) {
            startForeground(NOTIFICATION_ID, notification)
          }
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
          startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
          )
        } catch (_: Exception) {
          startForeground(NOTIFICATION_ID, notification)
        }
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
    } catch (_: Exception) {
      try {
        startForeground(NOTIFICATION_ID, notification)
      } catch (_: Exception) {}
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val action = intent?.action
    createNotificationChannel(this)

    when (action) {
      ACTION_STOP_SERVICE -> {
        releaseWakeLock()
        try {
          stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
        stopSelf()
        return START_NOT_STICKY
      }
      ACTION_PAUSE -> {
        TimerManager.pauseTimer(updateNotification = false)
        releaseWakeLock()
        val state = TimerManager.activeTimerState.value
        val taskName = state.taskName.ifBlank { "Study Task" }
        val elapsed = state.currentTotalSeconds
        showDetachedPausedNotification(taskName, elapsed)
        return START_NOT_STICKY
      }
      ACTION_SHOW_PAUSED -> {
        releaseWakeLock()
        val state = TimerManager.activeTimerState.value
        val taskName = intent.getStringExtra(EXTRA_TASK_NAME)
          ?: state.taskName.ifBlank { "Study Task" }
        val elapsed = if (intent.hasExtra(EXTRA_ELAPSED_SECONDS)) {
          intent.getLongExtra(EXTRA_ELAPSED_SECONDS, 0L)
        } else {
          state.currentTotalSeconds
        }
        showDetachedPausedNotification(taskName, elapsed)
        return START_NOT_STICKY
      }
      ACTION_RESUME -> {
        TimerManager.resumeTimer(triggerServiceStart = false)
        val state = TimerManager.activeTimerState.value
        val taskName = state.taskName.ifBlank { "Study Task" }
        val baseStartEpoch = if (state.startEpochMs > 0L) {
          state.startEpochMs
        } else {
          System.currentTimeMillis() - (state.currentTotalSeconds * 1000L)
        }
        acquireWakeLock()
        val notification = buildNotification(
          context = this,
          taskName = taskName,
          baseStartEpoch = baseStartEpoch,
          elapsedSeconds = state.currentTotalSeconds,
          isPaused = false
        )
        startForegroundCompat(notification)
        return START_STICKY
      }
      ACTION_STOP -> {
        TimerManager.stopTimer()
        releaseWakeLock()
        try {
          stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {}
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
        stopSelf()
        return START_NOT_STICKY
      }
    }

    val isPaused = intent?.getBooleanExtra(EXTRA_IS_PAUSED, false) ?: false
    val taskName = intent?.getStringExtra(EXTRA_TASK_NAME)?.takeIf { it.isNotBlank() } ?: "Study Task"
    val baseStartEpoch = intent?.getLongExtra(EXTRA_BASE_START_EPOCH, System.currentTimeMillis()) ?: System.currentTimeMillis()
    val elapsedSeconds = intent?.getLongExtra(EXTRA_ELAPSED_SECONDS, 0L) ?: 0L

    if (isPaused) {
      releaseWakeLock()
      showDetachedPausedNotification(taskName, elapsedSeconds)
      return START_NOT_STICKY
    }

    acquireWakeLock()
    val notification = buildNotification(this, taskName, baseStartEpoch, elapsedSeconds, isPaused = false)
    startForegroundCompat(notification)

    return START_STICKY
  }

  private fun showDetachedPausedNotification(taskName: String, elapsedSeconds: Long) {
    try {
      stopForeground(STOP_FOREGROUND_DETACH)
    } catch (_: Exception) {}
    val notification = buildNotification(
      context = this,
      taskName = taskName,
      baseStartEpoch = 0L,
      elapsedSeconds = elapsedSeconds,
      isPaused = true
    )
    val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    manager?.notify(NOTIFICATION_ID, notification)
    stopSelf()
  }

  override fun onDestroy() {
    releaseWakeLock()
    super.onDestroy()
  }

  private fun releaseWakeLock() {
    try {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    } catch (_: Exception) {}
  }

  companion object {
    const val CHANNEL_ID = "habit_active_timer_channel_v2"
    const val NOTIFICATION_ID = 2001
    const val ACTION_STOP_SERVICE = "com.example.ACTION_STOP_TIMER_SERVICE"
    const val ACTION_PAUSE = "com.example.ACTION_PAUSE_TIMER"
    const val ACTION_RESUME = "com.example.ACTION_RESUME_TIMER"
    const val ACTION_SHOW_PAUSED = "com.example.ACTION_SHOW_PAUSED_TIMER"
    const val ACTION_STOP = "com.example.ACTION_STOP_TIMER"

    const val EXTRA_TASK_NAME = "extra_task_name"
    const val EXTRA_BASE_START_EPOCH = "extra_base_start_epoch"
    const val EXTRA_ELAPSED_SECONDS = "extra_elapsed_seconds"
    const val EXTRA_IS_PAUSED = "extra_is_paused"

    fun createNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Live Tracking Timer",
          NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
          description = "Displays live active task tracking with pause and stop controls"
          setShowBadge(false)
          enableVibration(false)
          setSound(null, null)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
      }
    }

    private fun servicePendingIntent(
      context: Context,
      requestCode: Int,
      action: String,
      foreground: Boolean
    ): PendingIntent {
      val intent = Intent(context, TimerForegroundService::class.java).apply {
        this.action = action
      }
      val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      return if (foreground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        PendingIntent.getForegroundService(context, requestCode, intent, flags)
      } else {
        PendingIntent.getService(context, requestCode, intent, flags)
      }
    }

    private fun buildRemoteViews(
      context: Context,
      layoutResId: Int,
      taskName: String,
      elapsedSeconds: Long,
      isPaused: Boolean,
      togglePendingIntent: PendingIntent,
      stopPendingIntent: PendingIntent?,
      formatted: String
    ): RemoteViews {
      return RemoteViews(context.packageName, layoutResId).apply {
        setTextViewText(R.id.notif_task_title, taskName)

        if (isPaused) {
          setViewVisibility(R.id.notif_chronometer, View.GONE)
          setViewVisibility(R.id.notif_paused_time, View.VISIBLE)
          setTextViewText(R.id.notif_paused_time, "$formatted • Paused")
          setInt(R.id.notif_btn_toggle, "setBackgroundResource", R.drawable.notif_btn_resume_bg)
          setImageViewResource(R.id.notif_btn_toggle_icon, R.drawable.ic_notif_play)
          setTextViewText(R.id.notif_btn_toggle_text, "RESUME")
        } else {
          setViewVisibility(R.id.notif_paused_time, View.GONE)
          setViewVisibility(R.id.notif_chronometer, View.VISIBLE)
          val chronoBase = SystemClock.elapsedRealtime() - (elapsedSeconds * 1000L)
          setChronometer(R.id.notif_chronometer, chronoBase, null, true)
          setInt(R.id.notif_btn_toggle, "setBackgroundResource", R.drawable.notif_btn_pause_bg)
          setImageViewResource(R.id.notif_btn_toggle_icon, R.drawable.ic_notif_pause)
          setTextViewText(R.id.notif_btn_toggle_text, "PAUSE")
        }

        setOnClickPendingIntent(R.id.notif_btn_toggle, togglePendingIntent)
        if (stopPendingIntent != null) {
          setOnClickPendingIntent(R.id.notif_btn_stop, stopPendingIntent)
        }
      }
    }

    fun buildNotification(
      context: Context,
      taskName: String,
      baseStartEpoch: Long,
      elapsedSeconds: Long,
      isPaused: Boolean
    ): Notification {
      val formatted = DateUtils.formatTime(elapsedSeconds)

      val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
      val openPendingIntent = PendingIntent.getActivity(
        context,
        0,
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      )

      val togglePendingIntent = if (isPaused) {
        servicePendingIntent(context, 1, ACTION_RESUME, foreground = true)
      } else {
        servicePendingIntent(context, 2, ACTION_PAUSE, foreground = false)
      }
      val stopPendingIntent = servicePendingIntent(context, 3, ACTION_STOP, foreground = false)

      val collapsedViews = buildRemoteViews(
        context = context,
        layoutResId = R.layout.notification_timer_collapsed,
        taskName = taskName,
        elapsedSeconds = elapsedSeconds,
        isPaused = isPaused,
        togglePendingIntent = togglePendingIntent,
        stopPendingIntent = null,
        formatted = formatted
      )

      val expandedViews = buildRemoteViews(
        context = context,
        layoutResId = R.layout.notification_timer_expanded,
        taskName = taskName,
        elapsedSeconds = elapsedSeconds,
        isPaused = isPaused,
        togglePendingIntent = togglePendingIntent,
        stopPendingIntent = stopPendingIntent,
        formatted = formatted
      )

      val builder = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_timer_notification)
        .setContentTitle(taskName)
        .setContentText(if (isPaused) "$formatted • Paused" else formatted)
        .setTicker("$taskName • $formatted")
        .setContentIntent(openPendingIntent)
        .setStyle(NotificationCompat.DecoratedCustomViewStyle())
        .setCustomContentView(collapsedViews)
        .setCustomBigContentView(expandedViews)
        .setOngoing(!isPaused)
        .setAutoCancel(false)
        .setOnlyAlertOnce(true)
        .setColor(if (isPaused) 0xFFF59E0B.toInt() else 0xFF3B82F6.toInt())
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

      // Use system chronometer when running so Android OS displays live ticking time in header & status bar
      if (!isPaused && baseStartEpoch > 0L) {
        builder.setUsesChronometer(true)
        builder.setWhen(baseStartEpoch)
        builder.setShowWhen(true)
      } else {
        builder.setUsesChronometer(false)
        builder.setShowWhen(false)
      }

      return builder.build()
    }

    fun start(
      context: Context,
      taskName: String,
      baseStartEpoch: Long,
      elapsedSeconds: Long,
      isPaused: Boolean = false
    ) {
      try {
        if (isPaused) {
          showPausedNotification(context, taskName, elapsedSeconds)
          return
        }
        val intent = Intent(context, TimerForegroundService::class.java).apply {
          putExtra(EXTRA_TASK_NAME, taskName)
          putExtra(EXTRA_BASE_START_EPOCH, baseStartEpoch)
          putExtra(EXTRA_ELAPSED_SECONDS, elapsedSeconds)
          putExtra(EXTRA_IS_PAUSED, false)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          try {
            context.startForegroundService(intent)
          } catch (_: Exception) {
            context.startService(intent)
          }
        } else {
          context.startService(intent)
        }
      } catch (_: Exception) {}
    }

    fun showPausedNotification(
      context: Context,
      taskName: String,
      elapsedSeconds: Long
    ) {
      try {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
          action = ACTION_SHOW_PAUSED
          putExtra(EXTRA_TASK_NAME, taskName)
          putExtra(EXTRA_ELAPSED_SECONDS, elapsedSeconds)
        }
        try {
          context.startService(intent)
        } catch (_: Exception) {
          // If service isn't running or background restricted, post dismissible notification directly
          updateNotificationDirect(context, taskName, 0L, elapsedSeconds, isPaused = true)
        }
      } catch (_: Exception) {}
    }

    fun updateNotificationDirect(
      context: Context,
      taskName: String,
      baseStartEpoch: Long,
      elapsedSeconds: Long,
      isPaused: Boolean
    ) {
      try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        createNotificationChannel(context)
        val notif = buildNotification(context, taskName, baseStartEpoch, elapsedSeconds, isPaused)
        manager?.notify(NOTIFICATION_ID, notif)
      } catch (_: Exception) {}
    }

    fun stop(context: Context) {
      try {
        val intent = Intent(context, TimerForegroundService::class.java).apply {
          action = ACTION_STOP_SERVICE
        }
        context.startService(intent)
      } catch (_: Exception) {}
      try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(NOTIFICATION_ID)
      } catch (_: Exception) {}
    }
  }
}

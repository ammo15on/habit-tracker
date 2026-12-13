package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TimerNotificationReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    when (intent?.action) {
      TimerForegroundService.ACTION_PAUSE -> {
        TimerManager.ensureInitialized(context)
        TimerManager.pauseTimer(updateNotification = true)
      }
      TimerForegroundService.ACTION_STOP -> {
        TimerManager.ensureInitialized(context)
        TimerManager.stopTimer()
      }
      TimerForegroundService.ACTION_NOTIFICATION_DISMISSED -> {
        TimerManager.markPausedNotificationDismissed(context)
      }
    }
  }
}

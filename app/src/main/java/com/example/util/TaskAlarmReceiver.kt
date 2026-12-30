package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TaskAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val taskName = intent.getStringExtra("task_name") ?: "Study & Habit Task"
    val taskId = intent.getLongExtra("task_id", 0L)

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val today = DateUtils.today()
        val shouldNotify = if (taskId > 0L) {
          val dao = AppDatabase.getDatabase(context).habitDao()
          val task = dao.getTaskById(taskId)
          if (task == null || task.isDeleted || task.isArchived) {
            AlarmScheduler.cancelTaskReminder(context, taskId)
            false
          } else if (task.targetDate != null && task.targetDate != today) {
            // Single-date task whose target date is not today (e.g. stale previous day)
            if (task.targetDate < today) {
              AlarmScheduler.cancelTaskReminder(context, taskId)
            }
            false
          } else {
            val todayLog = dao.getLog(taskId, today)
            if (todayLog?.isCompleted == true) {
              AlarmScheduler.cancelNotificationOnly(context, taskId)
              false
            } else {
              true
            }
          }
        } else {
          true
        }

        if (shouldNotify) {
          showReminderNotification(context, taskId, taskName)
        }
      } catch (_: Exception) {
        // Best-effort guard: avoid crashing broadcast receiver on DB error
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun showReminderNotification(context: Context, taskId: Long, taskName: String) {
    val notificationManager =
      context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

    val channelId = "habit_task_reminders"
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        channelId,
        "Task Reminders",
        NotificationManager.IMPORTANCE_HIGH
      ).apply {
        description = "Daily study task alerts and habit reminders"
        enableVibration(true)
      }
      notificationManager.createNotificationChannel(channel)
    }

    val openAppIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      taskId.toInt(),
      openAppIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val notification = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(android.R.drawable.ic_dialog_info)
      .setContentTitle("Task Reminder: $taskName")
      .setContentText("Time to focus! Keep your NEET revision and habit streak alive.")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    notificationManager.notify(AlarmScheduler.notificationIdForTask(taskId), notification)
  }
}

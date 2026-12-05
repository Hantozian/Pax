package com.example.paxik.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.paxik.MainActivity
import com.example.paxik.data.TodoTask
import com.example.paxik.data.canScheduleReminder

/** Schedules optional, user-requested reminders without requiring exact-alarm access. */
class TodoReminderScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(task: TodoTask) {
        val dueAt = task.dueAt
        if (!task.reminderEnabled || task.isCompleted || dueAt == null) {
            cancel(task.id)
            return
        }

        // A past deadline means the alarm has already fired (or was missed while
        // notifications were unavailable). Do not erase an existing notification
        // merely because the app process was started again.
        cancelAlarm(task.id)
        if (dueAt <= System.currentTimeMillis()) return

        // Replacing a future reminder also clears a notification left by an older
        // deadline before installing the updated alarm.
        cancelNotification(task.id)
        val pendingIntent = reminderPendingIntent(
            task.id,
            dueAt,
            PendingIntent.FLAG_UPDATE_CURRENT
        ) ?: return
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            dueAt,
            pendingIntent
        )
    }

    fun cancel(taskId: Long) {
        if (taskId <= 0L) return
        cancelAlarm(taskId)
        cancelNotification(taskId)
    }

    private fun cancelAlarm(taskId: Long) {
        reminderPendingIntent(
            taskId = taskId,
            dueAt = null,
            flags = PendingIntent.FLAG_NO_CREATE
        )?.let { pendingIntent ->
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun cancelNotification(taskId: Long) {
        val notificationManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(taskId.toInt())
    }

    private fun reminderPendingIntent(
        taskId: Long,
        dueAt: Long?,
        flags: Int
    ): PendingIntent? {
        val intent = Intent(appContext, TodoReminderReceiver::class.java).apply {
            action = ACTION_TODO_REMINDER
            data = Uri.parse("pax://todo-reminder/$taskId")
            putExtra(EXTRA_TASK_ID, taskId)
            dueAt?.let { putExtra(EXTRA_SCHEDULED_AT, it) }
        }
        val pendingFlags = flags or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(appContext, 0, intent, pendingFlags)
    }

    companion object {
        internal const val ACTION_TODO_REMINDER = "com.example.paxik.action.TODO_REMINDER"
        internal const val ACTION_OPEN_TODO = "com.example.paxik.action.OPEN_TODO"
        internal const val EXTRA_TASK_ID = "todo_task_id"
        internal const val EXTRA_SCHEDULED_AT = "todo_scheduled_at"
        private const val CHANNEL_ID = "todo_reminders"

        fun showNotification(context: Context, task: TodoTask, scheduledAt: Long) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            createNotificationChannel(manager)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_TODO
                data = Uri.parse("pax://todo/${task.id}")
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                task.id.toInt(),
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Pax · Напоминание")
                .setContentText(task.title)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(task.description.ifBlank { "Настало время выполнить задачу." })
                )
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setWhen(scheduledAt)
                .setShowWhen(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            try {
                manager.notify(task.id.toInt(), notification)
            } catch (_: SecurityException) {
                // Notification access may be revoked between the permission check and notify().
            }
        }

        private fun createNotificationChannel(manager: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Напоминания о задачах",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Уведомления о задачах со включённым напоминанием"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}

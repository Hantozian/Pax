package com.example.paxik.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.paxik.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TodoReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val taskId = intent?.getLongExtra(TodoReminderScheduler.EXTRA_TASK_ID, 0L) ?: 0L
        val scheduledAt = intent?.getLongExtra(TodoReminderScheduler.EXTRA_SCHEDULED_AT, 0L) ?: 0L
        if (taskId <= 0L || scheduledAt <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val task = AppDatabase.get(context).todoDao().getById(taskId) ?: return@launch
                // Ignore alarms made obsolete by edits, completion, or deletion.
                if (task.reminderEnabled && !task.isCompleted && task.dueAt == scheduledAt) {
                    TodoReminderScheduler.showNotification(context, task, scheduledAt)
                }
            } catch (error: Exception) {
                Log.w("PaxTodoReminder", "Could not deliver a task reminder", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class TodoBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val scheduler = TodoReminderScheduler(context)
                val tasks = AppDatabase.get(context).todoDao().getPendingReminders()
                tasks.forEach(scheduler::schedule)
            } catch (error: Exception) {
                Log.w("PaxTodoReminder", "Could not restore task reminders", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

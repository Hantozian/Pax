package com.example.paxik.ui_config.notes

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.paxik.data.AppDatabase
import com.example.paxik.data.TodoTask
import com.example.paxik.notifications.TodoReminderScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TodoViewModel(app: Application) : AndroidViewModel(app) {
    private val todoDao = AppDatabase.get(app).todoDao()
    private val reminderScheduler = TodoReminderScheduler(app)
    private val mutationMutex = Mutex()

    val tasks: StateFlow<List<TodoTask>> =
        todoDao.observeAll().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            emptyList()
        )

    init {
        // Recreate pending alarms when the process starts; alarms themselves survive
        // normal process death, while the boot receiver restores them after reboot.
        viewModelScope.launch {
            mutationMutex.withLock {
                todoDao.getPendingReminders().forEach(reminderScheduler::schedule)
            }
        }
    }

    fun saveTask(task: TodoTask) {
        val now = System.currentTimeMillis()
        val safeTask = task.copy(
            title = task.title.trim(),
            description = task.description.trim(),
            reminderEnabled = task.reminderEnabled && !task.isCompleted &&
                task.dueAt?.let { it > now } == true
        )
        if (safeTask.title.isBlank()) return

        viewModelScope.launch {
            mutationMutex.withLock {
                val savedTask = if (safeTask.id == 0L) {
                    val id = todoDao.insert(safeTask)
                    safeTask.copy(id = id)
                } else {
                    val updatedRows = todoDao.update(safeTask)
                    if (updatedRows == 0) return@withLock
                    safeTask
                }
                reminderScheduler.schedule(savedTask)
            }
        }
    }

    fun toggleCompleted(task: TodoTask) {
        viewModelScope.launch {
            mutationMutex.withLock {
                // Read the latest row so rapid checkbox taps cannot toggle a stale snapshot.
                val current = todoDao.getById(task.id) ?: return@withLock
                val updated = current.copy(
                    isCompleted = !current.isCompleted,
                    reminderEnabled = current.reminderEnabled && current.isCompleted
                )
                if (todoDao.update(updated) > 0) {
                    reminderScheduler.schedule(updated)
                }
            }
        }
    }

    fun deleteTask(task: TodoTask) {
        viewModelScope.launch {
            mutationMutex.withLock {
                todoDao.deleteById(task.id)
                reminderScheduler.cancel(task.id)
            }
        }
    }
}

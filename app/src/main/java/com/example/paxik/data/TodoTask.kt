package com.example.paxik.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "todo_tasks",
    indices = [Index(value = ["spaceId"]), Index(value = ["isCompleted"])]
)
data class TodoTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val spaceId: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val dueAt: Long? = null,
    val isCompleted: Boolean = false,
    val reminderEnabled: Boolean = false
)

internal fun TodoTask.canScheduleReminder(now: Long): Boolean =
    reminderEnabled && !isCompleted && dueAt?.let { it > now } == true

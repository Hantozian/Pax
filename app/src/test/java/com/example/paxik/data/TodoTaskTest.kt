package com.example.paxik.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoTaskTest {
    private val now = 1_000_000L

    @Test
    fun reminderCanBeScheduledWhenEnabledAndDueInFuture() {
        val task = TodoTask(
            title = "Сделать",
            spaceId = 1,
            dueAt = now + 60_000,
            reminderEnabled = true
        )

        assertTrue(task.canScheduleReminder(now))
    }

    @Test
    fun reminderIsNotScheduledWhenDisabled() {
        val task = TodoTask(
            title = "Сделать",
            spaceId = 1,
            dueAt = now + 60_000,
            reminderEnabled = false
        )

        assertFalse(task.canScheduleReminder(now))
    }

    @Test
    fun completedTaskDoesNotHavePendingReminder() {
        val task = TodoTask(
            title = "Сделать",
            spaceId = 1,
            dueAt = now + 60_000,
            isCompleted = true,
            reminderEnabled = true
        )

        assertFalse(task.canScheduleReminder(now))
    }

    @Test
    fun reminderWithoutDueDateIsNotScheduled() {
        val task = TodoTask(title = "Сделать", spaceId = 1, reminderEnabled = true)

        assertFalse(task.canScheduleReminder(now))
    }

    @Test
    fun reminderInThePastIsNotScheduled() {
        val task = TodoTask(
            title = "Сделать",
            spaceId = 1,
            dueAt = now - 1,
            reminderEnabled = true
        )

        assertFalse(task.canScheduleReminder(now))
    }
}

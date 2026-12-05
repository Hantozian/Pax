package com.example.paxik.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query(
        "SELECT * FROM todo_tasks " +
            "ORDER BY isCompleted ASC, " +
            "CASE WHEN dueAt IS NULL THEN 1 ELSE 0 END ASC, " +
            "dueAt ASC, createdAt DESC"
    )
    fun observeAll(): Flow<List<TodoTask>>

    @Query("SELECT * FROM todo_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TodoTask?

    @Insert
    suspend fun insert(task: TodoTask): Long

    @Update
    suspend fun update(task: TodoTask): Int

    @Query("DELETE FROM todo_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        "SELECT * FROM todo_tasks " +
            "WHERE reminderEnabled = 1 AND isCompleted = 0 AND dueAt IS NOT NULL"
    )
    suspend fun getPendingReminders(): List<TodoTask>

    @Query("SELECT id FROM todo_tasks WHERE spaceId IN (:spaceIds)")
    suspend fun getTaskIdsInSpaces(spaceIds: List<Long>): List<Long>
}

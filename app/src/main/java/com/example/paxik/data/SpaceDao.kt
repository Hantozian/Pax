package com.example.paxik.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SpaceDao {
    @Query("SELECT * FROM spaces ORDER BY id")
    fun getAll(): Flow<List<Space>>

    @Query("SELECT * FROM spaces ORDER BY id")
    suspend fun getAllOnce(): List<Space>

    @Insert
    suspend fun insert(space: Space): Long

    @Query("UPDATE spaces SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE spaces SET emoji = :emoji WHERE id = :id")
    suspend fun updateEmoji(id: Long, emoji: String)

    @Query("DELETE FROM notes WHERE spaceId IN (:spaceIds)")
    suspend fun deleteNotesInSpaces(spaceIds: List<Long>)

    @Query("DELETE FROM folders WHERE spaceId IN (:spaceIds)")
    suspend fun deleteFoldersInSpaces(spaceIds: List<Long>)

    @Query("DELETE FROM todo_tasks WHERE spaceId IN (:spaceIds)")
    suspend fun deleteTasksInSpaces(spaceIds: List<Long>)

    @Query("DELETE FROM spaces WHERE id IN (:spaceIds)")
    suspend fun deleteSpaces(spaceIds: List<Long>)

    @Transaction
    suspend fun deleteWithContent(spaceIds: List<Long>) {
        if (spaceIds.isEmpty()) return

        // Keep each IN clause below SQLite's bind-parameter limit.
        spaceIds.distinct().chunked(500).forEach { chunk ->
            deleteNotesInSpaces(chunk)
            deleteFoldersInSpaces(chunk)
            deleteTasksInSpaces(chunk)
            deleteSpaces(chunk)
        }
    }
}

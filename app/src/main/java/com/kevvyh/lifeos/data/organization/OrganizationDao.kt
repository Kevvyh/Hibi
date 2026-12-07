package com.kevvyh.lifeos.data.organization

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface OrganizationDao {
    @Query("SELECT * FROM tasks ORDER BY dueDateEpochDay ASC, priority DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_occurrences")
    fun observeTaskOccurrences(): Flow<List<TaskOccurrenceEntity>>

    @Upsert
    suspend fun saveTask(task: TaskEntity)

    @Upsert
    suspend fun saveOccurrence(occurrence: TaskOccurrenceEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("SELECT * FROM events ORDER BY startsAtMillis ASC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Upsert
    suspend fun saveEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)
}

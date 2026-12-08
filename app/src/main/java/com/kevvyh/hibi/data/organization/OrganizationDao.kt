package com.kevvyh.hibi.data.organization

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface OrganizationDao {
    @Query("SELECT * FROM tasks WHERE archived = 0 ORDER BY dueDateEpochDay ASC, priority DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE archived = 1 ORDER BY dueDateEpochDay DESC")
    fun observeArchivedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM task_occurrences")
    fun observeTaskOccurrences(): Flow<List<TaskOccurrenceEntity>>

    @Upsert
    suspend fun saveTask(task: TaskEntity)

    @Upsert
    suspend fun saveOccurrence(occurrence: TaskOccurrenceEntity)

    @Query("UPDATE tasks SET archived = 1 WHERE id = :taskId")
    suspend fun archiveTask(taskId: String)

    @Query("SELECT * FROM events ORDER BY startsAtMillis ASC")
    fun observeEvents(): Flow<List<EventEntity>>

    @Upsert
    suspend fun saveEvent(event: EventEntity)

    @Delete
    suspend fun deleteEvent(event: EventEntity)

    @Query("SELECT * FROM organization_reminders ORDER BY triggerAtMillis ASC")
    fun observeReminders(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM organization_reminders WHERE targetType = :targetType AND targetId = :targetId ORDER BY triggerAtMillis ASC")
    suspend fun getRemindersForTarget(targetType: String, targetId: String): List<ReminderEntity>
    @Query("SELECT * FROM organization_reminders WHERE triggerAtMillis >= :fromMillis ORDER BY triggerAtMillis ASC")
    suspend fun getFutureReminders(fromMillis: Long): List<ReminderEntity>
    @Upsert suspend fun saveReminder(reminder: ReminderEntity)
    @Delete suspend fun deleteReminder(reminder: ReminderEntity)
    @Query("DELETE FROM organization_reminders WHERE targetType = :targetType AND targetId = :targetId")
    suspend fun deleteRemindersForTarget(targetType: String, targetId: String)
    @Query("SELECT title FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskTitle(taskId: String): String?
    @Query("SELECT title FROM events WHERE id = :eventId LIMIT 1")
    suspend fun getEventTitle(eventId: String): String?
    @Query("SELECT * FROM tasks")
    suspend fun getAllTasks(): List<TaskEntity>
    @Query("SELECT * FROM events")
    suspend fun getAllEvents(): List<EventEntity>
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTask(taskId: String): TaskEntity?
    @Query("SELECT * FROM events WHERE id = :eventId LIMIT 1")
    suspend fun getEvent(eventId: String): EventEntity?
    @Query("SELECT * FROM organization_reminders WHERE id = :reminderId LIMIT 1")
    suspend fun getReminder(reminderId: String): ReminderEntity?
    @Query("SELECT * FROM organization_reminders")
    suspend fun getAllReminders(): List<ReminderEntity>
    @Query("SELECT completed FROM task_occurrences WHERE taskId = :taskId AND occurrenceDateEpochDay = :day LIMIT 1")
    suspend fun isOccurrenceCompleted(taskId: String, day: Long): Boolean?
}

package com.kevvyh.hibi.data.organization

import androidx.room.withTransaction
import com.kevvyh.hibi.data.HibiDatabase
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.ZoneId

class OrganizationRepository(private val dao: OrganizationDao, private val database: HibiDatabase) {
    val tasks: Flow<List<TaskEntity>> = dao.observeTasks()
    val archivedTasks: Flow<List<TaskEntity>> = dao.observeArchivedTasks()
    val taskOccurrences: Flow<List<TaskOccurrenceEntity>> = dao.observeTaskOccurrences()
    val events: Flow<List<EventEntity>> = dao.observeEvents()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()

    suspend fun saveTask(task: TaskEntity): List<ReminderEntity> = database.withTransaction {
        dao.saveTask(task)
        val triggerAt = OrganizationRules.dueDateTime(task, ZoneId.systemDefault()).toInstant().toEpochMilli()
        updateLinkedReminders("TASK", task.id, triggerAt)
    }

    suspend fun setOccurrence(occurrence: TaskOccurrenceEntity) = dao.saveOccurrence(occurrence)

    suspend fun archiveTask(task: TaskEntity): List<ReminderEntity> = database.withTransaction {
        val linked = dao.getRemindersForTarget("TASK", task.id)
        dao.deleteRemindersForTarget("TASK", task.id)
        dao.archiveTask(task.id)
        linked
    }

    suspend fun saveEvent(event: EventEntity): List<ReminderEntity> = database.withTransaction {
        dao.saveEvent(event)
        updateLinkedReminders("EVENT", event.id, event.startsAtMillis)
    }

    suspend fun deleteEvent(event: EventEntity): List<ReminderEntity> = database.withTransaction {
        val linked = dao.getRemindersForTarget("EVENT", event.id)
        dao.deleteRemindersForTarget("EVENT", event.id)
        dao.deleteEvent(event)
        linked
    }

    suspend fun remindersForTarget(type: String, id: String): List<ReminderEntity> = dao.getRemindersForTarget(type, id)

    suspend fun saveReminder(reminder: ReminderEntity) = dao.saveReminder(reminder)
    suspend fun deleteReminder(reminder: ReminderEntity) = dao.deleteReminder(reminder)

    suspend fun activityTitle(type: String, id: String): String? =
        if (type == "TASK") dao.getTaskTitle(id) else dao.getEventTitle(id)

    suspend fun saveTaskReminder(task: TaskEntity, reminder: ReminderEntity): ReminderEntity {
        val trigger = OrganizationRules.dueDateTime(task, ZoneId.systemDefault()).toInstant().toEpochMilli()
        val linked = reminder.copy(
            targetType = "TASK",
            targetId = task.id,
            offsetMinutes = OrganizationRules.reminderOffsetMinutes(trigger, reminder.triggerAtMillis)
        )
        dao.saveReminder(linked)
        return linked
    }

    suspend fun saveEventReminder(event: EventEntity, reminder: ReminderEntity): ReminderEntity {
        val linked = reminder.copy(
            targetType = "EVENT",
            targetId = event.id,
            offsetMinutes = OrganizationRules.reminderOffsetMinutes(event.startsAtMillis, reminder.triggerAtMillis)
        )
        dao.saveReminder(linked)
        return linked
    }

    suspend fun remindersForBoot(): List<Pair<ReminderEntity, String>> =
        dao.getFutureReminders(System.currentTimeMillis()).mapNotNull { reminder ->
            activityTitle(reminder.targetType, reminder.targetId)?.let { reminder to it }
        }

    private suspend fun updateLinkedReminders(type: String, id: String, activityAtMillis: Long): List<ReminderEntity> =
        dao.getRemindersForTarget(type, id).map { reminder ->
            reminder.copy(triggerAtMillis = OrganizationRules.reminderTimeForUpdatedActivity(activityAtMillis, reminder.offsetMinutes))
                .also { dao.saveReminder(it) }
        }
}

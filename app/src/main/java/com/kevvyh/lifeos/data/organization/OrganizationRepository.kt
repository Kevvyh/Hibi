package com.kevvyh.lifeos.data.organization

class OrganizationRepository(private val dao: OrganizationDao) {
    val tasks = dao.observeTasks()
    val taskOccurrences = dao.observeTaskOccurrences()
    val events = dao.observeEvents()

    suspend fun saveTask(task: TaskEntity) = dao.saveTask(task)
    suspend fun saveOccurrence(occurrence: TaskOccurrenceEntity) = dao.saveOccurrence(occurrence)
    suspend fun deleteTask(task: TaskEntity) = dao.deleteTask(task)
    suspend fun saveEvent(event: EventEntity) = dao.saveEvent(event)
    suspend fun deleteEvent(event: EventEntity) = dao.deleteEvent(event)
}

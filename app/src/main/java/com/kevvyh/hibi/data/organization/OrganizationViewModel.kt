package com.kevvyh.hibi.data.organization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OrganizationViewModel(
    private val repository: OrganizationRepository,
    private val reminderScheduler: OrganizationReminderScheduler
) : ViewModel() {
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val archivedTasks = repository.archivedTasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val taskOccurrences = repository.taskOccurrences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val events = repository.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val reminders = repository.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveTask(task: TaskEntity) = viewModelScope.launch {
        repository.saveTask(task).forEach { reminderScheduler.schedule(it, task.title, task.repeatWeekly) }
    }
    fun setOccurrence(occurrence: TaskOccurrenceEntity) = viewModelScope.launch { repository.setOccurrence(occurrence) }
    fun deleteTask(task: TaskEntity) = viewModelScope.launch { repository.archiveTask(task).forEach(reminderScheduler::cancel) }
    fun saveEvent(event: EventEntity) = viewModelScope.launch {
        repository.saveEvent(event).forEach { reminderScheduler.schedule(it, event.title, event.repeatWeekly) }
    }
    fun deleteEvent(event: EventEntity) = viewModelScope.launch { repository.deleteEvent(event).forEach(reminderScheduler::cancel) }
    fun saveTaskReminder(task: TaskEntity, reminder: ReminderEntity) = viewModelScope.launch {
        val saved = repository.saveTaskReminder(task, reminder)
        reminderScheduler.schedule(saved, task.title, task.repeatWeekly)
    }
    fun saveEventReminder(event: EventEntity, reminder: ReminderEntity) = viewModelScope.launch {
        val saved = repository.saveEventReminder(event, reminder)
        reminderScheduler.schedule(saved, event.title, event.repeatWeekly)
    }
    fun deleteReminder(reminder: ReminderEntity) = viewModelScope.launch {
        repository.deleteReminder(reminder)
        reminderScheduler.cancel(reminder)
    }

    class Factory(private val repository: OrganizationRepository, private val reminderScheduler: OrganizationReminderScheduler) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(OrganizationViewModel::class.java)) return OrganizationViewModel(repository, reminderScheduler) as T
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

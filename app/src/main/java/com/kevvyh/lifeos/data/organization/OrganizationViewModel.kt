package com.kevvyh.lifeos.data.organization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OrganizationViewModel(private val repository: OrganizationRepository) : ViewModel() {
    val tasks = repository.tasks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val taskOccurrences = repository.taskOccurrences.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val events = repository.events.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveTask(task: TaskEntity) = viewModelScope.launch { repository.saveTask(task) }
    fun setOccurrence(occurrence: TaskOccurrenceEntity) = viewModelScope.launch { repository.saveOccurrence(occurrence) }
    fun deleteTask(task: TaskEntity) = viewModelScope.launch { repository.deleteTask(task) }
    fun saveEvent(event: EventEntity) = viewModelScope.launch { repository.saveEvent(event) }
    fun deleteEvent(event: EventEntity) = viewModelScope.launch { repository.deleteEvent(event) }

    class Factory(private val repository: OrganizationRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(OrganizationViewModel::class.java)) return OrganizationViewModel(repository) as T
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

package com.kevvyh.lifeos.data.university

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UniversityViewModel(private val repository: UniversityRepository) : ViewModel() {
    val subjects = repository.observeSubjects().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch { repository.saveSubject(subject) }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.observeComponents(subject.id).first().forEach { repository.deleteComponentTree(it.id) }
            repository.deleteSubject(subject)
        }
    }

    fun observeComponents(subjectId: String) = repository.observeComponents(subjectId)

    fun observeAttempts(componentIds: List<String>) = repository.observeAttempts(componentIds)

    fun saveComponent(component: AssessmentComponent) {
        viewModelScope.launch { repository.saveComponent(component) }
    }

    fun saveAttempt(attempt: GradeAttempt) {
        viewModelScope.launch { repository.saveAttempt(attempt) }
    }

    fun deleteAttempt(attempt: GradeAttempt) {
        viewModelScope.launch { repository.deleteAttempt(attempt) }
    }

    fun deleteComponent(componentId: String) {
        viewModelScope.launch { repository.deleteComponentTree(componentId) }
    }

    class Factory(private val repository: UniversityRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(UniversityViewModel::class.java)) {
                return UniversityViewModel(repository) as T
            }
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

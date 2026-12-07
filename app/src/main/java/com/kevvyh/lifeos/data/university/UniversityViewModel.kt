package com.kevvyh.lifeos.data.university

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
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
        viewModelScope.launch { repository.deleteSubject(subject) }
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

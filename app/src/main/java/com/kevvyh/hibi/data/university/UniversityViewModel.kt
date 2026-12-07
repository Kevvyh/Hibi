package com.kevvyh.hibi.data.university

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UniversityViewModel(private val repository: UniversityRepository) : ViewModel() {
    val semesters = repository.observeSemesters().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val currentSemester = repository.observeCurrentSemester().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val subjects = repository.observeSubjects().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )
    val allComponents = repository.observeAllComponents().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun subjectsForSemester(semesterId: String) = repository.observeSubjects(semesterId)
    fun scalesForSubject(subjectId: String) = repository.observeGradeScales(subjectId)

    fun saveSemester(semester: SemesterEntity, makeCurrent: Boolean = true) {
        viewModelScope.launch { repository.saveSemester(semester, makeCurrent) }
    }

    fun selectSemester(semesterId: String) {
        viewModelScope.launch { repository.setCurrentSemester(semesterId) }
    }

    fun deleteSemester(semesterId: String, nextSemesterId: String?, onResult: (Boolean) -> Unit) {
        viewModelScope.launch { onResult(repository.deleteSemesterIfEmpty(semesterId, nextSemesterId)) }
    }

    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch { repository.saveSubject(subject) }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.observeComponents(subject.id).first().forEach { repository.deleteComponent(it) }
            repository.deleteSubject(subject)
        }
    }

    fun observeComponents(subjectId: String) = repository.observeComponents(subjectId)

    fun saveComponent(component: AssessmentComponent) {
        viewModelScope.launch { repository.saveComponent(component) }
    }

    fun deleteComponent(component: AssessmentComponent) {
        viewModelScope.launch { repository.deleteComponent(component) }
    }

    fun saveGradeScale(scale: GradeScaleEntity) {
        viewModelScope.launch { repository.saveGradeScale(scale) }
    }

    fun deleteGradeScale(scale: GradeScaleEntity) {
        viewModelScope.launch { repository.deleteGradeScale(scale) }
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

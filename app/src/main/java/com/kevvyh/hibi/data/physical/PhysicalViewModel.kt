package com.kevvyh.hibi.data.physical

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PhysicalViewModel(private val repository: PhysicalRepository) : ViewModel() {
    val profile = repository.profile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val routines = repository.routines.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val routineExercises = repository.routineExercises.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val sessions = repository.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val exerciseResults = repository.exerciseResults.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val measurements = repository.measurements.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveRoutine(routine: WorkoutRoutineEntity, exercises: List<RoutineExerciseEntity>) =
        viewModelScope.launch { repository.saveRoutine(routine, exercises) }
    fun deleteRoutine(routine: WorkoutRoutineEntity) = viewModelScope.launch { repository.deleteRoutine(routine) }
    fun saveSession(session: WorkoutSessionEntity, results: List<ExerciseResultEntity>) =
        viewModelScope.launch { repository.saveSession(session, results) }
    fun deleteSession(session: WorkoutSessionEntity) = viewModelScope.launch { repository.deleteSession(session) }
    fun saveMeasurement(measurement: BodyMeasurementEntity) = viewModelScope.launch { repository.saveMeasurement(measurement) }
    fun saveProfile(profile: PhysicalProfileEntity) = viewModelScope.launch { repository.saveProfile(profile) }
    fun deleteMeasurement(measurement: BodyMeasurementEntity) = viewModelScope.launch { repository.deleteMeasurement(measurement) }

    class Factory(private val repository: PhysicalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PhysicalViewModel::class.java)) return PhysicalViewModel(repository) as T
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}


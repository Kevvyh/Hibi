package com.kevvyh.hibi.data.physical

import androidx.room.withTransaction
import com.kevvyh.hibi.data.HibiDatabase
import kotlinx.coroutines.flow.Flow

class PhysicalRepository(private val dao: PhysicalDao, private val database: HibiDatabase) {
    val profile: Flow<PhysicalProfileEntity?> = dao.observeProfile()
    val routines: Flow<List<WorkoutRoutineEntity>> = dao.observeRoutines()
    val routineExercises: Flow<List<RoutineExerciseEntity>> = dao.observeRoutineExercises()
    val sessions: Flow<List<WorkoutSessionEntity>> = dao.observeSessions()
    val exerciseResults: Flow<List<ExerciseResultEntity>> = dao.observeExerciseResults()
    val measurements: Flow<List<BodyMeasurementEntity>> = dao.observeMeasurements()

    suspend fun saveRoutine(routine: WorkoutRoutineEntity, exercises: List<RoutineExerciseEntity>) {
        database.withTransaction {
            dao.saveRoutine(routine)
            dao.deleteRoutineExercises(routine.id)
            exercises.forEach { dao.saveRoutineExercise(it) }
        }
    }

    suspend fun deleteRoutine(routine: WorkoutRoutineEntity) {
        database.withTransaction {
            dao.deleteRoutineExercises(routine.id)
            dao.deleteRoutine(routine)
        }
    }

    suspend fun saveSession(session: WorkoutSessionEntity, results: List<ExerciseResultEntity>) {
        database.withTransaction {
            dao.saveSession(session)
            dao.deleteExerciseResults(session.id)
            results.forEach { dao.saveExerciseResult(it) }
        }
    }

    suspend fun deleteSession(session: WorkoutSessionEntity) {
        database.withTransaction {
            dao.deleteExerciseResults(session.id)
            dao.deleteSession(session)
        }
    }

    suspend fun saveMeasurement(measurement: BodyMeasurementEntity) = dao.saveMeasurement(measurement)
    suspend fun saveProfile(profile: PhysicalProfileEntity) = dao.saveProfile(profile)
    suspend fun deleteMeasurement(measurement: BodyMeasurementEntity) = dao.deleteMeasurement(measurement)
}


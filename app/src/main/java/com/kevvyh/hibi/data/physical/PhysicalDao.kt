package com.kevvyh.hibi.data.physical

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PhysicalDao {
    @Query("SELECT * FROM physical_profile LIMIT 1")
    fun observeProfile(): Flow<PhysicalProfileEntity?>
    @Upsert suspend fun saveProfile(profile: PhysicalProfileEntity)

    @Query("SELECT * FROM workout_routines WHERE active = 1 ORDER BY createdAtMillis ASC")
    fun observeRoutines(): Flow<List<WorkoutRoutineEntity>>

    @Query("SELECT * FROM routine_exercises ORDER BY position ASC")
    fun observeRoutineExercises(): Flow<List<RoutineExerciseEntity>>

    @Upsert suspend fun saveRoutine(routine: WorkoutRoutineEntity)
    @Upsert suspend fun saveRoutineExercise(exercise: RoutineExerciseEntity)
    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteRoutineExercises(routineId: String)
    @Query("DELETE FROM routine_exercises WHERE id = :exerciseId")
    suspend fun deleteRoutineExercise(exerciseId: String)
    @Delete suspend fun deleteRoutine(routine: WorkoutRoutineEntity)

    @Query("SELECT * FROM workout_sessions ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM exercise_results ORDER BY exerciseName COLLATE NOCASE ASC")
    fun observeExerciseResults(): Flow<List<ExerciseResultEntity>>

    @Upsert suspend fun saveSession(session: WorkoutSessionEntity)
    @Upsert suspend fun saveExerciseResult(result: ExerciseResultEntity)
    @Query("DELETE FROM exercise_results WHERE sessionId = :sessionId")
    suspend fun deleteExerciseResults(sessionId: String)
    @Delete suspend fun deleteSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM body_measurements ORDER BY dateEpochDay DESC")
    fun observeMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Upsert suspend fun saveMeasurement(measurement: BodyMeasurementEntity)
    @Delete suspend fun deleteMeasurement(measurement: BodyMeasurementEntity)
}


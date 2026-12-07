package com.kevvyh.hibi.data.physical

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workout_routines", indices = [Index("active")])
data class WorkoutRoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    /** ISO weekdays: Monday=1 through Sunday=7. */
    val weekdaysCsv: String,
    val active: Boolean = true,
    val createdAtMillis: Long
)

@Entity(tableName = "routine_exercises", indices = [Index(value = ["routineId", "position"])])
data class RoutineExerciseEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val name: String,
    val position: Int,
    val targetSets: Int = 3,
    val targetRepetitions: Int = 10,
    val targetWeightKg: Double? = null
)

@Entity(tableName = "physical_profile")
data class PhysicalProfileEntity(
    @PrimaryKey val id: String = "local",
    val heightCm: Double,
    val updatedAtMillis: Long
)

@Entity(tableName = "workout_sessions", indices = [Index("routineId"), Index("dateEpochDay")])
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val routineId: String?,
    val routineName: String,
    val dateEpochDay: Long,
    /** COMPLETED or SKIPPED. */
    val state: String,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "exercise_results", indices = [Index("sessionId")])
data class ExerciseResultEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val exerciseName: String,
    val sets: Int,
    val repetitions: Int,
    val weightKg: Double?
)

@Entity(tableName = "body_measurements", indices = [Index("dateEpochDay")])
data class BodyMeasurementEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    val weightKg: Double?,
    val waistCm: Double?,
    val hipCm: Double?,
    val chestCm: Double?,
    val note: String = ""
)

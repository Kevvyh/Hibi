package com.kevvyh.lifeos.data.university

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UniversityDao {
    @Query("SELECT * FROM subjects ORDER BY semesterLabel DESC, name COLLATE NOCASE ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Upsert
    suspend fun upsertSubject(subject: SubjectEntity)

    @Delete
    suspend fun deleteSubject(subject: SubjectEntity)

    @Query("SELECT * FROM assessment_components WHERE subjectId = :subjectId ORDER BY createdAtMillis ASC")
    fun observeComponents(subjectId: String): Flow<List<AssessmentComponent>>

    @Upsert
    suspend fun upsertComponent(component: AssessmentComponent)

    @Query("SELECT * FROM grade_attempts WHERE componentId IN (:componentIds) ORDER BY recordedAtMillis DESC")
    fun observeAttempts(componentIds: List<String>): Flow<List<GradeAttempt>>

    @Query("SELECT * FROM grade_attempts WHERE componentId = :componentId")
    suspend fun getAttempts(componentId: String): List<GradeAttempt>

    @Query("UPDATE grade_attempts SET selectedAsCurrent = 0 WHERE componentId = :componentId")
    suspend fun clearCurrentAttempt(componentId: String)

    @Upsert
    suspend fun upsertAttempt(attempt: GradeAttempt)

    @Delete
    suspend fun deleteAttempt(attempt: GradeAttempt)

    @Query("DELETE FROM grade_attempts WHERE componentId IN (:componentIds)")
    suspend fun deleteAttemptsForComponents(componentIds: List<String>)

    @Query("DELETE FROM assessment_components WHERE id IN (:componentIds)")
    suspend fun deleteComponents(componentIds: List<String>)

    @Query("SELECT id FROM assessment_components WHERE parentId = :parentId")
    suspend fun getChildIds(parentId: String): List<String>
}

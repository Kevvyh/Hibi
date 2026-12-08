package com.kevvyh.hibi.data.university

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface UniversityDao {
    @Query("SELECT * FROM semesters ORDER BY createdAtMillis DESC")
    fun observeSemesters(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters WHERE isCurrent = 1 LIMIT 1")
    fun observeCurrentSemester(): Flow<SemesterEntity?>

    @Upsert
    suspend fun saveSemester(semester: SemesterEntity)

    @Query("UPDATE semesters SET isCurrent = 0")
    suspend fun clearCurrentSemester()

    @Query("UPDATE semesters SET isCurrent = 1 WHERE id = :semesterId")
    suspend fun setCurrentSemester(semesterId: String)

    @Query("SELECT COUNT(*) FROM subjects WHERE semesterId = :semesterId")
    suspend fun countCoursesForSemester(semesterId: String): Int

    @Query("DELETE FROM semesters WHERE id = :semesterId")
    suspend fun deleteSemester(semesterId: String)

    @Query("SELECT * FROM subjects ORDER BY semesterLabel DESC, name COLLATE NOCASE ASC")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE semesterId = :semesterId ORDER BY name COLLATE NOCASE ASC")
    fun observeSubjects(semesterId: String): Flow<List<SubjectEntity>>

    @Upsert
    suspend fun upsertSubject(subject: SubjectEntity)

    @Delete
    suspend fun deleteSubject(subject: SubjectEntity)

    @Query("SELECT * FROM assessment_components WHERE subjectId = :subjectId ORDER BY createdAtMillis ASC")
    fun observeComponents(subjectId: String): Flow<List<AssessmentComponent>>

    @Query("SELECT * FROM assessment_components")
    fun observeAllComponents(): Flow<List<AssessmentComponent>>

    @Upsert
    suspend fun upsertComponent(component: AssessmentComponent)

    @Delete
    suspend fun deleteComponent(component: AssessmentComponent)

    @Query("SELECT * FROM grade_scales WHERE subjectId = :subjectId ORDER BY name COLLATE NOCASE ASC")
    fun observeGradeScales(subjectId: String): Flow<List<GradeScaleEntity>>

    @Upsert
    suspend fun saveGradeScale(scale: GradeScaleEntity)

    @Delete
    suspend fun deleteGradeScale(scale: GradeScaleEntity)

    @Query("DELETE FROM assessment_components WHERE subjectId = :subjectId")
    suspend fun deleteComponentsForSubject(subjectId: String)

    @Query("DELETE FROM grade_scales WHERE subjectId = :subjectId")
    suspend fun deleteGradeScalesForSubject(subjectId: String)
}

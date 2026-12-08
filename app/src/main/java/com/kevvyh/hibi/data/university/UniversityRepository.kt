package com.kevvyh.hibi.data.university

import androidx.room.withTransaction
import com.kevvyh.hibi.data.HibiDatabase
import kotlinx.coroutines.flow.Flow

class UniversityRepository(private val dao: UniversityDao, private val database: HibiDatabase) {
    fun observeSubjects(): Flow<List<SubjectEntity>> = dao.observeSubjects()
    fun observeSemesters(): Flow<List<SemesterEntity>> = dao.observeSemesters()
    fun observeCurrentSemester(): Flow<SemesterEntity?> = dao.observeCurrentSemester()
    fun observeSubjects(semesterId: String): Flow<List<SubjectEntity>> = dao.observeSubjects(semesterId)
    fun observeAllComponents(): Flow<List<AssessmentComponent>> = dao.observeAllComponents()
    fun observeGradeScales(subjectId: String): Flow<List<GradeScaleEntity>> = dao.observeGradeScales(subjectId)

    suspend fun saveSemester(semester: SemesterEntity, makeCurrent: Boolean) {
        dao.saveSemester(semester.copy(isCurrent = false))
        if (makeCurrent) {
            dao.clearCurrentSemester()
            dao.setCurrentSemester(semester.id)
        }
    }

    suspend fun setCurrentSemester(semesterId: String) {
        dao.clearCurrentSemester()
        dao.setCurrentSemester(semesterId)
    }

    suspend fun deleteSemesterIfEmpty(semesterId: String, nextSemesterId: String?): Boolean = database.withTransaction {
        if (dao.countCoursesForSemester(semesterId) != 0) return@withTransaction false
        else {
            dao.deleteSemester(semesterId)
            dao.clearCurrentSemester()
            if (nextSemesterId != null) dao.setCurrentSemester(nextSemesterId)
            true
        }
    }

    suspend fun saveSubject(subject: SubjectEntity) = dao.upsertSubject(subject)

    /** Atómico: o se borra la asignatura con sus evaluaciones y escalas, o no se borra nada. */
    suspend fun deleteSubject(subject: SubjectEntity) = database.withTransaction {
        dao.deleteComponentsForSubject(subject.id)
        dao.deleteGradeScalesForSubject(subject.id)
        dao.deleteSubject(subject)
    }

    fun observeComponents(subjectId: String): Flow<List<AssessmentComponent>> = dao.observeComponents(subjectId)

    suspend fun saveComponent(component: AssessmentComponent) = dao.upsertComponent(component)

    suspend fun deleteComponent(component: AssessmentComponent) = dao.deleteComponent(component)
    suspend fun saveGradeScale(scale: GradeScaleEntity) = dao.saveGradeScale(scale)
    suspend fun deleteGradeScale(scale: GradeScaleEntity) = dao.deleteGradeScale(scale)
}

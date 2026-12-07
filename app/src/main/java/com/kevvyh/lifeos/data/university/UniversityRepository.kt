package com.kevvyh.lifeos.data.university

import kotlinx.coroutines.flow.Flow

class UniversityRepository(private val dao: UniversityDao) {
    fun observeSubjects(): Flow<List<SubjectEntity>> = dao.observeSubjects()

    suspend fun saveSubject(subject: SubjectEntity) = dao.upsertSubject(subject)

    suspend fun deleteSubject(subject: SubjectEntity) = dao.deleteSubject(subject)

    fun observeComponents(subjectId: String): Flow<List<AssessmentComponent>> = dao.observeComponents(subjectId)

    suspend fun saveComponent(component: AssessmentComponent) = dao.upsertComponent(component)

    suspend fun deleteComponent(component: AssessmentComponent) = dao.deleteComponent(component)
}

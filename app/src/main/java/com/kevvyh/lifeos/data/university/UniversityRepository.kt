package com.kevvyh.lifeos.data.university

import kotlinx.coroutines.flow.Flow

class UniversityRepository(private val dao: UniversityDao) {
    fun observeSubjects(): Flow<List<SubjectEntity>> = dao.observeSubjects()

    suspend fun saveSubject(subject: SubjectEntity) = dao.upsertSubject(subject)

    suspend fun deleteSubject(subject: SubjectEntity) = dao.deleteSubject(subject)
}

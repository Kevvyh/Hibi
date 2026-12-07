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
}

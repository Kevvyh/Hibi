package com.kevvyh.hibi.data.university

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "assessment_components", indices = [Index("subjectId")])
data class AssessmentComponent(
    @PrimaryKey val id: String,
    val subjectId: String,
    val name: String,
    val weightPercent: Double,
    val grade: Double?,
    val isApprovalExam: Boolean,
    val createdAtMillis: Long,
    val evaluationDateEpochDay: Long? = null
)

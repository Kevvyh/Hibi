package com.kevvyh.lifeos.data.university

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "assessment_components", indices = [Index("subjectId"), Index("parentId")])
data class AssessmentComponent(
    @PrimaryKey val id: String,
    val subjectId: String,
    val parentId: String?,
    val name: String,
    val weightPercent: Double,
    val isGroup: Boolean,
    val createdAtMillis: Long
)

@Entity(tableName = "grade_attempts", indices = [Index("componentId")])
data class GradeAttempt(
    @PrimaryKey val id: String,
    val componentId: String,
    val grade: Double,
    val recordedAtMillis: Long,
    val note: String = "",
    val selectedAsCurrent: Boolean = false
)

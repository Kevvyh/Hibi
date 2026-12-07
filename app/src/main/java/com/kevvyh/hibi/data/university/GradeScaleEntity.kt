package com.kevvyh.hibi.data.university

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "grade_scales", indices = [Index("subjectId")])
data class GradeScaleEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val name: String,
    val totalScore: Double,
    val minimumGrade: Double,
    val maximumGrade: Double,
    val passingGrade: Double,
    val exigencyPercent: Double,
    val increment: Double,
    val formula: String
)

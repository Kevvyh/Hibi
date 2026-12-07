package com.kevvyh.lifeos.data.university

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val semesterLabel: String,
    val passingGrade: Double,
    val exemptionGrade: Double,
    val attendanceRequiredPercent: Double?,
    val attendanceCurrentPercent: Double?,
    val decimalPlaces: Int,
    val roundingMode: String,
    val createdAtMillis: Long
)

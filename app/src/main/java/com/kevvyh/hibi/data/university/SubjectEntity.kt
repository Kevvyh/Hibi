package com.kevvyh.hibi.data.university

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects", indices = [Index("semesterId")])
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
    val createdAtMillis: Long,
    val semesterId: String? = null,
    val credits: Double? = null,
    @ColumnInfo(defaultValue = "0") val updatedAtMillis: Long = 0L
)

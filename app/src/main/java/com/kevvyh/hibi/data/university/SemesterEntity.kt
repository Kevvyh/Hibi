package com.kevvyh.hibi.data.university

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey val id: String,
    val name: String,
    val isCurrent: Boolean,
    val createdAtMillis: Long
)

package com.kevvyh.lifeos.data.organization

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tasks", indices = [Index("dueDateEpochDay")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val dueDateEpochDay: Long,
    val priority: Int,
    val repeatWeekly: Boolean,
    val createdAtMillis: Long
)

@Entity(
    tableName = "task_occurrences",
    primaryKeys = ["taskId", "occurrenceDateEpochDay"],
    foreignKeys = [ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId")]
)
data class TaskOccurrenceEntity(
    val taskId: String,
    val occurrenceDateEpochDay: Long,
    val completed: Boolean
)

@Entity(tableName = "events", indices = [Index("startsAtMillis")])
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val location: String,
    val startsAtMillis: Long,
    val repeatWeekly: Boolean,
    val createdAtMillis: Long
)

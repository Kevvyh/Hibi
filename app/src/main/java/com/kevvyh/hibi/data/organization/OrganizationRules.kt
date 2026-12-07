package com.kevvyh.hibi.data.organization

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class TaskOccurrenceRow(val task: TaskEntity, val date: LocalDate, val completed: Boolean)
data class TaskSummaryCounts(val pending: Int, val completed: Int, val overdue: Int)
data class DayIndicators(val tasks: Int = 0, val events: Int = 0)

object OrganizationRules {
    fun overdueOccurrences(
        tasks: List<TaskEntity>,
        occurrences: List<TaskOccurrenceEntity>,
        today: LocalDate
    ): List<TaskOccurrenceRow> {
        val completionByDate = occurrences.associate { (it.taskId to it.occurrenceDateEpochDay) to it.completed }
        return buildList {
            tasks.forEach { task ->
                var date = LocalDate.ofEpochDay(task.dueDateEpochDay)
                while (date.isBefore(today)) {
                    if (completionByDate[task.id to date.toEpochDay()] != true) add(TaskOccurrenceRow(task, date, false))
                    if (!task.repeatWeekly) break
                    date = date.plusWeeks(1)
                }
            }
        }.sortedWith(compareBy<TaskOccurrenceRow> { it.date }.thenByDescending { it.task.priority })
    }

    fun taskOccurrences(
        tasks: List<TaskEntity>,
        occurrences: List<TaskOccurrenceEntity>,
        from: LocalDate,
        through: LocalDate
    ): List<TaskOccurrenceRow> {
        if (through.isBefore(from)) return emptyList()
        val completionByDate = occurrences.associate { (it.taskId to it.occurrenceDateEpochDay) to it.completed }
        return buildList {
            tasks.forEach { task ->
                val original = LocalDate.ofEpochDay(task.dueDateEpochDay)
                var date = original
                if (task.repeatWeekly && date.isBefore(from)) {
                    val weeks = (Duration.between(date.atStartOfDay(), from.atStartOfDay()).toDays() + 6) / 7
                    date = date.plusWeeks(weeks)
                }
                while (!date.isAfter(through)) {
                    if (!date.isBefore(from)) add(TaskOccurrenceRow(task, date, completionByDate[task.id to date.toEpochDay()] == true))
                    if (!task.repeatWeekly) break
                    date = date.plusWeeks(1)
                }
            }
        }.sortedWith(compareBy<TaskOccurrenceRow> { it.date }.thenByDescending { it.task.priority })
    }

    fun eventOccurrences(event: EventEntity, from: LocalDate, through: LocalDate, zone: ZoneId): List<ZonedDateTime> {
        if (through.isBefore(from)) return emptyList()
        val original = Instant.ofEpochMilli(event.startsAtMillis).atZone(zone)
        var occurrence = original
        if (event.repeatWeekly && occurrence.toLocalDate().isBefore(from)) {
            val days = Duration.between(occurrence.toLocalDate().atStartOfDay(), from.atStartOfDay()).toDays()
            occurrence = occurrence.plusWeeks((days + 6) / 7)
        }
        return buildList {
            while (!occurrence.toLocalDate().isAfter(through)) {
                if (!occurrence.toLocalDate().isBefore(from)) add(occurrence)
                if (!event.repeatWeekly) break
                occurrence = occurrence.plusWeeks(1)
            }
        }
    }

    fun summaryCounts(tasks: List<TaskEntity>, occurrences: List<TaskOccurrenceEntity>, today: LocalDate): TaskSummaryCounts {
        val completionByDate = occurrences.associate { (it.taskId to it.occurrenceDateEpochDay) to it.completed }
        var pending = 0
        var overdue = 0
        tasks.forEach { task ->
            val original = LocalDate.ofEpochDay(task.dueDateEpochDay)
            if (task.repeatWeekly) {
                var current = original
                if (current.isBefore(today)) {
                    val weeks = (Duration.between(current.atStartOfDay(), today.atStartOfDay()).toDays()) / 7
                    current = current.plusWeeks(weeks)
                    if (current.isAfter(today)) current = current.minusWeeks(1)
                }
                val completed = completionByDate[task.id to current.toEpochDay()] == true
                if (!completed) pending++
                if (!completed && current.isBefore(today)) overdue++
            } else {
                val completed = completionByDate[task.id to original.toEpochDay()] == true
                if (completed) Unit else {
                    pending++
                    if (original.isBefore(today)) overdue++
                }
            }
        }
        return TaskSummaryCounts(pending, occurrences.count { it.completed }, overdue)
    }

    fun dueDateTime(task: TaskEntity, zone: ZoneId): ZonedDateTime {
        val minutes = task.dueTimeMinutes ?: (9 * 60)
        return LocalDate.ofEpochDay(task.dueDateEpochDay)
            .atTime(LocalTime.of(minutes / 60, minutes % 60))
            .atZone(zone)
    }

    fun reminderOffsetMinutes(activityAtMillis: Long, reminderAtMillis: Long): Long =
        Duration.between(Instant.ofEpochMilli(reminderAtMillis), Instant.ofEpochMilli(activityAtMillis)).toMinutes()

    fun reminderTimeForUpdatedActivity(activityAtMillis: Long, offsetMinutes: Long): Long =
        Instant.ofEpochMilli(activityAtMillis).minus(Duration.ofMinutes(offsetMinutes)).toEpochMilli()

    fun weekdayIndex(date: LocalDate): DayOfWeek = date.dayOfWeek
}

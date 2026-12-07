package com.kevvyh.hibi.domain.organization

import com.kevvyh.hibi.data.organization.EventEntity
import com.kevvyh.hibi.data.organization.OrganizationRules
import com.kevvyh.hibi.data.organization.TaskEntity
import com.kevvyh.hibi.data.organization.TaskOccurrenceEntity
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class TodayTask(val task: TaskEntity, val date: LocalDate, val completed: Boolean)
data class TodayEvent(val event: EventEntity, val startsAt: ZonedDateTime, val endsAt: ZonedDateTime?)
data class TodayProgress(val total: Int, val completed: Int, val pending: Int, val percent: Int)

sealed interface TodayAgendaEntry {
    val startMillis: Long
    data class TaskEntry(val row: TodayTask, override val startMillis: Long) : TodayAgendaEntry
    data class EventEntry(val row: TodayEvent, override val startMillis: Long) : TodayAgendaEntry
}

object TodayAgendaRules {
    fun tasksForDay(tasks: List<TaskEntity>, occurrences: List<TaskOccurrenceEntity>, date: LocalDate): List<TodayTask> =
        OrganizationRules.taskOccurrences(tasks, occurrences, date, date).map { TodayTask(it.task, it.date, it.completed) }

    fun overdueTasks(tasks: List<TaskEntity>, occurrences: List<TaskOccurrenceEntity>, today: LocalDate): List<TodayTask> =
        OrganizationRules.overdueOccurrences(tasks, occurrences, today).map { TodayTask(it.task, it.date, false) }

    fun eventsForDay(events: List<EventEntity>, date: LocalDate, zone: ZoneId): List<TodayEvent> {
        val dayStart = date.atStartOfDay(zone).toInstant()
        val nextDayStart = date.plusDays(1).atStartOfDay(zone).toInstant()
        return events.flatMap { event ->
            val originalStart = Instant.ofEpochMilli(event.startsAtMillis)
            val duration = event.endsAtMillis?.let { Duration.between(originalStart, Instant.ofEpochMilli(it)) }
                ?.takeIf { !it.isNegative && !it.isZero }
            val lookBackDays = duration?.toDays()?.plus(1) ?: 0L
            val candidates = OrganizationRules.eventOccurrences(event, date.minusDays(lookBackDays), date, zone)
            candidates.mapNotNull { start ->
                val end = duration?.let(start.toInstant()::plus)?.atZone(zone)
                val overlaps = start.toInstant() < nextDayStart && (end?.toInstant() ?: start.toInstant().plusNanos(1)) > dayStart
                if (overlaps) TodayEvent(event, start, end) else null
            }
        }.distinctBy { it.event.id to it.startsAt.toInstant().toEpochMilli() }
            .sortedBy { it.startsAt.toInstant() }
    }

    fun progress(tasks: List<TodayTask>): TodayProgress {
        val completed = tasks.count { it.completed }
        val total = tasks.size
        return TodayProgress(total, completed, total - completed, if (total == 0) 0 else (completed * 100 / total))
    }

    fun timedAgenda(tasks: List<TodayTask>, events: List<TodayEvent>, zone: ZoneId): List<TodayAgendaEntry> = buildList {
        tasks.forEach { row ->
            val minutes = row.task.dueTimeMinutes ?: return@forEach
            val at = row.date.atTime(minutes / 60, minutes % 60).atZone(zone).toInstant().toEpochMilli()
            add(TodayAgendaEntry.TaskEntry(row, at))
        }
        events.forEach { add(TodayAgendaEntry.EventEntry(it, it.startsAt.toInstant().toEpochMilli())) }
    }.sortedBy { it.startMillis }

    fun upcoming(entries: List<TodayAgendaEntry>, now: Instant): TodayAgendaEntry? =
        entries.firstOrNull { Instant.ofEpochMilli(it.startMillis) >= now }

    fun nextInNextWeek(
        tasks: List<TaskEntity>,
        occurrences: List<TaskOccurrenceEntity>,
        events: List<EventEntity>,
        now: ZonedDateTime
    ): TodayAgendaEntry? {
        val first = now.toLocalDate()
        val last = first.plusDays(7)
        val taskRows = OrganizationRules.taskOccurrences(tasks, occurrences, first, last).map { TodayTask(it.task, it.date, it.completed) }
        val eventRows = (0L..7L).flatMap { offset -> eventsForDay(events, first.plusDays(offset), now.zone) }
            .distinctBy { it.event.id to it.startsAt.toInstant().toEpochMilli() }
        val entries = timedAgenda(taskRows, eventRows, now.zone)
            .filterNot { it is TodayAgendaEntry.TaskEntry && it.row.completed }
        return upcoming(entries, now.toInstant())
    }
}

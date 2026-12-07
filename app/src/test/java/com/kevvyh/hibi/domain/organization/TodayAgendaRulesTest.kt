package com.kevvyh.hibi.domain.organization

import com.kevvyh.hibi.data.organization.EventEntity
import com.kevvyh.hibi.data.organization.TaskEntity
import com.kevvyh.hibi.data.organization.TaskOccurrenceEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayAgendaRulesTest {
    @Test fun progressUsesOnlyTasksAndHandlesZeroTasks() {
        val date = LocalDate.parse("2026-12-07")
        val rows = listOf(task("a", date, true), task("b", date, true), task("c", date, false))
        assertEquals(TodayProgress(total = 3, completed = 2, pending = 1, percent = 66), TodayAgendaRules.progress(rows))
        assertEquals(0, TodayAgendaRules.progress(emptyList()).percent)
    }

    @Test fun taskFiltersKeepLateTasksSeparateFromTodayAndCompletionUpdatesProgress() {
        val today = LocalDate.parse("2026-12-07")
        val late = entity("late", today.minusDays(1))
        val due = entity("today", today)
        val completed = TaskOccurrenceEntity(due.id, today.toEpochDay(), true)
        assertEquals(listOf("today"), TodayAgendaRules.tasksForDay(listOf(late, due), listOf(completed), today).map { it.task.id })
        assertEquals(listOf("late"), TodayAgendaRules.overdueTasks(listOf(late, due), listOf(completed), today).map { it.task.id })
        assertEquals(0, TodayAgendaRules.progress(TodayAgendaRules.tasksForDay(listOf(due), listOf(completed), today)).pending)
    }

    @Test fun agendaSortsByRealTimeAndLeavesUntimedTasksOutOfTimeline() {
        val today = LocalDate.parse("2026-12-07")
        val noTime = entity("no-time", today)
        val lateTask = entity("task-10", today, time = 600)
        val earlyTask = entity("task-8", today, time = 480)
        val rows = TodayAgendaRules.tasksForDay(listOf(noTime, lateTask, earlyTask), emptyList(), today)
        val agenda = TodayAgendaRules.timedAgenda(rows, emptyList(), ZoneId.of("America/Santiago"))
        assertEquals(listOf("task-8", "task-10"), agenda.map { (it as TodayAgendaEntry.TaskEntry).row.task.id })
        assertEquals(3, TodayAgendaRules.progress(rows).total)
    }

    @Test fun eventsSpanningMidnightAreIncludedOnTheLocalDayTheyOverlap() {
        val zone = ZoneId.of("America/Santiago")
        val start = ZonedDateTime.of(2026, 12, 6, 23, 30, 0, 0, zone)
        val end = start.plusHours(2)
        val event = EventEntity("night", "Turno", "", "", start.toInstant().toEpochMilli(), false, 0L, end.toInstant().toEpochMilli())
        val found = TodayAgendaRules.eventsForDay(listOf(event), LocalDate.parse("2026-12-07"), zone)
        assertEquals(1, found.size)
        assertEquals(6, found.single().startsAt.dayOfMonth)
        assertEquals(7, found.single().endsAt?.dayOfMonth)
    }

    @Test fun eventTimeUsesCurrentDeviceZoneAndUpcomingIgnoresPastItems() {
        val utc = ZoneOffset.UTC
        val date = LocalDate.parse("2026-12-07")
        val event = EventEntity("e", "Clase", "", "", ZonedDateTime.of(2026, 12, 7, 15, 0, 0, 0, utc).toInstant().toEpochMilli(), false, 0L)
        val local = TodayAgendaRules.eventsForDay(listOf(event), date, ZoneId.of("America/Santiago"))
        assertEquals(12, local.single().startsAt.hour)
        val past = TodayAgendaEntry.EventEntry(local.single(), local.single().startsAt.toInstant().toEpochMilli())
        assertNull(TodayAgendaRules.upcoming(listOf(past), Instant.parse("2026-12-07T16:00:00Z")))
        assertTrue(TodayAgendaRules.upcoming(listOf(past), Instant.parse("2026-12-07T14:00:00Z")) === past)
    }

    @Test fun nextActivityCanBeOnAFutureDayAndSkipsCompletedTasks() {
        val now = ZonedDateTime.parse("2026-12-07T15:00:00Z")
        val tomorrow = now.toLocalDate().plusDays(1)
        val earlierTask = entity("task", tomorrow, 9 * 60)
        val laterEventStart = tomorrow.atTime(11, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val laterEvent = EventEntity("event", "Reunión", "", "", laterEventStart, false, 0L)
        val nextTask = TodayAgendaRules.nextInNextWeek(listOf(earlierTask), emptyList(), listOf(laterEvent), now)
        assertTrue(nextTask is TodayAgendaEntry.TaskEntry)
        val done = TaskOccurrenceEntity(earlierTask.id, tomorrow.toEpochDay(), true)
        val nextEvent = TodayAgendaRules.nextInNextWeek(listOf(earlierTask), listOf(done), listOf(laterEvent), now)
        assertTrue(nextEvent is TodayAgendaEntry.EventEntry)
    }

    private fun task(id: String, date: LocalDate, completed: Boolean) = TodayTask(entity(id, date), date, completed)
    private fun entity(id: String, date: LocalDate, time: Int? = null) = TaskEntity(id, id, "", date.toEpochDay(), 1, false, 0L, time)
}

package com.kevvyh.hibi.data.organization

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizationRulesTest {
    @Test
    fun weeklyTaskAppearsOnItsWeekdayAndKeepsCompletionForThatDate() {
        val monday = LocalDate.parse("2026-12-07")
        val task = task(id = "weekly", due = monday.minusWeeks(2), repeat = true)
        val done = TaskOccurrenceEntity(task.id, monday.toEpochDay(), true)
        val rows = OrganizationRules.taskOccurrences(listOf(task), listOf(done), monday, monday.plusDays(6))
        assertEquals(1, rows.size)
        assertEquals(monday, rows.single().date)
        assertTrue(rows.single().completed)
    }

    @Test
    fun overdueTaskRemainsPendingUntilItIsMarkedComplete() {
        val today = LocalDate.parse("2026-12-07")
        val overdue = task(id = "late", due = today.minusDays(1))
        val counts = OrganizationRules.summaryCounts(listOf(overdue), emptyList(), today)
        assertEquals(1, counts.pending)
        assertEquals(1, counts.overdue)
        assertEquals(0, counts.completed)
    }

    @Test
    fun completedTaskDoesNotCountAsPendingOrOverdue() {
        val today = LocalDate.parse("2026-12-07")
        val task = task(id = "done", due = today.minusDays(1))
        val completion = TaskOccurrenceEntity(task.id, task.dueDateEpochDay, true)
        val counts = OrganizationRules.summaryCounts(listOf(task), listOf(completion), today)
        assertEquals(0, counts.pending)
        assertEquals(0, counts.overdue)
        assertEquals(1, counts.completed)
    }

    @Test
    fun recurringEventUsesDeviceLocalDateAndTime() {
        val start = ZonedDateTime.of(2026, 12, 7, 14, 15, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val event = EventEntity("event", "Clase", "", "", start, true, 1L)
        val zone = ZoneId.of("America/Santiago")
        val rows = OrganizationRules.eventOccurrences(event, LocalDate.parse("2026-12-14"), LocalDate.parse("2026-12-14"), zone)
        assertEquals(1, rows.size)
        assertEquals(11, rows.single().hour)
        assertEquals(15, rows.single().minute)
    }

    @Test
    fun reminderMovesWithActivityWhileKeepingItsConfiguredLeadTime() {
        val activity = ZonedDateTime.of(2026, 12, 8, 12, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()
        val reminder = activity - 30 * 60_000L
        val offset = OrganizationRules.reminderOffsetMinutes(activity, reminder)
        val movedActivity = activity + 2 * 60 * 60_000L
        val movedReminder = OrganizationRules.reminderTimeForUpdatedActivity(movedActivity, offset)
        assertEquals(30L, offset)
        assertEquals(movedActivity - 30 * 60_000L, movedReminder)
    }

    private fun task(id: String, due: LocalDate, repeat: Boolean = false) = TaskEntity(
        id, id, "", due.toEpochDay(), 1, repeat, 1L
    )
}

package com.kevvyh.hibi.data.checkin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class CheckInRulesTest {
    private val zone = ZoneId.of("America/Santiago")
    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int = 0) = ZonedDateTime.of(y, m, d, h, min, 0, 0, zone)

    @Test fun nextTriggerIsTodayWhenStillAhead() {
        val next = CheckInRules.nextTrigger(at(2026, 12, 7, 9), CheckInSlot.MIDDAY)
        assertEquals(at(2026, 12, 7, 12), next)
    }

    @Test fun nextTriggerIsTomorrowWhenAlreadyPassedOrExactlyNow() {
        assertEquals(at(2026, 12, 8, 12), CheckInRules.nextTrigger(at(2026, 12, 7, 12), CheckInSlot.MIDDAY))
        assertEquals(at(2026, 12, 8, 22), CheckInRules.nextTrigger(at(2026, 12, 7, 22, 30), CheckInSlot.NIGHT))
    }

    @Test fun nextTriggerKeepsWallClockAcrossDaylightSavingChange() {
        // Chile pasa a horario de verano el primer sábado de septiembre (2026-09-05).
        val next = CheckInRules.nextTrigger(at(2026, 9, 4, 23), CheckInSlot.AFTERNOON)
        assertEquals(16, next.hour)
        assertEquals(LocalDate.of(2026, 9, 5), next.toLocalDate())
    }

    @Test fun idIsDeterministicSoEditsNeverDuplicate() {
        assertEquals("20000:NIGHT", CheckInRules.idFor(20000, CheckInSlot.NIGHT))
        assertEquals(CheckInRules.idFor(5, CheckInSlot.MIDDAY), CheckInRules.idFor(5, CheckInSlot.MIDDAY))
    }

    @Test fun statusReflectsAnswerAndClock() {
        val noon = at(2026, 12, 7, 13)
        assertEquals(SlotStatus.ANSWERED_YES, CheckInRules.status(noon, CheckInSlot.NIGHT, CheckInRules.YES))
        assertEquals(SlotStatus.ANSWERED_NO, CheckInRules.status(noon, CheckInSlot.MIDDAY, CheckInRules.NO))
        assertEquals(SlotStatus.DUE, CheckInRules.status(noon, CheckInSlot.MIDDAY, null))
        assertEquals(SlotStatus.UPCOMING, CheckInRules.status(noon, CheckInSlot.AFTERNOON, null))
    }

    @Test fun slotKeysAreWhitelisted() {
        assertEquals(CheckInSlot.NIGHT, CheckInRules.slotFromKey("NIGHT"))
        assertNull(CheckInRules.slotFromKey("night"))
        assertNull(CheckInRules.slotFromKey("'; DROP TABLE tasks;--"))
        assertNull(CheckInRules.slotFromKey(null))
    }

    @Test fun onlyNearbyDaysAreAcceptedFromIntents() {
        val today = LocalDate.of(2026, 12, 7)
        assertTrue(CheckInRules.isPlausibleDay(today.toEpochDay(), today))
        assertTrue(CheckInRules.isPlausibleDay(today.minusDays(1).toEpochDay(), today))
        assertFalse(CheckInRules.isPlausibleDay(today.minusDays(30).toEpochDay(), today))
        assertFalse(CheckInRules.isPlausibleDay(Long.MAX_VALUE, today))
        assertFalse(CheckInRules.isPlausibleDay(Long.MIN_VALUE, today))
    }
}

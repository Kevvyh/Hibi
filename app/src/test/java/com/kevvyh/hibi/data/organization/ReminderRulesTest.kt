package com.kevvyh.hibi.data.organization

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderRulesTest {
    private val zone = ZoneId.of("America/Santiago")
    private fun ms(y: Int, m: Int, d: Int, h: Int, min: Int = 0) =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant().toEpochMilli()

    @Test fun futureTriggerIsUnchanged() {
        val t = ms(2026, 12, 20, 9)
        assertEquals(t, ReminderRules.nextRepeatingTrigger(t, ms(2026, 12, 7, 9), zone))
    }

    @Test fun pastWeeklyTriggerJumpsToNextWeekSlot() {
        // Lunes 2026-11-02 09:00, ahora jueves 2026-12-03 10:00 -> próximo lunes 2026-12-07 09:00
        val next = ReminderRules.nextRepeatingTrigger(ms(2026, 11, 2, 9), ms(2026, 12, 3, 10), zone)
        assertEquals(ms(2026, 12, 7, 9), next)
    }

    @Test fun triggerExactlyNowMovesAWeekForward() {
        val now = ms(2026, 12, 7, 9)
        assertEquals(ms(2026, 12, 14, 9), ReminderRules.nextRepeatingTrigger(now, now, zone))
    }

    @Test fun keepsLocalTimeAcrossDaylightSaving() {
        // Antes del cambio de hora (agosto) y después (septiembre): sigue siendo las 09:00 locales.
        val next = ReminderRules.nextRepeatingTrigger(ms(2026, 8, 31, 9), ms(2026, 9, 10, 0), zone)
        assertEquals(ms(2026, 9, 14, 9), next)
    }

    @Test fun nonRepeatingNeverMoves() {
        val past = ms(2026, 1, 1, 9)
        assertEquals(past, ReminderRules.effectiveTrigger(past, ms(2026, 12, 7, 9), false, zone))
    }
}

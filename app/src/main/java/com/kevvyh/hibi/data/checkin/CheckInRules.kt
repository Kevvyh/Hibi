package com.kevvyh.hibi.data.checkin

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Los tres avisos diarios. Cada uno pregunta por el período transcurrido desde el aviso anterior. */
enum class CheckInSlot(val key: String, val hour: Int, val clock: String, val period: String) {
    MIDDAY("MIDDAY", 12, "12:00", "esta mañana"),
    AFTERNOON("AFTERNOON", 16, "16:00", "desde el mediodía"),
    NIGHT("NIGHT", 22, "22:00", "desde la tarde");

    val question: String get() = "¿Hiciste algún gasto o actividad $period?"
}

enum class SlotStatus { ANSWERED_YES, ANSWERED_NO, DUE, UPCOMING }

object CheckInRules {
    const val YES = "YES"
    const val NO = "NO"
    const val LINK_NONE = "NONE"
    const val LINK_MOVEMENT = "MOVEMENT"
    const val LINK_TASK = "TASK"

    fun slotFromKey(key: String?): CheckInSlot? = CheckInSlot.entries.firstOrNull { it.key == key }

    /** Un solo registro por fecha y período: el id es determinista, así editar nunca duplica. */
    fun idFor(epochDay: Long, slot: CheckInSlot): String = "$epochDay:${slot.key}"

    /** Próxima ocurrencia estrictamente posterior a [now] (hoy si aún no llega la hora, si no mañana). */
    fun nextTrigger(now: ZonedDateTime, slot: CheckInSlot): ZonedDateTime {
        val todayAt = now.toLocalDate().atTime(slot.hour, 0).atZone(now.zone)
        return if (todayAt.isAfter(now)) todayAt else now.toLocalDate().plusDays(1).atTime(slot.hour, 0).atZone(now.zone)
    }

    fun dayOf(triggerMillis: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(triggerMillis).atZone(zone).toLocalDate()

    fun status(now: ZonedDateTime, slot: CheckInSlot, answer: String?): SlotStatus = when {
        answer == YES -> SlotStatus.ANSWERED_YES
        answer == NO -> SlotStatus.ANSWERED_NO
        now.toLocalDate().atTime(slot.hour, 0).atZone(now.zone).isAfter(now) -> SlotStatus.UPCOMING
        else -> SlotStatus.DUE
    }

    /**
     * Valida el día que llega por un Intent (notificación). Solo se aceptan hoy y ±[toleranceDays]
     * para que un intent manipulado no escriba registros en fechas arbitrarias.
     */
    fun isPlausibleDay(candidateEpochDay: Long, today: LocalDate, toleranceDays: Long = 1): Boolean {
        val base = today.toEpochDay()
        return candidateEpochDay >= base - toleranceDays && candidateEpochDay <= base + toleranceDays
    }
}

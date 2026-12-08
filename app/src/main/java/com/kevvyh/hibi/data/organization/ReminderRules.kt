package com.kevvyh.hibi.data.organization

import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object ReminderRules {
    /**
     * Para recordatorios de actividades semanales: devuelve la primera ocurrencia estrictamente posterior
     * a [nowMillis], conservando la hora local (no suma 7*24h fijas, así no se corre una hora con el
     * cambio de horario). Si [triggerMillis] ya es futuro, lo devuelve sin cambios.
     */
    fun nextRepeatingTrigger(triggerMillis: Long, nowMillis: Long, zone: ZoneId): Long {
        if (triggerMillis > nowMillis) return triggerMillis
        val first = Instant.ofEpochMilli(triggerMillis).atZone(zone)
        val now = Instant.ofEpochMilli(nowMillis).atZone(zone)
        var next = first.plusWeeks(ChronoUnit.WEEKS.between(first, now))
        while (next.toInstant().toEpochMilli() <= nowMillis) next = next.plusWeeks(1)
        return next.toInstant().toEpochMilli()
    }

    fun effectiveTrigger(triggerMillis: Long, nowMillis: Long, repeatsWeekly: Boolean, zone: ZoneId): Long =
        if (repeatsWeekly) nextRepeatingTrigger(triggerMillis, nowMillis, zone) else triggerMillis
}

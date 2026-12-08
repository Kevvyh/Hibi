package com.kevvyh.hibi.data.organization

import android.content.Context
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.data.checkin.CheckInScheduler
import com.kevvyh.hibi.data.settings.HibiSettings
import java.time.ZoneId

object ReminderRescheduler {
    /** Reprograma avisos del registro diario y todos los recordatorios vigentes. Llamar fuera del hilo principal. */
    suspend fun rescheduleAll(context: Context) {
        val app = context.applicationContext
        CheckInScheduler(app).sync(HibiSettings.get(app).state.value.checkInSlots)

        val dao = HibiDatabase.getInstance(app).organizationDao()
        val scheduler = OrganizationReminderScheduler(app)
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        dao.getAllReminders().forEach { reminder ->
            val (title, repeats) = when (reminder.targetType) {
                "TASK" -> dao.getTask(reminder.targetId)?.takeIf { !it.archived }?.let { it.title to it.repeatWeekly }
                else -> dao.getEvent(reminder.targetId)?.let { it.title to it.repeatWeekly }
            } ?: return@forEach
            val trigger = ReminderRules.effectiveTrigger(reminder.triggerAtMillis, now, repeats, zone)
            val current = if (trigger != reminder.triggerAtMillis) reminder.copy(triggerAtMillis = trigger).also { dao.saveReminder(it) } else reminder
            scheduler.schedule(current, title, repeats)
        }
    }
}

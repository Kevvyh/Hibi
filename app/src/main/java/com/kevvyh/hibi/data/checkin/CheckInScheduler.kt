package com.kevvyh.hibi.data.checkin

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.kevvyh.hibi.MainActivity
import com.kevvyh.hibi.R
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.data.settings.HibiSettings
import com.kevvyh.hibi.notifications.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Programa los avisos de las 12:00, 16:00 y 22:00. Cada aviso se programa para su próxima ocurrencia y,
 * al dispararse, programa la del día siguiente (así respeta cambios de horario de verano). Se usan alarmas
 * inexactas con permiso de Doze: pueden llegar con algunos minutos de retraso, y no se pide el permiso de
 * alarmas exactas porque no hace falta para un recordatorio de hábito.
 */
class CheckInScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** Deja programados exactamente los períodos activos. */
    fun sync(enabled: Set<CheckInSlot>) {
        CheckInSlot.entries.forEach { if (it in enabled) schedule(it) else cancel(it) }
    }

    fun schedule(slot: CheckInSlot, now: ZonedDateTime = ZonedDateTime.now()) {
        val at = CheckInRules.nextTrigger(now, slot).toInstant().toEpochMilli()
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, firePending(slot, at))
    }

    fun cancel(slot: CheckInSlot) {
        alarmManager.cancel(firePending(slot, 0L))
    }

    private fun firePending(slot: CheckInSlot, triggerMillis: Long): PendingIntent {
        val intent = Intent(context, CheckInReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_SLOT, slot.key)
            .putExtra(EXTRA_TRIGGER, triggerMillis)
        return PendingIntent.getBroadcast(context, REQUEST_BASE + slot.ordinal, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val ACTION_FIRE = "com.kevvyh.hibi.CHECK_IN_FIRE"
        const val ACTION_ANSWER_NO = "com.kevvyh.hibi.CHECK_IN_NO"
        const val EXTRA_SLOT = "check_in_slot"
        const val EXTRA_TRIGGER = "check_in_trigger"
        const val EXTRA_DAY = "check_in_day"
        private const val REQUEST_BASE = 7100
    }
}

object CheckInNotifications {
    fun notificationId(day: Long, slot: CheckInSlot): Int = "checkin:$day:${slot.key}".hashCode()

    fun show(context: Context, slot: CheckInSlot, day: Long) {
        if (!Notifications.canPost(context)) return
        Notifications.ensureChannels(context)
        val yes = PendingIntent.getActivity(
            context, "yes:$day:${slot.key}".hashCode(),
            Intent(context, MainActivity::class.java)
                .setAction(MainActivity.ACTION_CHECK_IN)
                .putExtra(MainActivity.EXTRA_CHECKIN_SLOT, slot.key)
                .putExtra(MainActivity.EXTRA_CHECKIN_DAY, day)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val no = PendingIntent.getBroadcast(
            context, "no:$day:${slot.key}".hashCode(),
            Intent(context, CheckInReceiver::class.java)
                .setAction(CheckInScheduler.ACTION_ANSWER_NO)
                .putExtra(CheckInScheduler.EXTRA_SLOT, slot.key)
                .putExtra(CheckInScheduler.EXTRA_DAY, day),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_CHECKIN)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Registro diario · ${slot.clock}")
            .setContentText(slot.question)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(yes)
            .addAction(0, "Sí", yes)
            .addAction(0, "No", no)
            .build()
        context.getSystemService(NotificationManager::class.java)?.notify(notificationId(day, slot), notification)
    }

    fun cancel(context: Context, day: Long, slot: CheckInSlot) {
        context.getSystemService(NotificationManager::class.java)?.cancel(notificationId(day, slot))
    }
}

class CheckInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val slot = CheckInRules.slotFromKey(intent.getStringExtra(CheckInScheduler.EXTRA_SLOT)) ?: return
        when (intent.action) {
            CheckInScheduler.ACTION_FIRE -> onFire(app, intent, slot)
            CheckInScheduler.ACTION_ANSWER_NO -> onAnswerNo(app, intent, slot)
        }
    }

    private fun onFire(app: Context, intent: Intent, slot: CheckInSlot) {
        if (slot !in HibiSettings.get(app).state.value.checkInSlots) return
        CheckInScheduler(app).schedule(slot) // deja armado el aviso de mañana antes de cualquier otra cosa
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val trigger = intent.getLongExtra(CheckInScheduler.EXTRA_TRIGGER, System.currentTimeMillis())
        val triggerDay = CheckInRules.dayOf(trigger, zone).toEpochDay()
        val day = if (CheckInRules.isPlausibleDay(triggerDay, today)) triggerDay else today.toEpochDay()
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val alreadyAnswered = runCatching { HibiDatabase.getInstance(app).checkInDao().find(day, slot.key) != null }
                    .getOrDefault(false)
                if (!alreadyAnswered) CheckInNotifications.show(app, slot, day)
            } finally {
                pending.finish()
            }
        }
    }

    private fun onAnswerNo(app: Context, intent: Intent, slot: CheckInSlot) {
        val day = intent.getLongExtra(CheckInScheduler.EXTRA_DAY, Long.MIN_VALUE)
        if (!CheckInRules.isPlausibleDay(day, LocalDate.now())) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                CheckInRepository(HibiDatabase.getInstance(app)).answerNo(day, slot)
                CheckInNotifications.cancel(app, day, slot)
            } catch (_: Exception) {
                // Si la base no está disponible, la notificación se queda para responder desde la app.
            } finally {
                pending.finish()
            }
        }
    }
}

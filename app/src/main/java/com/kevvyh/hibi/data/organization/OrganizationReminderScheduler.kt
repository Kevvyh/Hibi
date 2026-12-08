package com.kevvyh.hibi.data.organization

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.kevvyh.hibi.MainActivity
import com.kevvyh.hibi.R
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.notifications.Notifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

class OrganizationReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /**
     * @param repeatsWeekly si la actividad se repite cada semana, un recordatorio cuyo instante ya pasó se
     * mueve a la próxima semana en vez de descartarse.
     */
    fun schedule(reminder: ReminderEntity, title: String, repeatsWeekly: Boolean = false) {
        val now = System.currentTimeMillis()
        val trigger = ReminderRules.effectiveTrigger(reminder.triggerAtMillis, now, repeatsWeekly, ZoneId.systemDefault())
        if (trigger <= now) {
            cancel(reminder)
            return
        }
        val pending = pendingIntent(reminder, title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    fun cancel(reminder: ReminderEntity) {
        alarmManager.cancel(pendingIntent(reminder, ""))
    }

    private fun pendingIntent(reminder: ReminderEntity, title: String): PendingIntent {
        val intent = Intent(context, OrganizationReminderReceiver::class.java)
            .setAction(ACTION_NOTIFY)
            .putExtra(EXTRA_REMINDER_ID, reminder.id)
            .putExtra(EXTRA_TITLE, title)
        return PendingIntent.getBroadcast(
            context, reminder.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_NOTIFY = "com.kevvyh.hibi.ORGANIZATION_REMINDER"
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_TITLE = "reminder_title"
        const val CHANNEL_ID = Notifications.CHANNEL_REMINDERS
    }
}

class OrganizationReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val reminderId = intent.getStringExtra(OrganizationReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val fallbackTitle = intent.getStringExtra(OrganizationReminderScheduler.EXTRA_TITLE) ?: "Actividad"
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handle(app, reminderId, fallbackTitle)
            } catch (_: Exception) {
                // Base no disponible: mejor avisar con el título guardado en la alarma que perder el aviso.
                show(app, reminderId, fallbackTitle)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(app: Context, reminderId: String, fallbackTitle: String) {
        val dao = HibiDatabase.getInstance(app).organizationDao()
        // Si el recordatorio ya no existe (borrado, o se restauró otro respaldo), no se avisa.
        val reminder = dao.getReminder(reminderId) ?: return
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val task = if (reminder.targetType == "TASK") dao.getTask(reminder.targetId)?.takeIf { !it.archived } else null
        val event = if (reminder.targetType == "EVENT") dao.getEvent(reminder.targetId) else null
        val repeats = task?.repeatWeekly ?: event?.repeatWeekly ?: return // la actividad ya no existe
        val title = task?.title ?: event?.title ?: fallbackTitle

        if (repeats) { // deja armada la siguiente semana
            val next = ReminderRules.nextRepeatingTrigger(reminder.triggerAtMillis, now, zone)
            val updated = reminder.copy(triggerAtMillis = next)
            dao.saveReminder(updated)
            OrganizationReminderScheduler(app).schedule(updated, title, true)
        }
        if (task != null) {
            val activityDay = Instant.ofEpochMilli(now + reminder.offsetMinutes * 60_000L).atZone(zone).toLocalDate().toEpochDay()
            if (dao.isOccurrenceCompleted(task.id, activityDay) == true) return // ya está hecha: no molestar
        }
        show(app, reminderId, title)
    }

    private fun show(app: Context, reminderId: String, title: String) {
        if (!Notifications.canPost(app)) return
        Notifications.ensureChannels(app)
        val openApp = PendingIntent.getActivity(
            app, reminderId.hashCode(), Intent(app, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(app, OrganizationReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Recordatorio")
            .setContentText(title)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        app.getSystemService(NotificationManager::class.java)?.notify(reminderId.hashCode(), notification)
    }
}

/**
 * Atiende reinicio, actualización de la app y cambios de hora/zona: vuelve a programar los avisos del
 * registro diario y los recordatorios (las alarmas del sistema se pierden en esos eventos).
 */
class OrganizationBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in HANDLED_ACTIONS) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderRescheduler.rescheduleAll(app)
            } catch (_: Exception) {
                // Sin base disponible no hay nada que reprogramar; la app lo reintenta al abrirse.
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}

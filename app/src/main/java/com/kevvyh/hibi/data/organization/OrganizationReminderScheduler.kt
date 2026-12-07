package com.kevvyh.hibi.data.organization

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.kevvyh.hibi.MainActivity
import com.kevvyh.hibi.data.HibiDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class OrganizationReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(reminder: ReminderEntity, title: String) {
        if (reminder.triggerAtMillis <= System.currentTimeMillis()) {
            cancel(reminder)
            return
        }
        val pending = pendingIntent(reminder, title)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pending)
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
        const val CHANNEL_ID = "organization_reminders"
    }
}

class OrganizationReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra(OrganizationReminderScheduler.EXTRA_REMINDER_ID) ?: return
        val title = intent.getStringExtra(OrganizationReminderScheduler.EXTRA_TITLE) ?: "Actividad"
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(
                OrganizationReminderScheduler.CHANNEL_ID,
                "Recordatorios de Organizar",
                NotificationManager.IMPORTANCE_DEFAULT
            ))
        }
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val openApp = PendingIntent.getActivity(
            context, reminderId.hashCode(), Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(context, OrganizationReminderScheduler.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Recordatorio")
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        manager.notify(reminderId.hashCode(), notification)
    }
}

class OrganizationBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = HibiDatabase.getInstance(context).organizationDao()
                val scheduler = OrganizationReminderScheduler(context)
                dao.getFutureReminders(System.currentTimeMillis()).forEach { reminder ->
                    val title = if (reminder.targetType == "TASK") dao.getTaskTitle(reminder.targetId) else dao.getEventTitle(reminder.targetId)
                    if (title != null) scheduler.schedule(reminder, title)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

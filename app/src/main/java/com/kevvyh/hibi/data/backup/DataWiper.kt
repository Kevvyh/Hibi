package com.kevvyh.hibi.data.backup

import android.app.NotificationManager
import android.content.Context
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.data.checkin.CheckInScheduler
import com.kevvyh.hibi.data.checkin.CheckInSlot
import com.kevvyh.hibi.data.organization.OrganizationReminderScheduler
import com.kevvyh.hibi.security.DatabaseBootstrap
import com.kevvyh.hibi.security.DatabaseKeyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DataWiper {
    /** Borra todos los registros y cancela alarmas y notificaciones. La app sigue usable y vacía. */
    suspend fun wipeAll(context: Context) = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val database = HibiDatabase.getInstance(app)
        val scheduler = OrganizationReminderScheduler(app)
        database.organizationDao().getAllReminders().forEach { scheduler.cancel(it) }
        val checkIns = CheckInScheduler(app)
        CheckInSlot.entries.forEach { checkIns.cancel(it) }
        database.clearAllTables()
        app.getSystemService(NotificationManager::class.java)?.cancelAll()
    }

    /** Para cuando la clave se perdió: elimina la base inservible y su clave para empezar de cero. */
    fun resetUnrecoverable(context: Context) {
        val app = context.applicationContext
        HibiDatabase.closeInstance()
        DatabaseBootstrap.deleteDatabaseFiles(app)
        DatabaseKeyManager.forget(app)
    }
}

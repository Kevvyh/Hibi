package com.kevvyh.hibi

import android.app.Application
import com.kevvyh.hibi.data.checkin.CheckInScheduler
import com.kevvyh.hibi.data.settings.HibiSettings
import com.kevvyh.hibi.notifications.Notifications

class HibiApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannels(this)
        // No abre la base: solo deja armados los avisos activos del registro diario.
        CheckInScheduler(this).sync(HibiSettings.get(this).state.value.checkInSlots)
    }
}

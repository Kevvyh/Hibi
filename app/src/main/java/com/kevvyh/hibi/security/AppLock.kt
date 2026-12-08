package com.kevvyh.hibi.security

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kevvyh.hibi.data.settings.HibiSettings

/**
 * Estado del bloqueo de interfaz. Se bloquea en el arranque en frío y al volver tras el tiempo elegido.
 * Es una barrera de pantalla: la base ya está cifrada aparte (ver docs/SEGURIDAD.md).
 */
class AppLock(private val settings: HibiSettings) {
    var locked by mutableStateOf(settings.state.value.lockEnabled)
        private set

    private var backgroundedAt: Long? = null
    private var skipLockUntil = 0L

    fun onStop() {
        backgroundedAt = SystemClock.elapsedRealtime()
    }

    fun onStart() {
        val now = SystemClock.elapsedRealtime()
        if (now < skipLockUntil) return
        val s = settings.state.value
        if (LockPolicy.shouldLock(s.lockEnabled, s.lockTimeoutSeconds, backgroundedAt, now)) locked = true
    }

    /** Antes de abrir el selector de archivos del sistema: la app sale de pantalla un momento y no debe bloquearse por eso. */
    fun skipNextLock() {
        skipLockUntil = SystemClock.elapsedRealtime() + 2 * 60_000L
    }

    fun unlock() {
        locked = false
    }
}

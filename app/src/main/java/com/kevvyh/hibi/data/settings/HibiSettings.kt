package com.kevvyh.hibi.data.settings

import android.content.Context
import android.content.SharedPreferences
import com.kevvyh.hibi.data.checkin.CheckInSlot
import com.kevvyh.hibi.security.LockPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HibiSettingsState(
    val lockEnabled: Boolean = false,
    val lockTimeoutSeconds: Int = LockPolicy.DEFAULT_TIMEOUT_SECONDS,
    /** Oculta el contenido en "recientes" y bloquea capturas de pantalla (FLAG_SECURE). */
    val secureWindow: Boolean = true,
    val checkInSlots: Set<CheckInSlot> = CheckInSlot.entries.toSet(),
    val lastBackupMillis: Long? = null
)

/**
 * Preferencias no sensibles (interruptores y horarios). Nada de datos personales ni claves: eso vive
 * en la base cifrada y en el Keystore.
 */
class HibiSettings private constructor(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("hibi_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<HibiSettingsState> = _state.asStateFlow()

    fun setLockEnabled(enabled: Boolean) = update { putBoolean(KEY_LOCK, enabled) }
    fun setLockTimeout(seconds: Int) = update { putInt(KEY_TIMEOUT, LockPolicy.sanitizeTimeout(seconds)) }
    fun setSecureWindow(enabled: Boolean) = update { putBoolean(KEY_SECURE, enabled) }
    fun setCheckInEnabled(slot: CheckInSlot, enabled: Boolean) = update { putBoolean(checkInKey(slot), enabled) }
    fun markBackup(nowMillis: Long) = update { putLong(KEY_LAST_BACKUP, nowMillis) }

    /** Para pedir el permiso de notificaciones una sola vez por instalación (después, desde Ajustes). */
    fun notificationPrompted(): Boolean = prefs.getBoolean(KEY_NOTIF_PROMPTED, false)
    fun markNotificationPrompted() = prefs.edit().putBoolean(KEY_NOTIF_PROMPTED, true).apply()

    private fun update(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
        _state.value = read()
    }

    private fun read() = HibiSettingsState(
        lockEnabled = prefs.getBoolean(KEY_LOCK, false),
        lockTimeoutSeconds = LockPolicy.sanitizeTimeout(prefs.getInt(KEY_TIMEOUT, LockPolicy.DEFAULT_TIMEOUT_SECONDS)),
        secureWindow = prefs.getBoolean(KEY_SECURE, true),
        checkInSlots = CheckInSlot.entries.filter { prefs.getBoolean(checkInKey(it), true) }.toSet(),
        lastBackupMillis = prefs.getLong(KEY_LAST_BACKUP, 0L).takeIf { it > 0L }
    )

    private fun checkInKey(slot: CheckInSlot) = "check_in_${slot.key.lowercase()}"

    companion object {
        private const val KEY_LOCK = "lock_enabled"
        private const val KEY_TIMEOUT = "lock_timeout_seconds"
        private const val KEY_SECURE = "secure_window"
        private const val KEY_LAST_BACKUP = "last_backup_millis"
        private const val KEY_NOTIF_PROMPTED = "notification_prompted"

        @Volatile private var instance: HibiSettings? = null

        fun get(context: Context): HibiSettings =
            instance ?: synchronized(this) { instance ?: HibiSettings(context.applicationContext).also { instance = it } }
    }
}

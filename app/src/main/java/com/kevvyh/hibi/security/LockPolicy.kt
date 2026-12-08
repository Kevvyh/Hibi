package com.kevvyh.hibi.security

object LockPolicy {
    /** Segundos permitidos para el bloqueo automático; 0 = al salir de la app. */
    val TIMEOUT_OPTIONS_SECONDS: List<Int> = listOf(0, 30, 60, 300)
    const val DEFAULT_TIMEOUT_SECONDS = 60

    fun sanitizeTimeout(value: Int): Int = if (value in TIMEOUT_OPTIONS_SECONDS) value else DEFAULT_TIMEOUT_SECONDS

    /**
     * ¿Hay que bloquear al volver a la app? [backgroundedAtMillis] es un reloj monotónico
     * (SystemClock.elapsedRealtime), así cambiar la hora del teléfono no evita el bloqueo.
     * Si el reloj retrocedió (p. ej. tras un reinicio), se bloquea por seguridad.
     */
    fun shouldLock(enabled: Boolean, timeoutSeconds: Int, backgroundedAtMillis: Long?, nowMillis: Long): Boolean {
        if (!enabled || backgroundedAtMillis == null) return false
        if (timeoutSeconds <= 0) return true
        val elapsed = nowMillis - backgroundedAtMillis
        return elapsed < 0 || elapsed >= timeoutSeconds * 1000L
    }
}

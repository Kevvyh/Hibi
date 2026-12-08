package com.kevvyh.hibi.security

/**
 * La base no se pudo abrir. [dataRecoverable] = true significa que los datos pueden seguir intactos
 * y conviene reintentar; false significa que la clave se perdió y solo queda restaurar un respaldo.
 */
class DatabaseUnavailableException(
    message: String,
    val keyLost: Boolean,
    cause: Throwable? = null
) : Exception(message, cause)

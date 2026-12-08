package com.kevvyh.hibi.data.checkin

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una respuesta por fecha y período (id determinista = "<día>:<período>"). Si la respuesta es "Sí" y se
 * registró un gasto o una actividad, [linkedId] apunta a ese registro real del módulo: el registro diario
 * no guarda una copia, solo el vínculo.
 */
@Entity(tableName = "daily_check_ins", indices = [Index(value = ["dateEpochDay", "slot"], unique = true)])
data class DailyCheckInEntity(
    @PrimaryKey val id: String,
    val dateEpochDay: Long,
    /** MIDDAY, AFTERNOON o NIGHT. */
    val slot: String,
    /** YES o NO. */
    val answer: String,
    /** MOVEMENT, TASK o NONE. */
    val linkedType: String,
    val linkedId: String?,
    val note: String,
    val answeredAtMillis: Long
)

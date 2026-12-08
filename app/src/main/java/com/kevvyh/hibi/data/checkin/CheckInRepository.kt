package com.kevvyh.hibi.data.checkin

import androidx.room.withTransaction
import com.kevvyh.hibi.data.HibiDatabase
import com.kevvyh.hibi.data.finance.FinancialMovementEntity
import com.kevvyh.hibi.data.organization.TaskEntity
import com.kevvyh.hibi.data.organization.TaskOccurrenceEntity
import kotlinx.coroutines.flow.Flow
import java.util.UUID

/**
 * Guarda las respuestas del registro diario. Responder "Sí" crea (o actualiza, si ya existía) el gasto o la
 * actividad real en su módulo dentro de la MISMA transacción que el registro, y los vincula. Editar una
 * respuesta reutiliza el id del registro vinculado: nunca se duplican movimientos ni tareas.
 */
class CheckInRepository(private val database: HibiDatabase) {
    private val dao = database.checkInDao()
    val checkIns: Flow<List<DailyCheckInEntity>> = dao.observeAll()

    suspend fun answerNo(day: Long, slot: CheckInSlot, nowMillis: Long = System.currentTimeMillis()) {
        dao.save(entry(day, slot, CheckInRules.NO, CheckInRules.LINK_NONE, null, "", nowMillis))
    }

    suspend fun answerYesNote(day: Long, slot: CheckInSlot, note: String, nowMillis: Long = System.currentTimeMillis()) {
        dao.save(entry(day, slot, CheckInRules.YES, CheckInRules.LINK_NONE, null, note.trim().take(MAX_TEXT), nowMillis))
    }

    /** @return false si los datos no son válidos (no se escribe nada). */
    suspend fun answerYesExpense(
        day: Long, slot: CheckInSlot, name: String, amountMinor: Long, walletId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val cleanName = name.trim().take(MAX_TEXT)
        if (cleanName.isEmpty() || amountMinor <= 0L) return false
        return database.withTransaction {
            if (database.financeDao().activeWalletCount(walletId) == 0) return@withTransaction false
            val existing = dao.find(day, slot.key)
            val movementId = existing?.takeIf { it.linkedType == CheckInRules.LINK_MOVEMENT }?.linkedId
                ?: UUID.randomUUID().toString()
            database.financeDao().saveMovement(
                FinancialMovementEntity(
                    id = movementId, kind = "EXPENSE", state = "COMPLETED", amountMinor = amountMinor,
                    walletId = walletId, categoryId = null, description = cleanName, dateEpochDay = day,
                    note = "Registro diario", createdAtMillis = nowMillis
                )
            )
            dao.save(entry(day, slot, CheckInRules.YES, CheckInRules.LINK_MOVEMENT, movementId, "", nowMillis))
            true
        }
    }

    suspend fun answerYesActivity(
        day: Long, slot: CheckInSlot, title: String, nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val cleanTitle = title.trim().take(MAX_TEXT)
        if (cleanTitle.isEmpty()) return false
        return database.withTransaction {
            val organization = database.organizationDao()
            val existing = dao.find(day, slot.key)
            val previous = existing?.takeIf { it.linkedType == CheckInRules.LINK_TASK }?.linkedId
                ?.let { organization.getTask(it) }?.takeIf { !it.archived }
            val task = (previous ?: TaskEntity(
                id = UUID.randomUUID().toString(), title = cleanTitle, description = "Registro diario",
                dueDateEpochDay = day, priority = 1, repeatWeekly = false, createdAtMillis = nowMillis,
                dueTimeMinutes = null, archived = false
            )).copy(title = cleanTitle)
            organization.saveTask(task)
            organization.saveOccurrence(TaskOccurrenceEntity(task.id, day, true))
            dao.save(entry(day, slot, CheckInRules.YES, CheckInRules.LINK_TASK, task.id, "", nowMillis))
            true
        }
    }

    private fun entry(day: Long, slot: CheckInSlot, answer: String, linkType: String, linkId: String?, note: String, now: Long) =
        DailyCheckInEntity(
            id = CheckInRules.idFor(day, slot), dateEpochDay = day, slot = slot.key, answer = answer,
            linkedType = linkType, linkedId = linkId, note = note, answeredAtMillis = now
        )

    companion object {
        const val MAX_TEXT = 120
    }
}

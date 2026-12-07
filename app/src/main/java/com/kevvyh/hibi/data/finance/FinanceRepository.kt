package com.kevvyh.hibi.data.finance

import androidx.room.withTransaction
import com.kevvyh.hibi.data.HibiDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID

class FinanceRepository(private val dao: FinanceDao, private val database: HibiDatabase) {
    fun observeWallets(): Flow<List<WalletEntity>> = dao.observeWallets()
    fun observeAllWallets(): Flow<List<WalletEntity>> = dao.observeAllWallets()
    fun observeCategories(): Flow<List<FinanceCategoryEntity>> = dao.observeCategories()
    fun observeMovements(): Flow<List<FinancialMovementEntity>> = dao.observeMovements()
    fun observeBudgets(): Flow<List<FinanceBudgetEntity>> = dao.observeBudgets()
    fun observeGoals(): Flow<List<SavingsGoalEntity>> = dao.observeGoals()
    fun observeGoalContributions(): Flow<List<GoalContributionEntity>> = dao.observeGoalContributions()
    fun observeTransfers(): Flow<List<FinancialTransferEntity>> = dao.observeTransfers()

    suspend fun saveWallet(wallet: WalletEntity) = dao.saveWallet(wallet)
    suspend fun archiveWallet(wallet: WalletEntity, archived: Boolean) = dao.setWalletArchived(wallet.id, archived)

    suspend fun saveMovement(movement: FinancialMovementEntity, name: String) =
        dao.saveMovement(movement.copy(description = name.trim(), categoryId = null))

    suspend fun archiveCategory(category: FinanceCategoryEntity) = dao.archiveCategory(category.id)

    suspend fun saveCategory(category: FinanceCategoryEntity) = dao.saveCategory(category)

    suspend fun deleteMovement(movement: FinancialMovementEntity) = dao.deleteMovement(movement)
    suspend fun saveBudget(budget: FinanceBudgetEntity) = dao.saveBudget(budget)
    suspend fun deleteBudget(budget: FinanceBudgetEntity) = dao.deleteBudget(budget)
    suspend fun saveGoal(goal: SavingsGoalEntity) = dao.saveGoal(goal)
    suspend fun deleteGoal(goal: SavingsGoalEntity, refundWalletId: String?) {
        database.withTransaction {
            val saved = dao.totalContributions(goal.id).coerceAtLeast(0L)
            if (saved > 0L) {
                val walletId = refundWalletId ?: return@withTransaction
                dao.saveMovement(FinancialMovementEntity(
                    id = UUID.randomUUID().toString(), kind = "INCOME", state = "COMPLETED",
                    amountMinor = saved, walletId = walletId, categoryId = null,
                    description = "Reembolso al eliminar: ${goal.name}",
                    dateEpochDay = LocalDate.now().toEpochDay(), note = "", createdAtMillis = System.currentTimeMillis()
                ))
            }
            dao.deleteGoalContributions(goal.id)
            dao.deleteGoal(goal)
            goal.categoryId?.let { dao.deleteCategory(it) }
        }
    }
    suspend fun saveGoalContribution(contribution: GoalContributionEntity, goal: SavingsGoalEntity) {
        val walletId = contribution.walletId ?: return
        database.withTransaction {
            val savedBefore = dao.totalContributions(goal.id).coerceAtLeast(0L)
            val isWithdrawal = contribution.amountMinor < 0L
            val amount = kotlin.math.abs(contribution.amountMinor)
            if (amount == 0L || (isWithdrawal && amount > savedBefore)) return@withTransaction
            dao.saveGoalContribution(contribution)
            dao.saveMovement(FinancialMovementEntity(
                id = UUID.randomUUID().toString(), kind = if (isWithdrawal) "INCOME" else "EXPENSE", state = "COMPLETED",
                amountMinor = amount, walletId = walletId, categoryId = goal.categoryId,
                description = "${if (isWithdrawal) "Retiro" else "Aporte"}: ${goal.name}", dateEpochDay = contribution.dateEpochDay,
                note = "", createdAtMillis = System.currentTimeMillis()
            ))
            val savedAfter = dao.totalContributions(goal.id).coerceAtLeast(0L)
            dao.saveGoal(goal.copy(state = if (savedAfter >= goal.targetAmountMinor) "COMPLETED" else "ACTIVE"))
        }
    }
    suspend fun saveTransfer(transfer: FinancialTransferEntity) = dao.saveTransfer(transfer)
    suspend fun deleteTransfer(transfer: FinancialTransferEntity) = dao.deleteTransfer(transfer)
}

package com.kevvyh.hibi.data.finance

import androidx.room.withTransaction
import com.kevvyh.hibi.data.HibiDatabase
import kotlinx.coroutines.flow.Flow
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

    suspend fun saveMovement(movement: FinancialMovementEntity, categoryName: String) {
        database.withTransaction {
            val categoryId = if (categoryName.isBlank()) null else {
                val category = dao.findCategory(categoryName.trim(), movement.kind)
                    ?: FinanceCategoryEntity(UUID.randomUUID().toString(), categoryName.trim(), movement.kind, System.currentTimeMillis())
                dao.saveCategory(category)
                category.id
            }
            dao.saveMovement(movement.copy(categoryId = categoryId))
        }
    }

    suspend fun deleteMovement(movement: FinancialMovementEntity) = dao.deleteMovement(movement)
    suspend fun saveBudget(budget: FinanceBudgetEntity) = dao.saveBudget(budget)
    suspend fun deleteBudget(budget: FinanceBudgetEntity) = dao.deleteBudget(budget)
    suspend fun saveGoal(goal: SavingsGoalEntity) = dao.saveGoal(goal)
    suspend fun saveGoalContribution(contribution: GoalContributionEntity) = dao.saveGoalContribution(contribution)
    suspend fun saveTransfer(transfer: FinancialTransferEntity) = dao.saveTransfer(transfer)
    suspend fun deleteTransfer(transfer: FinancialTransferEntity) = dao.deleteTransfer(transfer)
}

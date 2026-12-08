package com.kevvyh.hibi.data.finance

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Query("SELECT * FROM wallets WHERE archived = 0 ORDER BY createdAtMillis ASC")
    fun observeWallets(): Flow<List<WalletEntity>>

    @Query("SELECT * FROM wallets ORDER BY createdAtMillis ASC")
    fun observeAllWallets(): Flow<List<WalletEntity>>

    @Upsert suspend fun saveWallet(wallet: WalletEntity)
    @Query("UPDATE wallets SET archived = :archived WHERE id = :walletId")
    suspend fun setWalletArchived(walletId: String, archived: Boolean)

    @Query("SELECT * FROM finance_categories ORDER BY name COLLATE NOCASE ASC")
    fun observeCategories(): Flow<List<FinanceCategoryEntity>>

    @Query("SELECT * FROM finance_categories WHERE lower(trim(name)) = lower(trim(:name)) AND (kind = :kind OR kind = 'BOTH') LIMIT 1")
    suspend fun findCategory(name: String, kind: String): FinanceCategoryEntity?

    @Upsert suspend fun saveCategory(category: FinanceCategoryEntity)
    @Query("UPDATE finance_categories SET archived = 1 WHERE id = :categoryId")
    suspend fun archiveCategory(categoryId: String)

    @Query("SELECT * FROM financial_movements ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeMovements(): Flow<List<FinancialMovementEntity>>

    @Upsert suspend fun saveMovement(movement: FinancialMovementEntity)
    @Delete suspend fun deleteMovement(movement: FinancialMovementEntity)

    @Query("SELECT * FROM financial_transfers ORDER BY dateEpochDay DESC, createdAtMillis DESC")
    fun observeTransfers(): Flow<List<FinancialTransferEntity>>
    @Upsert suspend fun saveTransfer(transfer: FinancialTransferEntity)
    @Delete suspend fun deleteTransfer(transfer: FinancialTransferEntity)

    @Query("SELECT * FROM finance_budgets ORDER BY monthEpochDay DESC, categoryName COLLATE NOCASE ASC")
    fun observeBudgets(): Flow<List<FinanceBudgetEntity>>
    @Upsert suspend fun saveBudget(budget: FinanceBudgetEntity)
    @Delete suspend fun deleteBudget(budget: FinanceBudgetEntity)

    @Query("SELECT * FROM savings_goals ORDER BY createdAtMillis DESC")
    fun observeGoals(): Flow<List<SavingsGoalEntity>>
    @Upsert suspend fun saveGoal(goal: SavingsGoalEntity)
    @Delete suspend fun deleteGoal(goal: SavingsGoalEntity)
    @Query("SELECT * FROM goal_contributions ORDER BY dateEpochDay DESC")
    fun observeGoalContributions(): Flow<List<GoalContributionEntity>>
    @Upsert suspend fun saveGoalContribution(contribution: GoalContributionEntity)
    @Query("DELETE FROM goal_contributions WHERE goalId = :goalId")
    suspend fun deleteGoalContributions(goalId: String)
    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM goal_contributions WHERE goalId = :goalId")
    suspend fun totalContributions(goalId: String): Long
    @Query("DELETE FROM finance_categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: String)
    @Query("SELECT COUNT(*) FROM wallets WHERE id = :walletId AND archived = 0")
    suspend fun activeWalletCount(walletId: String): Int
}

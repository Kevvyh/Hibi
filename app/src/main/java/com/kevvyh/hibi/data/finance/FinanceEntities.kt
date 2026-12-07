package com.kevvyh.hibi.data.finance

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "wallets", indices = [Index(value = ["name"], unique = true)])
data class WalletEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currencyCode: String = "CLP",
    val archived: Boolean = false,
    val createdAtMillis: Long
)

@Entity(tableName = "finance_categories", indices = [Index("name"), Index("kind")])
data class FinanceCategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** INCOME, EXPENSE or BOTH */
    val kind: String,
    val createdAtMillis: Long,
    val archived: Boolean = false
)

@Entity(tableName = "financial_movements", indices = [Index(value = ["walletId", "dateEpochDay"]), Index("categoryId")])
data class FinancialMovementEntity(
    @PrimaryKey val id: String,
    val kind: String,
    /** PLANNED or COMPLETED */
    val state: String,
    /** CLP is stored as whole pesos. */
    val amountMinor: Long,
    val walletId: String,
    val categoryId: String?,
    val description: String,
    val dateEpochDay: Long,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "financial_transfers", indices = [Index("sourceWalletId"), Index("destinationWalletId")])
data class FinancialTransferEntity(
    @PrimaryKey val id: String,
    val sourceWalletId: String,
    val destinationWalletId: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "finance_budgets", indices = [Index("monthEpochDay"), Index("walletId")])
data class FinanceBudgetEntity(
    @PrimaryKey val id: String,
    val categoryName: String,
    val limitAmountMinor: Long,
    val monthEpochDay: Long,
    val walletId: String?,
    val createdAtMillis: Long
)

@Entity(tableName = "savings_goals", indices = [Index("state")])
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmountMinor: Long,
    val targetDateEpochDay: Long?,
    /** ACTIVE, COMPLETED or CANCELLED */
    val state: String,
    val createdAtMillis: Long,
    val categoryId: String? = null
)

@Entity(tableName = "goal_contributions", indices = [Index("goalId"), Index("dateEpochDay")])
data class GoalContributionEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amountMinor: Long,
    val dateEpochDay: Long,
    val note: String = "",
    val walletId: String? = null
)

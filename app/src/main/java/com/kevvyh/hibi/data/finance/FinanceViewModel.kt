package com.kevvyh.hibi.data.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FinanceViewModel(private val repository: FinanceRepository) : ViewModel() {
    val wallets = repository.observeWallets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val allWallets = repository.observeAllWallets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val categories = repository.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val movements = repository.observeMovements().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val budgets = repository.observeBudgets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val goals = repository.observeGoals().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val goalContributions = repository.observeGoalContributions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val transfers = repository.observeTransfers().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveWallet(wallet: WalletEntity) = viewModelScope.launch { repository.saveWallet(wallet) }
    fun archiveWallet(wallet: WalletEntity, archived: Boolean) = viewModelScope.launch { repository.archiveWallet(wallet, archived) }
    fun saveMovement(movement: FinancialMovementEntity, categoryName: String) = viewModelScope.launch { repository.saveMovement(movement, categoryName) }
    fun deleteMovement(movement: FinancialMovementEntity) = viewModelScope.launch { repository.deleteMovement(movement) }
    fun archiveCategory(category: FinanceCategoryEntity) = viewModelScope.launch { repository.archiveCategory(category) }
    fun saveCategory(category: FinanceCategoryEntity) = viewModelScope.launch { repository.saveCategory(category) }
    fun saveBudget(budget: FinanceBudgetEntity) = viewModelScope.launch { repository.saveBudget(budget) }
    fun deleteBudget(budget: FinanceBudgetEntity) = viewModelScope.launch { repository.deleteBudget(budget) }
    fun saveGoal(goal: SavingsGoalEntity) = viewModelScope.launch { repository.saveGoal(goal) }
    fun deleteGoal(goal: SavingsGoalEntity, refundWalletId: String?) = viewModelScope.launch { repository.deleteGoal(goal, refundWalletId) }
    fun saveGoalContribution(contribution: GoalContributionEntity, goal: SavingsGoalEntity) = viewModelScope.launch { repository.saveGoalContribution(contribution, goal) }
    fun saveTransfer(transfer: FinancialTransferEntity) = viewModelScope.launch { repository.saveTransfer(transfer) }
    fun deleteTransfer(transfer: FinancialTransferEntity) = viewModelScope.launch { repository.deleteTransfer(transfer) }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(FinanceViewModel::class.java)) return FinanceViewModel(repository) as T
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

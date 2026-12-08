package com.kevvyh.hibi.data.checkin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CheckInViewModel(private val repository: CheckInRepository) : ViewModel() {
    val checkIns = repository.checkIns.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun answerNo(day: Long, slot: CheckInSlot) = viewModelScope.launch { repository.answerNo(day, slot) }
    fun answerYesNote(day: Long, slot: CheckInSlot, note: String) = viewModelScope.launch { repository.answerYesNote(day, slot, note) }
    fun answerYesExpense(day: Long, slot: CheckInSlot, name: String, amountMinor: Long, walletId: String) =
        viewModelScope.launch { repository.answerYesExpense(day, slot, name, amountMinor, walletId) }
    fun answerYesActivity(day: Long, slot: CheckInSlot, title: String) =
        viewModelScope.launch { repository.answerYesActivity(day, slot, title) }

    class Factory(private val repository: CheckInRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CheckInViewModel::class.java)) return CheckInViewModel(repository) as T
            throw IllegalArgumentException("ViewModel no reconocido: ${modelClass.name}")
        }
    }
}

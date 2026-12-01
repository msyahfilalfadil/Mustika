package com.example.mustika.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mustika.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SettingsRepository(application)

    val notifOrder: StateFlow<Boolean> = repository.notifOrderFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val notifReturn: StateFlow<Boolean> = repository.notifReturnFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val notifStock: StateFlow<Boolean> = repository.notifStockFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val autoLogoutMinutes: StateFlow<Int> = repository.autoLogoutMinutesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 15
    )

    fun setNotifOrder(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifOrder(enabled)
        }
    }

    fun setNotifReturn(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifReturn(enabled)
        }
    }

    fun setNotifStock(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotifStock(enabled)
        }
    }

    fun setAutoLogoutMinutes(minutes: Int) {
        viewModelScope.launch {
            repository.setAutoLogoutMinutes(minutes)
        }
    }
}

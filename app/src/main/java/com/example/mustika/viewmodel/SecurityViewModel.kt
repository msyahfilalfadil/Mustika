package com.example.mustika.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mustika.data.SecurityRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SecurityViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SecurityRepository(application)

    val appLockEnabled: StateFlow<Boolean> = repository.appLockEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val appPinHash: StateFlow<String> = repository.appPinHashFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val biometricEnabled: StateFlow<Boolean> = repository.biometricEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val autoLockDuration: StateFlow<Int> = repository.autoLockDurationFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAppLockEnabled(enabled)
        }
    }

    fun setAppPin(pin: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.setAppPin(pin)
            onComplete()
        }
    }

    fun clearAppPin(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            repository.clearAppPin()
            onComplete()
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
        }
    }

    fun setAutoLockDuration(minutes: Int) {
        viewModelScope.launch {
            repository.setAutoLockDuration(minutes)
        }
    }

    fun verifyPin(inputPin: String, storedHash: String): Boolean {
        return repository.verifyPin(inputPin, storedHash)
    }
}

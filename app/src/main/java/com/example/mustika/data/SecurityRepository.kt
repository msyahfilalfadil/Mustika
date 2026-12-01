package com.example.mustika.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

val Context.securityDataStore by preferencesDataStore(name = "mma_security")

class SecurityRepository(private val context: Context) {
    companion object {
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_PIN_HASH = stringPreferencesKey("app_pin_hash")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_LOCK_DURATION = intPreferencesKey("auto_lock_duration") // 0 = Langsung, 1 = 1 menit, 5 = 5 menit
    }

    val appLockEnabledFlow: Flow<Boolean> = context.securityDataStore.data.map { prefs ->
        prefs[APP_LOCK_ENABLED] ?: false
    }

    val appPinHashFlow: Flow<String> = context.securityDataStore.data.map { prefs ->
        prefs[APP_PIN_HASH] ?: ""
    }

    val biometricEnabledFlow: Flow<Boolean> = context.securityDataStore.data.map { prefs ->
        prefs[BIOMETRIC_ENABLED] ?: false
    }

    val autoLockDurationFlow: Flow<Int> = context.securityDataStore.data.map { prefs ->
        prefs[AUTO_LOCK_DURATION] ?: 0
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.securityDataStore.edit { prefs ->
            prefs[APP_LOCK_ENABLED] = enabled
        }
    }

    suspend fun setAppPin(pin: String) {
        val hashed = hashPin(pin)
        context.securityDataStore.edit { prefs ->
            prefs[APP_PIN_HASH] = hashed
        }
    }

    suspend fun clearAppPin() {
        context.securityDataStore.edit { prefs ->
            prefs[APP_PIN_HASH] = ""
            prefs[APP_LOCK_ENABLED] = false
            prefs[BIOMETRIC_ENABLED] = false
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.securityDataStore.edit { prefs ->
            prefs[BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setAutoLockDuration(minutes: Int) {
        context.securityDataStore.edit { prefs ->
            prefs[AUTO_LOCK_DURATION] = minutes
        }
    }

    fun verifyPin(inputPin: String, storedHash: String): Boolean {
        if (storedHash.isEmpty()) return false
        return hashPin(inputPin) == storedHash
    }

    private fun hashPin(pin: String): String {
        val bytes = pin.toByteArray(Charsets.UTF_8)
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(bytes)
        return digest.fold("") { str, it -> str + "%02x".format(it) }
    }
}

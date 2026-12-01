package com.example.mustika.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.accountPrefsDataStore by preferencesDataStore(name = "mma_account_prefs")

class AccountPrefsRepository(private val context: Context, private val userId: String) {
    private val pinHashKey = stringPreferencesKey("pref_${userId}_pin_hash")
    private val pinSaltKey = stringPreferencesKey("pref_${userId}_pin_salt")
    private val biometricKey = booleanPreferencesKey("pref_${userId}_biometric")
    private val autoLogoutKey = intPreferencesKey("pref_${userId}_autologout")
    private val languageKey = stringPreferencesKey("pref_${userId}_language")
    private val notifOrderKey = booleanPreferencesKey("pref_${userId}_notif_order")
    private val notifReturnKey = booleanPreferencesKey("pref_${userId}_notif_return")
    private val notifStockKey = booleanPreferencesKey("pref_${userId}_notif_stock")

    val pinHashFlow: Flow<String> = context.accountPrefsDataStore.data.map { it[pinHashKey] ?: "" }
    val pinSaltFlow: Flow<String> = context.accountPrefsDataStore.data.map { it[pinSaltKey] ?: "" }
    val biometricFlow: Flow<Boolean> = context.accountPrefsDataStore.data.map { it[biometricKey] ?: false }
    val autoLogoutFlow: Flow<Int> = context.accountPrefsDataStore.data.map { it[autoLogoutKey] ?: 15 }
    val languageFlow: Flow<String> = context.accountPrefsDataStore.data.map { it[languageKey] ?: "id" }
    val notifOrderFlow: Flow<Boolean> = context.accountPrefsDataStore.data.map { it[notifOrderKey] ?: true }
    val notifReturnFlow: Flow<Boolean> = context.accountPrefsDataStore.data.map { it[notifReturnKey] ?: true }
    val notifStockFlow: Flow<Boolean> = context.accountPrefsDataStore.data.map { it[notifStockKey] ?: true }

    suspend fun setPin(hash: String, salt: String) {
        context.accountPrefsDataStore.edit {
            it[pinHashKey] = hash
            it[pinSaltKey] = salt
        }
    }

    suspend fun clearPin() {
        context.accountPrefsDataStore.edit {
            it[pinHashKey] = ""
            it[pinSaltKey] = ""
            it[biometricKey] = false
        }
    }

    suspend fun setBiometric(enabled: Boolean) {
        context.accountPrefsDataStore.edit { it[biometricKey] = enabled }
    }

    suspend fun setAutoLogout(minutes: Int) {
        context.accountPrefsDataStore.edit { it[autoLogoutKey] = minutes }
    }

    suspend fun setLanguage(lang: String) {
        context.accountPrefsDataStore.edit { it[languageKey] = lang }
    }

    suspend fun setNotifOrder(enabled: Boolean) {
        context.accountPrefsDataStore.edit { it[notifOrderKey] = enabled }
    }

    suspend fun setNotifReturn(enabled: Boolean) {
        context.accountPrefsDataStore.edit { it[notifReturnKey] = enabled }
    }

    suspend fun setNotifStock(enabled: Boolean) {
        context.accountPrefsDataStore.edit { it[notifStockKey] = enabled }
    }
}

package com.example.mustika.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore by preferencesDataStore(name = "mma_settings")

class SettingsRepository(private val context: Context) {
    companion object {
        val NOTIF_ORDER = booleanPreferencesKey("notif_order")
        val NOTIF_RETURN = booleanPreferencesKey("notif_return")
        val NOTIF_STOCK = booleanPreferencesKey("notif_stock")
        val AUTO_LOGOUT_MINUTES = intPreferencesKey("auto_logout_minutes") // 5, 15, 30, 0 (tidak pernah)
    }

    val notifOrderFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[NOTIF_ORDER] ?: true
    }

    val notifReturnFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[NOTIF_RETURN] ?: true
    }

    val notifStockFlow: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[NOTIF_STOCK] ?: true
    }

    val autoLogoutMinutesFlow: Flow<Int> = context.settingsDataStore.data.map { prefs ->
        prefs[AUTO_LOGOUT_MINUTES] ?: 15
    }

    suspend fun setNotifOrder(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[NOTIF_ORDER] = enabled
        }
    }

    suspend fun setNotifReturn(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[NOTIF_RETURN] = enabled
        }
    }

    suspend fun setNotifStock(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[NOTIF_STOCK] = enabled
        }
    }

    suspend fun setAutoLogoutMinutes(minutes: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[AUTO_LOGOUT_MINUTES] = minutes
        }
    }
}

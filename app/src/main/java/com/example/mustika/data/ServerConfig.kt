package com.example.mustika.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

val Context.serverConfigDataStore by preferencesDataStore(name = "mma_server_config")

object ServerConfig {
    private val BASE_URL_KEY = stringPreferencesKey("server_base_url")
    const val DEFAULT_URL = "http://10.0.2.2/mma_api/"

    fun getBaseUrlFlow(context: Context): Flow<String> {
        return context.serverConfigDataStore.data.map { prefs ->
            prefs[BASE_URL_KEY] ?: DEFAULT_URL
        }
    }

    fun getBaseUrl(context: Context): String {
        return runBlocking {
            context.serverConfigDataStore.data.map { prefs ->
                prefs[BASE_URL_KEY] ?: DEFAULT_URL
            }.first()
        }
    }

    suspend fun setBaseUrl(context: Context, url: String) {
        val cleanUrl = if (url.endsWith("/")) url else "$url/"
        context.serverConfigDataStore.edit { prefs ->
            prefs[BASE_URL_KEY] = cleanUrl
        }
    }
}

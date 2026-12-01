package com.example.mustika.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class AppLanguage(val label: String, val code: String) {
    INDONESIA("Bahasa Indonesia", "id"),
    ENGLISH("English", "en")
}

object LanguageManager {
    var currentLanguage by mutableStateOf(AppLanguage.INDONESIA)

    fun t(id: String, en: String): String {
        return if (currentLanguage == AppLanguage.INDONESIA) id else en
    }
}

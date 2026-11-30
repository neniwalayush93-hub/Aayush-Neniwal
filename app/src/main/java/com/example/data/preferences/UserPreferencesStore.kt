package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.storePrefs by preferencesDataStore(name = "aayush_store_prefs")

enum class AppLanguage(val code: String, val label: String, val shortTag: String) {
    HINDI("hi", "हिन्दी (Hindi)", "हिं"),
    ENGLISH("en", "English", "EN"),
    MARATHI("mr", "मराठी (Marathi)", "मरा"),
    BENGALI("bn", "বাংলা (Bengali)", "বাং"),
    TAMIL("ta", "தமிழ் (Tamil)", "தமி"),
    TELUGU("te", "తెలుగు (Telugu)", "తె"),
    GUJARATI("gu", "ગુજરાતી (Gujarati)", "ગુજ"),
    PUNJABI("pa", "ਪੰਜਾਬੀ (Punjabi)", "ਪੰ"),
    SPANISH("es", "Español (Spanish)", "ES"),
    FRENCH("fr", "Français (French)", "FR");

    companion object {
        val ALL_CODES: Set<String> = entries.map { it.code }.toSet()

        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: HINDI
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.HINDI,
    val darkTheme: Boolean = true
)

class UserPreferencesStore(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("language_code")
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")

    val settingsFlow: Flow<UserSettings> = context.storePrefs.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromCode(prefs[keyLanguage]),
            darkTheme = prefs[keyDarkTheme] ?: true
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.storePrefs.edit { prefs ->
            prefs[keyLanguage] = language.code
        }
    }

    suspend fun setDarkTheme(darkTheme: Boolean) {
        context.storePrefs.edit { prefs ->
            prefs[keyDarkTheme] = darkTheme
        }
    }
}

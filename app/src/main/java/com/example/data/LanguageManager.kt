package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class LanguageManager(private val context: Context) {
    companion object {
        val LANGUAGE_KEY = stringPreferencesKey("ui_language")
        val PREMIUM_UNLOCKED_KEY = stringPreferencesKey("premium_unlocked")
    }

    val selectedLanguage: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[LANGUAGE_KEY] ?: getSystemDefaultLanguage()
    }

    val isPremium: Flow<Boolean> = context.dataStore.data.map { preferences ->
        (preferences[PREMIUM_UNLOCKED_KEY] ?: "false").toBoolean()
    }

    suspend fun setLanguage(languageCode: String) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = languageCode
        }
    }

    suspend fun setPremium(unlocked: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PREMIUM_UNLOCKED_KEY] = unlocked.toString()
        }
    }

    private fun getSystemDefaultLanguage(): String {
        val systemLocale = Locale.getDefault().language
        return when (systemLocale) {
            "mr" -> "mr"
            "hi" -> "hi"
            "en" -> "en"
            else -> "hi" // Fallback to Hindi if unsupported
        }
    }
}

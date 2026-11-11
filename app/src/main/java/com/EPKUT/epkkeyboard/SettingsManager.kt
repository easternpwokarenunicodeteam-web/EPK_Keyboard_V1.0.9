package com.EPKUT.epkkeyboard

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.EPKUT.epkkeyboard.ui.KeyboardLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {
    companion object {
        val SELECTED_LANGUAGES = stringSetPreferencesKey("selected_languages")
        val TAP_SOUND_ENABLED = booleanPreferencesKey("tap_sound_enabled")
        val IS_APP_DARK_MODE = booleanPreferencesKey("is_app_dark_mode")
        val KEEP_SOFT_KEYBOARD_VISIBLE = booleanPreferencesKey("keep_soft_keyboard_visible")
    }

    val selectedLanguages: Flow<List<KeyboardLanguage>> = context.dataStore.data
        .map { preferences ->
            val languages = preferences[SELECTED_LANGUAGES] ?: setOf(
                KeyboardLanguage.ENGLISH.name,
                KeyboardLanguage.BURMESE.name,
                KeyboardLanguage.EASTERN_PWO.name
            )
            languages.mapNotNull { 
                try {
                    KeyboardLanguage.valueOf(it)
                } catch (e: IllegalArgumentException) {
                    null
                }
            }.ifEmpty {
                listOf(KeyboardLanguage.ENGLISH, KeyboardLanguage.BURMESE, KeyboardLanguage.EASTERN_PWO)
            }.sortedBy { it.ordinal }
        }

    val isTapSoundEnabled: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[TAP_SOUND_ENABLED] ?: false
        }

    val isAppDarkMode: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[IS_APP_DARK_MODE] ?: false // Default to Light mode as requested (white mode)
        }

    val keepSoftKeyboardVisible: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[KEEP_SOFT_KEYBOARD_VISIBLE] ?: true
        }

    suspend fun updateSelectedLanguages(languages: List<KeyboardLanguage>) {
        context.dataStore.edit { preferences ->
            preferences[SELECTED_LANGUAGES] = languages.map { it.name }.toSet()
        }
    }

    suspend fun setTapSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[TAP_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setAppDarkMode(isDark: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_APP_DARK_MODE] = isDark
        }
    }

    suspend fun setKeepSoftKeyboardVisible(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEEP_SOFT_KEYBOARD_VISIBLE] = enabled
        }
    }
}

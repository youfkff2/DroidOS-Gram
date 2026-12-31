package com.droidosgram.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.droidosgram.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "droidosgram_settings")

class SettingsStore(private val context: Context) {

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[KEY_THEME_MODE]) {
            ThemeMode.Light.name -> ThemeMode.Light
            ThemeMode.Dark.name -> ThemeMode.Dark
            else -> ThemeMode.System
        }
    }

    val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAPTICS] ?: true
    }

    val lastSessionMode: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_SESSION_MODE]
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_HAPTICS] = enabled }
    }

    suspend fun setSessionMode(mode: String?) {
        context.dataStore.edit { prefs ->
            if (mode == null) prefs.remove(KEY_SESSION_MODE) else prefs[KEY_SESSION_MODE] = mode
        }
    }

    suspend fun savedApiId(): Int = context.dataStore.data.first()[KEY_API_ID] ?: 0

    suspend fun savedApiHash(): String = context.dataStore.data.first()[KEY_API_HASH] ?: ""

    suspend fun saveCredentials(apiId: Int, apiHash: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_API_ID] = apiId
            prefs[KEY_API_HASH] = apiHash
        }
    }

    suspend fun clearCredentials() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_API_ID)
            prefs.remove(KEY_API_HASH)
        }
    }

    private companion object {
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_HAPTICS = booleanPreferencesKey("haptics_enabled")
        val KEY_SESSION_MODE = stringPreferencesKey("session_mode")
        val KEY_API_ID = intPreferencesKey("dev_api_id")
        val KEY_API_HASH = stringPreferencesKey("dev_api_hash")
    }
}

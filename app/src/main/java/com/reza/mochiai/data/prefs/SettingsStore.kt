package com.reza.mochiai.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mochi_settings")

/** Theme + small UI state. API keys are NOT here — see SecureStore. */
class SettingsStore(context: Context) {
    private val store = context.dataStore

    val darkTheme: Flow<Boolean> = store.data.map { it[KEY_DARK_THEME] ?: false }

    suspend fun setDarkTheme(dark: Boolean) {
        store.edit { it[KEY_DARK_THEME] = dark }
    }

    companion object {
        private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    }
}

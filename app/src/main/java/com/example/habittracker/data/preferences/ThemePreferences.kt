package com.example.habittracker.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeOption { System, Light, Dark }

class ThemePreferences(private val context: Context) {

    val themeFlow: Flow<ThemeOption> = context.dataStore.data.map { prefs ->
        when (prefs[KEY_THEME]) {
            ThemeOption.Light.name -> ThemeOption.Light
            ThemeOption.Dark.name -> ThemeOption.Dark
            else -> ThemeOption.System
        }
    }

    suspend fun setTheme(option: ThemeOption) {
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME] = option.name
        }
    }

    companion object {
        private val Context.dataStore by preferencesDataStore(name = "theme_prefs")
        private val KEY_THEME = stringPreferencesKey("theme")
    }
}

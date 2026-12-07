package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "split_that_prefs"
)

class ThemePreferencesRepository(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("is_dark_mode")

    // Default to premium dark theme as requested in the specification
    val isDarkMode: Flow<Boolean> = context.themeDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: true
    }

    suspend fun toggleTheme(currentlyDark: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[darkModeKey] = !currentlyDark
        }
    }
}

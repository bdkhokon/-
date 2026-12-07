package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "amar_dokan_prefs")

class ThemePreferences(private val context: Context) {
  private val darkThemeKey = booleanPreferencesKey("is_dark_theme")

  val isDarkThemeFlow: Flow<Boolean> =
    context.themeDataStore.data.map { prefs -> prefs[darkThemeKey] ?: false }

  suspend fun toggleDarkTheme(current: Boolean) {
    context.themeDataStore.edit { prefs -> prefs[darkThemeKey] = !current }
  }
}

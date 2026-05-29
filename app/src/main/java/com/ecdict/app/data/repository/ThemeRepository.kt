package com.ecdict.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ecdict.app.ui.theme.AppThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class ThemeRepository(private val context: Context) {

    private val THEME_KEY = intPreferencesKey("app_theme_style")

    val themeStyle: Flow<AppThemeStyle> = context.settingsStore.data.map { prefs ->
        val index = prefs[THEME_KEY] ?: 0
        AppThemeStyle.entries.getOrElse(index) { AppThemeStyle.BRITISH_GARDEN }
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        context.settingsStore.edit { prefs ->
            prefs[THEME_KEY] = style.ordinal
        }
    }
}

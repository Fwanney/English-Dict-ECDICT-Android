package com.ecdict.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ecdict.app.data.audio.Accent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accentStore: DataStore<Preferences> by preferencesDataStore(name = "accent")

class AccentRepository(private val context: Context) {

    private val ACCENT_KEY = intPreferencesKey("tts_accent")

    val accent: Flow<Accent> = context.accentStore.data.map { prefs ->
        val ordinal = prefs[ACCENT_KEY] ?: 0
        Accent.entries.getOrElse(ordinal) { Accent.US }
    }

    suspend fun setAccent(accent: Accent) {
        context.accentStore.edit { prefs ->
            prefs[ACCENT_KEY] = accent.ordinal
        }
    }
}

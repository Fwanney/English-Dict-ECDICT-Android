package com.ecdict.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "history")

class HistoryRepository(private val context: Context) {

    private val HISTORY_KEY = stringSetPreferencesKey("search_history")

    val history: Flow<List<String>> = context.dataStore.data.map { prefs ->
        prefs[HISTORY_KEY]
            ?.toList()
            .orEmpty()
            .reversed()
    }

    suspend fun addEntry(word: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[HISTORY_KEY]?.toMutableSet() ?: mutableSetOf()
            current.add(word.lowercase().trim())
            prefs[HISTORY_KEY] = current
        }
    }

    suspend fun removeEntry(word: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[HISTORY_KEY]?.toMutableSet() ?: mutableSetOf()
            current.remove(word.lowercase().trim())
            prefs[HISTORY_KEY] = current
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { prefs ->
            prefs.remove(HISTORY_KEY)
        }
    }
}

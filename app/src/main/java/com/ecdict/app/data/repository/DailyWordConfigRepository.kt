package com.ecdict.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dailyWordStore: DataStore<Preferences> by preferencesDataStore(name = "daily_word_config")

class DailyWordConfigRepository(private val context: Context) {

    private val TAGS_KEY = stringSetPreferencesKey("daily_word_tags")
    private val COUNT_KEY = intPreferencesKey("daily_word_count")

    val selectedTags: Flow<Set<String>> = context.dailyWordStore.data.map { prefs ->
        prefs[TAGS_KEY] ?: emptySet()
    }

    val wordCount: Flow<Int> = context.dailyWordStore.data.map { prefs ->
        prefs[COUNT_KEY] ?: 1
    }

    suspend fun setSelectedTags(tags: Set<String>) {
        context.dailyWordStore.edit { prefs ->
            prefs[TAGS_KEY] = tags
        }
    }

    suspend fun setWordCount(count: Int) {
        context.dailyWordStore.edit { prefs ->
            prefs[COUNT_KEY] = count.coerceIn(1, 10)
        }
    }
}

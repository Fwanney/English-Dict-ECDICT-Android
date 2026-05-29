package com.ecdict.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.bookmarkStore: DataStore<Preferences> by preferencesDataStore(name = "bookmarks")

data class BookmarkCollection(
    val id: String,
    val name: String,
    val words: List<String>
)

class BookmarkRepository(private val context: Context) {

    private val COLLECTIONS_KEY = stringPreferencesKey("bookmark_collections")

    val collections: Flow<List<BookmarkCollection>> = context.bookmarkStore.data.map { prefs ->
        val json = prefs[COLLECTIONS_KEY] ?: return@map listOf(
            BookmarkCollection(id = "default", name = "默认收藏", words = emptyList())
        )
        try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val wordsArr = obj.getJSONArray("words")
                val words = (0 until wordsArr.length()).map { j -> wordsArr.getString(j) }
                BookmarkCollection(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    words = words
                )
            }
        } catch (e: Exception) {
            listOf(BookmarkCollection(id = "default", name = "默认收藏", words = emptyList()))
        }
    }

    suspend fun addToCollection(collectionId: String, word: String) {
        context.bookmarkStore.edit { prefs ->
            val collections = getCollectionsFromPrefs(prefs)
            val updated = collections.map { col ->
                if (col.id == collectionId) col.copy(words = (col.words + word.lowercase().trim()).distinct())
                else col
            }
            prefs[COLLECTIONS_KEY] = serializeCollections(updated)
        }
    }

    suspend fun removeFromCollection(collectionId: String, word: String) {
        context.bookmarkStore.edit { prefs ->
            val collections = getCollectionsFromPrefs(prefs)
            val updated = collections.map { col ->
                if (col.id == collectionId) col.copy(words = col.words.filter { it != word.lowercase().trim() })
                else col
            }
            prefs[COLLECTIONS_KEY] = serializeCollections(updated)
        }
    }

    suspend fun createCollection(name: String): BookmarkCollection {
        val id = java.util.UUID.randomUUID().toString().take(8)
        val newCol = BookmarkCollection(id = id, name = name, words = emptyList())
        context.bookmarkStore.edit { prefs ->
            val collections = getCollectionsFromPrefs(prefs).toMutableList()
            collections.add(newCol)
            prefs[COLLECTIONS_KEY] = serializeCollections(collections)
        }
        return newCol
    }

    suspend fun renameCollection(collectionId: String, newName: String) {
        context.bookmarkStore.edit { prefs ->
            val collections = getCollectionsFromPrefs(prefs).map { col ->
                if (col.id == collectionId) col.copy(name = newName) else col
            }
            prefs[COLLECTIONS_KEY] = serializeCollections(collections)
        }
    }

    suspend fun deleteCollection(collectionId: String) {
        context.bookmarkStore.edit { prefs ->
            val collections = getCollectionsFromPrefs(prefs).filter { it.id != collectionId }
            prefs[COLLECTIONS_KEY] = serializeCollections(collections)
        }
    }

    fun getWordCollections(word: String): Flow<Set<String>> = collections.map { cols ->
        cols.filter { word.lowercase().trim() in it.words }.map { it.id }.toSet()
    }

    private fun getCollectionsFromPrefs(prefs: Preferences): List<BookmarkCollection> {
        val json = prefs[COLLECTIONS_KEY] ?: return listOf(
            BookmarkCollection(id = "default", name = "默认收藏", words = emptyList())
        )
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val wordsArr = obj.getJSONArray("words")
                val words = (0 until wordsArr.length()).map { j -> wordsArr.getString(j) }
                BookmarkCollection(obj.getString("id"), obj.getString("name"), words)
            }
        } catch (e: Exception) {
            listOf(BookmarkCollection(id = "default", name = "默认收藏", words = emptyList()))
        }
    }

    private fun serializeCollections(collections: List<BookmarkCollection>): String {
        val arr = JSONArray()
        collections.forEach { col ->
            val obj = JSONObject()
            obj.put("id", col.id)
            obj.put("name", col.name)
            obj.put("words", JSONArray(col.words))
            arr.put(obj)
        }
        return arr.toString()
    }
}

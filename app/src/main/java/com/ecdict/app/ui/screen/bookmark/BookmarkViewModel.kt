package com.ecdict.app.ui.screen.bookmark

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.repository.BookmarkCollection
import com.ecdict.app.data.repository.BookmarkRepository
import com.ecdict.app.data.repository.DictRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CollectionWithEntries(
    val collection: BookmarkCollection,
    val entries: List<DictEntry?>
)

class BookmarkViewModel(application: Application) : AndroidViewModel(application) {

    private val bookmarkRepository = BookmarkRepository(application)
    private val dictRepository = DictRepository(DictDatabaseHelper(application))

    private val _collections = MutableStateFlow<List<BookmarkCollection>>(emptyList())
    val collections: StateFlow<List<BookmarkCollection>> = _collections.asStateFlow()

    private val _collectionsWithEntries = MutableStateFlow<List<CollectionWithEntries>>(emptyList())
    val collectionsWithEntries: StateFlow<List<CollectionWithEntries>> = _collectionsWithEntries.asStateFlow()

    init {
        viewModelScope.launch {
            bookmarkRepository.collections.collect { cols ->
                _collections.value = cols
                _collectionsWithEntries.value = cols.map { col ->
                    CollectionWithEntries(
                        collection = col,
                        entries = col.words.map { dictRepository.queryWord(it) }
                    )
                }
            }
        }
    }

    fun removeFromCollection(collectionId: String, word: String) {
        viewModelScope.launch { bookmarkRepository.removeFromCollection(collectionId, word) }
    }

    fun createCollection(name: String) {
        viewModelScope.launch { bookmarkRepository.createCollection(name) }
    }

    fun renameCollection(collectionId: String, newName: String) {
        viewModelScope.launch { bookmarkRepository.renameCollection(collectionId, newName) }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch { bookmarkRepository.deleteCollection(collectionId) }
    }
}

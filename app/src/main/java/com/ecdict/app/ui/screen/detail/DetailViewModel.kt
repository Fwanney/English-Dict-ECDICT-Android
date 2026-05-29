package com.ecdict.app.ui.screen.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.model.ExampleSentence
import com.ecdict.app.data.repository.BookmarkCollection
import com.ecdict.app.data.repository.BookmarkRepository
import com.ecdict.app.data.repository.DictRepository
import com.ecdict.app.data.repository.ExampleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val dbHelper = DictDatabaseHelper(application)
    private val dictRepository = DictRepository(dbHelper)
    private val bookmarkRepository = BookmarkRepository(application)
    private val exampleRepository = ExampleRepository(application)

    val word: String = savedStateHandle.get<String>("word") ?: ""

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private val _collections = MutableStateFlow<List<BookmarkCollection>>(emptyList())
    val collections: StateFlow<List<BookmarkCollection>> = _collections.asStateFlow()

    private val _sentences = MutableStateFlow<List<ExampleSentence>>(emptyList())
    val sentences: StateFlow<List<ExampleSentence>> = _sentences.asStateFlow()

    init {
        loadWord(word)
        viewModelScope.launch {
            bookmarkRepository.collections.collect { cols ->
                _collections.value = cols
            }
        }
        loadExampleSentences(word)
    }

    private fun loadWord(word: String) {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            val entry = dictRepository.queryWord(word)
            if (entry != null) { _uiState.value = DetailUiState.Success(entry); return@launch }
            val lemma = dictRepository.lookupLemma(word)
            if (lemma != null) {
                val lemmaEntry = dictRepository.queryWord(lemma)
                if (lemmaEntry != null) { _uiState.value = DetailUiState.LemmaResult(lemmaEntry, word, lemma); return@launch }
            }
            _uiState.value = DetailUiState.NotFound(word)
        }
    }

    fun toggleBookmark(collectionId: String) {
        viewModelScope.launch {
            val cols = bookmarkRepository.collections.first()
            val col = cols.find { it.id == collectionId } ?: return@launch
            if (word.lowercase().trim() in col.words) {
                bookmarkRepository.removeFromCollection(collectionId, word)
            } else {
                bookmarkRepository.addToCollection(collectionId, word)
            }
        }
    }

    fun isWordInCollection(collectionId: String): Boolean {
        return _collections.value.find { it.id == collectionId }?.words?.contains(word.lowercase().trim()) ?: false
    }

    private fun loadExampleSentences(word: String) {
        viewModelScope.launch {
            val sentences = exampleRepository.getSentences(word)
            _sentences.value = sentences
        }
    }
}

sealed class DetailUiState {
    object Loading : DetailUiState()
    data class Success(val entry: DictEntry) : DetailUiState()
    data class LemmaResult(val entry: DictEntry, val searchedWord: String, val lemma: String) : DetailUiState()
    data class NotFound(val word: String) : DetailUiState()
}

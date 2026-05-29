package com.ecdict.app.ui.screen.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.repository.DictRepository
import com.ecdict.app.data.repository.HistoryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val dictRepository = DictRepository(DictDatabaseHelper(application))
    private val historyRepository = HistoryRepository(application)

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _suggestions = MutableStateFlow<List<DictEntry>>(emptyList())
    val suggestions: StateFlow<List<DictEntry>> = _suggestions.asStateFlow()

    private val _searchState = MutableStateFlow<SearchState>(SearchState.Idle)
    val searchState: StateFlow<SearchState> = _searchState.asStateFlow()

    private val _history = MutableStateFlow<List<String>>(emptyList())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            historyRepository.history.collect { items -> _history.value = items.take(20) }
        }
    }

    fun onQueryChanged(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _suggestions.value = emptyList()
            _searchState.value = SearchState.Idle
            return
        }
        searchJob = viewModelScope.launch {
            delay(300)
            val results = if (dictRepository.containsChinese(newQuery)) {
                dictRepository.searchByTranslation(newQuery, limit = 50)
            } else {
                dictRepository.searchSuggestions(newQuery, limit = 20)
            }
            _suggestions.value = results
            _searchState.value = if (results.isEmpty()) SearchState.NoResults else SearchState.HasSuggestions
        }
    }

    fun onSearchSubmit(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _searchState.value = SearchState.Loading
            historyRepository.addEntry(query)

            // For Chinese input, if we have suggestions, navigate to the first one
            if (dictRepository.containsChinese(query)) {
                val results = dictRepository.searchByTranslation(query, limit = 1)
                if (results.isNotEmpty()) {
                    _searchState.value = SearchState.HasExactMatch(results.first())
                    return@launch
                }
                _searchState.value = SearchState.NotFound
                return@launch
            }

            val entry = dictRepository.queryWord(query)
            if (entry != null) { _searchState.value = SearchState.HasExactMatch(entry); return@launch }
            val lemma = dictRepository.lookupLemma(query)
            if (lemma != null) {
                val lemmaEntry = dictRepository.queryWord(lemma)
                if (lemmaEntry != null) { _searchState.value = SearchState.HasExactMatch(lemmaEntry); return@launch }
            }
            _searchState.value = SearchState.NotFound
        }
    }

    fun clearSearch() {
        _query.value = ""
        _suggestions.value = emptyList()
        _searchState.value = SearchState.Idle
    }
}

sealed class SearchState {
    object Idle : SearchState()
    object Loading : SearchState()
    data class HasExactMatch(val entry: DictEntry) : SearchState()
    object HasSuggestions : SearchState()
    object NoResults : SearchState()
    object NotFound : SearchState()
}

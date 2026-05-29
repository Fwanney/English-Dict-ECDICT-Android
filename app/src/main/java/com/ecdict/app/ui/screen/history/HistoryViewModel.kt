package com.ecdict.app.ui.screen.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val historyRepository = HistoryRepository(application)

    private val _historyItems = MutableStateFlow<List<String>>(emptyList())
    val historyItems: StateFlow<List<String>> = _historyItems.asStateFlow()

    init {
        viewModelScope.launch {
            historyRepository.history.collect { items ->
                _historyItems.value = items
            }
        }
    }

    fun removeEntry(word: String) {
        viewModelScope.launch {
            historyRepository.removeEntry(word)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            historyRepository.clearAll()
        }
    }
}

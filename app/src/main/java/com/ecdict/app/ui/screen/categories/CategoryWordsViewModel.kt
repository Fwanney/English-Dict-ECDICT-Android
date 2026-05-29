package com.ecdict.app.ui.screen.categories

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.model.ExamTag
import com.ecdict.app.data.repository.DictRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CategoryWordsViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val dictRepository = DictRepository(DictDatabaseHelper(application))
    val tagKey: String = savedStateHandle.get<String>("tag") ?: ""
    val tagName: String = ExamTag.fromKey(tagKey)?.displayName ?: tagKey
    val totalCount: Int = dictRepository.getTagCount(tagKey)

    private val _words = MutableStateFlow<List<DictEntry>>(emptyList())
    val words: StateFlow<List<DictEntry>> = _words.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private var currentPage = 0
    private val pageSize = 100

    init {
        loadNextPage()
    }

    fun loadNextPage() {
        if (_loading.value || !_hasMore.value) return
        viewModelScope.launch {
            _loading.value = true
            val offset = currentPage * pageSize
            val newWords = dictRepository.getWordsByTag(tagKey, limit = pageSize, offset = offset)
            if (newWords.isNotEmpty()) {
                _words.value = _words.value + newWords
                currentPage++
            }
            _hasMore.value = newWords.size == pageSize
            _loading.value = false
        }
    }
}

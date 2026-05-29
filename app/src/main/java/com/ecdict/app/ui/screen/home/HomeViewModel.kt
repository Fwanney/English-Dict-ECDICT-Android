package com.ecdict.app.ui.screen.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.repository.DailyWordConfigRepository
import com.ecdict.app.data.repository.DictRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val dictRepository = DictRepository(DictDatabaseHelper(application))
    private val dailyConfigRepo = DailyWordConfigRepository(application)

    private val _dailyWords = MutableStateFlow<List<DictEntry>>(emptyList())
    val dailyWords: StateFlow<List<DictEntry>> = _dailyWords.asStateFlow()

    init {
        viewModelScope.launch {
            combine(dailyConfigRepo.selectedTags, dailyConfigRepo.wordCount) { tags, count ->
                Pair(tags, count)
            }.collectLatest { (tags, count) ->
                refreshDailyWords(tags, count)
            }
        }
    }

    private suspend fun refreshDailyWords(tags: Set<String>, count: Int) {
        val seed = LocalDate.now().toEpochDay()
        _dailyWords.value = withContext(Dispatchers.IO) {
            if (tags.isEmpty()) {
                val totalRows = dictRepository.getTotalCount()
                if (totalRows > 0) {
                    (0 until count).map { i ->
                        dictRepository.getWordAtOffset(((seed + i * 7919) % totalRows).toLong())
                    }.filterNotNull()
                } else {
                    emptyList()
                }
            } else {
                dictRepository.getDailyWordsByTags(tags, count, seed)
            }
        }
    }
}

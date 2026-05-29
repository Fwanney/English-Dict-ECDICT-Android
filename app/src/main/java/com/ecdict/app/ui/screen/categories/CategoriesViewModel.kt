package com.ecdict.app.ui.screen.categories

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.ExamTag
import com.ecdict.app.data.repository.DictRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TagInfo(
    val tag: ExamTag,
    val count: Int
)

class CategoriesViewModel(application: Application) : AndroidViewModel(application) {

    private val dictRepository = DictRepository(DictDatabaseHelper(application))

    private val _tagInfos = MutableStateFlow<List<TagInfo>>(emptyList())
    val tagInfos: StateFlow<List<TagInfo>> = _tagInfos.asStateFlow()

    init {
        loadTagCounts()
    }

    private fun loadTagCounts() {
        viewModelScope.launch {
            val infos = ExamTag.entries.map { tag ->
                TagInfo(tag = tag, count = dictRepository.getTagCount(tag.key))
            }.filter { it.count > 0 }
            _tagInfos.value = infos
        }
    }
}

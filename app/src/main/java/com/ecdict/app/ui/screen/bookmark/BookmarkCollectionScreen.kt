package com.ecdict.app.ui.screen.bookmark

import android.app.Application
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecdict.app.data.db.DictDatabaseHelper
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.repository.BookmarkCollection
import com.ecdict.app.data.repository.BookmarkRepository
import com.ecdict.app.data.repository.DictRepository
import com.ecdict.app.ui.component.EmptyState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BookmarkCollectionViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val bookmarkRepository = BookmarkRepository(application)
    private val dictRepository = DictRepository(DictDatabaseHelper(application))
    val collectionId: String = savedStateHandle.get<String>("collectionId") ?: ""

    private val _collection = MutableStateFlow<BookmarkCollection?>(null)
    val collection: StateFlow<BookmarkCollection?> = _collection.asStateFlow()

    private val _entries = MutableStateFlow<List<DictEntry?>>(emptyList())
    val entries: StateFlow<List<DictEntry?>> = _entries.asStateFlow()

    init {
        viewModelScope.launch {
            bookmarkRepository.collections.collect { cols ->
                val col = cols.find { it.id == collectionId }
                _collection.value = col
                _entries.value = col?.words?.map { dictRepository.queryWord(it) } ?: emptyList()
            }
        }
    }

    fun removeWord(word: String) {
        viewModelScope.launch { bookmarkRepository.removeFromCollection(collectionId, word) }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkCollectionScreen(
    onWordClick: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: BookmarkCollectionViewModel = viewModel()
) {
    val collection by viewModel.collection.collectAsState()
    val entries by viewModel.entries.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(collection?.name ?: "收藏栏") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        val validEntries = entries.filterNotNull()
        if (validEntries.isEmpty()) {
            EmptyState(message = "此收藏栏为空", modifier = Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "共 ${validEntries.size} 个单词",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                items(validEntries, key = { it.word }) { entry ->
                    Card(
                        onClick = { onWordClick(entry.word) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                if (!entry.phonetic.isNullOrBlank()) {
                                    Text(entry.phonetic, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (entry.parsedTranslations.isNotEmpty()) {
                                    Text(entry.parsedTranslations.first(), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                }
                            }
                            IconButton(onClick = { viewModel.removeWord(entry.word) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Clear, contentDescription = "移除", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

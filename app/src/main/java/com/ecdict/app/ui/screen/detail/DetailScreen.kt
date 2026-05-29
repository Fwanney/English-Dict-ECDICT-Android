package com.ecdict.app.ui.screen.detail

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecdict.app.EcdictApplication
import com.ecdict.app.data.audio.Accent
import com.ecdict.app.data.audio.TtsError
import com.ecdict.app.data.model.DictEntry
import com.ecdict.app.data.model.ExampleSentence
import com.ecdict.app.data.model.ExamTag
import com.ecdict.app.data.repository.AccentRepository
import com.ecdict.app.ui.component.CollinsStars
import com.ecdict.app.ui.component.EmptyState
import com.ecdict.app.ui.component.ExamTagBadge
import com.ecdict.app.ui.component.FrequencyRank
import com.ecdict.app.ui.component.LoadingIndicator

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    viewModel: DetailViewModel = viewModel()
) {
    val context = LocalContext.current
    val app = context.applicationContext as EcdictApplication
    val ttsManager = remember { app.ttsManager }
    val accentRepo = remember { AccentRepository(context) }
    val accent by accentRepo.accent.collectAsState(initial = Accent.US)

    val uiState by viewModel.uiState.collectAsState()
    val collections by viewModel.collections.collectAsState()
    val sentences by viewModel.sentences.collectAsState()
    var showCollectionPicker by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(ttsManager.isInitialized) }
    var ttsError by remember { mutableStateOf<TtsError?>(null) }
    var playingWord by remember { mutableStateOf<String?>(null) }

    // Init TTS on first detail view
    LaunchedEffect(Unit) {
        if (!ttsManager.isInitialized) {
            ttsManager.init(accent) { ready, error ->
                ttsReady = ready
                ttsError = error
            }
        }
    }

    // Show TTS error dialog
    if (ttsError != null) {
        val installIntent = remember(ttsError) { ttsManager.getInstallIntent() }
        AlertDialog(
            onDismissRequest = { ttsError = null },
            title = { Text("发音功能不可用") },
            text = { Text(ttsError!!.message) },
            confirmButton = {
                if (installIntent != null) {
                    TextButton(onClick = {
                        context.startActivity(installIntent)
                        ttsError = null
                    }) { Text("去下载") }
                }
                TextButton(onClick = { ttsError = null }) { Text("知道了") }
            }
        )
    }

    val onPlayAudio: (String) -> Unit = { word ->
        if (playingWord != null) {
            ttsManager.stop()
            playingWord = null
        } else {
            val currentAccent = accent
            if (!ttsReady) {
                ttsManager.init(currentAccent) { ready, error ->
                    ttsReady = ready
                    ttsError = error
                    if (ready) {
                        playingWord = word
                        ttsManager.play(word, currentAccent,
                            onStart = {},
                            onDone = { playingWord = null },
                            onError = { msg -> ttsError = TtsError.INIT_FAILED; playingWord = null }
                        )
                    }
                }
            } else {
                playingWord = word
                ttsManager.play(word, currentAccent,
                    onStart = {},
                    onDone = { playingWord = null },
                    onError = { msg -> playingWord = null }
                )
            }
        }
    }

    if (showCollectionPicker) {
        CollectionPickerDialog(
            collections = collections,
            isWordInCollection = { viewModel.isWordInCollection(it) },
            onToggle = { viewModel.toggleBookmark(it) },
            onDismiss = { showCollectionPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (uiState is DetailUiState.Success || uiState is DetailUiState.LemmaResult) {
                        IconButton(onClick = { showCollectionPicker = true }) {
                            Icon(
                                imageVector = if (collections.any { it.words.contains(viewModel.word.lowercase().trim()) }) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "收藏",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is DetailUiState.Loading -> LoadingIndicator(modifier = Modifier.padding(padding))
            is DetailUiState.Success -> WordDetailContent(
                entry = state.entry,
                sentences = sentences,
                onPlayAudio = onPlayAudio,
                playingWord = playingWord,
                ttsReady = ttsReady,
                modifier = Modifier.padding(padding)
            )
            is DetailUiState.LemmaResult -> {
                Column(modifier = Modifier.padding(padding)) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Text("\"${state.searchedWord}\" 是 \"${state.lemma}\" 的变形", modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                    WordDetailContent(
                        entry = state.entry,
                        sentences = sentences,
                        onPlayAudio = onPlayAudio,
                        playingWord = playingWord,
                        ttsReady = ttsReady
                    )
                }
            }
            is DetailUiState.NotFound -> EmptyState(message = "词典中未收录 \"${state.word}\"", modifier = Modifier.padding(padding))
        }
    }
}

@Composable
fun CollectionPickerDialog(
    collections: List<com.ecdict.app.data.repository.BookmarkCollection>,
    isWordInCollection: (String) -> Boolean,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择收藏栏") },
        text = {
            if (collections.isEmpty()) {
                Text("暂无收藏栏，请先在收藏页面创建", style = MaterialTheme.typography.bodyMedium)
            } else {
                Column {
                    collections.forEach { col ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = isWordInCollection(col.id), onCheckedChange = { onToggle(col.id) })
                            Text(col.name, style = MaterialTheme.typography.bodyLarge)
                            Spacer(modifier = Modifier.weight(1f))
                            Text("${col.words.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } }
    )
}

@Composable
private fun WordDetailContent(
    entry: DictEntry,
    sentences: List<ExampleSentence>,
    onPlayAudio: (String) -> Unit,
    playingWord: String?,
    ttsReady: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(entry.word, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        if (!entry.phonetic.isNullOrBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(entry.phonetic, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = { onPlayAudio(entry.word) },
                    enabled = ttsReady || playingWord == null,
                    modifier = Modifier.size(32.dp)
                ) {
                    if (playingWord == entry.word) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(Icons.Default.VolumeUp, contentDescription = "发音", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            CollinsStars(entry.collinsStars)
            if (entry.isOxford3000) {
                Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)) {
                    Text("牛津3000", modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.tertiary)
                }
            }
        }
        val tags = entry.examTags.mapNotNull { ExamTag.fromKey(it) }
        if (tags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tags) { tag -> ExamTagBadge(tag = tag) }
            }
        }
        // Show translations (Chinese definitions); fallback to definitions if translations are empty
        val hasDisplayDefinitions = entry.parsedTranslations.isNotEmpty() || entry.parsedDefinitions.isNotEmpty()
        if (hasDisplayDefinitions) {
            Spacer(modifier = Modifier.height(20.dp))
            SectionTitle("释义")
            if (entry.parsedTranslations.isNotEmpty()) {
                entry.parsedTranslations.forEach { trans ->
                    Text(trans, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
            } else {
                entry.parsedDefinitions.forEach { def ->
                    Text(def, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        if (sentences.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            SectionTitle("例句")
            sentences.forEach { sentence ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            sentence.english,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (sentence.chinese.isNotBlank()) {
                            Text(
                                sentence.chinese,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (entry.parsedExchanges.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            SectionTitle("词形变化")
            Column(modifier = Modifier.padding(top = 4.dp)) {
                entry.parsedExchanges.forEach { exchange ->
                    Row(modifier = Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(exchange.typeLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(100.dp))
                        Text(exchange.form, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (entry.bnc != null || entry.frq != null) {
            Spacer(modifier = Modifier.height(20.dp))
            SectionTitle("词频排名")
            Column(modifier = Modifier.padding(top = 4.dp)) {
                FrequencyRank("BNC 词频", entry.bnc)
                Spacer(modifier = Modifier.height(4.dp))
                FrequencyRank("现代词频", entry.frq)
            }
        }
        if (entry.parsedPos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            SectionTitle("词性分布")
            Column(modifier = Modifier.padding(top = 4.dp)) {
                entry.parsedPos.forEach { posEntry ->
                    Row(modifier = Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(posEntry.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text("${posEntry.percentage}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    HorizontalDivider(modifier = Modifier.padding(top = 4.dp, bottom = 4.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
}

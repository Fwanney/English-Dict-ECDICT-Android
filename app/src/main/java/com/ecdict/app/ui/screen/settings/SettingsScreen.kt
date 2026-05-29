package com.ecdict.app.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ecdict.app.data.model.ExamTag
import com.ecdict.app.data.repository.DailyWordConfigRepository
import com.ecdict.app.data.repository.ThemeRepository
import com.ecdict.app.ui.theme.AppThemeStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val themeRepository = remember { ThemeRepository(context) }
    val dailyConfigRepo = remember { DailyWordConfigRepository(context) }
    val scope = rememberCoroutineScope()

    val currentTheme by themeRepository.themeStyle.collectAsState(initial = AppThemeStyle.BRITISH_GARDEN)
    val selectedTags by dailyConfigRepo.selectedTags.collectAsState(initial = emptySet())
    val wordCount by dailyConfigRepo.wordCount.collectAsState(initial = 1)

    var showThemeDialog by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemePickerDialog(
            current = currentTheme,
            onSelect = { style ->
                scope.launch { themeRepository.setThemeStyle(style) }
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showTagDialog) {
        TagMultiSelectDialog(
            selected = selectedTags,
            onConfirm = { tags ->
                scope.launch { dailyConfigRepo.setSelectedTags(tags) }
                showTagDialog = false
            },
            onDismiss = { showTagDialog = false }
        )
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置") }) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("外观主题", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("选择你喜欢的配色方案", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    AppThemeStyle.entries.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { themeRepository.setThemeStyle(style) }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(40.dp),
                                shape = MaterialTheme.shapes.small,
                                color = style.lightScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        modifier = Modifier.size(16.dp),
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = style.lightScheme.secondary
                                    ) {}
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(style.displayName, style = MaterialTheme.typography.bodyLarge)
                                Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (style == currentTheme) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (style != AppThemeStyle.entries.last()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f))
                        }
                    }
                }
            }

            // Daily word settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("每日单词推送", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("设置每日推送的单词类别和数量", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Tag selection
                    Text("推送类别", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(onClick = { showTagDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            if (selectedTags.isEmpty()) "点击选择考试类别"
                            else "已选 ${selectedTags.size} 个类别: ${selectedTags.joinToString(", ") { ExamTag.fromKey(it)?.displayName ?: it }}",
                            maxLines = 2
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Word count
                    Text("每日推送数量", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Slider(
                            value = wordCount.toFloat(),
                            onValueChange = { scope.launch { dailyConfigRepo.setWordCount(it.toInt()) } },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("${wordCount}个", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Pronunciation settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("发音设置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("选择单词发音的口音", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))

                    val accentRepo = remember { com.ecdict.app.data.repository.AccentRepository(context) }
                    val currentAccent by accentRepo.accent.collectAsState(initial = com.ecdict.app.data.audio.Accent.US)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        com.ecdict.app.data.audio.Accent.entries.forEach { accent ->
                            FilterChip(
                                selected = accent == currentAccent,
                                onClick = { scope.launch { accentRepo.setAccent(accent) } },
                                label = { Text(accent.displayName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // About section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("关于 Our blessings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("英汉双解词典", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "基于 ECDICT 开源词典数据库，收录超过 77 万词条。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Bullet("柯林斯星级评分 (0-5)")
                    Bullet("牛津 3000 核心词汇")
                    Bullet("考试大纲标注（中高考/四六级/雅思/托福/GRE/考研）")
                    Bullet("BNC 与现代语料库词频排名")
                    Bullet("词形变化（时态/单复数/比较级等）")
                    Bullet("词形还原查询（went → go）")
                    Bullet("以及我们对你们最真挚的祝福")
                    Bullet("勿忘吾")

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("数据来源", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "ECDICT by Lin Wei (skywind3000)\ngithub.com/skywind3000/ECDICT\nMIT License",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("版本", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("1.0.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Text(
        "  •  $text",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 1.dp)
    )
}

@Composable
fun ThemePickerDialog(
    current: AppThemeStyle,
    onSelect: (AppThemeStyle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择主题风格") },
        text = {
            Column {
                AppThemeStyle.entries.forEach { style ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(style) }
                            .padding(vertical = 12.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = MaterialTheme.shapes.small,
                            color = style.lightScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Surface(
                                    modifier = Modifier.size(16.dp),
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = style.lightScheme.secondary
                                ) {}
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style.displayName, style = MaterialTheme.typography.bodyLarge)
                            Text(style.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (style == current) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}

@Composable
fun TagMultiSelectDialog(
    selected: Set<String>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var tempSelected by remember { mutableStateOf(selected) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择推送类别") },
        text = {
            Column {
                ExamTag.entries.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                tempSelected = if (tag.key in tempSelected)
                                    tempSelected - tag.key else tempSelected + tag.key
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = tag.key in tempSelected,
                            onCheckedChange = { checked ->
                                tempSelected = if (checked)
                                    tempSelected + tag.key else tempSelected - tag.key
                            },
                            colors = CheckboxDefaults.colors(checkedColor = tag.color)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tag.displayName, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(tempSelected) }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

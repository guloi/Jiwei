package com.kus.jiwei.pages.deck

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.kus.jiwei.data.progressKey
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.model.RecentWordEntry
import com.kus.jiwei.model.WordEntry
import com.kus.jiwei.ui.components.EmptyState
import com.kus.jiwei.ui.components.bouncyPress
import com.kus.jiwei.ui.components.rememberHapticClick
import com.kus.jiwei.ui.theme.JiweiMotion
import com.kus.jiwei.ui.theme.LocalAppSettings
import com.kus.jiwei.ui.theme.LocalMotionEnabled
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckPage(
    type: String,
    fileName: String,
    onBack: () -> Unit,
    onOpenWord: (Int) -> Unit,
    onDeleted: (subjectEmpty: Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenBookmarks: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: DeckViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                DeckViewModel(
                    subjectRepository = container.subjectRepository,
                    progressRepository = container.progressRepository,
                    bookmarkRepository = container.bookmarkRepository,
                    type = type,
                    fileName = fileName,
                )
            }
        },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val translating by viewModel.translating.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val resumeIndex by viewModel.resumeIndex.collectAsStateWithLifecycle()
    val deleting by viewModel.deleting.collectAsStateWithLifecycle()
    val deletedSubjectGone by viewModel.deletedSubjectGone.collectAsStateWithLifecycle()
    val settings = LocalAppSettings.current
    var showDeleteDialog by remember { mutableStateOf(false) }

    val historyMap by container.progressRepository.history.collectAsStateWithLifecycle()
    val deckKey = progressKey(type, fileName)
    val recentHistory = historyMap[deckKey].orEmpty()
    var showHistoryDialog by rememberSaveable(type, fileName) { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(deletedSubjectGone) {
        val subjectGone = deletedSubjectGone ?: return@LaunchedEffect
        onDeleted(subjectGone)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.deck?.displayName ?: "词集",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSearch) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "搜索单词",
                        )
                    }
                    IconButton(onClick = onOpenBookmarks) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = "书签",
                        )
                    }
                    val enabled = state.deck != null && !deleting
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        enabled = enabled,
                    ) {
                        if (deleting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "删除词集",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        val deck = state.deck
        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            deck == null -> {
                EmptyState(
                    icon = Icons.Filled.MenuBook,
                    title = "找不到这份词集",
                    description = "文件可能已被删除，或者还在加载中。",
                    modifier = Modifier.padding(innerPadding),
                    actionText = "返回",
                    onAction = onBack,
                )
            }

            else -> {
                val total = deck.wordCount
                val missingCount = deck.missingMeanings
                val showMeaning = settings.featureEnabled(FeatureFlag.SHOW_MEANING)
                val validResumeIndex = resumeIndex?.takeIf { it in 0 until total }
                var lastWindowStart by remember { mutableIntStateOf(-1) }

                LaunchedEffect(state.windowStart, state.words.size) {
                    if (state.words.isEmpty()) return@LaunchedEffect
                    val previous = lastWindowStart
                    if (previous == -1) {
                        lastWindowStart = state.windowStart
                    } else if (previous != state.windowStart) {
                        val movedBack = state.windowStart < previous
                        lastWindowStart = state.windowStart
                        listState.scrollToItem(
                            if (movedBack) 1 + state.words.lastIndex else 1,
                        )
                    }
                }
                LaunchedEffect(listState, state.windowStart, state.words.size) {
                    snapshotFlow {
                        listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    }.distinctUntilChanged().collect { lastVisible ->
                        if (lastVisible - 1 >= 77) viewModel.loadNextWindow()
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 40.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        DeckHeader(
                            title = deck.displayName,
                            description = deck.description,
                            total = total,
                            translated = total - missingCount,
                            missingCount = missingCount,
                            translating = translating,
                            error = error,
                            onTranslate = viewModel::translateMissing,
                            resumeIndex = validResumeIndex,
                            onResume = onOpenWord,
                            onLoadPrevious = if (state.windowStart > 0) {
                                viewModel::loadPreviousWindow
                            } else {
                                null
                            },
                            history = recentHistory,
                            onOpenHistory = { showHistoryDialog = true },
                        )
                    }
                    itemsIndexed(
                        items = state.words,
                        key = { index, _ -> state.windowStart + index },
                    ) { localIndex, entry ->
                        val globalIndex = state.windowStart + localIndex
                        WordRow(
                            index = globalIndex,
                            entry = entry,
                            showMeaning = showMeaning,
                            onClick = { onOpenWord(globalIndex) },
                        )
                    }
                    if (state.loadingWindow) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "正在加载下一批…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        val deckName = state.deck?.displayName ?: "这份词集"
        AlertDialog(
            onDismissRequest = { if (!deleting) showDeleteDialog = false },
            title = { Text("删除词集？") },
            text = { Text("将删除「$deckName」及其中的全部词条，无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteDeck()
                    },
                    enabled = !deleting,
                ) {
                    Text(
                        text = "删除",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !deleting,
                ) {
                    Text("取消")
                }
            },
        )
    }

    if (showHistoryDialog && state.deck != null) {
        WordHistoryDialog(
            deckTitle = state.deck?.displayName ?: "词集",
            history = recentHistory,
            onSelect = { entry ->
                showHistoryDialog = false
                onOpenWord(entry.wordIndex)
            },
            onRemove = { entry ->
                container.progressRepository.removeHistoryEntry(
                    type = type,
                    fileName = fileName,
                    wordIndex = entry.wordIndex,
                )
            },
            onClearAll = {
                container.progressRepository.clearHistory(type, fileName)
            },
            onDismiss = { showHistoryDialog = false },
        )
    }
}

@Composable
private fun DeckHeader(
    title: String,
    description: String?,
    total: Int,
    translated: Int,
    missingCount: Int,
    translating: Boolean,
    error: String?,
    onTranslate: () -> Unit,
    resumeIndex: Int?,
    onResume: (Int) -> Unit,
    onLoadPrevious: (() -> Unit)? = null,
    history: List<RecentWordEntry> = emptyList(),
    onOpenHistory: () -> Unit = {},
) {
    val motion = LocalMotionEnabled.current
    val baseModifier = Modifier.fillMaxWidth()
    val headerModifier = if (motion) {
        baseModifier.animateContentSize(animationSpec = JiweiMotion.SizeSpring)
    } else {
        baseModifier
    }
    Surface(
        modifier = headerModifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!description.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        )
                    }
                }
                val canResume = resumeIndex != null || history.isNotEmpty()
                if (canResume) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val target = resumeIndex ?: history.firstOrNull()?.wordIndex
                                if (target != null) onResume(target)
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("继续")
                        }
                        if (history.isNotEmpty()) {
                            FilledTonalIconButton(onClick = onOpenHistory) {
                                Icon(
                                    imageVector = Icons.Filled.History,
                                    contentDescription = "浏览历史",
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = "$total 个词条 · 已翻译 $translated / $total",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            )

            if (missingCount > 0) {
                Spacer(Modifier.height(14.dp))
                if (translating) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "正在补全词义…",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    FilledTonalButton(onClick = onTranslate) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("补全词义")
                    }
                }
            }

            if (onLoadPrevious != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onLoadPrevious) {
                    Text("加载上一批")
                }
            }

            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun WordRow(
    index: Int,
    entry: WordEntry,
    showMeaning: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hapticClick = rememberHapticClick(onClick)
    Card(
        onClick = hapticClick,
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyPress(interactionSource),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(
                    modifier = Modifier.size(38.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = entry.word,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (!entry.phonetic.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = entry.phonetic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (showMeaning) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.meaning ?: "未翻译",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!entry.aiExplanation.isNullOrBlank()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Text(
                        text = "AI",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
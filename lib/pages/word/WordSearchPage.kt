package com.kus.jiwei.pages.word

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kus.jiwei.main.LocalAppContainer
import com.kus.jiwei.model.BookmarkEntry
import com.kus.jiwei.ui.components.EmptyState
import com.kus.jiwei.ui.components.bouncyPress

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSearchPage(
    type: String,
    fileName: String,
    initialBookmarkMode: Boolean,
    onBack: () -> Unit,
    onOpenWord: (Int) -> Unit,
) {
    val container = LocalAppContainer.current
    val library by container.subjectRepository.library.collectAsStateWithLifecycle()
    val bookmarks by container.bookmarkRepository.bookmarks.collectAsStateWithLifecycle()
    var query by rememberSaveable(type, fileName) { mutableStateOf("") }
    var bookmarkMode by rememberSaveable(type, fileName, initialBookmarkMode) {
        mutableStateOf(initialBookmarkMode)
    }
    val deck = library
        ?.firstOrNull { it.type == type }
        ?.decks
        ?.firstOrNull { it.fileName == fileName }
    val trimmedQuery = query.trim()
    val bookmarkEntries = remember(bookmarks, type, fileName) {
        bookmarks
            .filter { it.type == type && it.fileName == fileName }
            .sortedBy { it.wordIndex }
    }
    val bookmarkKeys = remember(bookmarks, type, fileName) {
        bookmarks
            .filter { it.type == type && it.fileName == fileName }
            .associate { it.wordIndex to it.word }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (bookmarkMode) "书签" else "搜索单词",
                        style = MaterialTheme.typography.titleLarge,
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        when {
            library == null -> {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "正在读取词集索引…",
                    description = "只读取单词名索引，不会加载完整 JSON。",
                    modifier = Modifier.padding(innerPadding),
                )
            }

            deck == null -> {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "找不到这份词集",
                    description = "词集可能已被删除。",
                    modifier = Modifier.padding(innerPadding),
                    actionText = "返回",
                    onAction = onBack,
                )
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = !bookmarkMode,
                            onClick = { bookmarkMode = false },
                            label = { Text("搜索") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                        FilterChip(
                            selected = bookmarkMode,
                            onClick = { bookmarkMode = true },
                            label = { Text("书签") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(if (bookmarkMode) "筛选书签" else "搜索当前词集") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null)
                        },
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = "${deck.displayName} · ${deck.wordCount} 个词条",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.size(8.dp))

                    when {
                        bookmarkMode -> {
                            val filtered = if (trimmedQuery.isEmpty()) {
                                bookmarkEntries
                            } else {
                                bookmarkEntries.filter {
                                    it.word.contains(trimmedQuery, ignoreCase = true)
                                }
                            }
                            if (filtered.isEmpty()) {
                                EmptyState(
                                    icon = Icons.Outlined.BookmarkBorder,
                                    title = if (bookmarkEntries.isEmpty()) "还没有书签" else "没有匹配的书签",
                                    description = if (bookmarkEntries.isEmpty()) {
                                        "在单词页点右上角的书签按钮即可收藏。"
                                    } else {
                                        "换个关键词试试。"
                                    },
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                ) {
                                    items(
                                        items = filtered,
                                        key = { it.wordIndex },
                                    ) { entry ->
                                        WordResultRow(
                                            word = entry.word,
                                            bookmarked = true,
                                            onClick = { onOpenWord(entry.wordIndex) },
                                            onToggleBookmark = {
                                                container.bookmarkRepository.remove(
                                                    type = type,
                                                    fileName = fileName,
                                                    wordIndex = entry.wordIndex,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        trimmedQuery.isEmpty() -> {
                            EmptyState(
                                icon = Icons.Filled.Search,
                                title = "搜索当前词集",
                                description = "输入字母，只会匹配单词名；点击结果打开对应单词。",
                            )
                        }

                        else -> {
                            val matches = remember(deck, trimmedQuery) {
                                deck.index.words.mapIndexedNotNull { index, word ->
                                    if (word.contains(trimmedQuery, ignoreCase = true)) {
                                        index to word
                                    } else {
                                        null
                                    }
                                }
                            }
                            if (matches.isEmpty()) {
                                EmptyState(
                                    icon = Icons.Filled.Search,
                                    title = "没有找到匹配的单词",
                                    description = "试试更短的关键词。",
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                ) {
                                    items(
                                        items = matches,
                                        key = { it.first },
                                    ) { (index, word) ->
                                        WordResultRow(
                                            word = word,
                                            bookmarked = bookmarkKeys[index] == word,
                                            onClick = { onOpenWord(index) },
                                            onToggleBookmark = {
                                                container.bookmarkRepository.toggle(
                                                    type = type,
                                                    fileName = fileName,
                                                    wordIndex = index,
                                                    word = word,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WordResultRow(
    word: String,
    bookmarked: Boolean,
    onClick: () -> Unit,
    onToggleBookmark: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .bouncyPress(interaction)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = word,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onToggleBookmark) {
            Icon(
                imageVector = if (bookmarked) {
                    Icons.Filled.Bookmark
                } else {
                    Icons.Outlined.BookmarkBorder
                },
                contentDescription = if (bookmarked) "取消书签" else "添加书签",
                tint = if (bookmarked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

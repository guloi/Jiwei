package com.kus.jiwei.data

import com.kus.jiwei.model.BookmarkEntry
import com.kus.jiwei.model.BookmarkState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 单词书签，存成独立 JSON，不写入词集 JSON。
 * 键由 type/fileName/wordIndex 组成，同时保存 word 方便书签列表展示。
 */
class BookmarkRepository(
    private val store: JsonStore,
    scope: CoroutineScope,
) {
    private val _bookmarks = MutableStateFlow<List<BookmarkEntry>>(emptyList())
    val bookmarks: StateFlow<List<BookmarkEntry>> = _bookmarks.asStateFlow()

    private val saveSignals = Channel<Unit>(Channel.CONFLATED)
    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch(Dispatchers.IO) {
            val stored = runCatching {
                val text = store.readText(store.bookmarksFile)
                if (text.isNullOrBlank()) {
                    emptyList()
                } else {
                    fileJson.decodeFromString(BookmarkState.serializer(), text).items
                }
            }.getOrDefault(emptyList())
            _bookmarks.update { stored }
            loaded.complete(Unit)
        }
        scope.launch(Dispatchers.IO) {
            loaded.await()
            for (ignored in saveSignals) {
                runCatching {
                    store.writeText(
                        store.bookmarksFile,
                        fileJson.encodeToString(
                            BookmarkState.serializer(),
                            BookmarkState(_bookmarks.value),
                        ),
                    )
                }
            }
        }
    }

    fun toggle(type: String, fileName: String, wordIndex: Int, word: String) {
        val key = BookmarkKey(type, fileName, wordIndex)
        _bookmarks.update { current ->
            val existing = current.any { it.key() == key }
            if (existing) {
                current.filterNot { it.key() == key }
            } else {
                current + BookmarkEntry(type, fileName, wordIndex, word)
            }
        }
        saveSignals.trySend(Unit)
    }

    fun remove(type: String, fileName: String, wordIndex: Int) {
        val key = BookmarkKey(type, fileName, wordIndex)
        if (_bookmarks.value.none { it.key() == key }) return
        _bookmarks.update { current -> current.filterNot { it.key() == key } }
        saveSignals.trySend(Unit)
    }

    fun removeDeck(type: String, fileName: String) {
        if (_bookmarks.value.none { it.type == type && it.fileName == fileName }) return
        _bookmarks.update { current ->
            current.filterNot { it.type == type && it.fileName == fileName }
        }
        saveSignals.trySend(Unit)
    }

    fun isBookmarked(type: String, fileName: String, wordIndex: Int): Boolean =
        _bookmarks.value.any {
            it.type == type && it.fileName == fileName && it.wordIndex == wordIndex
        }
}

private data class BookmarkKey(
    val type: String,
    val fileName: String,
    val wordIndex: Int,
)

private fun BookmarkEntry.key(): BookmarkKey =
    BookmarkKey(type, fileName, wordIndex)

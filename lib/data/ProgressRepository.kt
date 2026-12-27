package com.kus.jiwei.data

import com.kus.jiwei.model.ProgressState
import com.kus.jiwei.model.RecentWordEntry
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
 * 记录每个词集最后停留在哪个词条，以及最近浏览过的词条历史。
 * 读写都在 IO 线程，界面只观察 StateFlow。
 */
class ProgressRepository(
    private val store: JsonStore,
    scope: CoroutineScope,
) {
    private val _progress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val progress: StateFlow<Map<String, Int>> = _progress.asStateFlow()

    private val _history = MutableStateFlow<Map<String, List<RecentWordEntry>>>(emptyMap())
    val history: StateFlow<Map<String, List<RecentWordEntry>>> = _history.asStateFlow()

    private val saveSignals = Channel<Unit>(Channel.CONFLATED)
    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch(Dispatchers.IO) {
            val stored = runCatching {
                val text = store.readText(store.progressFile)
                if (text.isNullOrBlank()) {
                    ProgressState()
                } else {
                    fileJson.decodeFromString(ProgressState.serializer(), text)
                }
            }.getOrDefault(ProgressState())
            // 加载和记录可能同时发生：已经在内存里的记录优先。
            _progress.update { current -> stored.lastWords + current }
            _history.update { current -> stored.history + current }
            loaded.complete(Unit)
        }
        scope.launch(Dispatchers.IO) {
            loaded.await()
            for (ignored in saveSignals) {
                val snapshot = ProgressState(
                    lastWords = _progress.value,
                    history = _history.value,
                )
                runCatching {
                    store.writeText(
                        store.progressFile,
                        fileJson.encodeToString(ProgressState.serializer(), snapshot),
                    )
                }
            }
        }
    }

    fun record(type: String, fileName: String, wordIndex: Int, word: String = "") {
        if (wordIndex < 0) return
        val key = progressKey(type, fileName)
        var changed = false

        if (_progress.value[key] != wordIndex) {
            _progress.update { it + (key to wordIndex) }
            changed = true
        }

        val trimmedWord = word.trim()
        val now = System.currentTimeMillis()
        val existing = _history.value[key].orEmpty()
        val updated = buildList {
            add(RecentWordEntry(wordIndex = wordIndex, word = trimmedWord, visitedAt = now))
            existing.forEach { entry ->
                if (entry.wordIndex != wordIndex) {
                    add(entry)
                }
            }
        }.take(MAX_HISTORY)

        if (updated != existing) {
            _history.update { it + (key to updated) }
            changed = true
        }

        if (changed) {
            saveSignals.trySend(Unit)
        }
    }

    fun historyFor(type: String, fileName: String): List<RecentWordEntry> =
        _history.value[progressKey(type, fileName)].orEmpty()

    fun lastWord(type: String, fileName: String): Int? =
        _progress.value[progressKey(type, fileName)]

    fun removeHistoryEntry(type: String, fileName: String, wordIndex: Int) {
        val key = progressKey(type, fileName)
        val existing = _history.value[key].orEmpty()
        if (existing.none { it.wordIndex == wordIndex }) return
        _history.update { current ->
            val filtered = current[key].orEmpty().filterNot { it.wordIndex == wordIndex }
            if (filtered.isEmpty()) current - key else current + (key to filtered)
        }
        saveSignals.trySend(Unit)
    }

    fun clearHistory(type: String, fileName: String) {
        val key = progressKey(type, fileName)
        if (key !in _history.value) return
        _history.update { it - key }
        saveSignals.trySend(Unit)
    }

    fun clearDeck(type: String, fileName: String) {
        val key = progressKey(type, fileName)
        val hasProgress = key in _progress.value
        val hasHistory = key in _history.value
        if (!hasProgress && !hasHistory) return
        _progress.update { it - key }
        _history.update { it - key }
        saveSignals.trySend(Unit)
    }

    private companion object {
        const val MAX_HISTORY = 30
    }
}

fun progressKey(type: String, fileName: String): String = "$type/$fileName"
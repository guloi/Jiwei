package com.kus.jiwei.data

import com.kus.jiwei.model.ProgressState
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
 * 记录每个词集最后停留在哪个词条，用于词集页的“继续”。
 * 读写都在 IO 线程，界面只观察 StateFlow。
 */
class ProgressRepository(
    private val store: JsonStore,
    scope: CoroutineScope,
) {
    private val _progress = MutableStateFlow<Map<String, Int>>(emptyMap())
    val progress: StateFlow<Map<String, Int>> = _progress.asStateFlow()

    private val saveSignals = Channel<Unit>(Channel.CONFLATED)
    private val loaded = CompletableDeferred<Unit>()

    init {
        scope.launch(Dispatchers.IO) {
            val stored = runCatching {
                val text = store.readText(store.progressFile)
                if (text.isNullOrBlank()) {
                    emptyMap()
                } else {
                    fileJson.decodeFromString(ProgressState.serializer(), text).lastWords
                }
            }.getOrDefault(emptyMap())
            // 加载和记录可能同时发生：已经在内存里的记录优先。
            _progress.update { current -> stored + current }
            loaded.complete(Unit)
        }
        scope.launch(Dispatchers.IO) {
            loaded.await()
            for (ignored in saveSignals) {
                val snapshot = _progress.value
                runCatching {
                    store.writeText(
                        store.progressFile,
                        fileJson.encodeToString(
                            ProgressState.serializer(),
                            ProgressState(snapshot),
                        ),
                    )
                }
            }
        }
    }

    fun record(type: String, fileName: String, wordIndex: Int) {
        if (wordIndex < 0) return
        val key = progressKey(type, fileName)
        if (_progress.value[key] == wordIndex) return
        _progress.update { it + (key to wordIndex) }
        saveSignals.trySend(Unit)
    }

    fun clearDeck(type: String, fileName: String) {
        val key = progressKey(type, fileName)
        if (key !in _progress.value) return
        _progress.update { it - key }
        saveSignals.trySend(Unit)
    }
}

fun progressKey(type: String, fileName: String): String = "$type/$fileName"

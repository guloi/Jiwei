package com.kus.jiwei.data

import com.kus.jiwei.model.Deck
import com.kus.jiwei.model.Subject
import com.kus.jiwei.model.SubjectPack
import com.kus.jiwei.model.WordEntry
import com.kus.jiwei.model.WordWindow
import com.kus.jiwei.network.BilibiliTranslator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

private const val WORD_WINDOW_SIZE = 80
private const val WORD_WINDOW_TRIGGER = 77

/** 当前词集窗口缓存：整个应用只保留一份，切换时卸载上一批。 */
private data class CachedWindow(
    val type: String,
    val fileName: String,
    val window: WordWindow,
    val lastRequested: Int,
)

private data class WordUpdateKey(
    val type: String,
    val fileName: String,
    val wordIndex: Int,
)

private data class PendingMeaningWord(
    val type: String,
    val fileName: String,
    val wordIndex: Int,
    val word: String,
    val translation: String,
)

class SubjectRepository(
    private val store: JsonStore,
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository,
    private val translator: BilibiliTranslator,
) {
    private val mutex = Mutex()
    private val windowMutex = Mutex()
    private var windowCache: CachedWindow? = null
    private val pendingLock = Any()
    private val pendingMeaningWords = LinkedHashMap<WordUpdateKey, PendingMeaningWord>()
    private val meaningFlushSignals = Channel<Unit>(Channel.CONFLATED)

    private val _library = MutableStateFlow<List<Subject>?>(null)
    val library: StateFlow<List<Subject>?> = _library.asStateFlow()

    init {
        scope.launch {
            runCatching { refreshInternal() }
                .onFailure { _library.value = emptyList() }
        }
        scope.launch {
            for (ignored in meaningFlushSignals) {
                delay(1_500)
                while (meaningFlushSignals.tryReceive().isSuccess) {
                    // 合并 1.5 秒内的多次自动翻译。
                }
                runCatching { flushPendingMeaningWords() }
                if (hasPendingMeaningWords()) meaningFlushSignals.trySend(Unit)
            }
        }
    }

    private suspend fun refreshInternal() {
        mutex.withLock { _library.value = reloadLocked() }
    }

    suspend fun importSubject(text: String, suggestedName: String): Result<Deck> = runCatching {
        val baseName = SubjectParser.sanitizeFileName(suggestedName)
        val pack = SubjectParser.parse(text, baseName).getOrThrow()
        mutex.withLock {
            val type = pack.type
            val fileName = store.uniqueSubjectFileName(type, baseName)
            val storedPack = pack.copy(name = pack.name.ifBlank { baseName })
            val file = File(store.subjectDir(type), fileName)
            store.writeText(file, SubjectParser.encode(storedPack))
            val index = DeckIndexStore.fromPack(storedPack, file)
            DeckIndexStore.write(store, type, fileName, index)
            windowMutex.withLock { windowCache = null }
            _library.value = reloadLocked()
            Deck(subject = type, fileName = fileName, index = index)
        }
    }

    /**
     * 取当前词条所在的 80 词窗口。
     *
     * 窗口内到达第 78 个词条（0 基的 77）时，向后加载下一批 80 个词条，
     * 并替换当前窗口，上一批随 Release 卸载。向前跨出窗口时按需回载上一窗口。
     */
    suspend fun wordWindowAt(
        type: String,
        fileName: String,
        index: Int,
    ): Result<WordWindow> = runCatching {
        windowMutex.withLock {
            val deck = findDeck(type, fileName) ?: error("找不到这份词集")
            val total = deck.wordCount
            if (index !in 0 until total) error("找不到这个词条")

            val current = windowCache
            if (current == null || current.type != type || current.fileName != fileName) {
                val window = loadWindowFile(type, fileName, index, total)
                windowCache = CachedWindow(type, fileName, window, index)
                return@withLock applyPendingMeaningWords(type, fileName, window)
            }

            val window = current.window
            val local = index - window.startIndex
            if (local !in window.words.indices) {
                val start = if (index > window.startIndex) {
                    index
                } else {
                    (index - (WORD_WINDOW_SIZE - 1)).coerceAtLeast(0)
                }
                val next = loadWindowFile(type, fileName, start, total)
                windowCache = CachedWindow(type, fileName, next, index)
                return@withLock applyPendingMeaningWords(type, fileName, next)
            }

            val forward = index > current.lastRequested
            if (
                forward &&
                local == WORD_WINDOW_TRIGGER &&
                window.words.size == WORD_WINDOW_SIZE &&
                window.endIndex < total
            ) {
                val next = loadWindowFile(type, fileName, index, total)
                windowCache = CachedWindow(type, fileName, next, index)
                return@withLock applyPendingMeaningWords(type, fileName, next)
            }

            windowCache = current.copy(lastRequested = index)
            applyPendingMeaningWords(type, fileName, window)
        }
    }

    /** 不经过窗口缓存的一段词条，给词集页列表按需读取。 */
    suspend fun loadWindowRange(
        type: String,
        fileName: String,
        start: Int,
        count: Int = WORD_WINDOW_SIZE,
    ): Result<WordWindow> = runCatching {
        val deck = findDeck(type, fileName) ?: error("找不到这份词集")
        val total = deck.wordCount
        val safeStart = start.coerceIn(0, total)
        val safeCount = count.coerceAtMost(total - safeStart)
        val words = if (safeCount <= 0) {
            emptyList()
        } else {
            DeckStream.readWindow(
                File(store.subjectDir(type), fileName),
                safeStart,
                safeCount,
            )
        }
        applyPendingMeaningWords(type, fileName, WordWindow(safeStart, words, total))
    }

    private suspend fun loadWindowFile(
        type: String,
        fileName: String,
        start: Int,
        total: Int,
    ): WordWindow {
        val safeStart = start.coerceIn(0, total)
        val count = minOf(WORD_WINDOW_SIZE, total - safeStart)
        val words = if (count <= 0) {
            emptyList()
        } else {
            DeckStream.readWindow(File(store.subjectDir(type), fileName), safeStart, count)
        }
        return WordWindow(safeStart, words, total)
    }

    /**
     * 用 B 站免费接口补齐缺失释义。为了兼容写入，这里会读取完整词集；
     * 日常浏览不会走到这里，浏览使用索引和 80 词窗口。
     */
    suspend fun translateMissing(
        type: String,
        fileName: String,
        wordIndex: Int? = null,
    ): Result<Int> = runCatching {
        val (pack, targets) = mutex.withLock {
            val pack = loadPack(type, fileName)
            val targets = pack.words.mapIndexedNotNull { index, entry ->
                if ((wordIndex == null || wordIndex == index) && entry.meaning.isNullOrBlank()) {
                    index to entry.word
                } else {
                    null
                }
            }
            pack to targets
        }
        if (targets.isEmpty()) return@runCatching 0

        val settings = settingsRepository.settings.value
        val uniqueWords = targets.map { it.second }.distinct()
        val translations = translator
            .translate(uniqueWords, settings.translator)
            .getOrThrow()
        if (translations.isEmpty()) return@runCatching 0

        mutex.withLock {
            val newWords = pack.words.mapIndexed { index, entry ->
                val target = targets.firstOrNull { it.first == index }
                val translated = if (
                    target != null &&
                    entry.meaning.isNullOrBlank() &&
                    target.second == entry.word
                ) {
                    translations[entry.word]?.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                if (translated != null) entry.copy(meaning = translated) else entry
            }
            if (newWords == pack.words) return@withLock 0
            val changed = targets.count { target ->
                translations[target.second]?.isNotBlank() == true
            }
            writePackLocked(type, fileName, pack.copy(words = newWords))
            changed
        }
    }

    /**
     * 自动翻译得到的新字段先进入待写入队列；当前窗口会立即叠加，
     * 后台合并 1.5 秒后写回词集 JSON，避免每看一个词都重写整份 JSON。
     */
    fun enqueueMeaningWord(
        type: String,
        fileName: String,
        wordIndex: Int,
        word: String,
        translation: String,
    ) {
        val value = translation.trim()
        if (word.isBlank() || value.isEmpty()) return
        synchronized(pendingLock) {
            pendingMeaningWords[WordUpdateKey(type, fileName, wordIndex)] =
                PendingMeaningWord(type, fileName, wordIndex, word, value)
        }
        meaningFlushSignals.trySend(Unit)
    }

    private fun hasPendingMeaningWords(): Boolean =
        synchronized(pendingLock) { pendingMeaningWords.isNotEmpty() }

    private fun applyPendingMeaningWords(
        type: String,
        fileName: String,
        window: WordWindow,
    ): WordWindow {
        if (window.words.isEmpty()) return window
        val pending = synchronized(pendingLock) {
            pendingMeaningWords.values.filter {
                it.type == type && it.fileName == fileName
            }
        }
        if (pending.isEmpty()) return window
        val words = window.words.toMutableList()
        var changed = false
        for (update in pending) {
            val local = update.wordIndex - window.startIndex
            if (local !in words.indices) continue
            if (words[local].word != update.word) continue
            if (words[local].meaningWord == update.translation) continue
            words[local] = words[local].copy(meaningWord = update.translation)
            changed = true
        }
        return if (changed) window.copy(words = words) else window
    }

    private suspend fun flushPendingMeaningWords() {
        val batch = synchronized(pendingLock) {
            if (pendingMeaningWords.isEmpty()) return
            val items = pendingMeaningWords.values.toList()
            pendingMeaningWords.clear()
            items
        }
        val failed = mutableListOf<PendingMeaningWord>()
        batch.groupBy { it.type to it.fileName }.forEach { (deckKey, updates) ->
            runCatching {
                mutex.withLock {
                    val pack = loadPack(deckKey.first, deckKey.second)
                    val words = pack.words.toMutableList()
                    var changed = false
                    for (update in updates) {
                        if (update.wordIndex !in words.indices) continue
                        if (words[update.wordIndex].word != update.word) continue
                        if (words[update.wordIndex].meaningWord == update.translation) continue
                        words[update.wordIndex] = words[update.wordIndex].copy(
                            meaningWord = update.translation,
                        )
                        changed = true
                    }
                    if (changed) {
                        writePackLocked(
                            deckKey.first,
                            deckKey.second,
                            pack.copy(words = words),
                        )
                    }
                }
            }.onFailure {
                failed += updates
            }
        }
        if (failed.isNotEmpty()) {
            synchronized(pendingLock) {
                for (update in failed) {
                    val key = WordUpdateKey(update.type, update.fileName, update.wordIndex)
                    if (!pendingMeaningWords.containsKey(key)) {
                        pendingMeaningWords[key] = update
                    }
                }
            }
        }
    }

    suspend fun setAiExplanation(
        type: String,
        fileName: String,
        wordIndex: Int,
        text: String,
        diagram: String?,
    ): Boolean = mutex.withLock {
        val pack = runCatching { loadPack(type, fileName) }.getOrNull() ?: return@withLock false
        if (wordIndex !in pack.words.indices) return@withLock false
        val newWords = pack.words.toMutableList()
        newWords[wordIndex] = newWords[wordIndex].copy(
            aiExplanation = text.trim().takeIf { it.isNotEmpty() },
            aiDiagram = diagram?.trim()?.takeIf { it.isNotEmpty() },
        )
        writePackLocked(type, fileName, pack.copy(words = newWords))
        true
    }
    
    suspend fun setMeaning(
    type: String,
    fileName: String,
    wordIndex: Int,
    text: String,
): Boolean = mutex.withLock {
    val pack = runCatching { loadPack(type, fileName) }.getOrNull() ?: return@withLock false
    if (wordIndex !in pack.words.indices) return@withLock false
    val newWords = pack.words.toMutableList()
    newWords[wordIndex] = newWords[wordIndex].copy(
        meaning = text.trim().takeIf { it.isNotEmpty() },
    )
    writePackLocked(type, fileName, pack.copy(words = newWords))
    true
}

suspend fun setNote(
    type: String,
    fileName: String,
    wordIndex: Int,
    text: String,
): Boolean = mutex.withLock {
    val pack = runCatching { loadPack(type, fileName) }.getOrNull() ?: return@withLock false
    if (wordIndex !in pack.words.indices) return@withLock false
    val newWords = pack.words.toMutableList()
    newWords[wordIndex] = newWords[wordIndex].copy(
        note = text.trim().takeIf { it.isNotEmpty() },
    )
    writePackLocked(type, fileName, pack.copy(words = newWords))
    true
}

suspend fun setGrammarNote(
    type: String,
    fileName: String,
    wordIndex: Int,
    text: String,
): Boolean = mutex.withLock {
    val pack = runCatching { loadPack(type, fileName) }.getOrNull() ?: return@withLock false
    if (wordIndex !in pack.words.indices) return@withLock false
    val newWords = pack.words.toMutableList()
    newWords[wordIndex] = newWords[wordIndex].copy(
        grammarNote = text.trim().takeIf { it.isNotEmpty() },
    )
    writePackLocked(type, fileName, pack.copy(words = newWords))
    true
}

    suspend fun deleteDeck(type: String, fileName: String): Result<Unit> = runCatching {
        mutex.withLock {
            val library = _library.value ?: error("科目数据尚未加载")
            val subject = library.firstOrNull { it.type == type } ?: error("找不到科目")
            if (subject.decks.none { it.fileName == fileName }) error("找不到这份词集")

            val file = File(store.subjectDir(type), fileName)
            if (file.exists() && !file.delete()) {
                error("删除文件失败，可能没有存储权限")
            }
            store.indexFile(type, fileName).delete()
            val indexDir = store.indexDir(type)
            if (indexDir.exists() && indexDir.listFiles()?.isEmpty() == true) {
                indexDir.delete()
            }

            windowMutex.withLock { windowCache = null }
            synchronized(pendingLock) {
                pendingMeaningWords.keys.removeAll {
                    it.type == type && it.fileName == fileName
                }
            }
            _library.value = reloadLocked()
            val dir = store.subjectDir(type)
            if (
                (_library.value?.firstOrNull { it.type == type }?.decks?.isEmpty() != false) &&
                dir.exists() &&
                dir.listFiles()?.isEmpty() == true
            ) {
                dir.delete()
            }
        }
    }

    private suspend fun loadPack(type: String, fileName: String): SubjectPack {
        val file = File(store.subjectDir(type), fileName)
        val text = store.readText(file) ?: error("找不到这份词集")
        return SubjectParser.parse(text, file.nameWithoutExtension).getOrThrow()
    }

    private suspend fun writePackLocked(type: String, fileName: String, pack: SubjectPack) {
        val file = File(store.subjectDir(type), fileName)
        store.writeText(file, SubjectParser.encode(pack))
        val index = DeckIndexStore.fromPack(pack, file)
        DeckIndexStore.write(store, type, fileName, index)
        windowMutex.withLock { windowCache = null }
        _library.value = reloadLocked()
    }

    private fun findDeck(type: String, fileName: String): Deck? =
        _library.value
            ?.firstOrNull { it.type == type }
            ?.decks
            ?.firstOrNull { it.fileName == fileName }

    private suspend fun reloadLocked(): List<Subject> {
        val subjects = mutableListOf<Subject>()
        for (type in store.subjectTypes().filter { it == "english" }) {
            val decks = mutableListOf<Deck>()
            for (file in store.subjectFiles(type)) {
                val index = runCatching {
                    DeckIndexStore.loadOrBuild(
                        store = store,
                        type = type,
                        file = file,
                        fallbackName = file.nameWithoutExtension,
                    )
                }.getOrNull() ?: continue
                decks += Deck(subject = type, fileName = file.name, index = index)
            }
            if (decks.isNotEmpty()) {
                subjects += Subject(type = type, decks = decks)
            }
        }
        return subjects.sortedBy { it.type }
    }
}

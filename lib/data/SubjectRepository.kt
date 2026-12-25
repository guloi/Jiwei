package com.kus.jiwei.data

import com.kus.jiwei.model.Deck
import com.kus.jiwei.model.Subject
import com.kus.jiwei.network.MicrosoftTranslator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

class SubjectRepository(
    private val store: JsonStore,
    private val scope: CoroutineScope,
    private val settingsRepository: SettingsRepository,
    private val translator: MicrosoftTranslator,
) {
    private val mutex = Mutex()

    private val _library = MutableStateFlow<List<Subject>?>(null)
    val library: StateFlow<List<Subject>?> = _library.asStateFlow()

    init {
        scope.launch {
            runCatching { refreshInternal() }
                .onFailure { _library.value = emptyList() }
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
            store.writeText(
                File(store.subjectDir(type), fileName),
                SubjectParser.encode(storedPack),
            )
            _library.value = reloadLocked()
            Deck(subject = type, fileName = fileName, pack = storedPack)
        }
    }

    /**
     * 用微软翻译补齐缺失释义。
     * wordIndex 为空时补全整份词集，非空时只补那一个词条。
     * 网络请求在锁外进行，只有写回时才加锁。
     */
    suspend fun translateMissing(
        type: String,
        fileName: String,
        wordIndex: Int? = null,
    ): Result<Int> = runCatching {
        val targets = mutex.withLock {
            val deck = findDeckLocked(type, fileName) ?: error("找不到这份词集")
            deck.pack.words.mapIndexedNotNull { index, entry ->
                if ((wordIndex == null || wordIndex == index) && entry.meaning.isNullOrBlank()) {
                    index to entry.word
                } else {
                    null
                }
            }
        }
        if (targets.isEmpty()) return@runCatching 0

        val settings = settingsRepository.settings.value
        if (settings.translator.apiKey.isBlank()) {
            error("还没有填写微软翻译 Key，请到设置里填写")
        }

        val uniqueWords = targets.map { it.second }.distinct()
        val from = if (type.equals("english", ignoreCase = true)) "en" else null
        val translations = translator
            .translate(uniqueWords, settings.translator, from)
            .getOrThrow()
        if (translations.isEmpty()) return@runCatching 0

        mutex.withLock {
            val library = _library.value ?: error("科目数据尚未加载")
            val subject = library.firstOrNull { it.type == type } ?: error("找不到科目")
            val deck = subject.decks.firstOrNull { it.fileName == fileName }
                ?: error("找不到这份词集")

            var changed = 0
            val newWords = deck.pack.words.mapIndexed { index, entry ->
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
                if (translated != null) {
                    changed++
                    entry.copy(meaning = translated)
                } else {
                    entry
                }
            }
            if (changed == 0) return@withLock 0

            val newDeck = deck.copy(pack = deck.pack.copy(words = newWords))
            store.writeText(
                File(store.subjectDir(type), fileName),
                SubjectParser.encode(newDeck.pack),
            )
            _library.value = library.map { subjectItem ->
                if (subjectItem.type != type) {
                    subjectItem
                } else {
                    subjectItem.copy(
                        decks = subjectItem.decks.map { deckItem ->
                            if (deckItem.fileName == fileName) newDeck else deckItem
                        },
                    )
                }
            }
            changed
        }
    }

    suspend fun setAiExplanation(
        type: String,
        fileName: String,
        wordIndex: Int,
        text: String,
        diagram: String?,
    ): Boolean = mutex.withLock {
        val library = _library.value ?: return@withLock false
        val subject = library.firstOrNull { it.type == type } ?: return@withLock false
        val deck = subject.decks.firstOrNull { it.fileName == fileName } ?: return@withLock false
        if (wordIndex !in deck.pack.words.indices) return@withLock false

        val newWords = deck.pack.words.toMutableList()
        newWords[wordIndex] = newWords[wordIndex].copy(
            aiExplanation = text.trim().takeIf { it.isNotEmpty() },
            aiDiagram = diagram?.trim()?.takeIf { it.isNotEmpty() },
        )
        val newDeck = deck.copy(pack = deck.pack.copy(words = newWords))
        store.writeText(
            File(store.subjectDir(type), fileName),
            SubjectParser.encode(newDeck.pack),
        )
        _library.value = library.map { subjectItem ->
            if (subjectItem.type != type) {
                subjectItem
            } else {
                subjectItem.copy(
                    decks = subjectItem.decks.map { deckItem ->
                        if (deckItem.fileName == fileName) newDeck else deckItem
                    },
                )
            }
        }
        true
    }

    /**
     * 删除一份已导入的词集 JSON。
     * 科目里没有其他词集时，同时移除空的科目文件夹。
     */
    suspend fun deleteDeck(type: String, fileName: String): Result<Unit> = runCatching {
        mutex.withLock {
            val library = _library.value ?: error("科目数据尚未加载")
            val subject = library.firstOrNull { it.type == type } ?: error("找不到科目")
            if (subject.decks.none { it.fileName == fileName }) {
                error("找不到这份词集")
            }

            val file = File(store.subjectDir(type), fileName)
            if (file.exists() && !file.delete()) {
                error("删除文件失败，可能没有存储权限")
            }

            val remaining = subject.decks.filterNot { it.fileName == fileName }
            _library.value = buildList {
                library.forEach { item ->
                    when {
                        item.type != type -> add(item)
                        remaining.isNotEmpty() -> add(item.copy(decks = remaining))
                    }
                }
            }

            val dir = store.subjectDir(type)
            if (remaining.isEmpty() && dir.exists() && dir.listFiles()?.isEmpty() == true) {
                dir.delete()
            }
        }
    }

    private fun findDeckLocked(type: String, fileName: String): Deck? =
        _library.value
            ?.firstOrNull { it.type == type }
            ?.decks
            ?.firstOrNull { it.fileName == fileName }

    private suspend fun reloadLocked(): List<Subject> {
        val subjects = mutableListOf<Subject>()
        for (type in store.subjectTypes().filter { it == "english" }) {
            val decks = mutableListOf<Deck>()
            for (file in store.subjectFiles(type)) {
                val text = store.readText(file) ?: continue
                val pack = SubjectParser.parse(text, file.nameWithoutExtension).getOrNull()
                    ?: continue
                decks += Deck(
                    subject = type,
                    fileName = file.name,
                    pack = pack.copy(type = type),
                )
            }
            if (decks.isNotEmpty()) {
                subjects += Subject(type = type, decks = decks)
            }
        }
        return subjects.sortedBy { it.type }
    }
}

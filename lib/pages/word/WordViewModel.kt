package com.kus.jiwei.pages.word

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.audio.SpeechPlayer
import com.kus.jiwei.data.AiBalanceRepository
import com.kus.jiwei.data.AiBalanceState
import com.kus.jiwei.data.BookmarkRepository
import com.kus.jiwei.data.ProgressRepository
import com.kus.jiwei.data.SettingsRepository
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.data.fileJson
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.model.AiAnswerMode
import com.kus.jiwei.model.AiExplainSource
import com.kus.jiwei.model.DiagramSpec
import com.kus.jiwei.model.ExplanationMode
import com.kus.jiwei.model.WordEntry
import com.kus.jiwei.network.AiClient
import com.kus.jiwei.network.AiPrompts
import com.kus.jiwei.network.BilibiliTranslator
import com.kus.jiwei.network.SpeechClient
import com.kus.jiwei.ui.readableMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WordUiState(
    val loading: Boolean = true,
    val word: WordEntry? = null,
    val totalWords: Int = 0,
    val explaining: Boolean = false,
    val translating: Boolean = false,
    val speaking: Boolean = false,
    val error: String? = null,
    val bookmarked: Boolean = false,
    val meaningWordLoading: Boolean = false,
    val translatingMeaning: Boolean = false,
    val meaningTranslation: String? = null,
    val meaningWordStreaming: String? = null,
    val explanationStreaming: String? = null,
    val meaningGenerating: Boolean = false,
    val meaningStreaming: String? = null,
    val noteGenerating: Boolean = false,
    val noteStreaming: String? = null,
    val grammarGenerating: Boolean = false,
    val grammarStreaming: String? = null,
)

class WordViewModel(
    private val subjectRepository: SubjectRepository,
    private val settingsRepository: SettingsRepository,
    private val progressRepository: ProgressRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val aiClient: AiClient,
    private val aiBalanceRepository: AiBalanceRepository,
    private val speechClient: SpeechClient,
    private val speechPlayer: SpeechPlayer,
    private val translator: BilibiliTranslator,
    private val type: String,
    private val fileName: String,
    private val wordIndex: Int,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WordUiState())
    val uiState: StateFlow<WordUiState> = _uiState.asStateFlow()

    val balance: StateFlow<AiBalanceState> = aiBalanceRepository.state

    init {
        viewModelScope.launch { refreshCurrentWord(initial = true) }
        viewModelScope.launch {
            bookmarkRepository.bookmarks.collect { list ->
                _uiState.update {
                    it.copy(
                        bookmarked = list.any { bookmark ->
                            bookmark.type == type &&
                                bookmark.fileName == fileName &&
                                bookmark.wordIndex == wordIndex
                        },
                    )
                }
            }
        }
        val initialAi = settingsRepository.settings.value.ai
        if (initialAi.baseUrl.isNotBlank() && initialAi.apiKey.isNotBlank()) {
            aiBalanceRepository.refresh(initialAi)
        }
    }

    private suspend fun refreshCurrentWord(initial: Boolean = false) {
        if (initial) {
            _uiState.update { it.copy(loading = true, error = null) }
        }
        subjectRepository.wordWindowAt(type, fileName, wordIndex)
            .onSuccess { window ->
                val word = window.words.getOrNull(wordIndex - window.startIndex)
                _uiState.update {
                    it.copy(
                        loading = false,
                        word = word,
                        totalWords = window.totalWords,
                        error = if (word == null) "找不到这个词条" else it.error,
                    )
                }
                if (word != null) {
                    progressRepository.record(type, fileName, wordIndex, word.word)
                    if (initial) maybeAutoTranslateMeaningWord(word)
                }
            }
            .onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        loading = false,
                        word = null,
                        totalWords = 0,
                        error = throwable.readableMessage(),
                    )
                }
            }
    }

    private fun maybeAutoTranslateMeaningWord(word: WordEntry) {
        if (!word.meaningWord.isNullOrBlank()) return
        if (_uiState.value.meaningWordLoading) return
        if (!settingsRepository.settings.value.featureEnabled(FeatureFlag.AUTO_TRANSLATE)) return
        launchMeaningWordTask(word, "自动翻译单词释义失败")
    }

    fun retranslateMeaningWord() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.meaningWordLoading) return
        launchMeaningWordTask(word, "重新翻译单词释义失败")
    }

    private fun launchMeaningWordTask(word: WordEntry, failPrefix: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    meaningWordLoading = true,
                    meaningWordStreaming = "",
                    error = null,
                )
            }
            val builder = StringBuilder()
            translator.translateWordMeaning(
                word = word.word,
                settings = settingsRepository.settings.value.translator,
                onDelta = { delta ->
                    builder.append(delta)
                    val snapshot = builder.toString()
                    _uiState.update { state ->
                        if (state.word?.word == word.word) {
                            state.copy(meaningWordStreaming = snapshot)
                        } else {
                            state
                        }
                    }
                },
            ).onSuccess { raw ->
                val translated = raw.trim()
                if (translated.isNotEmpty()) {
                    subjectRepository.enqueueMeaningWord(
                        type = type,
                        fileName = fileName,
                        wordIndex = wordIndex,
                        word = word.word,
                        translation = translated,
                    )
                    _uiState.update { state ->
                        if (state.word?.word == word.word) {
                            state.copy(
                                word = state.word?.copy(meaningWord = translated),
                                meaningWordStreaming = null,
                            )
                        } else {
                            state
                        }
                    }
                } else {
                    _uiState.update { it.copy(meaningWordStreaming = null) }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        error = "$failPrefix：${throwable.readableMessage()}",
                        meaningWordStreaming = null,
                    )
                }
            }
            _uiState.update {
                it.copy(
                    meaningWordLoading = false,
                    meaningWordStreaming = null,
                )
            }
        }
    }

    fun translate() {
        if (_uiState.value.translating) return
        viewModelScope.launch {
            _uiState.update { it.copy(translating = true, error = null) }
            subjectRepository.translateMissing(type, fileName, wordIndex)
                .onSuccess { refreshCurrentWord() }
                .onFailure { throwable ->
                    _uiState.update { it.copy(error = throwable.readableMessage()) }
                }
            _uiState.update { it.copy(translating = false) }
        }
    }

    fun translateMeaning() {
        if (_uiState.value.translatingMeaning) return
        val meaning = _uiState.value.word?.meaning?.trim().orEmpty()
        if (meaning.isEmpty()) {
            _uiState.update { it.copy(error = "这个单词还没有可翻译的英文释义") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(translatingMeaning = true, error = null) }
            translator.translateText(
                text = meaning,
                settings = settingsRepository.settings.value.translator,
            ).onSuccess { translated ->
                _uiState.update {
                    it.copy(
                        meaningTranslation = translated.trim().takeIf { text -> text.isNotEmpty() },
                    )
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(error = "释义翻译失败：${throwable.readableMessage()}")
                }
            }
            _uiState.update { it.copy(translatingMeaning = false) }
        }
    }

    fun generateMeaning() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.meaningGenerating) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(meaningGenerating = true, meaningStreaming = "", error = null)
            }
            val builder = StringBuilder()
            translator.generateMeaning(
                word = word.word,
                existingMeaning = word.meaning,
                settings = settingsRepository.settings.value.translator,
                onDelta = { delta ->
                    builder.append(delta)
                    val snapshot = builder.toString()
                    _uiState.update { state ->
                        if (state.word?.word == word.word) {
                            state.copy(meaningStreaming = snapshot)
                        } else {
                            state
                        }
                    }
                },
            ).onSuccess { text ->
                val saved = subjectRepository.setMeaning(type, fileName, wordIndex, text)
                _uiState.update { state ->
                    if (state.word?.word == word.word) {
                        if (saved) {
                            state.copy(
                                word = state.word.copy(meaning = text),
                                meaningStreaming = null,
                                meaningTranslation = null,
                            )
                        } else {
                            state.copy(
                                meaningStreaming = null,
                                error = "释义写入失败",
                            )
                        }
                    } else {
                        state.copy(meaningStreaming = null)
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        meaningStreaming = null,
                        error = "生成释义失败：${throwable.readableMessage()}",
                    )
                }
            }
            _uiState.update {
                it.copy(meaningGenerating = false, meaningStreaming = null)
            }
        }
    }

    fun generateNote() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.noteGenerating) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(noteGenerating = true, noteStreaming = "", error = null)
            }
            val builder = StringBuilder()
            translator.generateNote(
                word = word.word,
                meaning = word.meaning,
                settings = settingsRepository.settings.value.translator,
                onDelta = { delta ->
                    builder.append(delta)
                    val snapshot = builder.toString()
                    _uiState.update { state ->
                        if (state.word?.word == word.word) {
                            state.copy(noteStreaming = snapshot)
                        } else {
                            state
                        }
                    }
                },
            ).onSuccess { text ->
                val saved = subjectRepository.setNote(type, fileName, wordIndex, text)
                _uiState.update { state ->
                    if (state.word?.word == word.word) {
                        if (saved) {
                            state.copy(
                                word = state.word.copy(note = text),
                                noteStreaming = null,
                            )
                        } else {
                            state.copy(
                                noteStreaming = null,
                                error = "笔记写入失败",
                            )
                        }
                    } else {
                        state.copy(noteStreaming = null)
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        noteStreaming = null,
                        error = "生成笔记失败：${throwable.readableMessage()}",
                    )
                }
            }
            _uiState.update {
                it.copy(noteGenerating = false, noteStreaming = null)
            }
        }
    }

    fun generateGrammarNote() {
        val word = _uiState.value.word ?: return
        if (_uiState.value.grammarGenerating) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(grammarGenerating = true, grammarStreaming = "", error = null)
            }
            val builder = StringBuilder()
            translator.generateGrammarNote(
                word = word.word,
                meaning = word.meaning,
                note = word.note,
                settings = settingsRepository.settings.value.translator,
                onDelta = { delta ->
                    builder.append(delta)
                    val snapshot = builder.toString()
                    _uiState.update { state ->
                        if (state.word?.word == word.word) {
                            state.copy(grammarStreaming = snapshot)
                        } else {
                            state
                        }
                    }
                },
            ).onSuccess { text ->
                val saved = subjectRepository.setGrammarNote(type, fileName, wordIndex, text)
                _uiState.update { state ->
                    if (state.word?.word == word.word) {
                        if (saved) {
                            state.copy(
                                word = state.word.copy(grammarNote = text),
                                grammarStreaming = null,
                            )
                        } else {
                            state.copy(
                                grammarStreaming = null,
                                error = "语法笔记写入失败",
                            )
                        }
                    } else {
                        state.copy(grammarStreaming = null)
                    }
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        grammarStreaming = null,
                        error = "生成语法笔记失败：${throwable.readableMessage()}",
                    )
                }
            }
            _uiState.update {
                it.copy(grammarGenerating = false, grammarStreaming = null)
            }
        }
    }

    fun explain() {
        if (_uiState.value.explaining) return
        val word = _uiState.value.word
        if (word == null) {
            _uiState.update { it.copy(error = "找不到这个词条") }
            return
        }
        val settings = settingsRepository.settings.value
        if (!settings.featureEnabled(FeatureFlag.AI_EXPLAIN)) {
            _uiState.update { it.copy(error = "AI 解释已在设置中关闭") }
            return
        }
        when (settings.ai.explainSource) {
            AiExplainSource.BILIBILI -> explainWithBilibili(word)
            AiExplainSource.API -> {
                if (settings.ai.answerMode == AiAnswerMode.CLIENT) {
                    _uiState.update { it.copy(error = "当前是 DeepSeek 客户端模式") }
                    return
                }
                explainWithApi(word)
            }
        }
    }

    private fun explainWithApi(word: WordEntry) {
        val settings = settingsRepository.settings.value
        viewModelScope.launch {
            _uiState.update { it.copy(explaining = true, error = null) }
            aiClient.explain(word.word, word.meaning, settings.ai)
                .onSuccess { result ->
                    val saved = subjectRepository.setAiExplanation(
                        type = type,
                        fileName = fileName,
                        wordIndex = wordIndex,
                        text = result.text,
                        diagram = result.diagram?.let { diagram ->
                            fileJson.encodeToString(DiagramSpec.serializer(), diagram)
                        },
                    )
                    if (!saved) {
                        _uiState.update { it.copy(error = "AI 解释写入失败") }
                    } else {
                        refreshCurrentWord()
                    }
                }
                .onFailure { throwable ->
                    _uiState.update { it.copy(error = throwable.readableMessage()) }
                }
            _uiState.update { it.copy(explaining = false) }
        }
    }

    private fun explainWithBilibili(word: WordEntry) {
        val settings = settingsRepository.settings.value
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    explaining = true,
                    explanationStreaming = "",
                    error = null,
                )
            }
            val builder = StringBuilder()
            translator.explainWord(
                word = word.word,
                meaning = word.meaning,
                note = word.note,
                settings = settings.translator,
                onDelta = { delta ->
                    builder.append(delta)
                    val snapshot = builder.toString()
                    _uiState.update { state ->
                        if (state.word?.word == word.word) {
                            state.copy(explanationStreaming = snapshot)
                        } else {
                            state
                        }
                    }
                },
            ).onSuccess { text ->
                val saved = subjectRepository.setAiExplanation(
                    type = type,
                    fileName = fileName,
                    wordIndex = wordIndex,
                    text = text,
                    diagram = null,
                )
                _uiState.update { it.copy(explanationStreaming = null) }
                if (!saved) {
                    _uiState.update { it.copy(error = "AI 解释写入失败") }
                } else {
                    refreshCurrentWord()
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        explanationStreaming = null,
                        error = throwable.readableMessage(),
                    )
                }
            }
            _uiState.update {
                it.copy(
                    explaining = false,
                    explanationStreaming = null,
                )
            }
        }
    }

    fun speak() {
        if (_uiState.value.speaking) return
        val word = _uiState.value.word
        if (word == null) {
            _uiState.update { it.copy(error = "找不到这个词条") }
            return
        }
        val settings = settingsRepository.settings.value
        viewModelScope.launch {
            _uiState.update { it.copy(speaking = true, error = null) }
            speechClient.synthesize(word.word, settings)
                .onSuccess { audio ->
                    speechPlayer.play(audio).onFailure { throwable ->
                        _uiState.update {
                            it.copy(error = "朗读失败：${throwable.readableMessage()}")
                        }
                    }
                }
                .onFailure { throwable ->
                    _uiState.update { it.copy(error = throwable.readableMessage()) }
                }
            _uiState.update { it.copy(speaking = false) }
        }
    }

    fun toggleBookmark() {
        val word = _uiState.value.word ?: return
        bookmarkRepository.toggle(type, fileName, wordIndex, word.word)
    }

    override fun onCleared() {
        speechPlayer.stop()
        super.onCleared()
    }

    fun setExplanationMode(mode: ExplanationMode) {
        settingsRepository.update { it.copy(ai = it.ai.copy(explanationMode = mode)) }
    }

    fun setCustomPrompt(text: String) {
        settingsRepository.update { it.copy(ai = it.ai.copy(customPrompt = text)) }
    }

    fun setAnswerMode(mode: AiAnswerMode) {
        settingsRepository.update { it.copy(ai = it.ai.copy(answerMode = mode)) }
    }

    fun setExplainSource(source: AiExplainSource) {
        settingsRepository.update { it.copy(ai = it.ai.copy(explainSource = source)) }
    }

    fun refreshBalance(force: Boolean = true) {
        val ai = settingsRepository.settings.value.ai
        if (ai.baseUrl.isBlank() || ai.apiKey.isBlank()) return
        aiBalanceRepository.refresh(ai, force)
    }

    fun deepSeekPrompt(): String? {
        val word = _uiState.value.word
        if (word == null) {
            _uiState.update { it.copy(error = "找不到这个词条") }
            return null
        }
        return runCatching {
            AiPrompts.deepSeekText(
                settings = settingsRepository.settings.value.ai,
                word = word.word,
                meaning = word.meaning,
            )
        }.getOrElse { throwable ->
            _uiState.update { it.copy(error = throwable.readableMessage()) }
            null
        }
    }

    // ---- B 站翻译设置 ----

    fun setTranslatorModel(model: String) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(model = model))
        }
    }

    fun setTranslatorPrompt(text: String) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(customPrompt = text))
        }
    }

    fun setTranslatorPromptEnabled(enabled: Boolean) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(useCustomPrompt = enabled))
        }
    }

    fun setTranslatorExplainPrompt(text: String) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(explainPrompt = text))
        }
    }

    fun setTranslatorExplainPromptEnabled(enabled: Boolean) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(useExplainPrompt = enabled))
        }
    }

    fun setMeaningPrompt(text: String) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(meaningPrompt = text))
        }
    }

    fun setMeaningPromptEnabled(enabled: Boolean) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(useMeaningPrompt = enabled))
        }
    }

    fun setNotePrompt(text: String) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(notePrompt = text))
        }
    }

    fun setNotePromptEnabled(enabled: Boolean) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(useNotePrompt = enabled))
        }
    }

    fun setGrammarPrompt(text: String) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(grammarPrompt = text))
        }
    }

    fun setGrammarPromptEnabled(enabled: Boolean) {
        settingsRepository.update {
            it.copy(translator = it.translator.copy(useGrammarPrompt = enabled))
        }
    }
}
package com.kus.jiwei.pages.word

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.audio.SpeechPlayer
import com.kus.jiwei.data.ProgressRepository
import com.kus.jiwei.data.SettingsRepository
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.model.WordEntry
import com.kus.jiwei.network.AiClient
import com.kus.jiwei.network.SpeechClient
import com.kus.jiwei.ui.readableMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WordUiState(
    val loading: Boolean = true,
    val word: WordEntry? = null,
    val totalWords: Int = 0,
    val explaining: Boolean = false,
    val translating: Boolean = false,
    val speaking: Boolean = false,
    val error: String? = null,
)

private data class WordSnapshot(
    val loading: Boolean = true,
    val word: WordEntry? = null,
    val totalWords: Int = 0,
)

class WordViewModel(
    private val subjectRepository: SubjectRepository,
    private val settingsRepository: SettingsRepository,
    private val progressRepository: ProgressRepository,
    private val aiClient: AiClient,
    private val speechClient: SpeechClient,
    private val speechPlayer: SpeechPlayer,
    private val type: String,
    private val fileName: String,
    private val wordIndex: Int,
) : ViewModel() {

    private val snapshot: StateFlow<WordSnapshot> = subjectRepository.library
        .map { library ->
            if (library == null) {
                WordSnapshot(loading = true)
            } else {
                val words = library
                    .firstOrNull { it.type == type }
                    ?.decks
                    ?.firstOrNull { it.fileName == fileName }
                    ?.pack
                    ?.words
                WordSnapshot(
                    loading = false,
                    word = words?.getOrNull(wordIndex),
                    totalWords = words?.size ?: 0,
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WordSnapshot(),
        )

    private val _explaining = MutableStateFlow(false)
    private val _translating = MutableStateFlow(false)
    private val _speaking = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<WordUiState> = combine(
        snapshot,
        _explaining,
        _translating,
        _speaking,
        _error,
    ) { wordSnapshot, explaining, translating, speaking, error ->
        WordUiState(
            loading = wordSnapshot.loading,
            word = wordSnapshot.word,
            totalWords = wordSnapshot.totalWords,
            explaining = explaining,
            translating = translating,
            speaking = speaking,
            error = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WordUiState(),
    )

    init {
        viewModelScope.launch {
            val library = subjectRepository.library.filterNotNull().first()
            val words = library
                .firstOrNull { it.type == type }
                ?.decks
                ?.firstOrNull { it.fileName == fileName }
                ?.pack
                ?.words
            if (words != null && wordIndex in words.indices) {
                progressRepository.record(type, fileName, wordIndex)
            }
        }
    }

    fun translate() {
        if (_translating.value) return
        viewModelScope.launch {
            _translating.value = true
            _error.value = null
            subjectRepository.translateMissing(type, fileName, wordIndex)
                .onFailure { throwable ->
                    _error.value = throwable.readableMessage()
                }
            _translating.value = false
        }
    }

    fun explain() {
        if (_explaining.value) return
        val word = uiState.value.word
        if (word == null) {
            _error.value = "找不到这个词条"
            return
        }
        val settings = settingsRepository.settings.value
        if (!settings.featureEnabled(FeatureFlag.AI_EXPLAIN)) {
            _error.value = "AI 解释已在设置中关闭"
            return
        }

        viewModelScope.launch {
            _explaining.value = true
            _error.value = null
            aiClient.explain(word.word, word.meaning, settings.ai)
                .onSuccess { explanation ->
                    val saved = subjectRepository.setAiExplanation(
                        type = type,
                        fileName = fileName,
                        wordIndex = wordIndex,
                        text = explanation,
                    )
                    if (!saved) {
                        _error.value = "AI 解释写入失败"
                    }
                }
                .onFailure { throwable ->
                    _error.value = throwable.readableMessage()
                }
            _explaining.value = false
        }
    }

    fun speak() {
        if (_speaking.value) return
        val word = uiState.value.word
        if (word == null) {
            _error.value = "找不到这个词条"
            return
        }
        val settings = settingsRepository.settings.value
        viewModelScope.launch {
            _speaking.value = true
            _error.value = null
            speechClient.synthesize(word.word, type, settings)
                .onSuccess { audio ->
                    speechPlayer.play(audio).onFailure { throwable ->
                        _error.value = "朗读失败：${throwable.readableMessage()}"
                    }
                }
                .onFailure { throwable ->
                    _error.value = throwable.readableMessage()
                }
            _speaking.value = false
        }
    }

    override fun onCleared() {
        speechPlayer.stop()
        super.onCleared()
    }
}

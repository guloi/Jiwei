package com.kus.jiwei.pages.deck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.data.ProgressRepository
import com.kus.jiwei.data.SettingsRepository
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.data.progressKey
import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.model.Deck
import com.kus.jiwei.ui.readableMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DeckUiState(
    val loading: Boolean = true,
    val deck: Deck? = null,
)

class DeckViewModel(
    private val subjectRepository: SubjectRepository,
    private val settingsRepository: SettingsRepository,
    private val progressRepository: ProgressRepository,
    private val type: String,
    private val fileName: String,
) : ViewModel() {
    val uiState: StateFlow<DeckUiState> = subjectRepository.library
        .map { library ->
            if (library == null) {
                DeckUiState(loading = true)
            } else {
                DeckUiState(
                    loading = false,
                    deck = library
                        .firstOrNull { it.type == type }
                        ?.decks
                        ?.firstOrNull { it.fileName == fileName },
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DeckUiState(),
        )

    private val _translating = MutableStateFlow(false)
    val translating: StateFlow<Boolean> = _translating.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val resumeKey = progressKey(type, fileName)
    val resumeIndex: StateFlow<Int?> = progressRepository.progress
        .map { it[resumeKey] }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = progressRepository.progress.value[resumeKey],
        )

    private val _deleting = MutableStateFlow(false)
    val deleting: StateFlow<Boolean> = _deleting.asStateFlow()

    private val _deletedSubjectGone = MutableStateFlow<Boolean?>(null)
    val deletedSubjectGone: StateFlow<Boolean?> = _deletedSubjectGone.asStateFlow()

    private var autoAttempted = false

    fun onDeckShown() {
        if (autoAttempted) return
        autoAttempted = true

        val settings = settingsRepository.settings.value
        val deck = uiState.value.deck ?: return
        if (!settings.featureEnabled(FeatureFlag.AUTO_TRANSLATE)) return
        if (settings.translator.apiKey.isBlank()) return
        if (deck.pack.words.none { it.meaning.isNullOrBlank() }) return
        translateMissing()
    }

    fun translateMissing() {
        if (_translating.value) return
        viewModelScope.launch {
            _translating.value = true
            _error.value = null
            subjectRepository.translateMissing(type, fileName)
                .onFailure { throwable ->
                    _error.value = throwable.readableMessage()
                }
            _translating.value = false
        }
    }

    fun deleteDeck() {
        if (_deleting.value) return
        viewModelScope.launch {
            _deleting.value = true
            _error.value = null
            subjectRepository.deleteDeck(type, fileName)
                .onSuccess {
                    progressRepository.clearDeck(type, fileName)
                    val subjectStillExists = subjectRepository.library.value
                        ?.any { it.type == type } == true
                    _deletedSubjectGone.value = !subjectStillExists
                }
                .onFailure { throwable ->
                    _error.value = throwable.readableMessage()
                }
            _deleting.value = false
        }
    }
}

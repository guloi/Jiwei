package com.kus.jiwei.pages.deck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.data.BookmarkRepository
import com.kus.jiwei.data.ProgressRepository
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.data.progressKey
import com.kus.jiwei.model.Deck
import com.kus.jiwei.model.WordEntry
import com.kus.jiwei.ui.readableMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val DECK_WINDOW_SIZE = 80
private const val DECK_WINDOW_TRIGGER = 77

data class DeckUiState(
    val loading: Boolean = true,
    val deck: Deck? = null,
    val windowStart: Int = 0,
    val words: List<WordEntry> = emptyList(),
    val loadingWindow: Boolean = false,
)

class DeckViewModel(
    private val subjectRepository: SubjectRepository,
    private val progressRepository: ProgressRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val type: String,
    private val fileName: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeckUiState())
    val uiState: StateFlow<DeckUiState> = _uiState.asStateFlow()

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

    private var windowInitialized = false
    private var lastWindowLoadedAt = 0L

    init {
        viewModelScope.launch {
            subjectRepository.library.collect { library ->
                if (library == null) {
                    _uiState.update { it.copy(loading = true) }
                } else {
                    val deck = library
                        .firstOrNull { it.type == type }
                        ?.decks
                        ?.firstOrNull { it.fileName == fileName }
                    _uiState.update { it.copy(loading = false, deck = deck) }
                    if (deck != null && !windowInitialized) {
                        windowInitialized = true
                        loadWindowAt(0)
                    }
                }
            }
        }
    }

    private fun loadWindowAt(start: Int) {
        if (_uiState.value.loadingWindow) return
        viewModelScope.launch {
            _uiState.update { it.copy(loadingWindow = true) }
            subjectRepository.loadWindowRange(
                type = type,
                fileName = fileName,
                start = start,
                count = DECK_WINDOW_SIZE,
            ).onSuccess { window ->
                lastWindowLoadedAt = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        loadingWindow = false,
                        windowStart = window.startIndex,
                        words = window.words,
                    )
                }
            }.onFailure { throwable ->
                _uiState.update { it.copy(loadingWindow = false) }
                _error.value = throwable.readableMessage()
            }
        }
    }

    fun loadNextWindow() {
        val state = _uiState.value
        val deck = state.deck ?: return
        if (state.loadingWindow) return
        if (System.currentTimeMillis() - lastWindowLoadedAt < 400L) return
        if (state.words.size < DECK_WINDOW_SIZE) return
        if (state.windowStart + DECK_WINDOW_SIZE >= deck.wordCount) return
        loadWindowAt(state.windowStart + DECK_WINDOW_TRIGGER)
    }

    fun loadPreviousWindow() {
        val state = _uiState.value
        if (state.loadingWindow || state.windowStart <= 0) return
        loadWindowAt((state.windowStart - DECK_WINDOW_SIZE).coerceAtLeast(0))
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
            loadWindowAt(_uiState.value.windowStart)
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
                    bookmarkRepository.removeDeck(type, fileName)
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

package com.kus.jiwei.pages.subject

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.model.Subject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SubjectUiState(
    val loading: Boolean = true,
    val subject: Subject? = null,
)

class SubjectViewModel(
    repository: SubjectRepository,
    type: String,
) : ViewModel() {
    val uiState: StateFlow<SubjectUiState> = repository.library
        .map { library ->
            if (library == null) {
                SubjectUiState(loading = true)
            } else {
                SubjectUiState(
                    loading = false,
                    subject = library.firstOrNull { it.type == type },
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SubjectUiState(),
        )
}

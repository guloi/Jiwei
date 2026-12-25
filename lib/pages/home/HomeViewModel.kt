package com.kus.jiwei.pages.home

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.data.Documents
import com.kus.jiwei.data.SubjectParser
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.model.Subject
import com.kus.jiwei.ui.UiMessage
import com.kus.jiwei.ui.readableMessage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: SubjectRepository,
) : ViewModel() {
    val library: StateFlow<List<Subject>?> = repository.library.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
    )

    private val _importing = MutableStateFlow(false)
    val importing: StateFlow<Boolean> = _importing.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun importSubject(resolver: ContentResolver, uri: Uri) {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            runCatching {
                val text = Documents.readText(resolver, uri) ?: error("无法读取文件")
                val suggestedName = Documents.displayName(resolver, uri)
                    ?.let(SubjectParser::sanitizeFileName)
                    ?: "words"
                repository.importSubject(text, suggestedName).getOrThrow()
            }.onSuccess { deck ->
                _messages.tryEmit(UiMessage("已导入：${deck.displayName}"))
            }.onFailure { throwable ->
                _messages.tryEmit(
                    UiMessage(
                        text = "导入失败：${throwable.readableMessage()}",
                        isError = true,
                    ),
                )
            }
            _importing.value = false
        }
    }
}

package com.kus.jiwei.pages.settings

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kus.jiwei.data.Documents
import com.kus.jiwei.data.SettingsRepository
import com.kus.jiwei.model.AppSettings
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

class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = repository.settings.value,
    )

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        repository.update(transform)
    }

    fun exportSettings(resolver: ContentResolver, uri: Uri) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                Documents.writeText(resolver, uri, repository.exportText())
            }.onSuccess {
                _messages.tryEmit(UiMessage("设置已导出"))
            }.onFailure { throwable ->
                _messages.tryEmit(
                    UiMessage("导出失败：${throwable.readableMessage()}", isError = true),
                )
            }
            _busy.value = false
        }
    }

    fun importSettings(resolver: ContentResolver, uri: Uri) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            runCatching {
                val text = Documents.readText(resolver, uri) ?: error("无法读取文件")
                repository.importText(text).getOrThrow()
            }.onSuccess {
                _messages.tryEmit(UiMessage("设置已导入"))
            }.onFailure { throwable ->
                _messages.tryEmit(
                    UiMessage("导入失败：${throwable.readableMessage()}", isError = true),
                )
            }
            _busy.value = false
        }
    }
}

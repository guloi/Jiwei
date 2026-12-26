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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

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

    fun importSubjectFromUrl(rawUrl: String) {
        if (_importing.value) return
        viewModelScope.launch {
            _importing.value = true
            runCatching {
                val parsed = Uri.parse(rawUrl.trim())
                if (parsed.scheme != "http" && parsed.scheme != "https") {
                    error("只支持 http/https 链接")
                }
                val text = withContext(Dispatchers.IO) { downloadJson(parsed.toString()) }
                val suggestedName = parsed.lastPathSegment
                    ?.let(SubjectParser::sanitizeFileName)
                    ?.takeIf { it.isNotBlank() }
                    ?: "words"
                repository.importSubject(text, suggestedName).getOrThrow()
            }.onSuccess { deck ->
                _messages.tryEmit(UiMessage("已从 URL 导入：${deck.displayName}"))
            }.onFailure { throwable ->
                _messages.tryEmit(
                    UiMessage(
                        text = "URL 导入失败：${throwable.readableMessage()}",
                        isError = true,
                    ),
                )
            }
            _importing.value = false
        }
    }

    private fun downloadJson(url: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("User-Agent", "Jiwei")
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("下载失败（HTTP $code）")
            val maxBytes = 20 * 1024 * 1024
            val bytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) error("文件太大，超过 20MB 限制")
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        } finally {
            connection.disconnect()
        }
    }
}

package com.kus.jiwei.data

import com.kus.jiwei.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsRepository(
    private val store: JsonStore,
    private val scope: CoroutineScope,
) {
    private val _settings = MutableStateFlow(AppSettings().withAllFeatureDefaults())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val saveSignals = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch(Dispatchers.IO) {
            var textWasMissing = false
            val loadedSettings = runCatching {
                val text = store.readText(store.settingsFile)
                if (text.isNullOrBlank()) {
                    textWasMissing = true
                    AppSettings()
                } else {
                    fileJson.decodeFromString(AppSettings.serializer(), text)
                }
            }.getOrDefault(AppSettings())
            _settings.value = loadedSettings.withAllFeatureDefaults()
            _loaded.value = true
            if (textWasMissing) {
                // 首次启动就把默认设置落盘，保证 data/settings/setting.json 始终存在。
                saveSignals.trySend(Unit)
            }
        }

        // 单一写协程 + 合并信号：连续改开关不会并发写坏文件，最后状态一定会落盘。
        scope.launch(Dispatchers.IO) {
            for (ignored in saveSignals) {
                val snapshot = _settings.value
                runCatching { store.writeText(store.settingsFile, encode(snapshot)) }
            }
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        _settings.update { transform(it).withAllFeatureDefaults() }
        saveSignals.trySend(Unit)
    }

    fun exportText(): String = encode(_settings.value)

    suspend fun importText(text: String): Result<Unit> = runCatching {
        val parsed = fileJson.decodeFromString(AppSettings.serializer(), text)
            .withAllFeatureDefaults()
        _settings.value = parsed
        store.writeText(store.settingsFile, encode(parsed))
    }

    private fun encode(settings: AppSettings): String =
        fileJson.encodeToString(AppSettings.serializer(), settings)
}

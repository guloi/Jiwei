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
            var rawSettings = AppSettings()
            runCatching {
                val text = store.readText(store.settingsFile)
                if (text.isNullOrBlank()) {
                    textWasMissing = true
                    rawSettings = AppSettings()
                } else {
                    rawSettings = fileJson.decodeFromString(AppSettings.serializer(), text)
                }
            }.onFailure { rawSettings = AppSettings() }
            val migratedSettings = migrateLegacyAiDefaults(rawSettings)
            _settings.value = migratedSettings.withAllFeatureDefaults()
            _loaded.value = true
            if (textWasMissing || migratedSettings != rawSettings) {
                // 首次启动或迁移旧默认值时落盘，保证 setting.json 里不再留着旧默认地址/模型。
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
        val parsed = migrateLegacyAiDefaults(
            fileJson.decodeFromString(AppSettings.serializer(), text),
        ).withAllFeatureDefaults()
        _settings.value = parsed
        store.writeText(store.settingsFile, encode(parsed))
    }

    private fun encode(settings: AppSettings): String =
        fileJson.encodeToString(AppSettings.serializer(), settings)
}

/**
 * 旧版本会默认把 OpenAI 的地址和模型写进 setting.json。
 * 新版本不再预设，加载/导入时把仍是旧默认值的字段清空，用户填过的值保留。
 */
private fun migrateLegacyAiDefaults(settings: AppSettings): AppSettings {
    val ai = settings.ai
    val migrated = ai.copy(
        baseUrl = if (ai.baseUrl.trim() == LEGACY_AI_BASE_URL) "" else ai.baseUrl,
        model = if (ai.model.trim() == LEGACY_AI_MODEL) "" else ai.model,
    )
    return if (migrated == ai) settings else settings.copy(ai = migrated)
}

private const val LEGACY_AI_BASE_URL = "https://api.openai.com/v1"
private const val LEGACY_AI_MODEL = "gpt-4o-mini"

package com.kus.jiwei.model

import com.kus.jiwei.feature.FeatureFlag
import com.kus.jiwei.feature.FeatureRegistry
import kotlinx.serialization.Serializable

const val DEFAULT_AI_PROMPT =
    "你是一位耐心的英语老师。请用简体中文解释用户给出的英语单词：给出词性、核心含义、常见搭配、易混点和一句例句；控制在 200 字以内，使用纯文本，不要使用 Markdown。"

@Serializable
data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorSpec: ColorSpec = ColorSpec.SPEC_2025,
    val colorStyle: ColorStyle = ColorStyle.EXPRESSIVE,
    val accent: AccentPreset = AccentPreset.LIME,
    val customAccent: Long = 0xFF5E7D17,
    val dynamicColor: Boolean = false,
    val bouncePercent: Int = 18,
    val pressPercent: Int = 5,
    val switchBouncePercent: Int = 10,
    val bottomBarMd3: Boolean = true,
    val floatingBottomBar: Boolean = false,
    val bottomBarLabels: Boolean = true,
    val homeGradient: Boolean = false,
    val tabAnimation: Boolean = true,
    val pageTransition: Boolean = true,
)

@Serializable
data class TranslatorSettings(
    val targetLanguage: String = "zh-Hans",
)

@Serializable
data class AiSettings(
    val baseUrl: String = "",
    val model: String = "",
    val apiKey: String = "",
    val systemPrompt: String = DEFAULT_AI_PROMPT,
    val explanationMode: ExplanationMode = ExplanationMode.DETAILED,
    val customPrompt: String = "",
    val answerMode: AiAnswerMode = AiAnswerMode.API,
)

@Serializable
data class SpeechSettings(
    val apiKey: String = "",
    val region: String = "",
    val voice: String = "",
)

@Serializable
data class AppSettings(
    val appearance: AppearanceSettings = AppearanceSettings(),
    val features: Map<String, Boolean> = emptyMap(),
    val translator: TranslatorSettings = TranslatorSettings(),
    val ai: AiSettings = AiSettings(),
    val speech: SpeechSettings = SpeechSettings(),
) {
    fun featureEnabled(feature: FeatureFlag): Boolean =
        features[feature.id] ?: feature.defaultEnabled

    fun withFeature(feature: FeatureFlag, enabled: Boolean): AppSettings =
        copy(features = features + (feature.id to enabled))

    fun withAllFeatureDefaults(): AppSettings {
        val normalized = FeatureRegistry.defaults().mapValues { (id, default) ->
            features[id] ?: default
        }
        return copy(features = normalized)
    }
}

@Serializable
enum class ExplanationMode(val label: String) {
    BRIEF("简略"),
    DETAILED("详细"),
    CUSTOM("自定义"),
}

@Serializable
enum class AiAnswerMode(val label: String) {
    API("API 直接回答"),
    CLIENT("DeepSeek 客户端"),
}

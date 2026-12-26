package com.kus.jiwei.model

const val DEFAULT_TRANSLATOR_MODEL = "Index-Translate-35B-A3B"

data class TranslatorSettings(
    val targetLanguage: String = "zh-Hans",
    val model: String = DEFAULT_TRANSLATOR_MODEL,
    val customPrompt: String = "",
    val useCustomPrompt: Boolean = false,
)
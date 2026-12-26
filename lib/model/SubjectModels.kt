package com.kus.jiwei.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class WordEntry(
    val word: String,
    val phonetic: String? = null,
    val meaning: String? = null,
    val example: String? = null,
    val note: String? = null,
    val aiExplanation: String? = null,
    val aiDiagram: String? = null,
    @SerialName("meaning-word")
    val meaningWord: String? = null,
    val grammarNote: String? = null,
)

@Serializable
data class SubjectPack(
    val type: String,
    val name: String = "",
    val description: String? = null,
    val words: List<WordEntry> = emptyList(),
)

/**
 * 词集的轻量索引：只保留词集信息和单词名，不保留完整单词内容。
 * 用于首页/科目/词集的展示、搜索词表，以及判断是否需要补齐释义。
 */
@Serializable
data class DeckIndex(
    val type: String = "english",
    val name: String = "",
    val description: String? = null,
    val words: List<String> = emptyList(),
    val missingMeanings: Int = 0,
    val sourceSize: Long = 0,
    val sourceModified: Long = 0,
)

data class WordWindow(
    val startIndex: Int,
    val words: List<WordEntry>,
    val totalWords: Int,
) {
    val endIndex: Int get() = startIndex + words.size
}

/** 科目文件夹里的一份 JSON。 */
data class Deck(
    val subject: String,
    val fileName: String,
    val index: DeckIndex,
) {
    val displayName: String
        get() = index.name.ifBlank { fileName.removeSuffix(".json") }

    val description: String? get() = index.description
    val wordCount: Int get() = index.words.size
    val firstWords: List<String> get() = index.words.take(5)
    val missingMeanings: Int get() = index.missingMeanings
}

/** 一个科目文件夹，内含若干份词集。 */
data class Subject(
    val type: String,
    val decks: List<Deck>,
) {
    val wordCount: Int
        get() = decks.sumOf { it.wordCount }

    val displayName: String
        get() = subjectDisplayName(type)
}

/** 这个应用只支持英语科目。 */
fun subjectDisplayName(type: String): String = "英语"
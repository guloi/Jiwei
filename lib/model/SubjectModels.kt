package com.kus.jiwei.model

import kotlinx.serialization.Serializable

@Serializable
data class WordEntry(
    val word: String,
    val phonetic: String? = null,
    val meaning: String? = null,
    val example: String? = null,
    val note: String? = null,
    val aiExplanation: String? = null,
)

@Serializable
data class SubjectPack(
    val type: String,
    val name: String = "",
    val description: String? = null,
    val words: List<WordEntry> = emptyList(),
)

/** 科目文件夹里的一份 JSON。 */
data class Deck(
    val subject: String,
    val fileName: String,
    val pack: SubjectPack,
) {
    val displayName: String
        get() = pack.name.ifBlank { fileName.removeSuffix(".json") }
}

/** 一个科目文件夹，内含若干份词集。 */
data class Subject(
    val type: String,
    val decks: List<Deck>,
) {
    val wordCount: Int
        get() = decks.sumOf { it.pack.words.size }

    val displayName: String
        get() = subjectDisplayName(type)
}

fun subjectDisplayName(type: String): String = when (type.lowercase()) {
    "english" -> "英语"
    "chinese" -> "语文"
    "math", "mathematics" -> "数学"
    "physics" -> "物理"
    "chemistry" -> "化学"
    "biology" -> "生物"
    "history" -> "历史"
    "geography" -> "地理"
    "politics" -> "政治"
    else -> type.replaceFirstChar { it.uppercase() }.ifBlank { "未命名科目" }
}

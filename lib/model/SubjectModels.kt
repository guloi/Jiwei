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
    val aiDiagram: String? = null,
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

/** 这个应用只支持英语科目。 */
fun subjectDisplayName(type: String): String = "英语"

package com.kus.jiwei.model

import kotlinx.serialization.Serializable

@Serializable
data class BookmarkEntry(
    val type: String,
    val fileName: String,
    val wordIndex: Int,
    val word: String,
)

@Serializable
data class BookmarkState(
    val items: List<BookmarkEntry> = emptyList(),
)

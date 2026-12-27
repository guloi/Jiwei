package com.kus.jiwei.model

import kotlinx.serialization.Serializable

@Serializable
data class RecentWordEntry(
    val wordIndex: Int,
    val word: String = "",
    val visitedAt: Long = 0L,
)

/** 各词集最后停留的词条下标与最近浏览历史，键为 "<type>/<fileName>"。 */
@Serializable
data class ProgressState(
    val lastWords: Map<String, Int> = emptyMap(),
    val history: Map<String, List<RecentWordEntry>> = emptyMap(),
)
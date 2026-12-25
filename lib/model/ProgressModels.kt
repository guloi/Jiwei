package com.kus.jiwei.model

import kotlinx.serialization.Serializable

/** 各词集最后停留的词条下标，键为 "<type>/<fileName>"。 */
@Serializable
data class ProgressState(
    val lastWords: Map<String, Int> = emptyMap(),
)

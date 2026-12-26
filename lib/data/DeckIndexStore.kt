package com.kus.jiwei.data

import com.kus.jiwei.model.DeckIndex
import com.kus.jiwei.model.SubjectPack
import java.io.File

/**
 * 词集索引 JSON 的读写。索引只包含词集信息和单词名，
 * 完整词条内容仍留在原来的词集 JSON 里，需要时按窗口读取。
 */
object DeckIndexStore {

    suspend fun loadOrBuild(
        store: JsonStore,
        type: String,
        file: File,
        fallbackName: String,
    ): DeckIndex {
        val indexFile = store.indexFile(type, file.name)
        val cachedText = store.readText(indexFile)
        if (!cachedText.isNullOrBlank()) {
            val cached = runCatching {
                fileJson.decodeFromString(DeckIndex.serializer(), cachedText)
            }.getOrNull()
            if (
                cached != null &&
                cached.sourceSize == file.length() &&
                cached.sourceModified == file.lastModified() &&
                cached.words.isNotEmpty()
            ) {
                return cached
            }
        }

        val index = DeckStream.readIndex(file, fallbackName)
        store.writeText(
            indexFile,
            fileJson.encodeToString(DeckIndex.serializer(), index),
        )
        return index
    }

    suspend fun write(
        store: JsonStore,
        type: String,
        fileName: String,
        index: DeckIndex,
    ) {
        store.writeText(
            store.indexFile(type, fileName),
            fileJson.encodeToString(DeckIndex.serializer(), index),
        )
    }

    fun fromPack(
        pack: SubjectPack,
        file: File,
    ): DeckIndex = DeckIndex(
        type = pack.type,
        name = pack.name,
        description = pack.description,
        words = pack.words.map { it.word },
        missingMeanings = pack.words.count { it.`meaning-word`.isNullOrBlank() },
        sourceSize = file.length(),
        sourceModified = file.lastModified(),
    )
}

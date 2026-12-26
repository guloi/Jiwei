package com.kus.jiwei.data

import android.util.JsonReader
import android.util.JsonToken
import com.kus.jiwei.model.DeckIndex
import com.kus.jiwei.model.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.InputStreamReader

object DeckStream {

    suspend fun readIndex(file: File, fallbackName: String): DeckIndex = withContext(Dispatchers.IO) {
        val type = "english"
        var name = fallbackName
        var description: String? = null
        val words = ArrayList<String>()
        var missing = 0
        var sawWordsArray = false
        var topWord: String? = null
        var topMeaning: String? = null
        var topTranslation: String? = null
        var topDefinition: String? = null

        openReader(file).use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "type" -> readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                    "name" -> readString(reader)?.trim()?.let { name = it.ifEmpty { fallbackName } }
                    "description" -> readString(reader)?.trim()?.takeIf { it.isNotEmpty() }?.let {
                        description = it
                    }

                    "words" -> {
                        if (reader.peek() == JsonToken.BEGIN_ARRAY) {
                            sawWordsArray = true
                            reader.beginArray()
                            while (reader.hasNext()) {
                                when (reader.peek()) {
                                    JsonToken.STRING -> {
                                        val word = reader.nextString().trim()
                                        if (word.isNotEmpty()) {
                                            words.add(word)
                                            missing++
                                        }
                                    }

                                    JsonToken.BEGIN_OBJECT -> {
                                        val indexed = readIndexedWord(reader) ?: continue
                                        words.add(indexed.first)
                                        if (indexed.second.isNullOrBlank()) missing++
                                    }

                                    else -> reader.skipValue()
                                }
                            }
                            reader.endArray()
                        } else {
                            reader.skipValue()
                        }
                    }

                    "word" -> topWord = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                    "meaning" -> topMeaning = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                    "translation" -> topTranslation =
                        readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                    "definition" -> topDefinition =
                        readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }

        if (!sawWordsArray && topWord != null) {
            words.add(topWord!!)
            val meaning = topMeaning ?: topTranslation ?: topDefinition
            if (meaning.isNullOrBlank()) missing++
        }
        if (words.isEmpty() && !sawWordsArray) error("词集缺少 words 或 word 字段")
        if (words.isEmpty()) error("词集没有任何有效的 word 条目")

        DeckIndex(
            type = type,
            name = name.trim().ifEmpty { fallbackName },
            description = description,
            words = words,
            missingMeanings = missing,
            sourceSize = file.length(),
            sourceModified = file.lastModified(),
        )
    }

    suspend fun readWindow(file: File, start: Int, count: Int): List<WordEntry> =
        withContext(Dispatchers.IO) {
            if (start < 0 || count <= 0) return@withContext emptyList()
            val result = ArrayList<WordEntry>(minOf(count, 80))
            openReader(file).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    if (reader.nextName() == "words" && reader.peek() == JsonToken.BEGIN_ARRAY) {
                        reader.beginArray()
                        var position = 0
                        val end = start + count
                        while (reader.hasNext() && position < end) {
                            if (position < start) {
                                reader.skipValue()
                            } else {
                                parseWordEntry(reader)?.let(result::add)
                            }
                            position++
                        }
                        break
                    } else {
                        reader.skipValue()
                    }
                }
            }
            result
        }

    private fun openReader(file: File): JsonReader =
        JsonReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8))

    private fun readIndexedWord(reader: JsonReader): Pair<String, String?>? {
        var word: String? = null
        var meaning: String? = null
        var translation: String? = null
        var definition: String? = null
        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "word" -> word = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "meaning" -> meaning = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "translation" -> translation =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "definition" -> definition =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                else -> reader.skipValue()
            }
        }
        reader.endObject()
        val finalWord = word ?: return null
        return finalWord to (meaning ?: translation ?: definition)
    }

    private fun parseWordEntry(reader: JsonReader): WordEntry? {
        if (reader.peek() == JsonToken.STRING) {
            val word = reader.nextString().trim()
            return word.takeIf { it.isNotEmpty() }?.let { WordEntry(word = it) }
        }
        if (reader.peek() != JsonToken.BEGIN_OBJECT) {
            reader.skipValue()
            return null
        }

        var word: String? = null
        var phonetic: String? = null
        var pronunciation: String? = null
        var meaning: String? = null
        var translation: String? = null
        var definition: String? = null
        var example: String? = null
        var sentence: String? = null
        var note: String? = null
        var remark: String? = null
        var aiExplanation: String? = null
        var explanation: String? = null
        var aiDiagram: String? = null
        var diagram: String? = null
        var meaningWord: String? = null
        var grammarNote: String? = null

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "word" -> word = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "phonetic" -> phonetic = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "pronunciation" -> pronunciation =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "meaning" -> meaning = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "translation" -> translation =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "definition" -> definition =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "example" -> example = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "sentence" -> sentence = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "note" -> note = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "remark" -> remark = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "aiExplanation" -> aiExplanation =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "explanation" -> explanation =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "aiDiagram" -> aiDiagram = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "diagram" -> diagram = readString(reader)?.trim()?.takeIf { it.isNotEmpty() }
                "meaning-word" -> meaningWord =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "meaningWord" -> meaningWord =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "grammarNote" -> grammarNote =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "grammar-note" -> grammarNote =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                "grammar" -> grammarNote =
                    readString(reader)?.trim()?.takeIf { it.isNotEmpty() }

                else -> reader.skipValue()
            }
        }
        reader.endObject()

        val finalWord = word ?: return null
        return WordEntry(
            word = finalWord,
            phonetic = phonetic ?: pronunciation,
            meaning = meaning ?: translation ?: definition,
            example = example ?: sentence,
            note = note ?: remark,
            aiExplanation = aiExplanation ?: explanation,
            aiDiagram = aiDiagram ?: diagram,
            meaningWord = meaningWord,
            grammarNote = grammarNote,
        )
    }

    private fun readString(reader: JsonReader): String? =
        when (reader.peek()) {
            JsonToken.STRING -> reader.nextString()
            JsonToken.NUMBER -> reader.nextString()
            JsonToken.NULL -> {
                reader.nextNull()
                null
            }

            else -> {
                reader.skipValue()
                null
            }
        }
}
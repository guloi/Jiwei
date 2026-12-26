package com.kus.jiwei.data

import com.kus.jiwei.model.SubjectPack
import com.kus.jiwei.model.WordEntry
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.util.Locale

/**
 * 外部科目 JSON 的入口。
 *
 * 支持两种写法：
 * 1. 顶层 words 数组，数组元素是字符串或带 word 的对象；
 * 2. 顶层只有 word，一个文件一个词条。
 *
 * 导入后统一转成 SubjectPack 的规范格式，再写入 data/subjects/<type>/。
 */
object SubjectParser {

    fun parse(text: String, fallbackName: String): Result<SubjectPack> = runCatching {
        val root = fileJson.parseToJsonElement(text)
        val obj = root as? JsonObject
            ?: error("JSON 顶层必须是对象")

        // 目前只支持英语；type 可以省略，默认 english。
        val type = normalizeType(obj.stringOrNull("type") ?: "english")
        if (type != "english") {
            error("目前只支持英语科目（type=english）")
        }
        val name = obj.stringOrNull("name") ?: fallbackName
        val description = obj.stringOrNull("description")

        val parsedWords = buildList {
            val array = obj["words"] as? JsonArray
            if (array != null) {
                array.forEach { element ->
                    parseEntry(element)?.let(::add)
                }
            } else if (obj["word"] != null) {
                parseEntry(obj)?.let(::add)
            } else {
                error("缺少 words 或 word 字段")
            }
        }

        if (parsedWords.isEmpty()) {
            error("没有任何有效的 word 条目")
        }

        SubjectPack(
            type = type,
            name = name.trim(),
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            words = parsedWords,
        )
    }

    fun encode(pack: SubjectPack): String =
        fileJson.encodeToString(SubjectPack.serializer(), pack)

    fun decode(text: String): SubjectPack =
        fileJson.decodeFromString(SubjectPack.serializer(), text)

    fun normalizeType(raw: String): String {
        val normalized = raw.trim()
            .lowercase(Locale.ROOT)
            .replace(INVALID_CHARS, "-")
            .trim('-', '.', '_')
        return normalized.ifBlank { "subject" }
    }

    fun sanitizeFileName(raw: String): String {
        val withoutSuffix = raw.trim().removeSuffix(".json").removeSuffix(".JSON")
        val normalized = withoutSuffix
            .replace(INVALID_CHARS, "-")
            .trim('-', '.', '_')
        return normalized.ifBlank { "words" }
    }

    private fun parseEntry(element: JsonElement): WordEntry? {
        if (element is JsonPrimitive) {
            val word = element.contentOrNull?.trim().orEmpty()
            return word.takeIf { it.isNotEmpty() }?.let { WordEntry(word = it) }
        }

        val obj = element as? JsonObject ?: return null
        val word = obj.stringOrNull("word") ?: return null
        val meaning = obj.stringOrNull("meaning")
            ?: obj.stringOrNull("translation")
            ?: obj.stringOrNull("definition")
        val explanation = obj.stringOrNull("aiExplanation")
            ?: obj.stringOrNull("explanation")
        val diagram = obj.stringOrJson("aiDiagram")
            ?: obj.stringOrJson("diagram")
        val meaningWord = obj.stringOrNull("meaning-word")
            ?: obj.stringOrNull("meaningWord")

        return WordEntry(
            word = word,
            phonetic = obj.stringOrNull("phonetic") ?: obj.stringOrNull("pronunciation"),
            meaning = meaning,
            example = obj.stringOrNull("example") ?: obj.stringOrNull("sentence"),
            note = obj.stringOrNull("note") ?: obj.stringOrNull("remark"),
            aiExplanation = explanation,
            aiDiagram = diagram,
            meaningWord = meaningWord,
        )
    }

    private fun JsonObject.stringOrJson(key: String): String? {
        val element = this[key] ?: return null
        return when (element) {
            is JsonPrimitive -> {
                if (!element.isString) return null
                element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            }

            else -> element.toString()
        }
    }

    private fun JsonObject.stringOrNull(key: String): String? {
        val element = this[key] as? JsonPrimitive ?: return null
        if (!element.isString) return null
        return element.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    }

    private val INVALID_CHARS = Regex("[^\\p{L}\\p{N}._-]+")
}

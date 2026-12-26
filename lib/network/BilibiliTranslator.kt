package com.kus.jiwei.network

import com.kus.jiwei.model.TranslatorSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale

/**
 * B 站 Index-Translate 免费公共翻译 API（OpenAI Chat Completions 兼容）。
 * 不需要 API Key；批量词条会被包成 JSON，让模型在保留 key 的前提下翻译 value。
 */
class BilibiliTranslator(private val client: OkHttpClient) {

    suspend fun translate(
        words: List<String>,
        settings: TranslatorSettings,
    ): Result<Map<String, String>> = runCatching {
        val uniqueWords = words.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (uniqueWords.isEmpty()) return@runCatching emptyMap()

        val target = targetLanguageName(settings.targetLanguage)
        val output = linkedMapOf<String, String>()

        uniqueWords.chunked(CHUNK_SIZE).forEach { chunk ->
            val sourceJson = buildJsonObject {
                chunk.forEachIndexed { index, word ->
                    put(index.toString(), JsonPrimitive(word))
                }
            }.toString()
            val batchPrompt = buildBatchPrompt(sourceJson, target)
            val batchContent = complete(
                prompt = batchPrompt,
                maxTokens = 2048,
                model = settings.model,
            ).getOrThrow()
            val batch = parseBatch(batchContent, chunk.size)

            batch.forEach { (index, translation) ->
                output[chunk[index]] = translation
            }

            chunk.filter { it !in output }.forEach { word ->
                val translated = complete(
                    prompt = buildSinglePrompt(word, target),
                    maxTokens = 512,
                    model = settings.model,
                ).getOrNull()
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                if (translated != null) {
                    output[word] = translated
                }
            }
        }

        if (output.isEmpty()) error("B 站翻译没有返回结果")
        output
    }

    /** 翻译一段普通文本（例如单词页的英文释义），不写入词集。 */
    suspend fun translateText(
        text: String,
        settings: TranslatorSettings,
    ): Result<String> = runCatching {
        val content = text.trim()
        if (content.isEmpty()) error("没有可翻译的内容")
        val target = targetLanguageName(settings.targetLanguage)
        complete(
            prompt = buildSinglePrompt(content, target),
            maxTokens = 2048,
            model = settings.model,
        ).getOrThrow().trim()
    }

    /**
     * 生成单词旁边的短释义。这里不是逐字翻译，而是利用 B 站翻译模型的
     * 指令跟随能力，让它给出常用词义和词性。
     */
    suspend fun translateWordMeaning(
        word: String,
        settings: TranslatorSettings,
    ): Result<String> = runCatching {
        val content = word.trim()
        if (content.isEmpty()) error("没有可翻译的单词")
        val target = targetLanguageName(settings.targetLanguage)
        val safeWord = content.replace("\\", "\\\\").replace("\"", "\\\"")
        val prompt = """
            请把英语单词 "$safeWord" 翻译成$target，并给出它的常用词义和词性。
            只输出词典式短释义，不要解释、不要例句、不要 Markdown，整条结果保持一行。
            格式为“词性缩写. 常用词义”，多个词性之间用“；”分隔；词性缩写使用 n. / v. / adj. / adv. / prep. / pron. / conj. / art. / num. / int. 等标准缩写。
            每个词性只保留最常用的 1~3 个义项。
        """.trimIndent()
        val systemPrompt = settings.customPrompt
            .trim()
            .takeIf { settings.useCustomPrompt && it.isNotEmpty() }
        complete(
            prompt = prompt,
            maxTokens = 768,
            model = settings.model,
            systemPrompt = systemPrompt,
        ).getOrThrow().trim()
    }

    /**
     * 用 B 站免费模型生成一份纯文本 AI 解释。
     * 与 [translateWordMeaning] 不同：输出是段落式学习解释，不追求词典式短格式。
     * 不生成 DiagramSpec，diagram 由调用方决定是否保留。
     */
    suspend fun explainWord(
        word: String,
        meaning: String?,
        settings: TranslatorSettings,
    ): Result<String> = runCatching {
        val safeWord = word.trim()
        if (safeWord.isEmpty()) error("找不到单词")
        val target = targetLanguageName(settings.targetLanguage)
        val systemPrompt = buildExplainSystemPrompt(target, settings)
        val userPrompt = buildExplainUserPrompt(safeWord, meaning, target)
        complete(
            prompt = userPrompt,
            maxTokens = 2048,
            model = settings.model,
            systemPrompt = systemPrompt,
        ).getOrThrow().trim()
    }

    private fun buildExplainSystemPrompt(
        target: String,
        settings: TranslatorSettings,
    ): String = buildString {
        append("你是一个英语学习助手，用")
        append(target)
        append("解释英语单词。\n")
        append("要求：\n")
        append("- 解释核心含义、常见用法和记忆技巧\n")
        append("- 可以提到词根词缀、近义词辨析、常见搭配\n")
        append("- 篇幅适中，重点突出，适合学习记忆\n")
        append("- 直接输出正文，不要 Markdown 标题层级或代码块\n")
        append("- 使用纯文本，不要输出 JSON、HTML 或特殊标记\n")
        val custom = settings.customPrompt.trim()
        if (settings.useCustomPrompt && custom.isNotEmpty()) {
            append("\n用户额外要求：\n")
            append(custom)
        }
    }

    private fun buildExplainUserPrompt(
        word: String,
        meaning: String?,
        target: String,
    ): String = buildString {
        append("请解释英语单词 \"")
        append(word)
        append("\"。")
        if (!meaning.isNullOrBlank()) {
            append("\n英文释义：")
            append(meaning)
        }
        append("\n\n请用")
        append(target)
        append("给出解释。")
    }

    private suspend fun complete(
        prompt: String,
        maxTokens: Int,
        model: String = MODEL,
        systemPrompt: String? = null,
    ): Result<String> = runCatching {
        val messages = buildJsonArray {
            if (!systemPrompt.isNullOrBlank()) {
                add(buildJsonObject {
                    put("role", JsonPrimitive("system"))
                    put("content", JsonPrimitive(systemPrompt))
                })
            }
            add(buildJsonObject {
                put("role", JsonPrimitive("user"))
                put("content", JsonPrimitive(prompt))
            })
        }
        val payload = buildJsonObject {
            put("model", JsonPrimitive(model))
            put("messages", messages)
            put("temperature", JsonPrimitive(0.0))
            put("max_tokens", JsonPrimitive(maxTokens))
            put("stream", JsonPrimitive(false))
            put("chat_template_kwargs", buildJsonObject {
                put("enable_thinking", JsonPrimitive(false))
            })
        }.toString()

        val request = Request.Builder()
            .url(API_URL)
            .header("Content-Type", "application/json")
            .header("User-Agent", "Index-Translate-Client/1.0")
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error(httpErrorMessage(response.code, bodyText))
                }
                val content = runCatching {
                    Json.parseToJsonElement(bodyText)
                        .jsonObject["choices"]
                        ?.jsonArray
                        ?.firstOrNull()
                        ?.jsonObject
                        ?.get("message")
                        ?.jsonObject
                        ?.get("content")
                        ?.jsonPrimitive
                        ?.contentOrNull
                }.getOrNull()
                if (content.isNullOrBlank()) {
                    error("B 站翻译返回了空内容")
                }
                stripThinking(content)
            }
        }
    }

    private fun buildBatchPrompt(sourceJson: String, target: String): String =
        """
        请将以下英语词条翻译成$target，并且严格遵循所有约束要求。

        【源文】
        $sourceJson

        【约束要求】
        1. 【硬性要求】严格保留合法 JSON 语法格式，仅翻译 JSON 的 value 文本
        2. 【注意】只输出 JSON，不要输出任何解释或 Markdown 代码块

        请以相同的 JSON 格式输出翻译结果，key 保持不变，value 为对应译文。只输出 JSON，不要有任何额外说明。
        """.trimIndent()

    private fun buildSinglePrompt(word: String, target: String): String =
        "请将以下英语文本翻译成$target，直接输出翻译结果，不要进行任何解释。\n\n$word"

    private fun parseBatch(content: String, expectedCount: Int): Map<Int, String> {
        val candidate = extractJson(content)
        val root = runCatching { Json.parseToJsonElement(candidate) }.getOrNull() as? JsonObject
            ?: return emptyMap()
        val result = linkedMapOf<Int, String>()
        for (index in 0 until expectedCount) {
            val value = root[index.toString()] as? JsonPrimitive ?: continue
            val translation = value.contentOrNull?.trim().orEmpty()
            if (translation.isNotEmpty()) result[index] = translation
        }
        return result
    }

    private fun extractJson(content: String): String {
        val fenced = FENCE.find(content)?.groupValues?.getOrNull(1)?.trim()
        if (!fenced.isNullOrEmpty()) return fenced
        val text = content.trim()
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }

    private fun stripThinking(content: String): String {
        val withoutClosed = content.substringAfterLast("</think>")
        return withoutClosed.removePrefix("<think>").trim()
    }

    private fun targetLanguageName(raw: String): String {
        val code = raw.trim().lowercase(Locale.ROOT).replace('_', '-')
        return when (code) {
            "", "zh", "zh-hans", "zh-cn", "zh-sg", "zh-hans-cn" -> "简体中文"
            "zh-hant", "zh-tw", "zh-hk", "zh-hant-tw" -> "繁体中文"
            "en", "en-us", "en-gb" -> "英语"
            "ja", "ja-jp" -> "日语"
            "ko", "ko-kr" -> "韩语"
            "fr" -> "法语"
            "de" -> "德语"
            "es" -> "西班牙语"
            "ru" -> "俄语"
            "pt" -> "葡萄牙语"
            "it" -> "意大利语"
            "ar" -> "阿拉伯语"
            "th" -> "泰语"
            "vi" -> "越南语"
            "id" -> "印尼语"
            "ms" -> "马来语"
            "hi" -> "印地语"
            "tr" -> "土耳其语"
            "nl" -> "荷兰语"
            "pl" -> "波兰语"
            "uk" -> "乌克兰语"
            "fa" -> "波斯语"
            "he" -> "希伯来语"
            else -> raw.trim().ifBlank { "简体中文" }
        }
    }

    private fun httpErrorMessage(code: Int, body: String): String {
        val message = runCatching {
            val element = Json.parseToJsonElement(body)
            val error = element.jsonObject["error"]
            when (error) {
                is JsonPrimitive -> error.contentOrNull
                null -> null
                else -> error.jsonObject["message"]?.jsonPrimitive?.contentOrNull
            }
        }.getOrNull()
        return if (message.isNullOrBlank()) {
            "B 站翻译请求失败（HTTP $code）"
        } else {
            "B 站翻译请求失败（HTTP $code）：$message"
        }
    }

    companion object {
        private const val API_URL = "https://index-translate.bilibili.com/v1/chat/completions"
        private const val MODEL = "Index-Translate-35B-A3B"
        private const val CHUNK_SIZE = 25
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val FENCE = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

        /** 可选模型列表，UI 层可直接引用。 */
        val AVAILABLE_MODELS: List<Pair<String, String>> = listOf(
            "Index-Translate-35B-A3B" to "35B（旗舰）",
            "Index-Translate-9B" to "9B（均衡）",
            "Index-Translate-2B" to "2B（轻量）",
        )
    }
}
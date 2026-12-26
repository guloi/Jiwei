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
                maxTokens = BATCH_MAX_TOKENS,
                model = settings.model,
                temperature = 0.1,
                frequencyPenalty = 0.2,
                presencePenalty = 0.1,
            ).getOrThrow()
            val batch = parseBatch(batchContent, chunk.size)

            batch.forEach { (index, translation) ->
                output[chunk[index]] = translation
            }

            chunk.filter { it !in output }.forEach { word ->
                val translated = complete(
                    prompt = buildSinglePrompt(word, target),
                    maxTokens = SINGLE_MAX_TOKENS,
                    model = settings.model,
                    temperature = 0.1,
                    frequencyPenalty = 0.2,
                    presencePenalty = 0.1,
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

    suspend fun translateText(
        text: String,
        settings: TranslatorSettings,
    ): Result<String> = runCatching {
        val content = text.trim()
        if (content.isEmpty()) error("没有可翻译的内容")
        val target = targetLanguageName(settings.targetLanguage)
        complete(
            prompt = buildSinglePrompt(content, target),
            maxTokens = SINGLE_MAX_TOKENS,
            model = settings.model,
            temperature = 0.1,
            frequencyPenalty = 0.2,
            presencePenalty = 0.1,
        ).getOrThrow().trim()
    }

    suspend fun translateWordMeaning(
        word: String,
        settings: TranslatorSettings,
        onDelta: (String) -> Unit = {},
    ): Result<String> = runCatching {
        val content = word.trim()
        if (content.isEmpty()) error("没有可翻译的单词")
        val target = targetLanguageName(settings.targetLanguage)
        val safeWord = content.replace("\\", "\\\\").replace("\"", "\\\"")
        val custom = settings.customPrompt.trim()
        val useCustom = settings.useCustomPrompt && custom.isNotEmpty()

        val prompt = if (useCustom) {
            """
            请处理英语单词 "$safeWord"（目标语言：$target）。

            【用户自定义要求（最高优先级，必须严格遵守）】
            $custom

            【补充说明】
            - 如果用户要求与“词典式短释义”冲突，以用户要求为准
            - 只输出结果本身，不要解释你如何理解要求
            - 不要输出 Markdown 代码块或额外说明
            """.trimIndent()
        } else {
            """
            请为英语单词 "$safeWord" 生成极简词典释义（$target）。
            要求：
            1. 只输出一行，格式如：v. 跑；运行；管理 或 n. 跑步；奔跑
            2. 只保留最常用的 1~2 个词性，每个词性最多 2 个义项，整条不超过 25 个汉字
            3. 不要输出生僻义项，不要枚举“（价格）…”这类特定语境用法
            4. 不要解释、不要例句、不要 Markdown、不要结尾标点
            """.trimIndent()
        }

        completeStream(
            prompt = prompt,
            maxTokens = if (useCustom) CUSTOM_GEN_MAX_TOKENS else MEANING_WORD_MAX_TOKENS,
            model = settings.model,
            temperature = 0.25,
            frequencyPenalty = 0.45,
            presencePenalty = 0.3,
            stop = if (useCustom) null else listOf("\n"),
            maxChars = if (useCustom) null else MEANING_STREAM_MAX_CHARS,
            onDelta = onDelta,
        ).getOrThrow().let { raw ->
            if (useCustom) raw.trim() else sanitizeMeaningWord(raw)
        }
    }

    suspend fun generateMeaning(
        word: String,
        existingMeaning: String?,
        settings: TranslatorSettings,
        onDelta: (String) -> Unit = {},
    ): Result<String> = runCatching {
        val safeWord = word.trim()
        if (safeWord.isEmpty()) error("找不到单词")
        val target = targetLanguageName(settings.targetLanguage)
        val custom = settings.meaningPrompt.trim()
        val useCustom = settings.useMeaningPrompt && custom.isNotEmpty()

        val prompt = if (useCustom) {
            buildString {
                append("请为英语单词 \"")
                append(safeWord)
                append("\" 生成释义（")
                append(target)
                append("）。\n")
                if (!existingMeaning.isNullOrBlank()) {
                    append("已有释义供参考：")
                    append(existingMeaning)
                    append("\n")
                }
                append("\n【用户自定义要求（最高优先级，必须严格遵守）】\n")
                append(custom)
                append("\n\n【补充说明】\n")
                append("- 只输出释义文本，不要解释你如何理解要求\n")
                append("- 不要输出 Markdown 代码块或额外说明\n")
                append("- 如果与默认格式冲突，以用户要求为准\n")
            }
        } else {
            buildString {
                append("请为英语单词 \"")
                append(safeWord)
                append("\" 生成简明释义（")
                append(target)
                append("）。\n")
                if (!existingMeaning.isNullOrBlank()) {
                    append("已有释义供参考：")
                    append(existingMeaning)
                    append("\n")
                }
                append("要求：\n")
                append("- 简洁明了，突出核心意思\n")
                append("- 可包含词性和简短说明，控制在 60 字以内\n")
                append("- 只输出释义文本，不要 Markdown、不要代码块、不要额外说明\n")
            }
        }

        completeStream(
            prompt = prompt,
            maxTokens = if (useCustom) CUSTOM_GEN_MAX_TOKENS else MEANING_GEN_MAX_TOKENS,
            model = settings.model,
            temperature = 0.3,
            frequencyPenalty = 0.3,
            presencePenalty = 0.2,
            onDelta = onDelta,
        ).getOrThrow().trim()
    }

    suspend fun generateNote(
        word: String,
        meaning: String?,
        settings: TranslatorSettings,
        onDelta: (String) -> Unit = {},
    ): Result<String> = runCatching {
        val safeWord = word.trim()
        if (safeWord.isEmpty()) error("找不到单词")
        val target = targetLanguageName(settings.targetLanguage)
        val custom = settings.notePrompt.trim()
        val useCustom = settings.useNotePrompt && custom.isNotEmpty()

        val prompt = if (useCustom) {
            buildString {
                append("请为英语单词 \"")
                append(safeWord)
                append("\" 生成学习笔记（")
                append(target)
                append("）。\n")
                if (!meaning.isNullOrBlank()) {
                    append("词义参考：")
                    append(meaning)
                    append("\n")
                }
                append("\n【用户自定义要求（最高优先级，必须严格遵守）】\n")
                append(custom)
                append("\n\n【补充说明】\n")
                append("- 只输出笔记文本，不要解释你如何理解要求\n")
                append("- 不要输出 Markdown 代码块或额外说明\n")
                append("- 如果与默认格式冲突，以用户要求为准\n")
            }
        } else {
            buildString {
                append("请为英语单词 \"")
                append(safeWord)
                append("\" 生成学习笔记（")
                append(target)
                append("）。\n")
                if (!meaning.isNullOrBlank()) {
                    append("词义参考：")
                    append(meaning)
                    append("\n")
                }
                append("要求：\n")
                append("- 包含常见搭配、易混词辨析、记忆技巧等对学习有帮助的内容\n")
                append("- 简洁实用，控制在 100 字以内\n")
                append("- 只输出笔记文本，不要 Markdown、不要代码块、不要额外说明\n")
            }
        }

        completeStream(
            prompt = prompt,
            maxTokens = if (useCustom) CUSTOM_GEN_MAX_TOKENS else NOTE_GEN_MAX_TOKENS,
            model = settings.model,
            temperature = 0.4,
            frequencyPenalty = 0.3,
            presencePenalty = 0.2,
            onDelta = onDelta,
        ).getOrThrow().trim()
    }

    /**
     * 生成语法笔记 grammarNote。使用 translator.grammarPrompt / useGrammarPrompt。
     */
    suspend fun generateGrammarNote(
        word: String,
        meaning: String?,
        note: String?,
        settings: TranslatorSettings,
        onDelta: (String) -> Unit = {},
    ): Result<String> = runCatching {
        val safeWord = word.trim()
        if (safeWord.isEmpty()) error("找不到单词")
        val target = targetLanguageName(settings.targetLanguage)
        val custom = settings.grammarPrompt.trim()
        val useCustom = settings.useGrammarPrompt && custom.isNotEmpty()

        val prompt = if (useCustom) {
            buildString {
                append("请为英语单词 \"")
                append(safeWord)
                append("\" 生成语法笔记（")
                append(target)
                append("）。\n")
                if (!meaning.isNullOrBlank()) {
                    append("词义参考：")
                    append(meaning)
                    append("\n")
                }
                if (!note.isNullOrBlank()) {
                    append("已有学习笔记：")
                    append(note)
                    append("\n")
                }
                append("\n【用户自定义要求（最高优先级，必须严格遵守）】\n")
                append(custom)
                append("\n\n【补充说明】\n")
                append("- 只输出语法笔记文本，不要解释你如何理解要求\n")
                append("- 不要输出 Markdown 代码块或额外说明\n")
                append("- 如果与默认格式冲突，以用户要求为准\n")
            }
        } else {
            buildString {
                append("请为英语单词 \"")
                append(safeWord)
                append("\" 生成语法笔记（")
                append(target)
                append("）。\n")
                if (!meaning.isNullOrBlank()) {
                    append("词义参考：")
                    append(meaning)
                    append("\n")
                }
                if (!note.isNullOrBlank()) {
                    append("已有学习笔记：")
                    append(note)
                    append("\n")
                }
                append("要求：\n")
                append("- 说明词性、常见句法功能（如作主语/宾语/定语等）\n")
                append("- 列出常见固定搭配、句型、时态或语态用法\n")
                append("- 指出常见易错点或与近义词的用法区别\n")
                append("- 简洁实用，分条或分段说明，控制在 150 字以内\n")
                append("- 只输出语法笔记正文，不要 Markdown 标题符号、不要代码块、不要额外说明\n")
            }
        }

        completeStream(
            prompt = prompt,
            maxTokens = if (useCustom) CUSTOM_GRAMMAR_MAX_TOKENS else GRAMMAR_GEN_MAX_TOKENS,
            model = settings.model,
            temperature = 0.35,
            frequencyPenalty = 0.3,
            presencePenalty = 0.2,
            onDelta = onDelta,
        ).getOrThrow().trim()
    }

    suspend fun explainWord(
        word: String,
        meaning: String?,
        note: String? = null,
        settings: TranslatorSettings,
        onDelta: (String) -> Unit = {},
    ): Result<String> = runCatching {
        val safeWord = word.trim()
        if (safeWord.isEmpty()) error("找不到单词")
        val target = targetLanguageName(settings.targetLanguage)
        val custom = settings.explainPrompt.trim()
        val useCustom = settings.useExplainPrompt && custom.isNotEmpty()
        val userPrompt = buildString {
            append("请解释英语单词 \"")
            append(safeWord)
            append("\"。")
            if (!meaning.isNullOrBlank()) {
                append("\n英文释义：")
                append(meaning)
            }
            if (!note.isNullOrBlank()) {
                append("\n已有笔记：")
                append(note)
            }
            append("\n\n请用")
            append(target)
            append("给出解释。")
            append("\n要求：\n")
            append("- 解释核心含义、常见用法和记忆技巧\n")
            append("- 可以提到词根词缀、近义词辨析、常见搭配\n")
            append("- 篇幅适中，重点突出，适合学习记忆\n")
            append("- 直接输出正文，不要 Markdown 标题层级或代码块\n")
            append("- 使用纯文本，不要输出 JSON、HTML 或特殊标记\n")
            if (useCustom) {
                append("\n【用户自定义要求（最高优先级，必须严格遵守）】\n")
                append(custom)
            }
        }
        completeStream(
            prompt = userPrompt,
            maxTokens = EXPLAIN_MAX_TOKENS,
            model = settings.model,
            temperature = 0.35,
            frequencyPenalty = 0.3,
            presencePenalty = 0.2,
            onDelta = onDelta,
        ).getOrThrow().trim()
    }

    private suspend fun complete(
        prompt: String,
        maxTokens: Int,
        model: String = MODEL,
        temperature: Double = 0.1,
        frequencyPenalty: Double = 0.2,
        presencePenalty: Double = 0.1,
    ): Result<String> = runCatching {
        val payload = buildPayload(
            prompt = prompt,
            maxTokens = maxTokens,
            model = model,
            temperature = temperature,
            frequencyPenalty = frequencyPenalty,
            presencePenalty = presencePenalty,
            stream = false,
            stop = null,
        )
        val request = buildRequest(payload)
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

    private suspend fun completeStream(
        prompt: String,
        maxTokens: Int,
        model: String = MODEL,
        temperature: Double = 0.3,
        frequencyPenalty: Double = 0.3,
        presencePenalty: Double = 0.2,
        stop: List<String>? = null,
        maxChars: Int? = null,
        onDelta: (String) -> Unit = {},
    ): Result<String> = runCatching {
        val payload = buildPayload(
            prompt = prompt,
            maxTokens = maxTokens,
            model = model,
            temperature = temperature,
            frequencyPenalty = frequencyPenalty,
            presencePenalty = presencePenalty,
            stream = true,
            stop = stop,
        )
        val request = buildRequest(payload)
        withContext(Dispatchers.IO) {
            val call = client.newCall(request)
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    val bodyText = response.body?.string().orEmpty()
                    error(httpErrorMessage(response.code, bodyText))
                }
                val source = response.body?.source() ?: error("B 站翻译返回了空响应")
                val result = StringBuilder()
                while (true) {
                    val line = source.readUtf8Line() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data.isEmpty()) continue
                    if (data == "[DONE]") break
                    val delta = extractDelta(data) ?: continue
                    if (delta.isEmpty()) continue

                    result.append(delta)

                    if (maxChars != null) {
                        val current = result.toString()
                        if (current.length >= maxChars || hasObviousLoop(current)) {
                            call.cancel()
                            break
                        }
                    }
                    onDelta(delta)
                }
                if (result.isEmpty()) error("B 站翻译返回了空内容")
                result.toString().trim()
            }
        }
    }

    private fun extractDelta(payload: String): String? = runCatching {
        Json.parseToJsonElement(payload)
            .jsonObject["choices"]
            ?.jsonArray
            ?.firstOrNull()
            ?.jsonObject
            ?.get("delta")
            ?.jsonObject
            ?.get("content")
            ?.jsonPrimitive
            ?.contentOrNull
    }.getOrNull()

    private fun buildPayload(
        prompt: String,
        maxTokens: Int,
        model: String,
        temperature: Double,
        frequencyPenalty: Double,
        presencePenalty: Double,
        stream: Boolean,
        stop: List<String>?,
    ): String {
        val messages = buildJsonArray {
            add(buildJsonObject {
                put("role", JsonPrimitive("user"))
                put("content", JsonPrimitive(prompt))
            })
        }
        return buildJsonObject {
            put("model", JsonPrimitive(model))
            put("messages", messages)
            put("temperature", JsonPrimitive(temperature))
            put("frequency_penalty", JsonPrimitive(frequencyPenalty))
            put("presence_penalty", JsonPrimitive(presencePenalty))
            put("max_tokens", JsonPrimitive(maxTokens))
            put("stream", JsonPrimitive(stream))
            if (!stop.isNullOrEmpty()) {
                put("stop", buildJsonArray {
                    stop.forEach { add(JsonPrimitive(it)) }
                })
            }
            put("chat_template_kwargs", buildJsonObject {
                put("enable_thinking", JsonPrimitive(false))
            })
        }.toString()
    }

    private fun buildRequest(payload: String): Request = Request.Builder()
        .url(API_URL)
        .header("Content-Type", "application/json")
        .header("Accept", "text/event-stream")
        .header("User-Agent", "Index-Translate-Client/1.0")
        .post(payload.toRequestBody(JSON_MEDIA_TYPE))
        .build()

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
        private const val CHUNK_SIZE = 10

        private const val MEANING_WORD_MAX_TOKENS = 96
        private const val MEANING_GEN_MAX_TOKENS = 256
        private const val NOTE_GEN_MAX_TOKENS = 384
        private const val GRAMMAR_GEN_MAX_TOKENS = 512
        private const val CUSTOM_GEN_MAX_TOKENS = 512
        private const val CUSTOM_GRAMMAR_MAX_TOKENS = 1024
        private const val SINGLE_MAX_TOKENS = 512
        private const val EXPLAIN_MAX_TOKENS = 1024
        private const val BATCH_MAX_TOKENS = 1024
        private const val MEANING_STREAM_MAX_CHARS = 56

        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val FENCE = Regex("```(?:json)?\\s*([\\s\\S]*?)```", RegexOption.IGNORE_CASE)

        fun sanitizeMeaningWord(raw: String, maxChars: Int = 48): String {
            var text = raw.trim().replace(Regex("\\s*\\n+\\s*"), " ").trim()
            if (text.isEmpty()) return ""

            val bracketPrefix = Regex("（[^）]{1,6}）|\\([^)]{1,6}\\)")
            val prefixMatches = bracketPrefix.findAll(text).toList()
            if (prefixMatches.size >= 3) {
                val secondStart = prefixMatches[1].range.first
                text = text.substring(0, secondStart).trimEnd('；', ';', '，', ' ')
            }

            val loopIndex = findRepetitionIndex(text)
            if (loopIndex >= 0) {
                text = text.substring(0, loopIndex).trimEnd('；', ';', '，', ' ')
            }

            val parts = text.split('；', ';')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(5)
            var joined = parts.joinToString("；")

            if (joined.length > maxChars) {
                joined = joined.take(maxChars)
                val lastSep = maxOf(joined.lastIndexOf('；'), joined.lastIndexOf(';'))
                if (lastSep > 6) joined = joined.substring(0, lastSep)
                joined = joined.trimEnd('；', ';', '，', ' ')
            }

            val openFull = joined.count { it == '（' }
            val closeFull = joined.count { it == '）' }
            if (openFull > closeFull) {
                val idx = joined.lastIndexOf('（')
                if (idx > 0) joined = joined.substring(0, idx).trimEnd('；', ';', ' ', '，')
            }
            val openHalf = joined.count { it == '(' }
            val closeHalf = joined.count { it == ')' }
            if (openHalf > closeHalf) {
                val idx = joined.lastIndexOf('(')
                if (idx > 0) joined = joined.substring(0, idx).trimEnd('；', ';', ' ', '，')
            }
            return joined.trim()
        }

        private fun hasObviousLoop(text: String): Boolean {
            if (findRepetitionIndex(text) >= 0) return true
            val bracketPrefix = Regex("（[^）]{1,6}）|\\([^)]{1,6}\\)")
            return bracketPrefix.findAll(text).count() >= 3
        }

        private fun findRepetitionIndex(text: String): Int {
            val n = text.length
            val maxLen = minOf(12, n / 3)
            if (maxLen < 2) return -1
            for (len in 2..maxLen) {
                var i = 0
                while (i + len * 3 <= n) {
                    val seg = text.substring(i, i + len)
                    if (seg.isNotBlank() &&
                        text.startsWith(seg, i + len) &&
                        text.startsWith(seg, i + 2 * len)
                    ) {
                        return i
                    }
                    i++
                }
            }
            return -1
        }

        val AVAILABLE_MODELS: List<Pair<String, String>> = listOf(
            "Index-Translate-35B-A3B" to "35B（旗舰）",
            "Index-Translate-9B" to "9B（均衡）",
            "Index-Translate-2B" to "2B（轻量）",
        )
    }
}
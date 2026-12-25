package com.kus.jiwei.network

import com.kus.jiwei.data.fileJson
import com.kus.jiwei.model.AiSettings
import com.kus.jiwei.model.DiagramSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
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

data class AiExplanationResult(
    val text: String,
    val diagram: DiagramSpec?,
)

/**
 * OpenAI 兼容的 chat/completions 客户端。
 * Base URL 填到 /v1 为止即可，也允许直接填到 /chat/completions。
 */
class AiClient(private val client: OkHttpClient) {

    suspend fun explain(
        word: String,
        meaning: String?,
        settings: AiSettings,
    ): Result<AiExplanationResult> = runCatching {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isBlank()) {
            error("还没有填写 AI API Key，请到设置里填写")
        }

        val base = settings.baseUrl.trim().trimEnd('/')
        if (base.isBlank()) error("AI Base URL 不能为空")
        if (!base.startsWith("https://") && !base.startsWith("http://")) {
            error("AI Base URL 需以 https:// 或 http:// 开头")
        }
        val endpoint = if (base.endsWith("/chat/completions", ignoreCase = true)) {
            base
        } else {
            "$base/chat/completions"
        }

        val model = settings.model.trim()
        if (model.isBlank()) error("AI 模型不能为空")

        val prompt = AiPrompts.systemPrompt(settings)
        val userContent = AiPrompts.userPrompt(word, meaning)

        val payload = buildJsonObject {
            put("model", JsonPrimitive(model))
            put("stream", JsonPrimitive(false))
            put("messages", buildJsonArray {
                add(buildJsonObject {
                    put("role", JsonPrimitive("system"))
                    put("content", JsonPrimitive(prompt))
                })
                add(buildJsonObject {
                    put("role", JsonPrimitive("user"))
                    put("content", JsonPrimitive(userContent))
                })
            })
        }.toString()

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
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
                    error("AI 返回了空内容，请检查模型和 Base URL")
                }
                parseExplanation(content)
            }
        }
    }

    private fun parseExplanation(content: String): AiExplanationResult {
        val match = DIAGRAM_BLOCK.find(content)
        val diagram = match?.let { result ->
            val json = result.groupValues.getOrNull(1).orEmpty().trim()
            runCatching {
                fileJson.decodeFromString(DiagramSpec.serializer(), json)
            }.getOrNull()
        }
        val text = content.replace(DIAGRAM_BLOCK, "").trim()
        return AiExplanationResult(text = text, diagram = diagram)
    }

    private fun httpErrorMessage(code: Int, body: String): String {
        val message = runCatching {
            Json.parseToJsonElement(body)
                .jsonObject["error"]
                ?.jsonObject
                ?.get("message")
                ?.jsonPrimitive
                ?.contentOrNull
        }.getOrNull()
        return if (message.isNullOrBlank()) {
            "AI 请求失败（HTTP $code）"
        } else {
            "AI 请求失败（HTTP $code）：$message"
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val DIAGRAM_BLOCK = Regex(
            """```jiwei-diagram[ \t]*\r?\n([\s\S]*?)```""",
            RegexOption.IGNORE_CASE,
        )
    }
}

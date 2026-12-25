package com.kus.jiwei.network

import com.kus.jiwei.model.TranslatorSettings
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
import java.net.URLEncoder

/**
 * 微软 Translator Text API v3。
 * 词条释义缺省时一次批量补全，最多 50 条一个请求。
 */
class MicrosoftTranslator(private val client: OkHttpClient) {

    suspend fun translate(
        words: List<String>,
        settings: TranslatorSettings,
        fromLanguage: String? = null,
    ): Result<Map<String, String>> = runCatching {
        if (settings.apiKey.isBlank()) {
            error("还没有填写微软翻译 Key，请到设置里填写")
        }

        val target = settings.targetLanguage.trim().ifBlank { "zh-Hans" }
        val uniqueWords = words.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val output = linkedMapOf<String, String>()

        uniqueWords.chunked(50).forEach { chunk ->
            val url = buildString {
                append("https://api.cognitive.microsofttranslator.com/translate?api-version=3.0")
                if (!fromLanguage.isNullOrBlank()) {
                    append("&from=").append(URLEncoder.encode(fromLanguage, Charsets.UTF_8.name()))
                }
                append("&to=").append(URLEncoder.encode(target, Charsets.UTF_8.name()))
            }

            val requestBody = buildJsonArray {
                chunk.forEach { word ->
                    add(buildJsonObject {
                        put("Text", JsonPrimitive(word))
                    })
                }
            }.toString()

            val request = Request.Builder()
                .url(url)
                .header("Ocp-Apim-Subscription-Key", settings.apiKey)
                .apply {
                    if (settings.region.isNotBlank()) {
                        header("Ocp-Apim-Subscription-Region", settings.region.trim())
                    }
                }
                .post(requestBody.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            withContext(Dispatchers.IO) {
                client.newCall(request).execute().use { response ->
                    val bodyText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        error(httpErrorMessage(response.code, bodyText))
                    }

                    val array = Json.parseToJsonElement(bodyText).jsonArray
                    chunk.forEachIndexed { index, word ->
                        val item = array.getOrNull(index)?.jsonObject
                        val translation = item?.get("translations")
                            ?.jsonArray
                            ?.firstOrNull()
                            ?.jsonObject
                            ?.get("text")
                            ?.jsonPrimitive
                            ?.contentOrNull
                        if (!translation.isNullOrBlank()) {
                            output[word] = translation
                        }
                    }
                }
            }
        }
        output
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
            "微软翻译请求失败（HTTP $code）"
        } else {
            "微软翻译请求失败（HTTP $code）：$message"
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}

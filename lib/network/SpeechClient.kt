package com.kus.jiwei.network

import android.text.TextUtils
import com.kus.jiwei.model.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 微软 Azure AI Speech 的 REST TTS。
 * Key/区域优先取「朗读」配置，留空时复用微软翻译的配置；
 * 两者在 Azure 里通常是不同资源，所以设置页分别提供输入。
 */
class SpeechClient(private val client: OkHttpClient) {

    suspend fun synthesize(
        text: String,
        type: String,
        settings: AppSettings,
    ): Result<ByteArray> = runCatching {
        val content = text.trim()
        if (content.isEmpty()) error("没有可朗读的内容")

        val speech = settings.speech
        val key = speech.apiKey.trim().ifBlank { settings.translator.apiKey.trim() }
        if (key.isBlank()) {
            error("还没有填写微软语音 Key（或微软翻译 Key），请到设置里填写")
        }
        val region = speech.region.trim().ifBlank { settings.translator.region.trim() }
        if (region.isBlank()) {
            error("还没有填写微软语音区域（或微软翻译区域），请到设置里填写")
        }
        if (!region.matches(REGION_PATTERN)) error("微软语音区域格式不正确")

        val defaultVoice = if (type.equals("english", ignoreCase = true)) {
            DEFAULT_ENGLISH_VOICE
        } else {
            DEFAULT_OTHER_VOICE
        }
        val voice = speech.voice.trim().ifBlank { defaultVoice }
        if (!voice.matches(VOICE_PATTERN)) {
            error("音色名称格式不正确，例如 en-US-JennyNeural")
        }

        val language = voice.split('-').let { parts ->
            if (parts.size >= 2 && parts[0].length in 2..3 && parts[1].isNotEmpty()) {
                "${parts[0]}-${parts[1]}"
            } else if (type.equals("english", ignoreCase = true)) {
                "en-US"
            } else {
                "zh-CN"
            }
        }

        val ssml = buildString {
            append("<speak version=\"1.0\" ")
            append("xmlns=\"http://www.w3.org/2001/10/synthesis\" xml:lang=\"")
            append(language)
            append("\"><voice name=\"")
            append(voice)
            append("\">")
            append(TextUtils.htmlEncode(content))
            append("</voice></speak>")
        }

        val request = Request.Builder()
            .url("https://$region.tts.speech.microsoft.com/cognitiveservices/v1")
            .header("Ocp-Apim-Subscription-Key", key)
            .header("X-Microsoft-OutputFormat", "audio-24khz-48kbitrate-mono-mp3")
            .header("User-Agent", "Jiwei")
            .post(ssml.toRequestBody(SSML_MEDIA_TYPE))
            .build()

        withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error(
                        httpErrorMessage(
                            response.code,
                            response.body?.string().orEmpty(),
                        ),
                    )
                }
                val audio = response.body?.bytes() ?: ByteArray(0)
                if (audio.isEmpty()) error("微软语音返回了空音频")
                audio
            }
        }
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
            "微软语音请求失败（HTTP $code）"
        } else {
            "微软语音请求失败（HTTP $code）：$message"
        }
    }

    private companion object {
        val SSML_MEDIA_TYPE = "application/ssml+xml".toMediaType()
        val REGION_PATTERN = Regex("[A-Za-z0-9-]+")
        val VOICE_PATTERN = Regex("[A-Za-z0-9-]+")
        const val DEFAULT_ENGLISH_VOICE = "en-US-JennyNeural"
        const val DEFAULT_OTHER_VOICE = "zh-CN-XiaoxiaoNeural"
    }
}

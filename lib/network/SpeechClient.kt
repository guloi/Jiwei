package com.kus.jiwei.network

import com.edgetts.EdgeTts
import com.edgetts.EdgeTtsException
import com.kus.jiwei.model.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/**
 * 基于 Edge TTS 的语音合成客户端。
 *
 * 保留了原有的构造函数（接收 OkHttpClient）与 synthesize 方法签名，
 * 调用方无需修改。内部改用 EdgeTts.synthesize() 在内存中直接合成 MP3 ByteArray，
 * 交由 SpeechPlayer 播放。
 */
class SpeechClient @Suppress("UNUSED_PARAMETER") constructor(
    private val client: OkHttpClient,
) {

    suspend fun synthesize(
        text: String,
        settings: AppSettings,
    ): Result<ByteArray> = runCatching {
        val content = text.trim()
        if (content.isEmpty()) error("没有可朗读的内容")

        val speech = settings.speech
        val voice = speech.voice.trim().ifBlank { DEFAULT_VOICE }

        try {
            withContext(Dispatchers.IO) {
                EdgeTts.synthesize(content) {
                    this.voice = voice
                    // 如需从 settings 中读取语速/音调/音量，可在此处继续配置：
                    // rate = "+0%"
                    // pitch = "+0Hz"
                    // volume = "+0%"
                }.audioBytes
            }
        } catch (e: EdgeTtsException) {
            when (e) {
                is EdgeTtsException.NetworkException ->
                    error("网络连接失败，无法合成语音，请检查网络后重试")

                is EdgeTtsException.AuthTokenException ->
                    error("语音服务鉴权失败，请稍后重试")

                is EdgeTtsException.NoAudioReceivedException ->
                    error("未收到有效音频，请检查朗读文本或音色名称")

                is EdgeTtsException.ProtocolException ->
                    error("语音服务协议异常，请稍后重试")

                else ->
                    error("语音合成失败：${e.message ?: "未知错误"}")
            }
        }
    }

    private companion object {
        const val DEFAULT_VOICE = "zh-CN-XiaoxiaoNeural"
    }
}
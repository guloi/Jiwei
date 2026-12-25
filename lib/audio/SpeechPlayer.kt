package com.kus.jiwei.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 只负责播放 TTS 返回的音频。
 * 把音频写到 cache 临时文件，用系统 MediaPlayer 播放，播完/出错/停止时释放并删除。
 */
class SpeechPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var player: MediaPlayer? = null
    private var currentFile: File? = null

    suspend fun play(audio: ByteArray): Result<Unit> = runCatching {
        if (audio.isEmpty()) error("没有可播放的音频")

        val file = withContext(Dispatchers.IO) {
            File.createTempFile("jiwei-tts-", ".mp3", appContext.cacheDir).apply {
                writeBytes(audio)
            }
        }
        try {
            withContext(Dispatchers.Main.immediate) {
                releaseInternal()
                currentFile = file
                val mediaPlayer = MediaPlayer()
                player = mediaPlayer
                mediaPlayer.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                mediaPlayer.setDataSource(file.absolutePath)
                mediaPlayer.setOnCompletionListener { releaseInternal() }
                mediaPlayer.setOnErrorListener { _, _, _ ->
                    releaseInternal()
                    true
                }
                mediaPlayer.setOnPreparedListener { it.start() }
                mediaPlayer.prepareAsync()
            }
        } catch (throwable: Throwable) {
            releaseInternal()
            file.delete()
            throw throwable
        }
    }

    /** 页面销毁时停止播放并清理临时文件。 */
    fun stop() {
        releaseInternal()
    }

    private fun releaseInternal() {
        val current = player
        player = null
        runCatching { current?.release() }
        val file = currentFile
        currentFile = null
        runCatching { file?.delete() }
    }
}

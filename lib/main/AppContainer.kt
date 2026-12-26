package com.kus.jiwei.main

import android.content.Context
import com.kus.jiwei.audio.SpeechPlayer
import com.kus.jiwei.data.AiBalanceRepository
import com.kus.jiwei.data.BookmarkRepository
import com.kus.jiwei.data.JsonStore
import com.kus.jiwei.data.ProgressRepository
import com.kus.jiwei.data.SettingsRepository
import com.kus.jiwei.data.SubjectRepository
import com.kus.jiwei.network.AiClient
import com.kus.jiwei.network.AiBalanceClient
import com.kus.jiwei.network.BilibiliTranslator
import com.kus.jiwei.network.SpeechClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** 手写依赖容器，避免为一个本地小应用引入额外 DI 框架。 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val jsonStore = JsonStore(appContext)
    val settingsRepository = SettingsRepository(jsonStore, appScope)
    val progressRepository = ProgressRepository(jsonStore, appScope)
    val bookmarkRepository = BookmarkRepository(jsonStore, appScope)

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    val translator = BilibiliTranslator(httpClient)
    val aiClient = AiClient(httpClient)
    val aiBalanceRepository = AiBalanceRepository(AiBalanceClient(httpClient), appScope)
    val speechClient = SpeechClient(httpClient)
    val subjectRepository = SubjectRepository(
        store = jsonStore,
        scope = appScope,
        settingsRepository = settingsRepository,
        translator = translator,
    )

    val contentResolver = appContext.contentResolver

    fun newSpeechPlayer(): SpeechPlayer = SpeechPlayer(appContext)
}

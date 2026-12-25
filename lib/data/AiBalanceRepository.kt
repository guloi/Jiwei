package com.kus.jiwei.data

import com.kus.jiwei.model.AiSettings
import com.kus.jiwei.network.AiBalanceClient
import com.kus.jiwei.network.AiBalanceFetch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AiBalanceState {
    data object Idle : AiBalanceState
    data object Loading : AiBalanceState
    data class Available(val display: String) : AiBalanceState
    data object Unsupported : AiBalanceState
    data class Error(val message: String) : AiBalanceState
}

/** 应用内共享 AI 余额结果，避免每次打开单词页都请求一次。 */
class AiBalanceRepository(
    private val client: AiBalanceClient,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<AiBalanceState>(AiBalanceState.Idle)
    val state: StateFlow<AiBalanceState> = _state.asStateFlow()

    private var lastSignature: String? = null
    private var lastFetchedAt = 0L
    private var job: Job? = null

    fun refresh(settings: AiSettings, force: Boolean = false) {
        if (job?.isActive == true) return
        val signature = "${settings.baseUrl.trim()}|${settings.apiKey.trim()}"
        val now = System.currentTimeMillis()
        if (!force && signature == lastSignature && now - lastFetchedAt < CACHE_MS) return
        lastSignature = signature
        job = scope.launch {
            _state.value = AiBalanceState.Loading
            client.fetch(settings)
                .onSuccess { result ->
                    _state.value = when (result) {
                        is AiBalanceFetch.Available -> AiBalanceState.Available(result.display)
                        AiBalanceFetch.Unsupported -> AiBalanceState.Unsupported
                    }
                }
                .onFailure { throwable ->
                    _state.value = AiBalanceState.Error(
                        throwable.message?.takeIf { it.isNotBlank() } ?: "余额查询失败",
                    )
                }
            lastFetchedAt = System.currentTimeMillis()
        }
    }

    private companion object {
        const val CACHE_MS = 60_000L
    }
}

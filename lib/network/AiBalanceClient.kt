package com.kus.jiwei.network

import com.kus.jiwei.model.AiSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale

sealed interface AiBalanceFetch {
    data class Available(val display: String) : AiBalanceFetch
    data object Unsupported : AiBalanceFetch
}

/**
 * AI 余额查询。目前识别 DeepSeek 与 OpenRouter；
 * 其他 OpenAI 兼容服务没有统一的余额接口，会返回 Unsupported。
 */
class AiBalanceClient(private val client: OkHttpClient) {

    suspend fun fetch(settings: AiSettings): Result<AiBalanceFetch> = runCatching {
        val key = settings.apiKey.trim()
        if (key.isBlank()) error("还没有填写 AI API Key")
        val base = settings.baseUrl.trim().toHttpUrlOrNull()
            ?: return@runCatching AiBalanceFetch.Unsupported
        val host = base.host.lowercase()
        when {
            host == "deepseek.com" || host.endsWith(".deepseek.com") ->
                fetchDeepSeek(base.scheme, base.host, base.port, key)

            host == "openrouter.ai" || host.endsWith(".openrouter.ai") ->
                fetchOpenRouter(base.scheme, base.host, base.port, key)

            else -> AiBalanceFetch.Unsupported
        }
    }

    private suspend fun fetchDeepSeek(
        scheme: String,
        host: String,
        port: Int,
        key: String,
    ): AiBalanceFetch {
        val url = okhttp3.HttpUrl.Builder()
            .scheme(scheme)
            .host(host)
            .port(port)
            .encodedPath("/user/balance")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $key")
            .header("Accept", "application/json")
            .get()
            .build()
        return withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error(httpErrorMessage("DeepSeek", response.code, body))
                }
                val root = Json.parseToJsonElement(body).jsonObject
                val info = root["balance_infos"]
                    ?.jsonArray
                    ?.firstOrNull()
                    ?.jsonObject
                    ?: error("DeepSeek 没有返回余额信息")
                val amount = info["total_balance"]?.jsonPrimitive?.contentOrNull
                    ?: error("DeepSeek 没有返回余额数值")
                val currency = info["currency"]?.jsonPrimitive?.contentOrNull.orEmpty()
                AiBalanceFetch.Available(formatCurrency(amount, currency))
            }
        }
    }

    private suspend fun fetchOpenRouter(
        scheme: String,
        host: String,
        port: Int,
        key: String,
    ): AiBalanceFetch {
        val url = okhttp3.HttpUrl.Builder()
            .scheme(scheme)
            .host(host)
            .port(port)
            .encodedPath("/api/v1/credits")
            .build()
        val request = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $key")
            .header("Accept", "application/json")
            .get()
            .build()
        return withContext(Dispatchers.IO) {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    error(httpErrorMessage("OpenRouter", response.code, body))
                }
                val data = Json.parseToJsonElement(body)
                    .jsonObject["data"]
                    ?.jsonObject
                    ?: error("OpenRouter 没有返回余额信息")
                val total = data["total_credits"]?.jsonPrimitive?.doubleOrNull
                    ?: error("OpenRouter 没有返回总额度")
                val used = data["total_usage"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                AiBalanceFetch.Available(
                    String.format(Locale.US, "\$%.2f", total - used),
                )
            }
        }
    }

    private fun formatCurrency(amount: String, currency: String): String {
        val value = amount.trim()
        val symbol = when (currency.uppercase(Locale.US)) {
            "CNY", "RMB" -> "¥"
            "USD" -> "$"
            "EUR" -> "€"
            "JPY" -> "¥"
            else -> if (currency.isBlank()) "" else "$currency "
        }
        return "$symbol$value"
    }

    private fun httpErrorMessage(provider: String, code: Int, body: String): String {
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
            "$provider 余额查询失败（HTTP $code）"
        } else {
            "$provider 余额查询失败（HTTP $code）：$message"
        }
    }
}

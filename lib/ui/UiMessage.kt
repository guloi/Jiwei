package com.kus.jiwei.ui

data class UiMessage(
    val text: String,
    val isError: Boolean = false,
)

fun Throwable.readableMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "未知错误"

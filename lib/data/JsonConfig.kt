package com.kus.jiwei.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json

/** 落盘 JSON：可读、忽略未知字段、缺省值补齐，不写 null。 */
@OptIn(ExperimentalSerializationApi::class)
val fileJson: Json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
    coerceInputValues = true
}

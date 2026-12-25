package com.kus.jiwei.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** SAF 文档读写。导入/导出设置和科目 JSON 都走这里。 */
object Documents {

    suspend fun readText(resolver: ContentResolver, uri: Uri): String? = withContext(Dispatchers.IO) {
        resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
    }

    suspend fun writeText(resolver: ContentResolver, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val stream = resolver.openOutputStream(uri) ?: error("无法打开写入目标")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
    }

    suspend fun displayName(resolver: ContentResolver, uri: Uri): String? = withContext(Dispatchers.IO) {
        val fromCursor = runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        fromCursor?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}

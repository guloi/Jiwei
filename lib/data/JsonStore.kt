package com.kus.jiwei.data

import android.content.Context
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException

/**
 * App 内部 JSON 的落盘位置：
 *   data/settings/setting.json
 *   data/subjects/<type>/<file>.json
 *   data/progress/progress.json
 */
class JsonStore(context: Context) {

    private val dataDir = File(context.applicationContext.filesDir, "data")
    val settingsFile = File(dataDir, "settings/setting.json")
    val subjectsDir = File(dataDir, "subjects")
    val progressFile = File(dataDir, "progress/progress.json")
    val bookmarksFile = File(dataDir, "bookmarks/bookmarks.json")

    fun subjectDir(type: String): File = File(subjectsDir, type)
    fun indexDir(type: String): File = File(subjectDir(type), ".index")
    fun indexFile(type: String, fileName: String): File =
        File(indexDir(type), "$fileName.index.json")

    fun subjectTypes(): List<String> {
        val dirs = subjectsDir.listFiles() ?: return emptyList()
        return dirs.filter { it.isDirectory }.map { it.name }.sorted()
    }

    fun subjectFiles(type: String): List<File> {
        val files = subjectDir(type).listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            .sortedBy { it.name }
    }

    fun uniqueSubjectFileName(type: String, baseName: String): String {
        val dir = subjectDir(type)
        var index = 1
        while (true) {
            val suffix = if (index == 1) "" else "-$index"
            val candidate = "$baseName$suffix.json"
            if (!File(dir, candidate).exists()) return candidate
            index++
        }
    }

    suspend fun readText(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext null
        try {
            AtomicFile(file).openRead().bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: FileNotFoundException) {
            null
        }
    }

    suspend fun writeText(file: File, text: String) = withContext(Dispatchers.IO) {
        file.parentFile?.mkdirs()
        val atomic = AtomicFile(file)
        val output = atomic.startWrite()
        try {
            output.write(text.toByteArray(Charsets.UTF_8))
            atomic.finishWrite(output)
        } catch (throwable: Throwable) {
            atomic.failWrite(output)
            throw throwable
        }
    }
}

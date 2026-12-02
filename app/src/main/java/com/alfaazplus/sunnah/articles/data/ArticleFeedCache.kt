package com.alfaazplus.sunnah.articles.data

import com.alfaazplus.sunnah.SunnahApp
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Last successful home feed, kept on disk so the Home tab still shows something
 * useful when the device has no connection. Only the first page is cached: it is
 * what the feed opens with and keeps the file tiny.
 */
object ArticleFeedCache {
    private const val FILE_NAME = "article_feed_cache.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private fun file() = File(SunnahApp.appFilesDir, FILE_NAME)

    @Synchronized
    fun load(): List<ArticleSummary> = runCatching {
        val stored = file().takeIf { it.isFile }?.readText().orEmpty()
        if (stored.isBlank()) emptyList() else json.decodeFromString<List<ArticleSummary>>(stored)
    }.getOrDefault(emptyList())

    @Synchronized
    fun save(articles: List<ArticleSummary>) {
        if (articles.isEmpty()) return

        runCatching {
            val target = file()
            target.parentFile?.mkdirs()
            // Write to a temporary file first so a killed process cannot leave a
            // half-written feed behind.
            val temp = File(target.parentFile, "$FILE_NAME.tmp")
            temp.writeText(json.encodeToString(articles))
            if (!temp.renameTo(target)) {
                target.writeText(temp.readText())
                temp.delete()
            }
        }
    }
}

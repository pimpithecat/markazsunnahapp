package com.alfaazplus.sunnah.articles.data

import com.alfaazplus.sunnah.Logger
import com.alfaazplus.sunnah.SunnahApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * A completely offline copy of an article. The rendered HTML is stored as well
 * so the saved article can be read without a network connection.
 */
@Serializable
data class ArticleBookmark(
    val id: Int,
    val title: String = "",
    val html: String = "",
    val date: String = "",
    val imageUrl: String? = null,
    val authorName: String? = null,
    val categories: List<String> = emptyList(),
    val link: String = "",
    val videoId: String? = null,
    val savedAt: Long = 0L,
)

fun ArticleDetail.toBookmark(savedAt: Long): ArticleBookmark = ArticleBookmark(
    id = id,
    title = title,
    html = html,
    date = date,
    imageUrl = imageUrl,
    authorName = authorName,
    categories = categories,
    link = link,
    videoId = videoId,
    savedAt = savedAt,
)

fun ArticleBookmark.toArticleDetail(): ArticleDetail = ArticleDetail(
    id = id,
    title = title,
    html = html,
    date = date,
    link = link,
    imageUrl = imageUrl,
    authorName = authorName,
    categories = categories,
    videoId = videoId,
)

/**
 * JSON-file backed article bookmark store. Kept intentionally simple (no Room
 * migration) and exposed as a singleton so the detail and saved-articles
 * screens share the same in-memory state.
 */
object ArticleBookmarkStore {
    private const val FILE_NAME = "article_bookmarks.json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _bookmarks = MutableStateFlow<List<ArticleBookmark>>(emptyList())
    val bookmarks: StateFlow<List<ArticleBookmark>> = _bookmarks.asStateFlow()

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    @Volatile
    private var loaded = false

    init {
        // Small JSON file; load synchronously so the saved screen never shows a
        // spinner that depends on a background coroutine winning a race.
        val stored = readFromDisk()
        _bookmarks.value = stored.sortedByDescending { it.savedAt }
        loaded = true
        _isLoaded.value = true
    }

    suspend fun ensureLoaded() {
        if (loaded) return

        mutex.withLock {
            if (loaded) return

            val stored = withContext(Dispatchers.IO) { readFromDisk() }
            _bookmarks.value = stored.sortedByDescending { it.savedAt }
            loaded = true
            _isLoaded.value = true
        }
    }

    suspend fun get(id: Int): ArticleBookmark? {
        ensureLoaded()
        return _bookmarks.value.firstOrNull { it.id == id }
    }

    suspend fun isBookmarked(id: Int): Boolean = get(id) != null

    /**
     * @return true when the article is bookmarked after the toggle.
     */
    suspend fun toggle(article: ArticleDetail): Boolean {
        ensureLoaded()

        return mutex.withLock {
            val current = _bookmarks.value
            val existing = current.any { it.id == article.id }

            val updated = if (existing) {
                current.filterNot { it.id == article.id }
            } else {
                val entry = article.toBookmark(System.currentTimeMillis())
                listOf(entry) + current.filterNot { it.id == article.id }
            }

            write(updated)
            !existing
        }
    }

    /**
     * Refreshes the stored copy after a successful network load. Does nothing
     * when the article is not bookmarked, and keeps the original saved date.
     */
    suspend fun refresh(article: ArticleDetail) {
        ensureLoaded()

        mutex.withLock {
            val current = _bookmarks.value
            val index = current.indexOfFirst { it.id == article.id }
            if (index < 0) return@withLock

            val updated = current.toMutableList()
            updated[index] = article.toBookmark(current[index].savedAt)
            write(updated)
        }
    }

    suspend fun remove(id: Int) {
        ensureLoaded()

        mutex.withLock {
            write(_bookmarks.value.filterNot { it.id == id })
        }
    }

    /**
     * Fire-and-forget variants backed by an application-scoped coroutine, so a
     * save survives the user navigating away immediately after tapping.
     */
    fun toggleAsync(article: ArticleDetail) {
        scope.launch { toggle(article) }
    }

    fun removeAsync(id: Int) {
        scope.launch { remove(id) }
    }

    private suspend fun write(items: List<ArticleBookmark>) {
        val sorted = items.sortedByDescending { it.savedAt }
        _bookmarks.value = sorted

        withContext(Dispatchers.IO) {
            runCatching {
                val file = bookmarksFile()
                file.parentFile?.mkdirs()
                file.writeText(json.encodeToString(ListSerializer(ArticleBookmark.serializer()), sorted))
            }.onFailure {
                Logger.e(it, "ArticleBookmarkStore.write")
            }
        }
    }

    private fun readFromDisk(): List<ArticleBookmark> {
        return runCatching {
            val file = bookmarksFile()
            if (!file.exists()) return@runCatching emptyList()

            json.decodeFromString(
                ListSerializer(ArticleBookmark.serializer()),
                file.readText(),
            )
        }.onFailure {
            Logger.e(it, "ArticleBookmarkStore.read")
        }.getOrDefault(emptyList())
    }

    private fun bookmarksFile() = File(SunnahApp.appFilesDir, FILE_NAME)
}

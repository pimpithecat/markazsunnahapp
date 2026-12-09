package com.alfaazplus.sunnah.articles.data

import android.text.Html
import java.util.concurrent.ConcurrentHashMap

object ArticleRepository {
    private const val ORDER_BY_RELEVANCE = "relevance"

    /**
     * Page-builder video posts return an empty REST `content.rendered`; below
     * this length the article page itself is inspected for a YouTube embed.
     */
    private const val MIN_CONTENT_LENGTH = 40

    private val api get() = WordPressApiClient.api

    @Volatile
    private var categoriesCache: Map<Int, String>? = null

    private data class VideoIdCacheEntry(val videoId: String?)

    private val videoIdCache = ConcurrentHashMap<Int, VideoIdCacheEntry>()

    private val YOUTUBE_URL_PATTERNS = listOf(
        Regex("""youtube(?:-nocookie)?\.com/embed/([A-Za-z0-9_-]{11})"""),
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
    )

    suspend fun getArticles(
        page: Int,
        perPage: Int = 10,
        search: String? = null,
        categoryIds: List<Int>? = null,
    ): Result<ArticlesPage> = runCatching {
        val normalizedSearch = search?.trim()?.takeIf { it.isNotBlank() }

        val response = api.getPosts(
            page = page,
            perPage = perPage,
            search = normalizedSearch,
            categories = categoryIds
                ?.takeIf { it.isNotEmpty() }
                ?.distinct()
                ?.joinToString(","),
            // WordPress defaults to date order, which buries title matches.
            orderBy = if (normalizedSearch != null) ORDER_BY_RELEVANCE else null,
        )

        if (!response.isSuccessful) {
            error("Gagal memuat artikel (HTTP ${response.code()})")
        }

        val posts = response.body().orEmpty()
        val media = fetchMedia(posts)
        val categories = fetchCategoryMap()

        val articles = posts.map { post ->
            val image = media[post.featuredMedia]
                ?: post.embedded?.featuredMedia?.firstOrNull()?.preferredCardImageUrl()
                ?: post.yoastHeadJson?.ogImage?.firstOrNull()?.url?.takeIf { it.isNotBlank() }

            ArticleSummary(
                id = post.id,
                title = post.title.rendered.toPlainText(),
                excerpt = post.excerpt.rendered.toPreview(),
                date = post.date,
                imageUrl = image,
                categories = post.categories.mapNotNull { categories[it] }.distinct().take(2),
                authorName = post.embedded?.author?.firstOrNull()?.name, 
            )
        }

        val ordered = if (normalizedSearch != null) {
            articles.rankSearchResults(normalizedSearch)
        } else {
            articles
        }

        ArticlesPage(
            articles = ordered,
            totalPages = response.headers()["X-WP-TotalPages"]?.toIntOrNull() ?: 1,
        )
    }

    suspend fun getArticle(id: Int): Result<ArticleDetail> = runCatching {
        val response = api.getPost(id)

        if (!response.isSuccessful) {
            error("Gagal memuat artikel (HTTP ${response.code()})")
        }

        val post = response.body() ?: error("Artikel tidak ditemukan")
        val html = post.content?.rendered.orEmpty()

        val embeddedMedia = post.embedded?.featuredMedia?.firstOrNull()
        val image = embeddedMedia?.preferredHeroImageUrl()
            ?: fetchMediaById(post.featuredMedia)?.preferredHeroImageUrl()
            ?: post.yoastHeadJson?.ogImage?.firstOrNull()?.url?.takeIf { it.isNotBlank() }

        // Video posts have no readable REST content; the YouTube iframe only
        // exists in the rendered page. Cache the extracted id per article.
        val videoId = if (html.trim().length < MIN_CONTENT_LENGTH && post.link.isNotBlank()) {
            resolveVideoId(post.id, post.link)
        } else {
            null
        }

        ArticleDetail(
            id = post.id,
            title = post.title.rendered.toPlainText(),
            html = html,
            date = post.date,
            link = post.link,
            imageUrl = image,
            authorName = post.embedded?.author?.firstOrNull()?.name,
            categories = post.embedded?.terms
                ?.firstOrNull()
                ?.filter { it.taxonomy == "category" }
                ?.map { it.name }
                .orEmpty(),
            videoId = videoId,
        )
    }

    suspend fun getCategories(): Result<List<WpCategoryDto>> = runCatching {
        val categories = mutableListOf<WpCategoryDto>()
        var page = 1

        while (true) {
            val response = api.getCategories(page = page)
            if (!response.isSuccessful) {
                if (page == 1) error("Gagal memuat kategori (HTTP ${response.code()})")
                break
            }

            val body = response.body().orEmpty()
            categories += body

            val totalPages = response.headers()["X-WP-TotalPages"]?.toIntOrNull() ?: 1
            if (body.isEmpty() || page >= totalPages) break
            page++
        }

        categories.distinctBy { it.id }
    }

    /**
     * WordPress only filters posts by the exact category IDs passed to the API,
     * so a parent category needs its whole subtree included.
     */
    fun resolveCategoryIds(categories: List<WpCategoryDto>, rootId: Int): List<Int> {
        val childrenByParent = categories.groupBy { it.parent }
        val resolved = LinkedHashSet<Int>()
        val queue = ArrayDeque<Int>()

        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!resolved.add(current)) continue

            childrenByParent[current]?.forEach { child -> queue.add(child.id) }
        }

        return resolved.toList()
    }

    private suspend fun fetchMedia(posts: List<WpPostDto>): Map<Int, String> {
        val ids = posts.map { it.featuredMedia }.filter { it > 0 }.distinct()
        if (ids.isEmpty()) return emptyMap()

        return runCatching {
            val response = api.getMedia(include = ids.joinToString(","))
            if (!response.isSuccessful) return@runCatching emptyMap()

            response.body()
                .orEmpty()
                .mapNotNull { media ->
                    media.preferredCardImageUrl()?.let { url -> media.id to url }
                }
                .toMap()
        }.getOrDefault(emptyMap())
    }

    private suspend fun fetchMediaById(id: Int): WpMediaDto? {
        if (id <= 0) return null

        return runCatching {
            val response = api.getMedia(include = id.toString(), perPage = 1)
            if (!response.isSuccessful) return@runCatching null

            response.body()?.firstOrNull()
        }.getOrNull()
    }

    private suspend fun resolveVideoId(articleId: Int, link: String): String? {
        videoIdCache[articleId]?.let { return it.videoId }

        // Keep failures uncached so a later attempt can retry the page.
        val pageHtml = WordPressApiClient.fetchPageHtml(link) ?: return null
        val videoId = extractYouTubeId(pageHtml)

        videoIdCache[articleId] = VideoIdCacheEntry(videoId)
        return videoId
    }

    private fun extractYouTubeId(html: String): String? =
        YOUTUBE_URL_PATTERNS.firstNotNullOfOrNull { pattern ->
            pattern.find(html)?.groupValues?.getOrNull(1)
        }

    /**
     * The compact feed rows only render a 72dp thumbnail, so pick the smallest
     * useful WordPress variant (~300px) instead of the original upload.
     */
    private fun WpMediaDto.preferredCardImageUrl(): String? =
        preferredSizeUrl("medium", "medium_large", "thumbnail", "large", "full")

    /**
     * Detail heroes can use a larger size, but never the untouched original
     * when WordPress generated a 1536px variant.
     */
    private fun WpMediaDto.preferredHeroImageUrl(): String? =
        preferredSizeUrl("large", "1536x1536", "medium_large", "full")

    private fun WpMediaDto.preferredSizeUrl(vararg sizeNames: String): String? {
        val sizes = mediaDetails?.sizes.orEmpty()

        return sizeNames.firstNotNullOfOrNull { name ->
            sizes[name]?.sourceUrl?.takeIf { it.isNotBlank() }
        } ?: sourceUrl.takeIf { it.isNotBlank() }
    }

    private suspend fun fetchCategoryMap(): Map<Int, String> {
        categoriesCache?.let { return it }

        return runCatching {
            val response = api.getCategories()
            if (!response.isSuccessful) return@runCatching emptyMap()

            response.body()
                .orEmpty()
                .associate { it.id to it.name }
                .also { categoriesCache = it }
        }.getOrDefault(emptyMap())
    }

    private fun String.toPlainText(): String {
        return Html.fromHtml(this, Html.FROM_HTML_MODE_LEGACY)
            .toString()
            .replace('\u00A0', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * WordPress relevance search still returns generic videos/news ahead of the
     * focused syarah article. Re-rank the current page using title proximity and
     * the article's categories. Pagination is unaffected because this only
     * reorders a page.
     */
    private fun List<ArticleSummary>.rankSearchResults(query: String): List<ArticleSummary> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return this

        val tokens = normalized
            .split(Regex("\\s+"))
            .filter { it.length > 1 }

        fun score(article: ArticleSummary): Int {
            val title = article.title.lowercase()
            var value = when {
                title == normalized -> 100
                title.startsWith(normalized) -> 80
                title.contains(normalized) -> 60
                tokens.isNotEmpty() && tokens.all { title.contains(it) } -> 30
                tokens.any { title.contains(it) } -> 10
                else -> 0
            }

            val categories = article.categories.map { it.lowercase() }
            if (categories.any { "syarah hadis" in it }) value += 40
            if (categories.any { "arbain" in it || "arba'in" in it }) value += 35
            if (categories.any {
                    "fikih hadis" in it ||
                        "hadis tematik" in it ||
                        "ilmu hadis" in it ||
                        "hadis pilihan" in it
                }
            ) {
                value += 20
            }
            if (categories.any { "video" in it }) value -= 30
            if (categories.any {
                    "berita" in it ||
                        "program" in it ||
                        "donasi" in it ||
                        "daerah" in it ||
                        "agenda" in it ||
                        "profil" in it
                }
            ) {
                value -= 20
            }

            return value
        }

        // sortedByDescending is stable, so the API order is preserved for ties.
        return map { article -> article to score(article) }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    /**
     * Excerpts on markazsunnah.com often begin with the Arabic matn. Cards are
     * easier to scan when they show only the Indonesian part.
     */
    private fun String.toPreview(): String {
        val arabic = Regex("[\\u0600-\\u06FF\\u0750-\\u077F\\u08A0-\\u08FF\\uFB50-\\uFDFF\\uFE70-\\uFEFF]+")

        return toPlainText()
            .replace(arabic, " ")
            .replace(Regex("\\[\\d+\\]"), " ")
            .replace(Regex("\\s*[:;]\\s*\\.\\s*"), ": ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("^[\\s\\[\\]\\d.,:;\\-–—]+"), "")
            .trim()
    }
}

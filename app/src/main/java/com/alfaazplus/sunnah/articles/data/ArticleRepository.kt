package com.alfaazplus.sunnah.articles.data

import android.text.Html

object ArticleRepository {
    private const val ORDER_BY_RELEVANCE = "relevance"

    private val api get() = WordPressApiClient.api

    @Volatile
    private var categoriesCache: Map<Int, String>? = null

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
                ?: post.embedded?.featuredMedia?.firstOrNull()?.sourceUrl?.takeIf { it.isNotBlank() }

            ArticleSummary(
                id = post.id,
                title = post.title.rendered.toPlainText(),
                excerpt = post.excerpt.rendered.toPreview(),
                date = post.date,
                imageUrl = image,
                categories = post.categories.mapNotNull { categories[it] }.distinct().take(2),
            )
        }

        val ordered = if (normalizedSearch != null) {
            articles.boostTitleMatches(normalizedSearch)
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

        ArticleDetail(
            id = post.id,
            title = post.title.rendered.toPlainText(),
            html = post.content?.rendered.orEmpty(),
            date = post.date,
            link = post.link,
            imageUrl = post.embedded?.featuredMedia?.firstOrNull()?.sourceUrl,
            authorName = post.embedded?.author?.firstOrNull()?.name,
            categories = post.embedded?.terms
                ?.firstOrNull()
                ?.filter { it.taxonomy == "category" }
                ?.map { it.name }
                .orEmpty(),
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
                .filter { it.sourceUrl.isNotBlank() }
                .associate { it.id to it.sourceUrl }
        }.getOrDefault(emptyMap())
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
     * WordPress relevance search can still rank body matches above title matches.
     * Keep the page order from the API, but float title hits to the top of the
     * current page (pagination is unaffected because this only reorders a page).
     */
    private fun List<ArticleSummary>.boostTitleMatches(query: String): List<ArticleSummary> {
        val normalized = query.trim().lowercase()
        if (normalized.isEmpty()) return this

        val tokens = normalized
            .split(Regex("\\s+"))
            .filter { it.length > 1 }

        fun rank(title: String): Int {
            val lower = title.lowercase()
            return when {
                lower.startsWith(normalized) -> 0
                lower.contains(normalized) -> 1
                tokens.isNotEmpty() && tokens.all { lower.contains(it) } -> 1
                else -> 2
            }
        }

        // sortedBy is stable, so the API order is preserved inside each rank.
        return map { article -> article to rank(article.title) }
            .sortedBy { it.second }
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

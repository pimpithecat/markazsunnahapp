package com.alfaazplus.sunnah.repository.hadith

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.map
import com.alfaazplus.sunnah.Logger
import com.alfaazplus.sunnah.api.JsonHelper
import com.alfaazplus.sunnah.db.dao.SearchIndexDao
import com.alfaazplus.sunnah.db.databases.SearchIndexDatabase
import com.alfaazplus.sunnah.db.entities.search.SearchContentEntity
import com.alfaazplus.sunnah.db.entities.v2.HadithBlock
import com.alfaazplus.sunnah.db.entities.v2.HadithBlockType
import com.alfaazplus.sunnah.ui.search.HadithSearchResult
import com.alfaazplus.sunnah.ui.search.HadithSearchRow
import com.alfaazplus.sunnah.ui.search.SearchIndexMatchRow
import com.alfaazplus.sunnah.ui.search.SearchMatchingStrategy
import com.alfaazplus.sunnah.ui.theme.alpha
import com.alfaazplus.sunnah.ui.utils.reader.ReaderItemsBuilder
import com.alfaazplus.sunnah.ui.utils.text.stripHtml
import com.alfaazplus.sunnah.ui.utils.text.textStyleForLang
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.Locale

private val COMBINING_MARKS = Regex("\\p{M}+")
private val TATWEEL = Regex("\\u0640+")

/**
 * Normalizes text before it is written to the FTS index and before a query is
 * turned into an FTS expression. The unicode61 tokenizer treats Arabic harakat
 * as separators, so vocalized text used to be indexed as single letters. The
 * same normalization on both sides makes vocalized and unvocalized Arabic
 * equivalent while also normalizing common alef/ya/ta-marbuta variants.
 */
internal fun String.normalizeSearchText(): String {
    if (isEmpty()) return this

    return this
        .replace(TATWEEL, "")
        .replace(COMBINING_MARKS, "")
        .map { normalizeArabicLetter(it) }
        .joinToString("")
        .lowercase(Locale.ROOT)
}

internal fun String.normalizeSearchToken(): String = normalizeSearchText().trim()

/**
 * Prefix matching helps longer words but makes short words (especially Arabic
 * prepositions) return far too many unrelated hadiths.
 */
internal fun String.toFtsPrefixTerm(): String {
    if (length < 3) return this
    return "$this*"
}

private fun normalizeArabicLetter(ch: Char): Char = when (ch) {
    '\u0622', '\u0623', '\u0625', '\u0671' -> '\u0627' // alef variants -> bare alef
    '\u0649', '\u06CC' -> '\u064A'                    // alef maqsura / Farsi yeh -> ya
    '\u0629' -> '\u0647'                              // ta marbuta -> ha
    '\u0624' -> '\u0648'                              // waw with hamza -> waw
    '\u0626' -> '\u064A'                              // ya with hamza -> ya
    '\u06A9' -> '\u0643'                              // keheh -> kaf
    else -> ch
}


class SearchRepository(
    private val database: SearchIndexDatabase,
    private val hadithRepo: HadithRepository,
) {
    private val dao get() = database.searchIndexDao

    suspend fun buildIndexForLangIfNeeded(langCode: String, rebuildFts: Boolean = true): Boolean {
        // Bump this when the normalization/tokenization of indexed text changes
        // so installed devices rebuild their existing index.
        val fingerprint = hadithRepo.getSearchIndexFingerprint(langCode) + ":normalize-v2"
        if (dao.getFingerprint(SearchIndexDao.metaKey(langCode)) == fingerprint) {
            return false
        }

        buildIndexForLang(langCode, fingerprint)

        if (rebuildFts) {
            dao.rebuildFtsIndex()
        }

        return true
    }

    suspend fun buildAllIndexes() {
        var anyUpdated = false
        hadithRepo
            .getSearchIndexLangCodes()
            .forEach { langCode ->
                if (buildIndexForLangIfNeeded(langCode, rebuildFts = false)) {
                    anyUpdated = true
                }
            }

        if (anyUpdated) {
            dao.rebuildFtsIndex()
        }
    }

    suspend fun removeLang(langCode: String) {
        dao.removeLang(langCode)
    }

    fun searchHadiths(
        query: String,
        collectionIds: Set<String>?,
        matchingStrategy: SearchMatchingStrategy,
        color: Color,
        displayLangCode: String,
    ): Flow<PagingData<HadithSearchResult>> {
        Logger.d("Searching FTS hadiths with query: $query", "CollectionIds: $collectionIds")

        val matchQuery = query.toFtsMatchQuery(matchingStrategy)
        if (matchQuery == null) {
            return kotlinx.coroutines.flow.flow { emit(PagingData.empty()) }
        }

        return Pager(
            config = PagingConfig(
                pageSize = 10,
                initialLoadSize = 10,
                enablePlaceholders = true,
                prefetchDistance = 3,
            ),
            pagingSourceFactory = {
                HadithFtsPagingSource(
                    searchRepo = this,
                    matchQuery = matchQuery,
                    collectionIds = collectionIds
                        .orEmpty()
                        .toList(),
                    displayLangCode = displayLangCode,
                )
            },
        ).flow.map { pagingData ->
            pagingData.map { row ->
                row.toSearchResult(query, matchingStrategy, color, displayLangCode)
            }
        }
    }

    fun searchBooks(
        query: String,
        collectionIds: Set<String>?,
        displayLangCode: String,
    ) = hadithRepo.searchBooks(query, collectionIds, displayLangCode)

    suspend fun getHadithMatches(
        matchQuery: String,
        collectionIds: List<String>,
        displayLangCode: String,
        limit: Int,
        offset: Int,
    ): List<SearchIndexMatchRow> {
        return dao.searchHadithMatches(
            matchQuery = matchQuery,
            collectionIds = collectionIds,
            collectionCount = collectionIds.size,
            displayLangCode = displayLangCode,
            limit = limit,
            offset = offset,
        )
    }

    suspend fun countHadithMatches(
        matchQuery: String,
        collectionIds: List<String>,
    ): Int {
        return dao.countHadithMatches(
            matchQuery = matchQuery,
            collectionIds = collectionIds,
            collectionCount = collectionIds.size,
        )
    }

    suspend fun getHadithSearchRows(
        matches: List<SearchIndexMatchRow>,
        displayLangCode: String,
    ): List<HadithSearchRow> {
        if (matches.isEmpty()) return emptyList()

        val rowsById = matches
            .groupBy { it.matchedLang }
            .flatMap { (matchedLang, langMatches) ->
                hadithRepo.getHadithSearchRowsByIds(
                    hadithIds = langMatches.map { it.hadithId },
                    matchedLangCode = matchedLang,
                    displayLangCode = displayLangCode,
                )
            }
            .associateBy { it.hadithId }

        return matches.mapNotNull { match ->
            rowsById[match.hadithId]?.let { row ->
                row.copy(
                    // Keep the original text for the snippet. The FTS copy is
                    // normalized (no harakat), which would look wrong in results.
                    blocksJson = row.blocksJson.toPlainSearchText(normalize = false)
                        .ifBlank { match.matchedText },
                    matchedLang = match.matchedLang,
                )
            }
        }
    }

    private suspend fun buildIndexForLang(langCode: String, fingerprint: String) {
        val rows = hadithRepo.getSearchIndexSourceRows(langCode)
        val maxConcurrency = Runtime
            .getRuntime()
            .availableProcessors()
            .coerceIn(1, 4)
        val semaphore = Semaphore(maxConcurrency)

        val content = withContext(Dispatchers.Default) {
            rows
                .chunked(500)
                .map { chunk ->
                    async {
                        semaphore.withPermit {
                            chunk.mapNotNull { row ->
                                val text = row.blocksJson.toPlainSearchText()
                                if (text.isBlank()) null
                                else SearchContentEntity(
                                    hadithId = row.hadithId,
                                    collectionId = row.collectionId,
                                    langCode = row.langCode,
                                    text = text,
                                )
                            }
                        }
                    }
                }
                .awaitAll()
                .flatten()
        }

        dao.replaceLang(langCode, content, fingerprint)
    }

    private fun HadithSearchRow.toSearchResult(
        query: String,
        matchingStrategy: SearchMatchingStrategy,
        highlightColor: Color,
        displayLangCode: String,
    ): HadithSearchResult {
        return HadithSearchResult(
            hadithId = hadithId,
            bookId = bookId,
            collectionId = collectionId,
            numbering = ReaderItemsBuilder.buildNumbering(
                collectionName,
                hadithNumber,
                displayLangCode,
            ),
            matchedLang = matchedLang,
            snippetText = blocksJson.toSearchSnippet(query, matchingStrategy, highlightColor, matchedLang),
        )
    }
}

private class HadithFtsPagingSource(
    private val searchRepo: SearchRepository,
    private val matchQuery: String,
    private val collectionIds: List<String>,
    private val displayLangCode: String,
) : PagingSource<Int, HadithSearchRow>() {
    override fun getRefreshKey(state: PagingState<Int, HadithSearchRow>): Int? {
        val anchor = state.anchorPosition ?: return null
        val page = state.closestPageToPosition(anchor) ?: return null
        return page.prevKey?.plus(page.data.size) ?: page.nextKey?.minus(page.data.size)
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, HadithSearchRow> {
        return try {
            val offset = params.key ?: 0
            val limit = params.loadSize
            val matches = searchRepo.getHadithMatches(
                matchQuery = matchQuery,
                collectionIds = collectionIds,
                displayLangCode = displayLangCode,
                limit = limit,
                offset = offset,
            )
            val rows = searchRepo.getHadithSearchRows(matches, displayLangCode)

            LoadResult.Page(
                data = rows,
                prevKey = if (offset == 0) null else (offset - limit).coerceAtLeast(0),
                nextKey = if (rows.size < limit) null else offset + rows.size,
                itemsBefore = offset,
                itemsAfter = searchRepo
                    .countHadithMatches(matchQuery, collectionIds)
                    .minus(offset + rows.size)
                    .coerceAtLeast(0),
            )
        } catch (e: Exception) {
            Logger.e(e, "Hadith FTS search failed", "matchQuery=$matchQuery")
            LoadResult.Error(e)
        }
    }
}

internal fun String.toFtsMatchQuery(strategy: SearchMatchingStrategy): String? {
    if (strategy == SearchMatchingStrategy.EXACT_PHRASE) {
        return normalizeSearchPhrase()
            .takeIf { it.isNotBlank() }
            ?.let { phrase -> "\"${phrase.replace("\"", "\"\"")}\"" }
    }

    val tokenRegex = Regex("""("[^"]+"|\bNEAR(?:[/:]\d+)?\b|[\p{L}\p{N}\p{M}_]+)""", RegexOption.IGNORE_CASE)
    val matches = tokenRegex
        .findAll(this)
        .toList()

    val tokens = matches.mapNotNull { match ->
        val text = match.value

        if (text.startsWith("\"") && text.endsWith("\"") && text.length > 2) {
            val inner = text.substring(1, text.length - 1)
            val normalized = inner.normalizeSearchPhrase()
            if (normalized.isNotBlank()) {
                QueryToken.Term("\"${normalized.replace("\"", "\"\"")}\"")
            } else {
                null
            }
        } else if (text.equals("NEAR", ignoreCase = true) || text.startsWith("NEAR/", ignoreCase = true) || text.startsWith(
                "NEAR:", ignoreCase = true
            )
        ) {
            val distance = text
                .substring(4)
                .removePrefix("/")
                .removePrefix(":")
                .toIntOrNull()
            QueryToken.Near(distance)
        } else {
            val normalized = text.normalizeSearchToken()
            if (normalized.isNotBlank()) {
                QueryToken.Term(normalized.toFtsPrefixTerm())
            } else {
                null
            }
        }
    }

    if (tokens.isEmpty()) return null

    val result = mutableListOf<String>()
    val currentNearGroup = mutableListOf<String>()
    var currentNearDistance: Int? = null

    var i = 0
    while (i < tokens.size) {
        val token = tokens[i]

        if (token is QueryToken.Near) {
            val hasPrev = currentNearGroup.isNotEmpty() || result.isNotEmpty()
            val nextToken = tokens.getOrNull(i + 1)
            val hasNext = nextToken is QueryToken.Term

            if (hasPrev && hasNext) {
                if (currentNearGroup.isEmpty() && result.isNotEmpty()) {
                    val prevTerm = result.removeAt(result.size - 1)
                    currentNearGroup.add(prevTerm)
                }
                if (token.distance != null) {
                    currentNearDistance = if (currentNearDistance == null) token.distance else minOf(currentNearDistance, token.distance)
                }
                val nextTerm = tokens[i + 1] as QueryToken.Term
                currentNearGroup.add(nextTerm.text)
                i += 2
            } else {
                if (currentNearGroup.isNotEmpty()) {
                    result.add(formatNearGroup(currentNearGroup, currentNearDistance))
                    currentNearGroup.clear()
                    currentNearDistance = null
                }
                result.add("near*")
                i++
            }
        } else if (token is QueryToken.Term) {
            if (currentNearGroup.isNotEmpty()) {
                result.add(formatNearGroup(currentNearGroup, currentNearDistance))
                currentNearGroup.clear()
                currentNearDistance = null
            }

            result.add(token.text)

            i++
        }
    }

    if (currentNearGroup.isNotEmpty()) {
        result.add(formatNearGroup(currentNearGroup, currentNearDistance))
    }

    val operator = when (strategy) {
        SearchMatchingStrategy.ANY_WORD -> " OR "
        SearchMatchingStrategy.ALL_WORDS -> " "
    }

    return result
        .takeIf { it.isNotEmpty() }
        ?.joinToString(operator)
}

private sealed interface QueryToken {
    data class Term(val text: String) : QueryToken
    data class Near(val distance: Int?) : QueryToken
}

private fun formatNearGroup(terms: List<String>, distance: Int?): String {
    val joined = terms.joinToString(" ")
    return if (distance != null) "NEAR($joined, $distance)" else "NEAR($joined)"
}

private fun String.normalizeSearchPhrase(): String {
    return Regex("[\\p{L}\\p{N}\\p{M}_]+")
        .findAll(this)
        .mapNotNull { it.value.normalizeSearchToken().takeIf { token -> token.isNotBlank() } }
        .joinToString(" ")
}

private fun String.toPlainSearchText(normalize: Boolean = true): String = try {
    JsonHelper.json
        .decodeFromString<List<HadithBlock>>(this)
        .asSequence()
        .filter {
            it.type == HadithBlockType.MATN || it.type == HadithBlockType.TRANSLATION || it.type == HadithBlockType.NARRATOR || it.type == HadithBlockType.SANAD
        }
        .mapNotNull { block ->
            block.text
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.stripHtml()
                ?.takeIf { it.isNotEmpty() }
        }
        .joinToString(" ")
        .let { if (normalize) it.normalizeSearchText() else it }
} catch (_: Exception) {
    ""
}


private fun String.toSearchSnippet(
    query: String,
    strategy: SearchMatchingStrategy,
    highlightColor: Color,
    langCode: String,
): AnnotatedString {
    val textStyle = textStyleForLang(langCode)
    val highlightStyle = SpanStyle(
        color = highlightColor,
        fontWeight = FontWeight.Bold,
        background = highlightColor.alpha(0.15f),
    )

    if (isBlank() || query.isBlank()) return buildAnnotatedString { }

    val source = this
    val patterns = getHighlightPatterns(query, strategy)

    var earliestMatchStart = -1
    var earliestMatchLength = 0

    for (pattern in patterns) {
        val matchResult = pattern.find(source)
        if (matchResult != null) {
            val start = matchResult.range.first
            if (earliestMatchStart == -1 || start < earliestMatchStart) {
                earliestMatchStart = start
                earliestMatchLength = matchResult.value.length
            }
        }
    }

    val snippetBody = when {
        source.length <= 400 -> source
        earliestMatchStart == -1 -> source.take(400)
        else -> {
            val highlightEnd = (earliestMatchStart + earliestMatchLength).coerceAtMost(source.length)
            val padding = 200
            val preContextStart = (earliestMatchStart - padding).coerceAtLeast(0)
            val postContextEnd = (highlightEnd + padding).coerceAtMost(source.length)
            buildString {
                if (preContextStart > 0) append("...")
                append(source, preContextStart, postContextEnd)
                if (postContextEnd < source.length) append("...")
            }
        }
    }

    return buildAnnotatedString {
        withStyle(textStyle.toParagraphStyle()) {
            withStyle(textStyle.toSpanStyle()) {
                append(snippetBody)
            }
        }
        for (pattern in patterns) {
            pattern
                .findAll(snippetBody)
                .forEach { matchResult ->
                    val start = matchResult.range.first
                    val end = matchResult.range.last + 1
                    addStyle(highlightStyle, start, end)
                }
        }
    }
}

internal fun getHighlightPatterns(query: String, strategy: SearchMatchingStrategy): List<Regex> {
    if (query.isBlank()) return emptyList()

    return when (strategy) {
        SearchMatchingStrategy.EXACT_PHRASE -> {
            val words = query.normalizedHighlightWords()
            if (words.isEmpty()) emptyList() else listOf(buildPhraseRegex(words))
        }

        SearchMatchingStrategy.ANY_WORD, SearchMatchingStrategy.ALL_WORDS -> {
            val quotedPhrases = Regex("\"([^\"]+)\"")
                .findAll(query)
                .mapNotNull { match -> match.groupValues.getOrNull(1)?.takeIf { it.isNotBlank() } }
                .toList()

            val unquoted = query.replace(Regex("\"([^\"]+)\""), " ")
            val cleanedUnquoted = unquoted.replace(Regex("(?i)\\bNEAR(?:[/:]\\d+)?\\b"), " ")
            val terms = cleanedUnquoted
                .normalizedHighlightWords()
                .distinct()

            val patterns = mutableListOf<Regex>()

            quotedPhrases.forEach { phrase ->
                val words = phrase.normalizedHighlightWords()
                if (words.isNotEmpty()) {
                    patterns.add(buildPhraseRegex(words))
                }
            }

            terms.forEach { term ->
                patterns.add(buildTermRegex(term))
            }

            patterns
        }
    }
}

private fun String.normalizedHighlightWords(): List<String> {
    return Regex("[\\p{L}\\p{N}\\p{M}_]+")
        .findAll(this)
        .mapNotNull { match -> match.value.normalizeSearchToken().takeIf { it.isNotBlank() } }
        .toList()
}

private fun buildPhraseRegex(words: List<String>): Regex {
    val body = words.joinToString(separator = "[^\\p{L}\\p{N}]+") { it.toHighlightWordPattern() }
    return Regex("(?i)(?<![\\p{L}\\p{N}])$body(?![\\p{L}\\p{N}])")
}

private fun buildTermRegex(term: String): Regex {
    val boundaryAfter = if (term.length < 3) "(?![\\p{L}\\p{N}])" else ""
    return Regex("(?i)(?<![\\p{L}\\p{N}])${term.toHighlightWordPattern()}$boundaryAfter")
}

/**
 * Matches a normalized token against the original text, allowing the Arabic
 * harakat/tatweel that were stripped during normalization and common alef/ya/
 * ta-marbuta spelling variants.
 */
private fun String.toHighlightWordPattern(): String = buildString {
    for (ch in this@toHighlightWordPattern) {
        append(
            when (ch) {
                '\u0627' -> "[\u0627\u0623\u0625\u0622\u0671]"
                '\u064A' -> "[\u064A\u0649\u0626\u06CC]"
                '\u0648' -> "[\u0648\u0624]"
                '\u0647' -> "[\u0647\u0629]"
                '\u0643' -> "[\u0643\u06A9]"
                else -> if (ch.isLetterOrDigit()) {
                    ch.toString()
                } else {
                    Regex.escape(ch.toString())
                }
            }
        )

        // Combining marks (Arabic harakat, Urdu/Bengali vowel signs) only
        // occur in non-ASCII scripts; keeping the Latin pattern plain also
        // makes prefix highlighting work as expected.
        if (ch.code > 0x7F) {
            append("[\\p{M}\\u0640]*")
        }
    }
}
package com.alfaazplus.sunnah.articles.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alfaazplus.sunnah.articles.data.ArticleRepository
import com.alfaazplus.sunnah.articles.data.ArticleSummary
import com.alfaazplus.sunnah.articles.data.WpCategoryDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArticleListUiState(
    val articles: List<ArticleSummary> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasLoaded: Boolean = false,
    val error: String? = null,
)

/**
 * Shared paginated article feed used by the category and search screens.
 * Call [start] with the desired filters once they are known.
 */
class ArticleListViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ArticleListUiState())
    val uiState: StateFlow<ArticleListUiState> = _uiState.asStateFlow()

    private var loading = false
    private var generation = 0
    private var hasActiveRequest = false

    private var categoryIds: List<Int>? = null
    private var query: String? = null
    private var requestKey: String? = null

    fun start(categoryIds: List<Int>? = null, query: String? = null) {
        val normalizedCategories = categoryIds
            ?.distinct()
            ?.sorted()
            ?.takeIf { it.isNotEmpty() }
        val normalizedQuery = query
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val key = "c:${normalizedCategories?.joinToString(",").orEmpty()}|q:${normalizedQuery.orEmpty()}"
        if (key == requestKey) {
            if (_uiState.value.error != null) {
                load(page = 1, replace = true, initial = true)
            }
            return
        }

        requestKey = key
        this.categoryIds = normalizedCategories
        this.query = normalizedQuery
        hasActiveRequest = true

        _uiState.value = ArticleListUiState(isInitialLoading = true)
        load(page = 1, replace = true, initial = true)
    }

    fun clear() {
        requestKey = null
        hasActiveRequest = false
        categoryIds = null
        query = null

        generation++
        loading = false

        _uiState.value = ArticleListUiState(isInitialLoading = false)
    }

    fun refresh() {
        if (!hasActiveRequest || loading) return
        load(page = 1, replace = true, initial = false)
    }

    fun loadMore() {
        val state = _uiState.value
        if (!hasActiveRequest || loading || !state.hasLoaded) return
        if (state.currentPage >= state.totalPages) return
        load(page = state.currentPage + 1, replace = false, initial = false)
    }

    fun retry() {
        if (!hasActiveRequest) return

        val state = _uiState.value
        when {
            state.articles.isEmpty() -> {
                load(page = 1, replace = true, initial = true)
            }

            state.error != null && state.currentPage >= state.totalPages -> {
                load(page = 1, replace = true, initial = false)
            }

            else -> {
                loadMore()
            }
        }
    }

    private fun load(page: Int, replace: Boolean, initial: Boolean) {
        loading = true
        val requestGeneration = ++generation

        _uiState.update {
            it.copy(
                isInitialLoading = initial,
                isRefreshing = replace && !initial,
                isLoadingMore = !replace,
                error = null,
            )
        }

        viewModelScope.launch {
            val result = ArticleRepository.getArticles(
                page = page,
                search = query,
                categoryIds = categoryIds,
            )

            if (requestGeneration != generation) return@launch

            result
                .onSuccess { resultPage ->
                    _uiState.update { state ->
                        val merged = if (replace) {
                            resultPage.articles
                        } else {
                            (state.articles + resultPage.articles).distinctBy { it.id }
                        }

                        state.copy(
                            articles = merged,
                            currentPage = page,
                            totalPages = resultPage.totalPages,
                            isInitialLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            hasLoaded = true,
                            error = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
                            error = throwable.message ?: "Gagal memuat artikel",
                        )
                    }
                }

            loading = false
        }
    }
}

data class ArticleCategoriesUiState(
    val categories: List<WpCategoryDto> = emptyList(),
    val isLoading: Boolean = true,
    val error: String? = null,
)

class ArticleCategoriesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ArticleCategoriesUiState())
    val uiState: StateFlow<ArticleCategoriesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun retry() {
        load()
    }

    private fun load() {
        _uiState.update { it.copy(isLoading = true, error = null) }

        viewModelScope.launch {
            ArticleRepository.getCategories()
                .onSuccess { categories ->
                    val roots = categories
                        .filter { it.parent == 0 }
                        .sortedWith(
                            compareByDescending<WpCategoryDto> { it.count }
                                .thenBy { it.name }
                        )

                    _uiState.value = ArticleCategoriesUiState(
                        categories = roots,
                        isLoading = false,
                    )
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = throwable.message ?: "Gagal memuat kategori",
                        )
                    }
                }
        }
    }
}

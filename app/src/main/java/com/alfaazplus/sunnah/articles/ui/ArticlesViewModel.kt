package com.alfaazplus.sunnah.articles.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alfaazplus.sunnah.articles.data.ArticleRepository
import com.alfaazplus.sunnah.articles.data.ArticleSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ArticlesUiState(
    val articles: List<ArticleSummary> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
)

class ArticlesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ArticlesUiState())
    val uiState: StateFlow<ArticlesUiState> = _uiState.asStateFlow()

    private var loading = false

    init {
        load(page = 1, replace = true, initial = true)
    }

    fun refresh() {
        if (loading) return
        load(page = 1, replace = true, initial = false)
    }

    fun loadMore() {
        val state = _uiState.value
        if (loading || state.currentPage >= state.totalPages) return
        load(page = state.currentPage + 1, replace = false, initial = false)
    }

    fun retry() {
        val state = _uiState.value
        if (state.articles.isEmpty()) {
            load(page = 1, replace = true, initial = true)
        } else {
            loadMore()
        }
    }

    private fun load(page: Int, replace: Boolean, initial: Boolean) {
        loading = true

        _uiState.update {
            it.copy(
                isInitialLoading = initial,
                isRefreshing = replace && !initial,
                isLoadingMore = !replace,
                error = null,
            )
        }

        viewModelScope.launch {
            ArticleRepository.getArticles(page = page)
                .onSuccess { result ->
                    _uiState.update { state ->
                        val merged = if (replace) {
                            result.articles
                        } else {
                            (state.articles + result.articles).distinctBy { it.id }
                        }

                        state.copy(
                            articles = merged,
                            currentPage = page,
                            totalPages = result.totalPages,
                            isInitialLoading = false,
                            isRefreshing = false,
                            isLoadingMore = false,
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

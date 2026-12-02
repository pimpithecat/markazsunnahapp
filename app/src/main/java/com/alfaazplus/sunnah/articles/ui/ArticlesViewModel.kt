package com.alfaazplus.sunnah.articles.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alfaazplus.sunnah.articles.data.ArticleFeedCache
import com.alfaazplus.sunnah.articles.data.ArticleRepository
import com.alfaazplus.sunnah.articles.data.ArticleSummary
import com.alfaazplus.sunnah.ui.utils.network.NetworkStateMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ArticlesUiState(
    val articles: List<ArticleSummary> = emptyList(),
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val isOffline: Boolean = false,
)

class ArticlesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ArticlesUiState())
    val uiState: StateFlow<ArticlesUiState> = _uiState.asStateFlow()

    private var loading = false
    private var started = false
    private var appContext: Context? = null

    /**
     * The feed needs a Context for the connectivity check and for the on-disk
     * cache. Called once from the Home screen.
     */
    fun start(context: Context) {
        if (started) return
        started = true
        appContext = context.applicationContext

        // Guard loadMore() until the cached feed and the first request are set up.
        loading = true

        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { ArticleFeedCache.load() }
            val connected = isConnected()

            if (cached.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        articles = cached,
                        currentPage = 1,
                        totalPages = 1,
                        isInitialLoading = false,
                        isOffline = !connected,
                        error = null,
                    )
                }
            }

            load(page = 1, replace = true, initial = cached.isEmpty())
        }
    }

    fun refresh() {
        if (loading) return
        load(page = 1, replace = true, initial = false)
    }

    fun loadMore() {
        if (!started) return
        val state = _uiState.value
        if (loading || state.currentPage >= state.totalPages) return

        // Nothing to append while offline; keep the cached feed as-is instead of
        // replacing it with an error.
        if (!isConnected()) {
            _uiState.update { it.copy(isOffline = true) }
            return
        }

        load(page = state.currentPage + 1, replace = false, initial = false)
    }

    fun retry() {
        val state = _uiState.value
        if (state.articles.isEmpty()) {
            load(page = 1, replace = true, initial = true)
        } else {
            refresh()
        }
    }

    private fun isConnected(): Boolean {
        val context = appContext ?: return true
        return NetworkStateMonitor.isNetworkConnected(context)
    }

    private fun load(page: Int, replace: Boolean, initial: Boolean) {
        if (!isConnected()) {
            loading = false
            _uiState.update { state ->
                if (replace && page == 1 && state.articles.isEmpty()) {
                    state.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        isOffline = true,
                        error = null,
                    )
                } else {
                    state.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isLoadingMore = false,
                        isOffline = true,
                    )
                }
            }
            return
        }

        loading = true

        _uiState.update {
            it.copy(
                isInitialLoading = initial && it.articles.isEmpty(),
                isRefreshing = replace && !initial,
                isLoadingMore = !replace,
                error = null,
            )
        }

        viewModelScope.launch {
            ArticleRepository.getArticles(page = page)
                .onSuccess { result ->
                    if (replace && page == 1) {
                        withContext(Dispatchers.IO) {
                            ArticleFeedCache.save(result.articles)
                        }
                    }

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
                            isOffline = false,
                        )
                    }
                }
                .onFailure { throwable ->
                    val cached = if (replace && page == 1) {
                        withContext(Dispatchers.IO) { ArticleFeedCache.load() }
                    } else {
                        emptyList()
                    }

                    _uiState.update { state ->
                        if (replace && page == 1 && cached.isNotEmpty()) {
                            val offline = !isConnected()
                            state.copy(
                                articles = cached,
                                currentPage = 1,
                                totalPages = 1,
                                isInitialLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                isOffline = offline,
                                // Keep the failure visible when we are online but the
                                // server failed; offline is already communicated by the
                                // banner, so no need to stack an error on top of it.
                                error = if (offline) null else throwable.message,
                            )
                        } else {
                            state.copy(
                                isInitialLoading = false,
                                isRefreshing = false,
                                isLoadingMore = false,
                                isOffline = !isConnected(),
                                error = throwable.message ?: "Gagal memuat artikel",
                            )
                        }
                    }
                }

            loading = false
        }
    }
}

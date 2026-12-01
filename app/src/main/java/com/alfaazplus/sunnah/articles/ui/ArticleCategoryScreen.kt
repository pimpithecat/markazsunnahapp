package com.alfaazplus.sunnah.articles.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alfaazplus.sunnah.articles.data.ArticleRepository
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.common.AppBar
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes

@Composable
fun ArticleCategoryScreen(
    categoryId: Int,
    categoryName: String,
) {
    val navController = LocalNavHostController.current
    val viewModel: ArticleListViewModel = viewModel(key = "article_category_$categoryId")
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var isResolving by remember(categoryId) { mutableStateOf(true) }
    var resolveError by remember(categoryId) { mutableStateOf<String?>(null) }
    var title by remember(categoryId) { mutableStateOf(decodeCategoryName(categoryName)) }
    var reloadKey by remember(categoryId) { mutableIntStateOf(0) }

    LaunchedEffect(categoryId, reloadKey) {
        isResolving = true
        resolveError = null

        ArticleRepository.getCategories()
            .onSuccess { categories ->
                title = categories
                    .firstOrNull { it.id == categoryId }
                    ?.name
                    ?.takeIf { it.isNotBlank() }
                    ?: decodeCategoryName(categoryName)

                viewModel.start(
                    categoryIds = ArticleRepository.resolveCategoryIds(categories, categoryId),
                )
                isResolving = false
            }
            .onFailure { throwable ->
                resolveError = throwable.message ?: "Gagal memuat kategori"
                isResolving = false
            }
    }

    Scaffold(
        topBar = {
            AppBar(
                titleContent = {
                    Text(
                        text = title,
                        style = typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                isResolving -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = colorScheme.primary,
                    )
                }

                resolveError != null -> {
                    ArticleErrorState(
                        message = resolveError ?: "",
                        onRetry = { reloadKey++ },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                else -> {
                    ArticleListContent(
                        state = state,
                        onArticleClick = { articleId ->
                            navController.safeNavigate(Routes.ARTICLE.arg(articleId))
                        },
                        onRefresh = viewModel::refresh,
                        onRetry = viewModel::retry,
                        onLoadMore = viewModel::loadMore,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private fun decodeCategoryName(value: String): String =
    runCatching { Uri.decode(value) }.getOrDefault(value)

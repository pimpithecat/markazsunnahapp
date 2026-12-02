package com.alfaazplus.sunnah.articles.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.IndexMenuButton
import com.alfaazplus.sunnah.ui.components.IndexMenuItem
import com.alfaazplus.sunnah.ui.components.common.AppBar
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticlesHomeScreen(onArticleClick: (Int) -> Unit) {
    val navController = LocalNavHostController.current
    val viewModel: ArticlesViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= listState.layoutInfo.totalItemsCount - 3
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    Scaffold(
        // The bottom navigation bar is provided by MainScreen and already handles
        // the navigation-bar inset. Including it here too leaves an empty band
        // between the list and the bar on the Home tab only.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        topBar = {
            AppBar(
                showNavigationIcon = false,
                titleContent = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.logo_markaz),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.size(32.dp),
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = colorScheme.onSurface,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { navController.safeNavigate(Routes.ARTICLES_SEARCH) },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = stringResource(R.string.articles_open_search),
                        )
                    }

                    IndexMenuButton(
                        extraItems = listOf(
                            IndexMenuItem(
                                icon = R.drawable.ic_square_menu,
                                title = R.string.articles_categories_title,
                                onClick = {
                                    navController.safeNavigate(Routes.ARTICLES_CATEGORIES)
                                },
                            ),
                            IndexMenuItem(
                                icon = R.drawable.ic_bookmark,
                                title = R.string.articles_saved_title,
                                onClick = {
                                    navController.safeNavigate(Routes.ARTICLES_SAVED)
                                },
                            ),
                        ),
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
                state.isInitialLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = colorScheme.primary,
                    )
                }

                state.articles.isEmpty() && state.error != null -> {
                    ArticleErrorState(
                        message = state.error ?: "",
                        onRetry = viewModel::retry,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                else -> {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = viewModel::refresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 12.dp,
                                end = 16.dp,
                                bottom = 24.dp,
                            ),
                        ) {
                            items(state.articles, key = { it.id }) { article ->
                                ArticleCard(
                                    article = article,
                                    onClick = { onArticleClick(article.id) },
                                )
                            }

                            item {
                                when {
                                    state.isLoadingMore -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.dp,
                                                color = colorScheme.primary,
                                            )
                                        }
                                    }

                                    state.error != null -> {
                                        ArticleErrorState(
                                            message = state.error ?: "",
                                            onRetry = viewModel::retry,
                                        )
                                    }

                                    state.articles.isNotEmpty() &&
                                            state.currentPage >= state.totalPages -> {
                                        Text(
                                            text = stringResource(R.string.all_articles_loaded),
                                            style = typography.bodySmall,
                                            color = colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

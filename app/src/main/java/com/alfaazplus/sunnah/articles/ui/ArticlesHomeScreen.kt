package com.alfaazplus.sunnah.articles.ui

import com.alfaazplus.sunnah.ui.theme.MarkazPalette
import com.alfaazplus.sunnah.ui.utils.ThemeUtils
import com.alfaazplus.sunnah.ui.theme.MarkazShapes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
fun ArticlesHomeScreen(
    onArticleClick: (Int) -> Unit,
    onOpenHadith: () -> Unit,
) {
    val navController = LocalNavHostController.current
    val context = LocalContext.current
    val viewModel: ArticlesViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val isDarkTheme = ThemeUtils.observeDarkTheme()

    LaunchedEffect(Unit) {
        viewModel.start(context)
    }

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
                containerColor = colorScheme.surface,
                contentColor = colorScheme.onSurface,
                bottomAccentColor = if (isDarkTheme) {
                    MarkazPalette.GoldBrand.copy(alpha = 0.35f)
                } else {
                    MarkazPalette.GoldTagline.copy(alpha = 0.5f)
                },
                titleContent = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(
                                if (isDarkTheme) R.drawable.cropped_logo1_dark else R.drawable.cropped_logo1
                            ),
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
                state.isInitialLoading && state.articles.isEmpty() -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = colorScheme.primary,
                    )
                }

                state.articles.isEmpty() && state.isOffline -> {
                    ArticlesOfflineState(
                        onOpenSaved = { navController.safeNavigate(Routes.ARTICLES_SAVED) },
                        onOpenHadith = onOpenHadith,
                        onRetry = viewModel::retry,
                        modifier = Modifier.align(Alignment.Center),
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
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (state.isOffline) {
                            OfflineFeedBanner(
                                onOpenSaved = { navController.safeNavigate(Routes.ARTICLES_SAVED) },
                            )
                        }

                        PullToRefreshBox(
                            isRefreshing = state.isRefreshing,
                            onRefresh = viewModel::refresh,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            LazyColumn(
                                state = listState,
                                contentPadding = ArticleListDefaults.contentPadding,
                                verticalArrangement = Arrangement.spacedBy(ArticleListDefaults.spacing),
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
}

@Composable
private fun OfflineFeedBanner(onOpenSaved: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colorScheme.secondaryContainer)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cloud_off),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.articles_offline_banner),
            style = typography.bodySmall,
            color = colorScheme.onSecondaryContainer,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onOpenSaved) {
            Text(
                text = stringResource(R.string.articles_saved_title),
                style = typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ArticlesOfflineState(
    onOpenSaved: () -> Unit,
    onOpenHadith: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(colorScheme.primary.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_cloud_off),
                contentDescription = null,
                modifier = Modifier.size(42.dp),
                tint = colorScheme.primary,
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(R.string.articles_offline_title),
            style = typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.articles_offline_message),
            style = typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onOpenSaved,
            modifier = Modifier.fillMaxWidth(),
            shape = MarkazShapes.small,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_bookmark),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.articles_open_saved))
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onOpenHadith,
            modifier = Modifier.fillMaxWidth(),
            shape = MarkazShapes.small,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_book),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.articles_open_hadith))
        }

        Spacer(modifier = Modifier.height(4.dp))

        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.articles_retry))
        }
    }
}

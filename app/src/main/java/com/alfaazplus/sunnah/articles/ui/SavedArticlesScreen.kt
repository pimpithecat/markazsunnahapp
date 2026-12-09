package com.alfaazplus.sunnah.articles.ui

import com.alfaazplus.sunnah.ui.theme.MarkazShapes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.components.common.MarkazEmptyState
import com.alfaazplus.sunnah.articles.data.ArticleBookmark
import com.alfaazplus.sunnah.articles.data.ArticleBookmarkStore
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.common.AppBar
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes

@Composable
fun SavedArticlesScreen() {
    val navController = LocalNavHostController.current
    val bookmarks by ArticleBookmarkStore.bookmarks.collectAsStateWithLifecycle()
    val isLoaded by ArticleBookmarkStore.isLoaded.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        ArticleBookmarkStore.ensureLoaded()
    }

    Scaffold(
        topBar = {
            AppBar(title = stringResource(R.string.articles_saved_title))
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                !isLoaded -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = ArticleListDefaults.contentPadding,
                        verticalArrangement = Arrangement.spacedBy(ArticleListDefaults.spacing),
                    ) {
                        items(4) { ArticleCardSkeleton() }
                    }
                }

                bookmarks.isEmpty() -> {
                    SavedArticlesEmptyState(
                        modifier = Modifier.align(Alignment.Center),
                        onExplore = {
                            if (!navController.popBackStack(Routes.MAIN, false)) {
                                navController.safeNavigate(Routes.MAIN)
                            }
                        },
                    )
                }

                else -> {
                    LazyColumn(
                        contentPadding = ArticleListDefaults.contentPadding,
                        verticalArrangement = Arrangement.spacedBy(ArticleListDefaults.spacing),
                    ) {
                        items(bookmarks, key = { it.id }) { bookmark ->
                            SavedArticleCard(
                                bookmark = bookmark,
                                onClick = {
                                    navController.safeNavigate(Routes.ARTICLE.arg(bookmark.id))
                                },
                                onDelete = {
                                    ArticleBookmarkStore.removeAsync(bookmark.id)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedArticleCard(
    bookmark: ArticleBookmark,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = MarkazShapes.medium,
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val imageUrl = bookmark.imageUrl?.takeIf { it.isNotBlank() }

            if (imageUrl != null) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = bookmark.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(MarkazShapes.small),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(MarkazShapes.small)
                        .background(colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_book),
                        contentDescription = null,
                        tint = colorScheme.outline,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (bookmark.categories.isNotEmpty()) {
                    Text(
                        text = bookmark.categories.joinToString(" · ").uppercase(),
                        style = typography.labelSmall,
                        color = colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = bookmark.title,
                    style = typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val author = bookmark.authorName?.trim()?.takeIf { it.isNotEmpty() }
                val footer = listOfNotNull(
                    author,
                    formatArticleDate(bookmark.date).takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                if (footer.isNotBlank()) {
                    Text(
                        text = footer,
                        style = typography.labelSmall.copy(fontSize = 11.sp),
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(onClick = onDelete) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.articles_saved_remove),
                    tint = colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun SavedArticlesEmptyState(
    modifier: Modifier = Modifier,
    onExplore: () -> Unit,
) {
    MarkazEmptyState(
        title = stringResource(R.string.articles_saved_empty),
        message = stringResource(R.string.articles_saved_empty_desc),
        iconRes = R.drawable.ic_bookmark,
        actionLabel = stringResource(R.string.articles_saved_explore),
        onAction = onExplore,
        modifier = modifier,
    )
}

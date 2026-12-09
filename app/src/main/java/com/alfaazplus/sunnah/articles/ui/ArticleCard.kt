package com.alfaazplus.sunnah.articles.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.articles.data.ArticleSummary
import com.alfaazplus.sunnah.ui.components.common.MarkazChip
import com.alfaazplus.sunnah.ui.components.common.MarkazSkeleton
import com.alfaazplus.sunnah.ui.components.common.MarkazSkeletonLine
import com.alfaazplus.sunnah.ui.components.common.MarkazErrorState
import com.alfaazplus.sunnah.ui.theme.Lusitana
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazPillShape
import com.alfaazplus.sunnah.ui.theme.MarkazRadius
import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazTheme
import com.alfaazplus.sunnah.ui.utils.ThemeUtils

/** Shared spacing for every ArticleCard list (home, category, search, saved). */
object ArticleListDefaults {
    val contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    val spacing = 12.dp
}

/**
 * Article / fatwa card per DESIGN.md §6: 18 dp radius, brand-soft category
 * chip, Lusitana title, two-line excerpt and a muted footer.
 */
@Composable
fun ArticleCard(article: ArticleSummary, onClick: () -> Unit) {
    val colors = LocalMarkazColors.current
    val isDarkTheme = ThemeUtils.observeDarkTheme()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(1.dp, MarkazShapes.medium)
            .clip(MarkazShapes.medium)
            .background(colorScheme.surface)
            .border(1.dp, colors.line, MarkazShapes.medium)
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            article.categories.firstOrNull()?.let { category ->
                MarkazChip(
                    text = category.uppercase(),
                    containerColor = colors.goldSoft,
                    contentColor = if (isDarkTheme) colors.goldBrand else colors.goldInk,
                    compact = true,
                )
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = Lusitana,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                ),
                color = colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (article.excerpt.isNotBlank()) {
                Text(
                    text = article.excerpt,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    ),
                    color = colors.ink2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val author = article.authorName?.trim()?.takeIf { it.isNotEmpty() }
            val footer = listOfNotNull(
                author,
                formatArticleDate(article.date).takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            Text(
                text = footer,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = colors.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        article.imageUrl?.let { imageUrl ->
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun ArticleErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MarkazErrorState(
        message = message,
        onRetry = onRetry,
        retryLabel = stringResource(R.string.articles_retry),
        modifier = modifier,
    )
}

@Preview(showBackground = true, widthDp = 380, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun ArticleCardPreview() {
    MarkazTheme {
        ArticleCard(
            article = ArticleSummary(
                id = 1,
                title = "HADIS KE-1 AL-ARBAIN: NIAT DALAM BERAMAL, UNTUK APA?",
                excerpt = "Niat adalah pondasi setiap amal. Artikel ini membahas kedudukan niat dan pengaruhnya pada amal seorang hamba.",
                date = "2026-12-05",
                imageUrl = null,
                categories = listOf("Syarah Hadis"),
            ),
            onClick = {},
        )
    }
}

@Composable
fun ArticleCardSkeleton(modifier: Modifier = Modifier) {
    val colors = LocalMarkazColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MarkazShapes.medium)
            .background(colorScheme.surface)
            .border(1.dp, colors.line, MarkazShapes.medium)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            MarkazSkeleton(
                modifier = Modifier.size(width = 78.dp, height = 22.dp),
                shape = MarkazPillShape,
            )
            Spacer(Modifier.size(10.dp))
            MarkazSkeletonLine()
            Spacer(Modifier.size(7.dp))
            MarkazSkeletonLine(0.82f)
            Spacer(Modifier.size(7.dp))
            MarkazSkeletonLine(0.5f)
        }
        MarkazSkeleton(
            modifier = Modifier.size(76.dp),
            shape = RoundedCornerShape(MarkazRadius.sm),
        )
    }
}

@Preview(
    showBackground = true,
    widthDp = 380,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ArticleCardDarkPreview() {
    MarkazTheme(darkTheme = true) {
        ArticleCard(
            article = ArticleSummary(
                id = 2,
                title = "HADIS KE-8 AL-ARBAIN: LINDUNGI DARAH DAN HARTA",
                excerpt = "Penjelasan tentang kehormatan darah dan harta seorang muslim.",
                date = "2026-12-05",
                imageUrl = null,
                categories = listOf("Syarah Hadis"),
            ),
            onClick = {},
        )
    }
}

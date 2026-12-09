package com.alfaazplus.sunnah.ui.components.common

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazMetrics
import com.alfaazplus.sunnah.ui.theme.MarkazPillShape
import com.alfaazplus.sunnah.ui.theme.MarkazRadius
import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazSpacing
import com.alfaazplus.sunnah.ui.theme.MarkazTheme

/** Segmented tabs styled per DESIGN.md §5 (34 dp pills on a rounded well). */
@Composable
fun MarkazSegmentedTabs(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalMarkazColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MarkazShapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, colors.line, MarkazShapes.small)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(MarkazRadius.xs))
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(1.dp, RoundedCornerShape(MarkazRadius.xs))
                                .background(MaterialTheme.colorScheme.surface)
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) colors.brandUi else colors.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Warm paper block for Qur'an/hadith quotations. */
@Composable
fun MarkazChip(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    compact: Boolean = false,
) {
    val colors = LocalMarkazColors.current
    Box(
        modifier = modifier
            .height(if (compact) 24.dp else 28.dp)
            .clip(MarkazPillShape)
            .background(containerColor ?: colors.brandSoft)
            .padding(horizontal = if (compact) 8.dp else 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = contentColor ?: colors.brandUi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MarkazEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    iconRes: Int = R.drawable.ic_book,
    iconPainter: Painter? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = LocalMarkazColors.current
    Column(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 340.dp)
            .fillMaxWidth()
            .clip(MarkazShapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, colors.lineStrong, MarkazShapes.medium)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MarkazSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(MarkazRadius.sm))
                .background(colors.brandSoft),
            contentAlignment = Alignment.Center,
        ) {
            if (iconPainter != null) {
                Icon(
                    painter = iconPainter,
                    contentDescription = null,
                    tint = colors.brandUi,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = colors.brandUi,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                lineHeight = 20.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (message.isNotBlank()) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                ),
                color = colors.ink2,
                textAlign = TextAlign.Center,
            )
        }
        if (actionLabel != null && onAction != null) {
            FilledTonalButton(
                onClick = onAction,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = colors.brandSoft,
                    contentColor = colors.brandUi,
                ),
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun MarkazErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String = "Coba lagi",
) {
    val colors = LocalMarkazColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MarkazShapes.medium)
            .background(colors.dangerSoft)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MarkazSpacing.sm),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.danger,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetry) {
            Text(retryLabel, color = colors.danger)
        }
    }
}

/** Shimmering placeholder used by list/detail loading states. */
@Composable
fun MarkazSkeleton(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(MarkazRadius.sm),
) {
    val colors = LocalMarkazColors.current
    val transition = rememberInfiniteTransition(label = "markaz-skeleton")
    val offset by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "markaz-skeleton-offset",
    )
    val brush = Brush.linearGradient(
        colors = listOf(colors.skeletonBase, colors.skeletonShine, colors.skeletonBase),
        start = Offset(offset * 600f, 0f),
        end = Offset(offset * 600f + 600f, 600f),
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(brush),
    )
}

@Composable
fun MarkazSkeletonLine(widthFraction: Float = 1f, height: Dp = 12.dp) {
    MarkazSkeleton(
        modifier = Modifier
            .fillMaxWidth(widthFraction)
            .height(height),
        shape = RoundedCornerShape(MarkazRadius.xs),
    )
}

@Preview(showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun MarkazComponentsPreview() {
    MarkazTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MarkazSegmentedTabs(
                items = listOf("Hadis", "Kitab", "Ulama"),
                selectedIndex = 0,
                onSelect = {},
            )
            MarkazChip("Syarah Hadis")
            MarkazEmptyState(
                title = "Belum ada artikel",
                message = "Artikel akan muncul di sini.",
                actionLabel = "Muat ulang",
                onAction = {},
            )
            MarkazSkeletonLine()
            MarkazSkeletonLine(0.7f)
        }
    }
}

@Preview(showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MarkazComponentsDarkPreview() {
    MarkazTheme(darkTheme = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MarkazSegmentedTabs(
                items = listOf("Hadis", "Kitab", "Ulama"),
                selectedIndex = 1,
                onSelect = {},
            )
            MarkazChip("Syarah Hadis")
            MarkazSkeletonLine()
        }
    }
}

@Suppress("unused")
private val previewTouchHeight = MarkazMetrics.touchMin

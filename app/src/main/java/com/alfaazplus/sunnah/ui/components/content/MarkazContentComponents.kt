package com.alfaazplus.sunnah.ui.components.content

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.theme.ArabicFontStyle
import com.alfaazplus.sunnah.ui.theme.Lusitana
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazGradients
import com.alfaazplus.sunnah.ui.theme.MarkazRadius
import com.alfaazplus.sunnah.ui.theme.MarkazSpacing
import com.alfaazplus.sunnah.ui.theme.MarkazTheme
import com.alfaazplus.sunnah.ui.theme.arabicTextStyle

/** Editorial dalil box: warm paper, gold 3 dp rule, RTL Arabic, Lusitana translation. */
@Composable
fun DalilBlock(
    arabic: String,
    translation: String,
    source: String? = null,
    modifier: Modifier = Modifier,
    arabicFont: ArabicFontStyle = ArabicFontStyle.Classic,
) {
    val colors = LocalMarkazColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(
                RoundedCornerShape(
                    topEnd = MarkazRadius.md,
                    bottomEnd = MarkazRadius.md,
                )
            )
            .background(MarkazGradients.paper(colors))
            .drawBehind {
                drawRect(
                    color = com.alfaazplus.sunnah.ui.theme.MarkazPalette.GoldTagline,
                    size = size.copy(width = 3.dp.toPx()),
                )
            }
            .padding(
                start = MarkazSpacing.lg + 3.dp,
                end = MarkazSpacing.lg,
                top = MarkazSpacing.lg,
                bottom = MarkazSpacing.lg,
            ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = arabic,
                    style = arabicTextStyle(
                        style = arabicFont,
                        fontSize = 24.sp,
                        lineHeightMultiplier = 2.05f,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = translation,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = Lusitana,
                    fontSize = 14.5.sp,
                    lineHeight = 24.sp,
                ),
                color = colors.ink2,
            )
            if (!source.isNullOrBlank()) {
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                    color = colors.goldInk,
                )
            }
        }
    }
}

/** Audio kajian mini-player from DESIGN.md §6. */
@Composable
fun AudioMiniPlayer(
    title: String,
    subtitle: String,
    progress: Float = 0.42f,
    isPlaying: Boolean = true,
    onPlayPause: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalMarkazColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MarkazRadius.md))
            .background(MarkazGradients.hero(colors))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(MarkazRadius.full))
                .background(colors.goldBrand)
                .clickable(onClick = onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
                ),
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                tint = colors.brandPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                ),
                color = colors.onBrand,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                color = colors.onBrand.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(MarkazRadius.full))
                    .background(colors.onBrand.copy(alpha = 0.20f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(colors.goldBrand),
                )
            }
        }
    }
}

/** Horizontal official lockup (light/dark drawable is selected by resource qualifier). */
@Composable
fun MarkazBrandLockup(
    modifier: Modifier = Modifier,
    showTagline: Boolean = true,
) {
    Image(
        painter = painterResource(
            id = if (showTagline) {
                R.drawable.logo_markazsunnah_tagline
            } else {
                R.drawable.logo_markazsunnah_horizontal
            }
        ),
        contentDescription = "Markaz Sunnah",
        contentScale = ContentScale.Fit,
        modifier = modifier.height(if (showTagline) 36.dp else 44.dp),
    )
}

@Preview(showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_NO)
@Composable
private fun DalilBlockPreview() {
    MarkazTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            DalilBlock(
                arabic = "مَنْ سَلَكَ طَرِيقًا يَلْتَمِسُ فِيهِ عِلْمًا سَهَّلَ اللَّهُ لَهُ بِهِ طَرِيقًا إِلَى الْجَنَّةِ",
                translation = "“Barangsiapa menempuh suatu jalan untuk mencari ilmu, maka Allah akan mudahkan baginya jalan menuju surga.”",
                source = "HR. Muslim no. 2699 · Bab Keutamaan Ilmu",
            )
            AudioMiniPlayer(
                title = "Kajian Kitab Tauhid — Bab 1",
                subtitle = "Ustadz Ahmad · 32 menit",
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun DalilBlockDarkPreview() {
    MarkazTheme(darkTheme = true) {
        Column(modifier = Modifier.padding(16.dp)) {
            DalilBlock(
                arabic = "إِنَّمَا الْأَعْمَالُ بِالنِّيَّاتِ",
                translation = "“Sesungguhnya amal itu tergantung niatnya.”",
                source = "HR. Bukhari no. 1",
            )
        }
    }
}


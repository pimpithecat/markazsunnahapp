package com.alfaazplus.sunnah.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.alfaazplus.sunnah.R

/**
 * Design System v2.0 typography.
 *
 * Lusitana = display/editorial headings. Open Sans = all UI/body text.
 * Arabic context fonts are exposed separately so the reader, articles and
 * mushaf can pick the right script without changing the Latin type scale.
 */
val Lusitana = FontFamily(
    Font(R.font.lusitana_regular, weight = FontWeight.Normal),
    Font(R.font.lusitana_bold, weight = FontWeight.Bold),
)

val OpenSans = FontFamily(
    Font(R.font.open_sans_regular, weight = FontWeight.Normal),
    Font(R.font.open_sans_semibold, weight = FontWeight.SemiBold),
    Font(R.font.open_sans_bold, weight = FontWeight.Bold),
    Font(R.font.open_sans_extrabold, weight = FontWeight.ExtraBold),
)

val LpmqIsepMisbah = FontFamily(
    Font(R.font.lpmq_isep_misbah, weight = FontWeight.Normal),
)

val NotoNaskhArabic = FontFamily(
    Font(R.font.noto_naskh_arabic_regular, weight = FontWeight.Normal),
    Font(R.font.noto_naskh_arabic_semibold, weight = FontWeight.SemiBold),
    Font(R.font.noto_naskh_arabic_bold, weight = FontWeight.Bold),
)

val Amiri = FontFamily(
    Font(R.font.amiri_regular, weight = FontWeight.Normal),
    Font(R.font.amiri_bold, weight = FontWeight.Bold),
)

val UthmanTahaNaskh = FontFamily(
    Font(R.font.uthman_taha_naskh_regular, weight = FontWeight.Normal),
    Font(R.font.uthman_taha_naskh_bold, weight = FontWeight.Bold),
)

// Translation-script fonts kept from the original app.
val fontUrdu by lazy {
    FontFamily(Font(R.font.noto_nastaliq_urdu_regular, weight = FontWeight.Normal))
}

val fontBengali by lazy {
    FontFamily(
        Font(R.font.noto_serif_bengali_regular, weight = FontWeight.Normal),
        Font(R.font.noto_serif_bengali_bold, weight = FontWeight.Bold),
    )
}

// Backwards-compatible aliases used by the reader.
val appFontFamilyTitle = Lusitana
val appFontFamily = OpenSans
val fontUthmani = UthmanTahaNaskh
val fontArabicUi = NotoNaskhArabic

enum class ArabicFontStyle {
    Ui,
    MushafIndonesia,
    Classic,
    Madinah,
}

fun arabicFontFamily(style: ArabicFontStyle): FontFamily = when (style) {
    ArabicFontStyle.Ui -> NotoNaskhArabic
    ArabicFontStyle.MushafIndonesia -> LpmqIsepMisbah
    ArabicFontStyle.Classic -> Amiri
    ArabicFontStyle.Madinah -> UthmanTahaNaskh
}

/**
 * Arabic text style with correct RTL direction and generous line height.
 * Use with `Text(style = arabicTextStyle(...))`; TextDirection.Rtl keeps
 * harakat and punctuation in the right place.
 */
fun arabicTextStyle(
    style: ArabicFontStyle = ArabicFontStyle.Ui,
    fontSize: TextUnit = 24.sp,
    lineHeightMultiplier: Float = 2.05f,
    fontWeight: FontWeight? = null,
): TextStyle = TextStyle(
    fontFamily = arabicFontFamily(style),
    fontSize = fontSize,
    lineHeight = fontSize * lineHeightMultiplier,
    fontWeight = fontWeight,
    textDirection = TextDirection.Rtl,
    platformStyle = PlatformTextStyle(includeFontPadding = true),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
        mode = LineHeightStyle.Mode.Tight,
    ),
)

private val platformTextStyle = PlatformTextStyle(false)

val tightTextStyle = TextStyle(
    lineHeightStyle = LineHeightStyle.Default.copy(
        mode = LineHeightStyle.Mode.Tight,
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both,
    ),
    platformStyle = PlatformTextStyle(includeFontPadding = true),
)

val MarkazTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Lusitana,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        platformStyle = platformTextStyle,
    ),
    displayMedium = TextStyle(
        fontFamily = Lusitana,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        platformStyle = platformTextStyle,
    ),
    displaySmall = TextStyle(
        fontFamily = Lusitana,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        platformStyle = platformTextStyle,
    ),
    headlineLarge = TextStyle(
        fontFamily = Lusitana,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        platformStyle = platformTextStyle,
    ),
    headlineMedium = TextStyle(
        fontFamily = Lusitana,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        platformStyle = platformTextStyle,
    ),
    headlineSmall = TextStyle(
        fontFamily = Lusitana,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        platformStyle = platformTextStyle,
    ),
    titleLarge = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        platformStyle = platformTextStyle,
    ),
    titleMedium = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        platformStyle = platformTextStyle,
    ),
    titleSmall = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        platformStyle = platformTextStyle,
    ),
    bodyLarge = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp,
        platformStyle = platformTextStyle,
    ),
    bodyMedium = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp,
        platformStyle = platformTextStyle,
    ),
    bodySmall = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        platformStyle = platformTextStyle,
    ),
    labelLarge = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        platformStyle = platformTextStyle,
    ),
    labelMedium = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        platformStyle = platformTextStyle,
    ),
    labelSmall = TextStyle(
        fontFamily = OpenSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        platformStyle = platformTextStyle,
    ),
)

@Composable
fun getAppTypography(): Typography = MarkazTypography

val type @Composable get() = MaterialTheme.typography

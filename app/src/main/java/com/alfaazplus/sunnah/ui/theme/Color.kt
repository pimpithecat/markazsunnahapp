package com.alfaazplus.sunnah.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Markaz Sunnah Design System v2.0 — canonical color tokens.
 *
 * Source: design-system/tokens.json + DESIGN.md. Do not add ad-hoc colors to
 * UI code; use MaterialTheme.colorScheme or LocalMarkazColors.
 */
object MarkazPalette {
    // Primary — Kitab Navy
    val BrandSoft = Color(0xFFE8EEF6)
    val BrandUi = Color(0xFF1E4D8C)
    val BrandPrimary = Color(0xFF041E42)
    val BrandDeep = Color(0xFF021229)
    val BrandStrong = Color(0xFF031733)
    val BrandUiDark = Color(0xFF7BA7E0)
    val BrandSoftDark = Color(0x297BA7E0)

    // Secondary — Sunnah & Hikmah Gold
    val GoldSoft = Color(0xFFFBF5E6)
    val GoldBrand = Color(0xFFDABC7E)
    val GoldTagline = Color(0xFFCC9D39)
    val GoldInk = Color(0xFF825D12)
    val GoldInkDark = Color(0xFFE8D2A0)
    val GoldSoftDark = Color(0x24DABC7E)

    // Accent — Slate Steel
    val AccentSoft = Color(0xFFE6F2F5)
    val AccentMid = Color(0xFF3B82A6)
    val AccentUi = Color(0xFF1B5E7A)
    val AccentDeep = Color(0xFF0E3B50)
    val AccentUiDark = Color(0xFF63B3D1)
    val AccentSoftDark = Color(0x2663B3D1)

    // Neutrals — Canvas & Ink
    val Canvas = Color(0xFFFFFFFF)
    val Elevated = Color(0xFFF7F9FC)
    val Ink = Color(0xFF0B1726)
    val Ink2 = Color(0xFF334459)
    val Muted = Color(0xFF4E5D70)
    val Line = Color(0x17041E42)
    val LineStrong = Color(0x29041E42)

    val BgDark = Color(0xFF060D18)
    val SurfaceDark = Color(0xFF0E1B2E)
    val ElevatedDark = Color(0xFF0B1526)
    val InkDark = Color(0xFFEDF2F8)
    val Ink2Dark = Color(0xFFB9C7DA)
    val MutedDark = Color(0xFF899BB3)
    val LineDark = Color(0x17EDF2F8)
    val LineStrongDark = Color(0x29EDF2F8)

    // Semantic — Light
    val Success = Color(0xFF146C43)
    val SuccessSoft = Color(0xFFE7F5EE)
    val Warning = Color(0xFF9A5B00)
    val WarningSoft = Color(0xFFFEF5E6)
    val Danger = Color(0xFFB42318)
    val DangerSoft = Color(0xFFFDECEC)
    val Info = Color(0xFF175CD3)
    val InfoSoft = Color(0xFFEAF2FD)

    // Semantic — Dark
    val SuccessDark = Color(0xFF4FD196)
    val SuccessSoftDark = Color(0x264FD196)
    val WarningDark = Color(0xFFF5B841)
    val WarningSoftDark = Color(0x26F5B841)
    val DangerDark = Color(0xFFF97066)
    val DangerSoftDark = Color(0x29F97066)
    val InfoDark = Color(0xFF6DA8F8)
    val InfoSoftDark = Color(0x296DA8F8)

    // Disabled & skeleton
    val DisabledBg = Color(0xFFEEF2F7)
    val DisabledInk = Color(0xFF8B99AB)
    val SkeletonBase = Color(0xFFE9EFF6)
    val SkeletonShine = Color(0xFFF6F9FC)
    val DisabledBgDark = Color(0x0FEDF2F8)
    val DisabledInkDark = Color(0xFF5A6C82)
    val SkeletonBaseDark = Color(0xFF13233B)
    val SkeletonShineDark = Color(0xFF1C3152)

    // Editorial paper + hero gradients
    val PaperStart = Color(0xFFFCF7EA)
    val PaperEnd = Color(0xFFF6ECD2)
    val PaperStartDark = Color(0x24DABC7E)
    val PaperEndDark = Color(0x0FDABC7E)
    val HeroStart = Color(0xFF143A6E)
    val HeroEnd = Color(0xFF041E42)
    val HeroEndDark = Color(0xFF030811)
}

val MarkazLightColorScheme = lightColorScheme(
    primary = MarkazPalette.BrandPrimary,
    onPrimary = Color(0xFFF4F7FB),
    primaryContainer = MarkazPalette.BrandSoft,
    onPrimaryContainer = MarkazPalette.BrandUi,
    inversePrimary = MarkazPalette.BrandUi,
    secondary = MarkazPalette.GoldInk,
    onSecondary = Color.White,
    secondaryContainer = MarkazPalette.GoldSoft,
    onSecondaryContainer = MarkazPalette.GoldInk,
    tertiary = MarkazPalette.AccentUi,
    onTertiary = Color.White,
    tertiaryContainer = MarkazPalette.AccentSoft,
    onTertiaryContainer = MarkazPalette.AccentDeep,
    background = MarkazPalette.Canvas,
    onBackground = MarkazPalette.Ink,
    surface = MarkazPalette.Canvas,
    onSurface = MarkazPalette.Ink,
    surfaceVariant = MarkazPalette.Elevated,
    onSurfaceVariant = MarkazPalette.Muted,
    surfaceTint = MarkazPalette.BrandPrimary,
    inverseSurface = MarkazPalette.Ink2,
    inverseOnSurface = Color(0xFFF4F7FB),
    error = MarkazPalette.Danger,
    onError = Color.White,
    errorContainer = MarkazPalette.DangerSoft,
    onErrorContainer = Color(0xFF7A271A),
    outline = Color(0xFF8B99AB),
    outlineVariant = Color(0xFFE3E9F1),
    scrim = Color.Black,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFEFF3F8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = MarkazPalette.Elevated,
    surfaceContainer = MarkazPalette.Elevated,
    surfaceContainerHigh = Color(0xFFEFF3F8),
    surfaceContainerHighest = MarkazPalette.SkeletonBase,
)

val MarkazDarkColorScheme = darkColorScheme(
    primary = MarkazPalette.BrandUiDark,
    onPrimary = MarkazPalette.BrandPrimary,
    primaryContainer = Color(0xFF143A6E),
    onPrimaryContainer = MarkazPalette.InkDark,
    inversePrimary = MarkazPalette.BrandPrimary,
    secondary = MarkazPalette.GoldBrand,
    onSecondary = MarkazPalette.BrandPrimary,
    secondaryContainer = Color(0xFF2B2415),
    onSecondaryContainer = MarkazPalette.GoldInkDark,
    tertiary = MarkazPalette.AccentUiDark,
    onTertiary = Color(0xFF041E42),
    tertiaryContainer = Color(0xFF0A2534),
    onTertiaryContainer = Color(0xFFD7F0F8),
    background = MarkazPalette.BgDark,
    onBackground = MarkazPalette.InkDark,
    surface = MarkazPalette.SurfaceDark,
    onSurface = MarkazPalette.InkDark,
    surfaceVariant = MarkazPalette.ElevatedDark,
    onSurfaceVariant = MarkazPalette.MutedDark,
    surfaceTint = MarkazPalette.BrandUiDark,
    inverseSurface = MarkazPalette.InkDark,
    inverseOnSurface = MarkazPalette.Ink,
    error = MarkazPalette.DangerDark,
    onError = Color(0xFF2B0705),
    errorContainer = Color(0xFF4A1512),
    onErrorContainer = Color(0xFFFDD8D3),
    outline = Color(0xFF5A6C82),
    outlineVariant = Color(0xFF263449),
    scrim = Color.Black,
    surfaceBright = Color(0xFF1C3152),
    surfaceDim = Color(0xFF050B14),
    surfaceContainerLowest = Color(0xFF050B14),
    surfaceContainerLow = MarkazPalette.ElevatedDark,
    surfaceContainer = MarkazPalette.ElevatedDark,
    surfaceContainerHigh = MarkazPalette.SkeletonBaseDark,
    surfaceContainerHighest = MarkazPalette.SkeletonShineDark,
)

/**
 * Tokens that do not map one-to-one to Material 3 roles.
 */
@Immutable
data class MarkazExtendedColors(
    val brandPrimary: Color,
    val brandDeep: Color,
    val brandUi: Color,
    val brandSoft: Color,
    val goldBrand: Color,
    val goldSoft: Color,
    val goldInk: Color,
    val goldTagline: Color,
    val accentUi: Color,
    val accentSoft: Color,
    val accentMid: Color,
    val accentDeep: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val disabledBg: Color,
    val disabledInk: Color,
    val skeletonBase: Color,
    val skeletonShine: Color,
    val line: Color,
    val lineStrong: Color,
    val ink2: Color,
    val paperStart: Color,
    val paperEnd: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onBrand: Color,
)

val MarkazLightExtendedColors = MarkazExtendedColors(
    brandPrimary = MarkazPalette.BrandPrimary,
    brandDeep = MarkazPalette.BrandDeep,
    brandUi = MarkazPalette.BrandUi,
    brandSoft = MarkazPalette.BrandSoft,
    goldBrand = MarkazPalette.GoldBrand,
    goldSoft = MarkazPalette.GoldSoft,
    goldInk = MarkazPalette.GoldInk,
    goldTagline = MarkazPalette.GoldTagline,
    accentUi = MarkazPalette.AccentUi,
    accentSoft = MarkazPalette.AccentSoft,
    accentMid = MarkazPalette.AccentMid,
    accentDeep = MarkazPalette.AccentDeep,
    success = MarkazPalette.Success,
    successSoft = MarkazPalette.SuccessSoft,
    warning = MarkazPalette.Warning,
    warningSoft = MarkazPalette.WarningSoft,
    danger = MarkazPalette.Danger,
    dangerSoft = MarkazPalette.DangerSoft,
    info = MarkazPalette.Info,
    infoSoft = MarkazPalette.InfoSoft,
    disabledBg = MarkazPalette.DisabledBg,
    disabledInk = MarkazPalette.DisabledInk,
    skeletonBase = MarkazPalette.SkeletonBase,
    skeletonShine = MarkazPalette.SkeletonShine,
    line = MarkazPalette.Line,
    lineStrong = MarkazPalette.LineStrong,
    ink2 = MarkazPalette.Ink2,
    paperStart = MarkazPalette.PaperStart,
    paperEnd = MarkazPalette.PaperEnd,
    heroStart = MarkazPalette.HeroStart,
    heroEnd = MarkazPalette.HeroEnd,
    onBrand = Color(0xFFF4F7FB),
)

val MarkazDarkExtendedColors = MarkazExtendedColors(
    brandPrimary = MarkazPalette.BrandPrimary,
    brandDeep = Color(0xFF030811),
    brandUi = MarkazPalette.BrandUiDark,
    brandSoft = MarkazPalette.BrandSoftDark,
    goldBrand = MarkazPalette.GoldBrand,
    goldSoft = MarkazPalette.GoldSoftDark,
    goldInk = MarkazPalette.GoldInkDark,
    goldTagline = MarkazPalette.GoldBrand,
    accentUi = MarkazPalette.AccentUiDark,
    accentSoft = MarkazPalette.AccentSoftDark,
    accentMid = MarkazPalette.AccentUiDark,
    accentDeep = Color(0xFF0A2534),
    success = MarkazPalette.SuccessDark,
    successSoft = MarkazPalette.SuccessSoftDark,
    warning = MarkazPalette.WarningDark,
    warningSoft = MarkazPalette.WarningSoftDark,
    danger = MarkazPalette.DangerDark,
    dangerSoft = MarkazPalette.DangerSoftDark,
    info = MarkazPalette.InfoDark,
    infoSoft = MarkazPalette.InfoSoftDark,
    disabledBg = MarkazPalette.DisabledBgDark,
    disabledInk = MarkazPalette.DisabledInkDark,
    skeletonBase = MarkazPalette.SkeletonBaseDark,
    skeletonShine = MarkazPalette.SkeletonShineDark,
    line = MarkazPalette.LineDark,
    lineStrong = MarkazPalette.LineStrongDark,
    ink2 = MarkazPalette.Ink2Dark,
    paperStart = MarkazPalette.PaperStartDark,
    paperEnd = MarkazPalette.PaperEndDark,
    heroStart = Color(0xFF123361),
    heroEnd = MarkazPalette.HeroEndDark,
    onBrand = Color(0xFFF4F7FB),
)

val LocalMarkazColors = staticCompositionLocalOf { MarkazLightExtendedColors }

object MarkazGradients {
    fun paper(colors: MarkazExtendedColors): Brush =
        Brush.linearGradient(listOf(colors.paperStart, colors.paperEnd))

    fun hero(colors: MarkazExtendedColors): Brush =
        Brush.linearGradient(
            colors = listOf(colors.heroStart, colors.heroEnd, colors.brandDeep),
        )
}

fun Color.alpha(alpha: Float): Color = copy(alpha = alpha)

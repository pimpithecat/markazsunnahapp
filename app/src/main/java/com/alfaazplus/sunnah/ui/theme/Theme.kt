package com.alfaazplus.sunnah.ui.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.alfaazplus.sunnah.ui.utils.ThemeUtils
import com.alfaazplus.sunnah.ui.utils.app.LocalAppLocale
import com.alfaazplus.sunnah.ui.utils.app.appLocaleFlow

@Composable
fun MarkazTheme(
    darkTheme: Boolean = ThemeUtils.observeDarkTheme(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    val appLocale by appLocaleFlow.collectAsState()
    val colorScheme = if (darkTheme) MarkazDarkColorScheme else MarkazLightColorScheme
    val extendedColors = if (darkTheme) MarkazDarkExtendedColors else MarkazLightExtendedColors

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat
                .getInsetsController(window, view)
                .apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
        }
    }

    CompositionLocalProvider(
        LocalAppLocale provides appLocale,
        LocalMarkazColors provides extendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MarkazTypography,
            shapes = MarkazShapes,
            content = content,
        )
    }
}

/**
 * Backwards-compatible entry point used by MainActivity/OnboardingActivity.
 * Dynamic color and user-selectable palettes are intentionally disabled.
 */
@Composable
fun SunnahAppTheme(content: @Composable () -> Unit) {
    MarkazTheme(content = content)
}

private class DarkThemePreviewParameter : PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean> = sequenceOf(false, true)
}

@Preview(name = "Markaz theme", showBackground = true)
@Composable
private fun MarkazThemePreview(
    @PreviewParameter(DarkThemePreviewParameter::class) dark: Boolean,
) {
    MarkazTheme(darkTheme = dark) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
        ) {
            Text(
                text = "Markaz Sunnah",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

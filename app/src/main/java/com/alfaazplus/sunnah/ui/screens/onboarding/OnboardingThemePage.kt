package com.alfaazplus.sunnah.ui.screens.onboarding

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.components.common.RadioItem
import com.alfaazplus.sunnah.ui.components.content.MarkazBrandLockup
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazSpacing
import com.alfaazplus.sunnah.ui.utils.ThemeUtils
import com.alfaazplus.sunnah.ui.utils.extension.verticalFadingEdge
import kotlinx.coroutines.launch

@Composable
fun OnboardingThemePage() {
    val themeMode = ThemeUtils.observeThemeMode()
    val scope = rememberCoroutineScope()
    val colors = LocalMarkazColors.current

    val modeItems = listOf(
        Triple(ThemeUtils.THEME_MODE_DEFAULT, R.string.system_default, R.string.theme_default_description),
        Triple(ThemeUtils.THEME_MODE_DARK, R.string.dark, R.string.theme_dark_description),
        Triple(ThemeUtils.THEME_MODE_LIGHT, R.string.light, null),
    )

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalFadingEdge(scrollState)
            .verticalScroll(scrollState)
            .padding(MarkazSpacing.sm),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MarkazShapes.medium)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, colors.line, MarkazShapes.medium)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MarkazBrandLockup()
                Text(
                    text = "Kitab Navy · Sunnah Gold",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.goldInk,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    text = "Markaz Sunnah Design System v2.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.ink2,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        modeItems.forEach { (mode, title, description) ->
            RadioItem(
                title = title,
                subtitle = description,
                selected = themeMode == mode,
                onClick = {
                    scope.launch {
                        ThemeUtils.setThemeMode(mode)
                        AppCompatDelegate.setDefaultNightMode(
                            ThemeUtils.resolveThemeModeForDelegate(mode),
                        )
                    }
                },
            )
        }
    }
}

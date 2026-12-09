package com.alfaazplus.sunnah.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.components.common.AppBar
import com.alfaazplus.sunnah.ui.components.content.MarkazBrandLockup
import com.alfaazplus.sunnah.ui.components.settings.SettingsItem
import com.alfaazplus.sunnah.ui.components.settings.ThemeSelectorSheet
import com.alfaazplus.sunnah.ui.theme.LocalMarkazColors
import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazSpacing
import com.alfaazplus.sunnah.ui.utils.ThemeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsThemeScreen() {
    val themeMode = ThemeUtils.observeThemeMode()
    var showThemeBottomSheet by remember { mutableStateOf(false) }
    val colors = LocalMarkazColors.current

    Scaffold(
        topBar = { AppBar(title = stringResource(R.string.app_theme)) },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(MarkazSpacing.md),
        ) {
            SettingsItem(
                title = R.string.theme_mode,
                subtitle = ThemeUtils.resolveThemeModeLabel(themeMode),
            ) { showThemeBottomSheet = true }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp)
                    .clip(MarkazShapes.medium)
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, colors.line, MarkazShapes.medium)
                    .padding(16.dp),
            ) {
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

        ThemeSelectorSheet(showThemeBottomSheet) { showThemeBottomSheet = false }
    }
}

package com.alfaazplus.sunnah.ui.utils

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.theme.MarkazDarkColorScheme
import com.alfaazplus.sunnah.ui.theme.MarkazLightColorScheme
import com.alfaazplus.sunnah.ui.utils.ThemeUtils.observeDarkTheme
import com.alfaazplus.sunnah.ui.utils.shared_preference.DataStoreManager
import com.alfaazplus.sunnah.ui.utils.shared_preference.PrefKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

object ThemeUtils {
    const val THEME_MODE_DEFAULT = "default"
    const val THEME_MODE_LIGHT = "light"
    const val THEME_MODE_DARK = "dark"

    private val KEY_THEME_MODE = PrefKey(stringPreferencesKey("theme_mode"), THEME_MODE_DEFAULT)
    private val KEY_THEME_COLOR = PrefKey(stringPreferencesKey("theme_color"), THEME_COLOR_DEFAULT)
    private val KEY_THEME_DYNAMIC_COLOR = PrefKey(booleanPreferencesKey("theme_dynamic_color"), DEFAULT_DYNAMIC_COLOR)

    const val THEME_COLOR_DEFAULT = "default"
    const val THEME_COLOR_BLUE = "blue"
    const val THEME_COLOR_RED = "red"
    const val THEME_COLOR_PURPLE = "purple"
    const val THEME_COLOR_MONO = "mono"
    const val THEME_COLOR_VIOLET = "violet"
    const val THEME_COLOR_YELLOW = "yellow"

    const val DEFAULT_DYNAMIC_COLOR = false

    /** Dynamic color is intentionally not offered: it would override the brand. */
    fun isDynamicColorSupported(): Boolean = false

    fun resolveThemeModeLabel(themeMode: String): Int {
        return when (themeMode) {
            THEME_MODE_LIGHT -> R.string.light
            THEME_MODE_DARK -> R.string.dark
            else -> R.string.system_default
        }
    }

    @Composable
    fun observeDarkTheme(): Boolean {
        val themeMode = observeThemeMode()

        return when (themeMode) {
            THEME_MODE_LIGHT -> false
            THEME_MODE_DARK -> true
            else -> isSystemInDarkTheme()
        }
    }

    @Composable
    fun observeThemeMode(): String {
        return DataStoreManager.observe(KEY_THEME_MODE)
    }

    fun getThemeMode(): String {
        return DataStoreManager.read(KEY_THEME_MODE)
    }

    suspend fun setThemeMode(themeMode: String) {
        DataStoreManager.write(KEY_THEME_MODE, themeMode)
    }

    @Composable
    fun observeThemeColor(): String {
        return DataStoreManager.observe(KEY_THEME_COLOR)
    }

    suspend fun setThemeColor(themeColor: String) {
        DataStoreManager.write(KEY_THEME_COLOR, themeColor)
    }

    @Composable
    fun observeIsDynamicColor(): Boolean {
        return DataStoreManager.observe(KEY_THEME_DYNAMIC_COLOR)
    }

    suspend fun setDynamicColor(isDynamicColor: Boolean) {
        DataStoreManager.write(KEY_THEME_DYNAMIC_COLOR, isDynamicColor)
    }

    fun themeFlow(): Flow<String> {
        return combine(
            DataStoreManager.flow(KEY_THEME_MODE),
            DataStoreManager.flow(KEY_THEME_COLOR),
            DataStoreManager.flow(KEY_THEME_DYNAMIC_COLOR),
        ) { mode, color, isDynamic ->
            "$mode-$color-$isDynamic"
        }.distinctUntilChanged()
    }

    @Composable
    fun observeColorScheme(context: Context, isDarkTheme: Boolean = observeDarkTheme()): ColorScheme {
        val themeColor = observeThemeColor()
        val isDynamicColor = observeIsDynamicColor()
        return buildColorScheme(context, isDarkTheme, themeColor, isDynamicColor)
    }

    fun colorSchemeFromPreferences(context: Context, isDark: Boolean? = null): ColorScheme {
        return buildColorScheme(
            context,
            isDark ?: isDarkTheme(context),
            DataStoreManager.read(KEY_THEME_COLOR),
            DataStoreManager.read(KEY_THEME_DYNAMIC_COLOR),
        )
    }

    fun widgetAppearancePreferencesFlow(): Flow<Triple<String, String, Boolean>> {
        return combine(
            DataStoreManager.flow(KEY_THEME_MODE),
            DataStoreManager.flow(KEY_THEME_COLOR),
            DataStoreManager.flow(KEY_THEME_DYNAMIC_COLOR),
        ) { mode, color, dynamicColor ->
            Triple(mode, color, dynamicColor)
        }.distinctUntilChanged()
    }

    private fun buildColorScheme(
        context: Context,
        isDarkTheme: Boolean,
        themeColor: String,
        isDynamicColor: Boolean,
    ): ColorScheme {
        // Design System v2.0: one official Markaz palette. Stored color/dynamic
        // preferences are intentionally ignored so older installs converge.
        return if (isDarkTheme) MarkazDarkColorScheme else MarkazLightColorScheme
    }

    /**
     * Dark/light resolution aligned with [observeDarkTheme] (theme mode + system night).
     */
    fun isDarkTheme(context: Context): Boolean {
        return when (getThemeMode()) {
            THEME_MODE_LIGHT -> false
            THEME_MODE_DARK -> true
            else -> {
                val uiMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                uiMode == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }


    fun resolveThemeModeForDelegate(themeMode: String? = null): Int {
        return when (themeMode ?: getThemeMode()) {
            THEME_MODE_DARK -> AppCompatDelegate.MODE_NIGHT_YES
            THEME_MODE_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
    }
}

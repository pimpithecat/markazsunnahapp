package com.alfaazplus.sunnah.ui.screens.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.utils.keys.Routes

sealed class MainScreenBase(
    val route: String,
    @StringRes val resourceId: Int,
    @DrawableRes val icon: Int,
) {
    data object Home : MainScreenBase(Routes.ARTICLES, R.string.home, R.drawable.ic_home)
    data object Hadith : MainScreenBase(Routes.HOME, R.string.hadith_tab, R.drawable.ic_book)
    data object Library : MainScreenBase(Routes.LIBRARY, R.string.library, R.drawable.ic_library)
    data object Search : MainScreenBase(Routes.SEARCH, R.string.search, R.drawable.ic_search)
}

/**
 * Tabs in the order they appear in the bottom bar and in the main pager.
 * Keeping a single list keeps the pager and the bottom bar in sync.
 */
val mainScreens = listOf(
    MainScreenBase.Home,
    MainScreenBase.Hadith,
    MainScreenBase.Search,
    MainScreenBase.Library,
)

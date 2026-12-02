package com.alfaazplus.sunnah.ui.screens.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alfaazplus.sunnah.articles.ui.ArticlesHomeScreen
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.LastCrashReportDialog
import com.alfaazplus.sunnah.ui.components.appbars.MainBottomNavigationBar
import com.alfaazplus.sunnah.ui.components.reader.SettingUpOverlay
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.viewModels.HadithSetupViewModel

@Composable
private fun Content() {
    val rootNavController = LocalNavHostController.current
    val pagerState = rememberPagerState(pageCount = { mainScreens.size })
    val settledPage = pagerState.settledPage
    val setupVm: HadithSetupViewModel = hiltViewModel()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // The hadith database import is only required for the hadith tab. Triggering it from here
    // (instead of from the tab content) keeps the import running while the user swipes away,
    // while still deferring it until the tab is actually opened for the first time.
    LaunchedEffect(Unit) {
        snapshotFlow { pagerState.settledPage }
            .collect { page ->
                // A swipe away from Search should not leave its keyboard or focus behind.
                // Skip this when landing on Search so its own auto-focus still works.
                if (mainScreens[page] != MainScreenBase.Search) {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                }

                if (mainScreens[page] == MainScreenBase.Hadith) {
                    setupVm.initializeHadiths(context)
                }
            }
    }

    Column {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            key = { page -> mainScreens[page].route },
        ) { page ->
            when (mainScreens[page]) {
                MainScreenBase.Home -> ArticlesHomeScreen(
                    onArticleClick = { articleId ->
                        rootNavController.safeNavigate(Routes.ARTICLE.arg(articleId))
                    },
                )

                MainScreenBase.Hadith -> HadithTabScreen()
                MainScreenBase.Search -> SearchScreen(
                    withBackButton = false,
                    // Do not auto-focus while this page is only pre-composed as the
                    // pager scrolls past it: focus would drag the pager onto Search.
                    autoFocus = settledPage == page,
                )
                MainScreenBase.Library -> LibraryScreen()
            }
        }

        MainBottomNavigationBar(pagerState = pagerState)
    }
}

@Composable
private fun HadithTabScreen(
    setupVm: HadithSetupViewModel = hiltViewModel(),
) {
    val isSettingUp by setupVm.isSettingUp.collectAsStateWithLifecycle()
    val setupOverlay by setupVm.setupOverlay.collectAsStateWithLifecycle()

    if (isSettingUp) {
        SettingUpOverlay(state = setupOverlay)
    } else {
        HomeScreen()
    }
}

@Composable
fun MainScreen() {
    Content()
    LastCrashReportDialog()
}

package com.alfaazplus.sunnah.ui.screens.main

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.alfaazplus.sunnah.widget.WidgetPinHelper
import com.alfaazplus.sunnah.widget.WidgetPromoSheet
import kotlinx.coroutines.launch

@Composable
private fun Content() {
    val rootNavController = LocalNavHostController.current
    val pagerState = rememberPagerState(pageCount = { mainScreens.size })
    val settledPage = pagerState.settledPage
    val setupVm: HadithSetupViewModel = hiltViewModel()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var showWidgetPromo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("widget_promo", android.content.Context.MODE_PRIVATE)
        val alreadyShown = prefs.getBoolean("shown", false)
        if (!alreadyShown && !WidgetPinHelper.hasWidgets(context)) {
            showWidgetPromo = true
        }
        prefs.edit().putBoolean("shown", true).apply()
    }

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
                    focusManager.clearFocus(force = true)
                }

                if (mainScreens[page] == MainScreenBase.Hadith ||
                    mainScreens[page] == MainScreenBase.Search
                ) {
                    setupVm.initializeHadiths(context)
                }
            }
    }

    // Drop the Search focus as soon as the pager starts moving away from it. A focused
    // TextField keeps bringing itself into view, which made the pager snap back to
    // Search when swiping towards Hadith or Library.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.targetPage to pagerState.isScrollInProgress }
            .collect { (target, scrolling) ->
                if (scrolling && mainScreens[target] != MainScreenBase.Search) {
                    keyboardController?.hide()
                    focusManager.clearFocus(force = true)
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
                    onOpenHadith = {
                        scope.launch {
                            pagerState.animateScrollToPage(
                                mainScreens.indexOf(MainScreenBase.Hadith)
                            )
                        }
                    },
                )

                MainScreenBase.Hadith -> HadithTabScreen()
                MainScreenBase.Search -> SearchScreen(
                    withBackButton = false,
                    // Do not auto-focus while this page is only pre-composed as the
                    // pager scrolls past it: focus would drag the pager onto Search.
                    // Also drop it while a gesture is in progress so a focused field
                    // cannot pull the pager back to Search.
                    autoFocus = settledPage == page && !pagerState.isScrollInProgress,
                )
                MainScreenBase.Library -> LibraryScreen()
            }
        }

        MainBottomNavigationBar(pagerState = pagerState)
    }

    WidgetPromoSheet(
        isOpen = showWidgetPromo,
        onDismiss = { showWidgetPromo = false },
        onInstall = {
            WidgetPinHelper.pinOrGuide(context)
            showWidgetPromo = false
        },
    )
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

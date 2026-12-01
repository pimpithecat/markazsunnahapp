package com.alfaazplus.sunnah.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.alfaazplus.sunnah.articles.ui.ArticlesHomeScreen
import com.alfaazplus.sunnah.ui.LocalNavHostController
import com.alfaazplus.sunnah.ui.components.LastCrashReportDialog
import com.alfaazplus.sunnah.ui.components.appbars.MainBottomNavigationBar
import com.alfaazplus.sunnah.ui.components.reader.SettingUpOverlay
import com.alfaazplus.sunnah.ui.enterTransition
import com.alfaazplus.sunnah.ui.exitTransition
import com.alfaazplus.sunnah.ui.popEnterTransition
import com.alfaazplus.sunnah.ui.popExitTransition
import com.alfaazplus.sunnah.ui.safeNavigate
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.viewModels.HadithSetupViewModel

@Composable
private fun Content() {
    val navController = rememberNavController()
    val rootNavController = LocalNavHostController.current

    Column {
        NavHost(
            navController = navController,
            startDestination = Routes.ARTICLES,
            modifier = Modifier.weight(1f),
            enterTransition = { enterTransition },
            exitTransition = { exitTransition },
            popEnterTransition = { popEnterTransition },
            popExitTransition = { popExitTransition },
        ) {
            composable(Routes.ARTICLES) {
                ArticlesHomeScreen(
                    onArticleClick = { articleId ->
                        rootNavController.safeNavigate(Routes.ARTICLE.arg(articleId))
                    },
                )
            }
            composable(Routes.HOME) { HadithTabScreen() }
            composable(Routes.LIBRARY) { LibraryScreen() }
            composable(Routes.SEARCH) { SearchScreen(withBackButton = false) }
        }

        MainBottomNavigationBar(navController)
    }
}

/**
 * The hadith database import is only required for the hadith tab. Deferring it
 * lets the article home open immediately on a fresh install.
 */
@Composable
private fun HadithTabScreen(
    setupVm: HadithSetupViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val isSettingUp by setupVm.isSettingUp.collectAsStateWithLifecycle()
    val setupOverlay by setupVm.setupOverlay.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        setupVm.initializeHadiths(context)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen()

        if (isSettingUp) {
            SettingUpOverlay(state = setupOverlay)
        }
    }
}

@Composable
fun MainScreen() {
    Content()
    LastCrashReportDialog()
}

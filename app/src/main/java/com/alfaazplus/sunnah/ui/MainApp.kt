package com.alfaazplus.sunnah.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDeepLink
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alfaazplus.sunnah.articles.ui.ArticleCategoriesScreen
import com.alfaazplus.sunnah.articles.ui.ArticleCategoryScreen
import com.alfaazplus.sunnah.articles.ui.ArticleDetailScreen
import com.alfaazplus.sunnah.articles.ui.ArticleSearchScreen
import com.alfaazplus.sunnah.articles.ui.SavedArticlesScreen
import com.alfaazplus.sunnah.ui.screens.AboutScreen
import com.alfaazplus.sunnah.ui.screens.BookmarksScreen
import com.alfaazplus.sunnah.ui.screens.BooksIndexScreen
import com.alfaazplus.sunnah.ui.screens.ReaderScreen
import com.alfaazplus.sunnah.ui.screens.ReadingHistoryScreen
import com.alfaazplus.sunnah.ui.screens.ScholarInfoScreen
import com.alfaazplus.sunnah.ui.screens.SingleUserCollectionScreen
import com.alfaazplus.sunnah.ui.screens.main.MainScreen
import com.alfaazplus.sunnah.ui.screens.main.SearchScreen
import com.alfaazplus.sunnah.ui.screens.settings.AppLogsScreen
import com.alfaazplus.sunnah.ui.screens.settings.SettingsLanguageScreen
import com.alfaazplus.sunnah.ui.screens.settings.SettingsScreen
import com.alfaazplus.sunnah.ui.screens.settings.SettingsThemeScreen
import com.alfaazplus.sunnah.ui.screens.settings.SettingsTranslationsScreen
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import kotlinx.coroutines.flow.MutableStateFlow

val enterTransition = slideInHorizontally(
    initialOffsetX = { fullWidth -> fullWidth }, animationSpec = tween(durationMillis = 100)
)
val exitTransition = slideOutHorizontally(
    targetOffsetX = { fullWidth -> -fullWidth }, animationSpec = tween(durationMillis = 100)
)
val popEnterTransition = slideInHorizontally(
    initialOffsetX = { fullWidth -> -fullWidth }, animationSpec = tween(durationMillis = 100)
)
val popExitTransition = slideOutHorizontally(
    targetOffsetX = { fullWidth -> fullWidth }, animationSpec = tween(durationMillis = 100)
)

fun NavController.safeNavigate(route: String) {
    navigate(route) {
        launchSingleTop = true
        restoreState = true
    }
}

private fun NavGraphBuilder.route(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    deepLinks: List<NavDeepLink> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(
        route = route,
        arguments = arguments,
        deepLinks = deepLinks,
        enterTransition = { enterTransition },
        exitTransition = { exitTransition },
        popEnterTransition = { popEnterTransition },
        popExitTransition = { popExitTransition },
        content = content
    )
}

@Composable
fun MainApp(intentFlow: MutableStateFlow<Intent?>) {
    val navController = rememberNavController()
    val intentState = intentFlow.collectAsState(initial = null)

    LaunchedEffect(intentState.value) {
        val startDestination = intentState.value?.getStringExtra(Keys.NAV_DESTINATION)

        if (!startDestination.isNullOrBlank()) {
            val base = startDestination.substringBefore('?')
            val entry = navController.currentBackStackEntry
            val currentBase = entry?.destination?.route?.substringBefore('?')
            val alreadyThere = if (base == Routes.READER().substringBefore('?')) {
                val uri = Uri.parse("app://$startDestination")
                currentBase == base &&
                    entry?.arguments?.getString(Keys.BOOK_ID) == uri.getQueryParameter(Keys.BOOK_ID) &&
                    entry?.arguments?.getString(Keys.HADITH_ID) == uri.getQueryParameter(Keys.HADITH_ID)
            } else {
                currentBase == base
            }

            if (!alreadyThere) {
                navController.navigate(startDestination) {
                    launchSingleTop = true
                    restoreState = true
                }
            }
            // Consume the deep link so an Activity recreation (e.g. theme
            // change) cannot replay the same navigation.
            intentFlow.value = null
        }
    }

    CompositionLocalProvider(LocalNavHostController provides navController) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            NavHost(
                navController = navController,
                startDestination = Routes.MAIN,
//                startDestination = Routes.READER.args("muslim_bintroduction"),
            ) {
                route(Routes.MAIN) { MainScreen() }
                route(Routes.SEARCH) { SearchScreen() }
                route(
                    Routes.SETTINGS(), arguments = listOf(
                        navArgument(Keys.SHOW_READER_SETTINGS_ONLY) { type = NavType.BoolType },
                    )
                ) { rsEntry -> SettingsScreen(rsEntry.arguments?.getBoolean(Keys.SHOW_READER_SETTINGS_ONLY) ?: false) }
                route(Routes.SETTINGS_THEME) { SettingsThemeScreen() }
                route(Routes.SETTINGS_LANGUAGE) { SettingsLanguageScreen() }
                route(Routes.SETTINGS_TRANSLATIONS) { SettingsTranslationsScreen() }
                route(Routes.APP_LOGS) { AppLogsScreen() }

                route(
                    Routes.BOOKS_INDEX(),
                    arguments = listOf(navArgument(Keys.COLLECTION_ID) { type = NavType.StringType }),
                ) { bsEntry ->
                    BooksIndexScreen(collectionId = bsEntry.arguments?.getString(Keys.COLLECTION_ID) ?: "")
                }

                route(
                    Routes.READER(),
                    arguments = listOf(
                        navArgument(Keys.BOOK_ID) { type = NavType.StringType },
                        navArgument(Keys.HADITH_ID) {
                            type = NavType.StringType
                            defaultValue = null
                            nullable = true
                        },
                    ),
                ) { rsEntry ->
                    ReaderScreen(
                        bookId = rsEntry.arguments?.getString(Keys.BOOK_ID) ?: "",
                        hadithId = rsEntry.arguments?.getString(Keys.HADITH_ID),
                    )
                }
                route(
                    Routes.SCHOLAR_INFO(),
                    arguments = listOf(navArgument(Keys.SCHOLAR_ID) { type = NavType.IntType }),
                ) { bsEntry ->
                    ScholarInfoScreen(scholarId = bsEntry.arguments?.getInt(Keys.SCHOLAR_ID) ?: 0)
                }
                route(Routes.READING_HISTORY) { ReadingHistoryScreen() }
                route(Routes.BOOKMARKS) { BookmarksScreen() }
                route(
                    Routes.ARTICLE(),
                    arguments = listOf(navArgument(Keys.ARTICLE_ID) { type = NavType.IntType }),
                ) { entry ->
                    ArticleDetailScreen(
                        articleId = entry.arguments?.getInt(Keys.ARTICLE_ID) ?: 0,
                    )
                }
                route(Routes.ARTICLES_SEARCH) { ArticleSearchScreen() }
                route(Routes.ARTICLES_CATEGORIES) { ArticleCategoriesScreen() }
                route(Routes.ARTICLES_SAVED) { SavedArticlesScreen() }
                route(
                    Routes.ARTICLE_CATEGORY(),
                    arguments = listOf(
                        navArgument(Keys.ARTICLE_CATEGORY_ID) { type = NavType.IntType },
                        navArgument(Keys.ARTICLE_CATEGORY_NAME) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) { entry ->
                    ArticleCategoryScreen(
                        categoryId = entry.arguments?.getInt(Keys.ARTICLE_CATEGORY_ID) ?: 0,
                        categoryName = entry.arguments?.getString(Keys.ARTICLE_CATEGORY_NAME).orEmpty(),
                    )
                }
                route(
                    Routes.SINGLE_COLLECTION(),
                    arguments = listOf(
                        navArgument(Keys.USER_COLLECTION_ID) { type = NavType.LongType },
                        navArgument(Keys.USER_COLLECTION_NAME) { type = NavType.StringType },
                    ),
                ) { bsEntry ->
                    SingleUserCollectionScreen(
                        userCollectionId = bsEntry.arguments?.getLong(Keys.USER_COLLECTION_ID) ?: 0L,
                    )
                }
                route(Routes.ABOUT_US) { AboutScreen() }
            }
        }
    }
}

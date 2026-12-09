package com.alfaazplus.sunnah.ui.screens.onboarding

import com.alfaazplus.sunnah.ui.theme.MarkazShapes
import com.alfaazplus.sunnah.ui.theme.MarkazPillShape

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.theme.alpha
import com.alfaazplus.sunnah.ui.utils.app.LocalAppLocale
import com.alfaazplus.sunnah.ui.utils.app.NumeralSystem
import com.alfaazplus.sunnah.ui.utils.app.appLocaleForLanguageChange
import com.alfaazplus.sunnah.ui.utils.reader.HadithTranslation
import com.alfaazplus.sunnah.ui.utils.reader.TranslationUtils
import com.alfaazplus.sunnah.ui.utils.shared_preference.SPAppConfigs
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private val onboardingIcons = listOf(
    R.drawable.ic_language,
    R.drawable.ic_theme,
    R.drawable.ic_translations,
    R.drawable.bell,
)

/**
 * A Context that keeps its original base (an Activity, so permission APIs can find it) while
 * exposing resources resolved with a different configuration, such as a previewed Locale.
 */
private class LocalizedContextWrapper(
    base: Context,
    private val localized: Context,
) : ContextWrapper(base) {
    override fun getResources(): Resources = localized.resources
    override fun getAssets(): AssetManager = localized.assets
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onComplete: (pendingTranslation: String?, userSelected: Boolean, languageTag: String) -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()

    val items = listOf(
        R.string.app_langauge to R.string.onboardDescLanguage,
        R.string.app_theme to R.string.onboardDescTheme,
        R.string.selectTranslation to R.string.onboardDescTranslation,
        R.string.notifications to R.string.onboardDescNotifications,
    )
    val pageCount = items.size

    var savedPage by rememberSaveable { mutableIntStateOf(0) }
    val pagerState = rememberPagerState(
        initialPage = savedPage,
        initialPageOffsetFraction = 0f,
        pageCount = { pageCount },
    )

    val appLanguage = LocalAppLocale.current.platformLocale.language
    val systemIsIndonesian = appLanguage == "in" || appLanguage == "id"

    var selectedLanguageTag by rememberSaveable {
        mutableStateOf(SPAppConfigs.getLocale(context))
    }

    val previewAppLocale = remember(selectedLanguageTag, context) {
        appLocaleForLanguageChange(context, selectedLanguageTag, NumeralSystem.LATN)
    }
    // Build a localized context so the onboarding UI can preview the chosen language in place.
    // The wrapper keeps the Activity reachable (permission APIs look for it) while exposing
    // resources resolved with the selected Locale.
    val previewContext = remember(previewAppLocale, context) {
        val locale = previewAppLocale.platformLocale
        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLocales(LocaleList(locale))
        }
        LocalizedContextWrapper(
            base = context,
            localized = context.createConfigurationContext(configuration),
        )
    }

    val selectedLanguageIsIndonesian =
        selectedLanguageTag == "in" ||
            selectedLanguageTag == "id" ||
            (selectedLanguageTag == SPAppConfigs.LOCALE_DEFAULT && systemIsIndonesian)

    var selectedTranslation by rememberSaveable {
        mutableStateOf(
            if (selectedLanguageIsIndonesian) HadithTranslation.INDONESIAN.langCode
            else TranslationUtils.DEFAULT_TRANSLATION.langCode
        )
    }
    var translationTouched by rememberSaveable { mutableStateOf(false) }

    // null = the user has not made a notification choice yet. The last page's
    // "Get started" button stays disabled until this is no longer null.
    var notificationsChoice by rememberSaveable { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(selectedLanguageIsIndonesian) {
        if (!translationTouched) {
            selectedTranslation = if (selectedLanguageIsIndonesian) {
                HadithTranslation.INDONESIAN.langCode
            } else {
                TranslationUtils.DEFAULT_TRANSLATION.langCode
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collectLatest { savedPage = it }
    }

    BackHandler {
        if (pagerState.currentPage > 0) {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
        } else {
            activity?.finish()
        }
    }

    val lastPage = pageCount - 1

    CompositionLocalProvider(
        LocalContext provides previewContext,
        LocalConfiguration provides previewContext.resources.configuration,
        LocalResources provides previewContext.resources,
        LocalAppLocale provides previewAppLocale,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colorScheme.background,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                val page = pagerState.currentPage

                Column(
                    modifier = Modifier
                        .background(colorScheme.surfaceContainer)
                        .statusBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, bottom = 28.dp, top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(MarkazShapes.large)
                            .background(colorScheme.primary.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(onboardingIcons[page]),
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = colorScheme.primary,
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    AnimatedContent(
                        targetState = page,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "onboardingTitle",
                    ) { p ->
                        val item = items[p]

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(item.first),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = stringResource(item.second),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = colorScheme.outline.alpha(0.2f),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = false,
                        verticalAlignment = Alignment.Top,
                    ) { pageIndex ->
                        when (pageIndex) {
                            0 -> OnboardingLanguagePage(
                                selectedTag = selectedLanguageTag,
                                onSelect = { selectedLanguageTag = it },
                            )
                            1 -> OnboardingThemePage()
                            2 -> OnboardingTranslationsPage(
                                selectedId = selectedTranslation,
                                onSelected = {
                                    selectedTranslation = it
                                    translationTouched = true
                                },
                            )

                            3 -> OnboardingNotificationsPage(
                                choice = notificationsChoice,
                                onChoice = { notificationsChoice = it },
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    color = colorScheme.surfaceContainer,
                    shadowElevation = 12.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (pagerState.currentPage > 0) {
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_chevron_left),
                                    contentDescription = stringResource(R.string.back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(48.dp))
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            repeat(pageCount) { i ->
                                val selected = i == pagerState.currentPage
                                val dotWidth by animateDpAsState(
                                    targetValue = if (selected) 22.dp else 7.dp,
                                    animationSpec = tween(220),
                                    label = "dotW",
                                )

                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(dotWidth)
                                            .clip(MarkazPillShape)
                                            .background(colorScheme.primary),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(MarkazPillShape)
                                            .background(colorScheme.outlineVariant.alpha(0.45f)),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (pagerState.currentPage == lastPage) {
                                    onComplete(
                                        selectedTranslation,
                                        translationTouched,
                                        selectedLanguageTag,
                                    )
                                } else {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                            },
                            enabled = pagerState.currentPage != lastPage || notificationsChoice != null,
                            shape = MarkazShapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 2.dp,
                                pressedElevation = 4.dp,
                            ),
                        ) {
                            Text(
                                if (pagerState.currentPage == lastPage) {
                                    stringResource(R.string.getStarted)
                                } else {
                                    stringResource(R.string.next)
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
private fun OnboardingNotificationsPage(
    choice: Boolean?,
    onChoice: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val permissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    } else {
        null
    }

    val notificationsEnabled = permissionState?.status?.isGranted
        ?: NotificationManagerCompat.from(context).areNotificationsEnabled()

    // Already-enabled devices do not need to ask again; count that as a choice.
    LaunchedEffect(notificationsEnabled) {
        if (notificationsEnabled) onChoice(true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (notificationsEnabled) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.check),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.notificationsEnabled),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.notificationsEnabledHint),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            Button(
                onClick = {
                    onChoice(true)
                    if (permissionState != null) {
                        permissionState.launchPermissionRequest()
                    } else {
                        // Older Android versions have no runtime permission; send the
                        // user to the app's notification settings instead.
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = MarkazShapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.allowNotifications),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { onChoice(false) },
                modifier = Modifier.fillMaxWidth(),
                shape = MarkazShapes.small,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = colorScheme.onSurface,
                ),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text(
                    text = stringResource(R.string.notNow),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(
                    when (choice) {
                        null -> R.string.notificationsChoiceRequired
                        false -> R.string.notificationsCanEnableLater
                        true -> R.string.notificationsDenied
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

package com.alfaazplus.sunnah.ui.screens.onboarding

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alfaazplus.sunnah.ui.components.common.RadioItem
import com.alfaazplus.sunnah.ui.screens.settings.LanguageModel
import com.alfaazplus.sunnah.ui.screens.settings.availableAppLocales
import com.alfaazplus.sunnah.ui.utils.app.LocalAppLocale
import com.alfaazplus.sunnah.ui.utils.app.normalizedLanguageTag
import com.alfaazplus.sunnah.ui.utils.extension.verticalFadingEdge
import com.alfaazplus.sunnah.ui.utils.shared_preference.SPAppConfigs
import java.util.Locale

@Composable
fun OnboardingLanguagePage(
    selectedTag: String,
    onSelect: (String) -> Unit,
) {
    val platformLocale = LocalAppLocale.current.platformLocale
    val availableLocales = availableAppLocales()

    val languages = remember(platformLocale) {
        availableLocales.map { (rawLanguageTag, nativeName) ->
            val locale = if (rawLanguageTag == SPAppConfigs.LOCALE_DEFAULT) {
                null
            } else {
                Locale.forLanguageTag(rawLanguageTag.normalizedLanguageTag())
            }

            val localizedName = locale
                ?.getDisplayName(platformLocale)
                ?.replaceFirstChar { it.uppercase() } ?: nativeName

            LanguageModel(
                rawLanguageTag,
                locale?.language ?: "",
                localizedName,
                nativeName,
            )
        }
    }

    val listState = rememberLazyListState()

    Box(Modifier.verticalFadingEdge(listState)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 8.dp,
                end = 8.dp,
                top = 8.dp,
                bottom = 24.dp,
            ),
        ) {
            items(
                languages,
                key = { it.rawLanguageTag },
            ) { model ->
                RadioItem(
                    titleStr = model.localizedName,
                    subtitleStr = if (model.nativeName != model.localizedName) {
                        model.nativeName
                    } else {
                        null
                    },
                    selected = model.rawLanguageTag == selectedTag,
                    onClick = { onSelect(model.rawLanguageTag) },
                )
            }
        }
    }
}

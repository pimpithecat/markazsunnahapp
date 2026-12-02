package com.alfaazplus.sunnah.ui.utils.reader

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.utils.preferences.ReaderPreferences.observeHadithTranslation


enum class HadithTranslation(val langCode: String, val label: String, val isComingSoon: Boolean = false) {
    INDONESIAN("in", "Bahasa Indonesia"),
    ENGLISH("en", "English"),
    URDU("ur", "اردو"),
    BENGALI("bn", "বাংলা"),
    FRENCH("fr", "Française");

    companion object {
        fun fromLangCode(langCode: String): HadithTranslation {
            return entries.find { it.langCode == langCode } ?: INDONESIAN
        }
    }
}


object TranslationUtils {
    const val ARABIC_LANG = "ar"
    const val ENGLISH_LANG = "en"
    const val INDONESIAN_LANG = "in"

    /**
     * MarkazSunnah targets Indonesian readers and ships the Indonesian corpus in
     * the APK. Other translations, including English, are downloaded on demand.
     */
    val DEFAULT_TRANSLATION = HadithTranslation.INDONESIAN

    val AVAILABLE_TRANSLATIONS = HadithTranslation.entries

    fun isBuiltInTranslation(id: String): Boolean {
        return id == INDONESIAN_LANG
    }

    fun getHadithTranslation(langCode: String): HadithTranslation {
        return HadithTranslation.fromLangCode(langCode)
    }

    /**
     * Translation that should be selected for an app/system language. Android
     * canonicalises Indonesian to "id" even though the resource qualifier and
     * translation id use "in".
     */
    fun defaultForLanguage(language: String): HadithTranslation {
        val code = if (language == "id") "in" else language
        return HadithTranslation.entries.firstOrNull { it.langCode == code && !it.isComingSoon }
            ?: DEFAULT_TRANSLATION
    }

    @Composable
    fun resolveHadithTranslationLabel(): String {
        return getHadithTranslation(observeHadithTranslation()).label
    }

    fun getNoTranslationMessage(context: Context, langCode: String): AnnotatedString {
        val message = when (langCode) {
            "bn" -> context.getString(R.string.noBanglaTranslation)
            "en" -> context.getString(R.string.noEnglishTranslation)
            "fr" -> context.getString(R.string.noFrenchTranslation)
            "in" -> context.getString(R.string.noIndonesianTranslation)
            "ur" -> context.getString(R.string.noUrduTranslation)
            else -> ""
        }

        return buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontStyle = FontStyle.Italic,
                )
            ) {
                append(message)
            }
        }
    }

    fun langCodeFromId(translationId: String): String {
        // Currently the id is itself the language code
        return translationId
    }

    fun contentLangCodes(preferredId: String): List<String> {
        return listOf(ARABIC_LANG, langCodeFromId(preferredId)).distinct()
    }

    fun metadataLangCodes(preferredLangCode: String): List<String> {
        return listOf(ARABIC_LANG, preferredLangCode).distinct()
    }

    fun gradeLangCodes(preferredLangCode: String): List<String> {
        return listOf(ENGLISH_LANG, langCodeFromId(preferredLangCode)).distinct()
    }
}

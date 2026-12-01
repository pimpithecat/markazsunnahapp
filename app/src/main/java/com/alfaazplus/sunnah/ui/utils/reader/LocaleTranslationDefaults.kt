package com.alfaazplus.sunnah.ui.utils.reader

import android.content.Context
import com.alfaazplus.sunnah.ui.utils.app.appLocale
import com.alfaazplus.sunnah.ui.utils.managers.TranslationDownloadManager
import com.alfaazplus.sunnah.ui.utils.preferences.ReaderPreferences

/**
 * Keeps the hadith translation in step with the app language until the user
 * chooses one explicitly.
 */
object LocaleTranslationDefaults {
    suspend fun apply(context: Context) {
        if (ReaderPreferences.isTranslationUserSelected()) return

        val language = appLocale().platformLocale.language
        val target = TranslationUtils.defaultForLanguage(language)
        val current = ReaderPreferences.getHadithTranslation()

        if (current != target.langCode) {
            ReaderPreferences.setHadithTranslation(target.langCode)
        }

        // Indonesian ships inside the APK, so it can be imported without a
        // network request. Other languages still use the normal download flow.
        if (target.langCode == HadithTranslation.INDONESIAN.langCode &&
            TranslationVersionStore(context).getItemVersion(target.langCode) == 0
        ) {
            TranslationDownloadManager.startDownload(context, target.langCode)
        }
    }
}

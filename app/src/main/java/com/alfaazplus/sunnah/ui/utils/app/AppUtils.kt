package com.alfaazplus.sunnah.ui.utils.app

import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.ui.utils.createPath
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.shared_preference.DataStoreManager

object AppUtils {
    @JvmField
    val BASE_APP_DOWNLOADED_SAVED_DATA_DIR: String = createPath(
        "saved_data"
    )

    @Composable
    fun observeNotificationsEnabled(): Int {
        val daily = DataStoreManager.observe(booleanPreferencesKey(Keys.DAILY_REMINDER), false)
        val articles = DataStoreManager.observe(
            booleanPreferencesKey(Keys.NEW_ARTICLE_NOTIFICATIONS),
            true,
        )

        return if (daily || articles) R.string.enabled else R.string.disabled
    }
}

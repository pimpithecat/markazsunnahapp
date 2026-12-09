package com.alfaazplus.sunnah

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.alfaazplus.sunnah.api.DownloadSourceUtils
import com.alfaazplus.sunnah.articles.data.WordPressApiClient
import com.alfaazplus.sunnah.ui.utils.ThemeUtils
import com.alfaazplus.sunnah.ui.utils.app.refreshAppLocale
import com.alfaazplus.sunnah.ui.utils.extended.ExceptionHandler
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.notification.NotificationUtils
import com.alfaazplus.sunnah.ui.utils.preferences.ReaderPreferencesRepairer
import com.alfaazplus.sunnah.ui.utils.reader.LocaleTranslationDefaults
import com.alfaazplus.sunnah.ui.utils.shared_preference.DataStoreManager
import com.alfaazplus.sunnah.ui.utils.syarah.SyarahLinkStore
import com.alfaazplus.sunnah.ui.utils.workers.HadithOfTheDayScheduler
import com.alfaazplus.sunnah.widget.HadithOfTheDayWidget
import androidx.glance.appwidget.updateAll
import com.alfaazplus.sunnah.ui.utils.workers.NewArticleNotificationScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import javax.inject.Inject


@HiltAndroidApp
class SunnahApp : Application(), Configuration.Provider {
    companion object {
        lateinit var appFilesDir: File
    }

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var readerPreferencesRepairer: ReaderPreferencesRepairer

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun attachBaseContext(base: Context) {
        beforeAttachBaseContext(base)
        super.attachBaseContext(base)
    }

    private fun beforeAttachBaseContext(base: Context) {
        appFilesDir = base.filesDir
    }

    private fun updateTheme() {
        AppCompatDelegate.setDefaultNightMode(ThemeUtils.resolveThemeModeForDelegate())
    }

    override fun onCreate() {
        super.onCreate()

        DataStoreManager.init(this)

        WordPressApiClient.init(this)

        refreshAppLocale(applicationContext)

        appScope.launch {
            LocaleTranslationDefaults.apply(applicationContext)
        }

        DownloadSourceUtils.resetDownloadSourceBaseUrl()
        NotificationUtils.createNotificationChannels(this)

        appScope.launch {
            SyarahLinkStore.refresh(this@SunnahApp)
        }

        appScope.launch {
            HadithOfTheDayWidget().updateAll(this@SunnahApp)
        }

        appScope.launch {
            val enabled = DataStoreManager.readFirst(
                booleanPreferencesKey(Keys.NEW_ARTICLE_NOTIFICATIONS),
                true,
            )
            if (enabled) {
                NewArticleNotificationScheduler.enqueuePeriodic(this@SunnahApp)
                NewArticleNotificationScheduler.enqueueImmediate(this@SunnahApp)
            } else {
                NewArticleNotificationScheduler.cancel(this@SunnahApp)
            }
        }

        appScope.launch {
            val dailyEnabled = DataStoreManager.readFirst(
                booleanPreferencesKey(Keys.DAILY_REMINDER),
                false,
            )
            if (dailyEnabled) {
                HadithOfTheDayScheduler.scheduleDailyNotification(this@SunnahApp)
                HadithOfTheDayScheduler.enqueueImmediate(this@SunnahApp)
            }
        }

        updateTheme()

        // Handler for uncaught exceptions
        Thread.setDefaultUncaughtExceptionHandler(ExceptionHandler(this))


        runBlocking {
            readerPreferencesRepairer.repairIfNeeded()
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration
            .Builder()
            .setWorkerFactory(workerFactory)
            .build()
}

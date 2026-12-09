package com.alfaazplus.sunnah.ui.utils.workers

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.text.parseAsHtml
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.db.entities.v2.HadithBlockType
import com.alfaazplus.sunnah.helpers.HadithHelper
import com.alfaazplus.sunnah.repository.hadith.HadithRepository
import com.alfaazplus.sunnah.ui.activities.MainActivity
import com.alfaazplus.sunnah.ui.models.HadithOfTheDay
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.utils.notification.NotificationUtils.CHANNEL_ID_HOTD
import com.alfaazplus.sunnah.ui.utils.preferences.ReaderPreferences
import com.alfaazplus.sunnah.ui.utils.shared_preference.DataStoreManager
import com.alfaazplus.sunnah.widget.HadithOfTheDayWidget
import androidx.glance.appwidget.updateAll
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@HiltWorker
class HadithOfTheDayWorker @AssistedInject constructor(
    @Assisted
    context: Context,
    @Assisted
    params: WorkerParameters,
    private val repo: HadithRepository,
) : CoroutineWorker(context, params) {

    companion object {
        private const val PREFS_NAME = "hotd_notifications"
        private const val KEY_LAST_DAY = "last_notified_day"
        private const val NOTIFICATION_ID = 10
        private val DAY_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val enabled = DataStoreManager.readFirst(
            booleanPreferencesKey(Keys.DAILY_REMINDER),
            false,
        )
        if (!enabled) {
            return@withContext Result.success()
        }

        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = DAY_FORMAT.format(Date())
        if (prefs.getString(KEY_LAST_DAY, null) == today) {
            return@withContext Result.success()
        }

        val hotd = HadithHelper.getHadithOfTheDay(repo) ?: return@withContext Result.failure()
        HadithOfTheDayWidget().updateAll(applicationContext)
        val translationLangCode = ReaderPreferences.getHadithTranslation()

        if (sendNotification(hotd, translationLangCode)) {
            prefs.edit().putString(KEY_LAST_DAY, today).apply()
        }

        return@withContext Result.success()
    }

    private fun sendNotification(
        hotd: HadithOfTheDay,
        translationLangCode: String,
    ): Boolean {
        val context = applicationContext

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) {
            return false
        }

        // Prefer the selected translation, but never skip the daily reminder
        // completely just because that particular hadith lacks it.
        val content = hotd.hwc.contents.firstOrNull { it.lang == translationLangCode }
            ?: hotd.hwc.contents.firstOrNull { it.lang != "ar" && it.blocks.isNotEmpty() }
            ?: hotd.hwc.contents.firstOrNull { it.blocks.isNotEmpty() }
            ?: return false

        val hadithText = buildString {
            content.blocks.forEach {
                if ((it.type == HadithBlockType.NARRATOR || it.type == HadithBlockType.MATN) &&
                    !it.text.isNullOrEmpty()
                ) {
                    appendLine(it.text.parseAsHtml())
                }
            }
        }.trim()

        if (hadithText.isBlank()) return false

        val hadithReference = "${hotd.collectionName} : ${hotd.hwc.hadith.number}"

        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(
                Keys.NAV_DESTINATION,
                Routes.READER.args(
                    hotd.hwc.hadith.bookId,
                    hotd.hwc.hadithId,
                ),
            )
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat
            .Builder(context, CHANNEL_ID_HOTD)
            .setContentTitle(context.getString(R.string.hadith_of_the_day))
            .setContentText(hadithText)
            .setStyle(
                NotificationCompat
                    .BigTextStyle()
                    .bigText(hadithText)
            )
            .setSubText(hadithReference)
            .setSmallIcon(R.drawable.logo_icon)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            manager.notify(NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}

package com.alfaazplus.sunnah.ui.utils.workers

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.text.parseAsHtml
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.articles.data.WordPressApiClient
import com.alfaazplus.sunnah.ui.activities.MainActivity
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.utils.notification.NotificationUtils.CHANNEL_ID_NEW_ARTICLES
import com.alfaazplus.sunnah.ui.utils.shared_preference.DataStoreManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

@HiltWorker
class NewArticleNotificationWorker @AssistedInject constructor(
    @Assisted
    context: Context,
    @Assisted
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    companion object {
        private const val PREFS_NAME = "sp_new_article_notifications"
        private const val KEY_LAST_POST_ID = "last_post_id"
        private const val KEY_LAST_POST_DATE = "last_post_date"
        private const val NOTIFICATION_ID = 11
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val notificationsEnabled = DataStoreManager.readFirst(
            booleanPreferencesKey(Keys.NEW_ARTICLE_NOTIFICATIONS),
            true,
        )
        if (!notificationsEnabled) {
            return@withContext Result.success()
        }

        try {
            val response = WordPressApiClient.api.getPosts(
                page = 1,
                perPage = 1,
            )

            if (!response.isSuccessful) {
                return@withContext if (response.code() >= 500) {
                    Result.retry()
                } else {
                    Result.success()
                }
            }

            val latestPost = response.body()?.firstOrNull()
                ?: return@withContext Result.success()

            val prefs = applicationContext.getSharedPreferences(
                PREFS_NAME,
                Context.MODE_PRIVATE,
            )
            val lastPostId = prefs.getInt(KEY_LAST_POST_ID, 0)

            if (lastPostId <= 0) {
                // First run: only remember the current article as the baseline.
                storeBaseline(prefs, latestPost.id, latestPost.date)
                return@withContext Result.success()
            }

            if (latestPost.id > lastPostId) {
                val notified = sendNotification(latestPost.id, latestPost.title.rendered)
                if (notified) {
                    storeBaseline(prefs, latestPost.id, latestPost.date)
                }
            }

            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: Exception) {
            // Never let a background check crash the app.
            Result.success()
        }
    }

    private fun storeBaseline(
        prefs: SharedPreferences,
        postId: Int,
        postDate: String,
    ) {
        prefs.edit {
            putInt(KEY_LAST_POST_ID, postId)
            putString(KEY_LAST_POST_DATE, postDate)
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendNotification(postId: Int, rawTitle: String): Boolean {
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

        val title = rawTitle.parseAsHtml().toString().trim()
            .ifEmpty { context.getString(R.string.new_articles_channel_name) }

        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(Keys.NAV_DESTINATION, Routes.ARTICLE.arg(postId))
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat
            .Builder(context, CHANNEL_ID_NEW_ARTICLES)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.new_article_published))
            .setSmallIcon(R.drawable.ic_stat_markazsunnah)
            .setColor(0xFF041E42.toInt())
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            manager.notify(NOTIFICATION_ID, notification)
            true
        } catch (e: SecurityException) {
            // Permission could have been revoked between the check and notify.
            false
        }
    }
}

package com.alfaazplus.sunnah.ui.utils.workers

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object NewArticleNotificationScheduler {
    private const val UNIQUE_PERIODIC_WORK = "new_article_notifications_periodic"
    private const val UNIQUE_IMMEDIATE_WORK = "new_article_notifications_immediate"

    private fun networkConstraints(): Constraints {
        return Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    }

    fun enqueuePeriodic(context: Context) {
        val workRequest = PeriodicWorkRequestBuilder<NewArticleNotificationWorker>(
            repeatInterval = 15,
            repeatIntervalTimeUnit = TimeUnit.MINUTES,
        )
            .setConstraints(networkConstraints())
            .build()

        WorkManager
            .getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                // UPDATE so existing installs move from the old 1-hour schedule.
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest,
            )
    }

    fun enqueueImmediate(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<NewArticleNotificationWorker>()
            .setConstraints(networkConstraints())
            .build()

        WorkManager
            .getInstance(context.applicationContext)
            .enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK,
                ExistingWorkPolicy.KEEP,
                workRequest,
            )
    }

    fun cancel(context: Context) {
        WorkManager
            .getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_PERIODIC_WORK)
        WorkManager
            .getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_IMMEDIATE_WORK)
    }
}

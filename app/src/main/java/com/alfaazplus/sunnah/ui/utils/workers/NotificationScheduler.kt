package com.alfaazplus.sunnah.ui.utils.workers

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object HadithOfTheDayScheduler {
    private const val UNIQUE_PERIODIC_WORK = "hotd_reminder"
    private const val UNIQUE_IMMEDIATE_WORK = "hotd_reminder_immediate"

    /**
     * Runs four times a day so Android gets several chances to wake the app
     * outside Doze. The worker itself only posts once per calendar day.
     */
    fun scheduleDailyNotification(context: Context) {
        val workRequest = PeriodicWorkRequestBuilder<HadithOfTheDayWorker>(
            repeatInterval = 6,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
        ).build()

        WorkManager
            .getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                workRequest,
            )
    }

    /**
     * Catch-up check used when the app starts. It does nothing if today's
     * notification was already posted.
     */
    fun enqueueImmediate(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<HadithOfTheDayWorker>().build()

        WorkManager
            .getInstance(context.applicationContext)
            .enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK,
                ExistingWorkPolicy.KEEP,
                workRequest,
            )
    }

    fun cancelDailyNotification(context: Context) {
        WorkManager
            .getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_PERIODIC_WORK)
        WorkManager
            .getInstance(context.applicationContext)
            .cancelUniqueWork(UNIQUE_IMMEDIATE_WORK)
    }
}

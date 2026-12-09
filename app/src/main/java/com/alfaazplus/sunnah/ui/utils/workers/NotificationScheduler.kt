package com.alfaazplus.sunnah.ui.utils.workers

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

object HadithOfTheDayScheduler {
    private const val UNIQUE_PERIODIC_WORK = "hotd_reminder"
    private const val UNIQUE_IMMEDIATE_WORK = "hotd_reminder_immediate"

    /**
     * Runs once per day around 07:00 local time. WorkManager may use the
     * one-hour flex window, but the worker itself also guards once per day.
     */
    fun scheduleDailyNotification(context: Context) {
        val now = Calendar.getInstance()
        val next = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val initialDelay = (next.timeInMillis - now.timeInMillis).coerceAtLeast(0L)

        val workRequest = PeriodicWorkRequestBuilder<HadithOfTheDayWorker>(
            repeatInterval = 24,
            repeatIntervalTimeUnit = TimeUnit.HOURS,
            flexTimeInterval = 1,
            flexTimeIntervalUnit = TimeUnit.HOURS,
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .build()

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

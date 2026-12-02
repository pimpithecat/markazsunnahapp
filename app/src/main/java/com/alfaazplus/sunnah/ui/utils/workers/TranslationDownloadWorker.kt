package com.alfaazplus.sunnah.ui.utils.workers

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.room3.withWriteTransaction
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.alfaazplus.sunnah.Logger
import com.alfaazplus.sunnah.R
import com.alfaazplus.sunnah.api.DownloadSourceUtils
import com.alfaazplus.sunnah.api.fetchInventoryStreamingResponse
import com.alfaazplus.sunnah.db.databases.HadithDatabase
import com.alfaazplus.sunnah.deliverable.v1.CorpusBundle
import com.alfaazplus.sunnah.helpers.DatabaseHelper
import com.alfaazplus.sunnah.helpers.insertCorpusImportPayload
import com.alfaazplus.sunnah.helpers.toImportPayloadOrNull
import com.alfaazplus.sunnah.ui.activities.MainActivity
import com.alfaazplus.sunnah.ui.search.SearchIndexScheduler
import com.alfaazplus.sunnah.ui.utils.isGzip
import com.alfaazplus.sunnah.ui.utils.keys.Keys
import com.alfaazplus.sunnah.ui.utils.keys.Routes
import com.alfaazplus.sunnah.ui.utils.notification.NotificationUtils
import com.alfaazplus.sunnah.ui.utils.notification.NotificationUtils.createForegroundInfoFallback
import com.alfaazplus.sunnah.ui.utils.reader.TranslationManager
import com.alfaazplus.sunnah.ui.utils.reader.TranslationUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream

@HiltWorker
class TranslationDownloadWorker @AssistedInject constructor(
    @Assisted
    private val ctx: Context,
    @Assisted
    params: WorkerParameters,
    private val database: HadithDatabase,
) : CoroutineWorker(ctx, params) {

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val translationId = inputData.getString("id") ?: return createForegroundInfoFallback(ctx)

        return createForegroundInfo(translationId, 0)
    }

    override suspend fun doWork(): Result {
        val translationId = inputData.getString("id") ?: return Result.failure()
        val isBundled = hasBundledTranslation(translationId)

        // A bundled translation is a local 8-second import. Starting a
        // foreground service for it can throw ForegroundServiceStartNotAllowed
        // when WorkManager runs while the app is not in the foreground.
        if (!isBundled) {
            setForeground(createForegroundInfo(translationId, 0))
        }

        return try {
            downloadAndStore(translationId, isBundled)
            Result.success()
        } catch (e: Exception) {
            Logger.saveError(e, "TranslationDownloadWorker")
            Result.failure(workDataOf("error" to (e.message ?: "Download failed")))
        }
    }

    private suspend fun downloadAndStore(
        translationId: String,
        isBundled: Boolean,
    ) = withContext(Dispatchers.IO) {
        val tmpFile = TranslationManager.getTempDownloadFile(ctx, translationId)
        val urls = DownloadSourceUtils.getTranslationUrls(translationId)

        try {
            if (copyBundledTranslationToFile(translationId, tmpFile)) {
                if (!isStopped) {
                    setProgressAsync(workDataOf("progress" to 100))
                    if (!isBundled) {
                        setForeground(createForegroundInfo(translationId, 100))
                    }
                }
            } else {
                var lastError: Exception? = null
                for (url in urls) {
                    try {
                        downloadGithubRawContentToFile(
                            url = url,
                            dest = tmpFile,
                        ) { progress ->
                            if (!isStopped) {
                                setProgressAsync(workDataOf("progress" to (progress ?: 0)))
                                setForeground(createForegroundInfo(translationId, progress))
                            }
                        }
                        lastError = null
                        break
                    } catch (e: Exception) {
                        lastError = e
                    }
                }
                lastError?.let { throw it }
            }

            val bundle = CorpusBundle.parseFrom(decodePayload(tmpFile))
            val payload = bundle.toImportPayloadOrNull() ?: error("")

            // A translation bundle references hadith ids. On a fresh install the
            // hadith corpora may not have been imported yet (for example when the
            // user opens Settings > Translations before the Hadith tab). Import
            // them first so the foreign keys are valid.
            if (database.hadithDao.getCollections().isEmpty()) {
                DatabaseHelper.populateHadithDataFromAssets(ctx, database)
            }

            database.withWriteTransaction {
                database.importDao.deleteTranslationData(translationId)
                database.insertCorpusImportPayload(payload)
            }

            TranslationManager.saveResourceVersion(
                context = ctx, id = translationId, version = bundle.contentVersion
            )

            SearchIndexScheduler.enqueueLang(applicationContext, translationId)
        } finally {
            if (tmpFile.exists()) {
                tmpFile.delete()
            }
        }
    }

    /**
     * Copies a translation shipped under `assets/translations/<id>.pb.gz` so the normal
     * import path can consume it without a network download. Returns false when the
     * translation is not bundled, letting the caller fall back to GitHub.
     */
    private fun copyBundledTranslationToFile(translationId: String, dest: File): Boolean {
        // AAPT strips the .gz suffix while packaging, so the bundled asset may be
        // stored as translations/<id>.pb. Try both names.
        for (name in listOf("translations/$translationId.pb.gz", "translations/$translationId.pb")) {
            try {
                ctx.assets.open(name).use { input ->
                    dest.outputStream().buffered().use { output ->
                        input.copyTo(output)
                    }
                }
                return true
            } catch (_: IOException) {
                // try next name
            }
        }

        return false
    }

    private fun hasBundledTranslation(translationId: String): Boolean {
        for (name in listOf("translations/$translationId.pb.gz", "translations/$translationId.pb")) {
            try {
                ctx.assets.open(name).use { return true }
            } catch (_: IOException) {
                // try next name
            }
        }
        return false
    }

    private suspend fun decodePayload(source: File): ByteArray = withContext(Dispatchers.IO) {
        if (!source.exists()) throw IOException("Source file does not exist")

        val inputFactory: () -> InputStream = if (source.isGzip()) {
            {
                GZIPInputStream(
                    source
                        .inputStream()
                        .buffered()
                )
            }
        } else {
            {
                source
                    .inputStream()
                    .buffered()
            }
        }

        inputFactory().use { stream ->
            stream.readBytes()
        }
    }

    private fun createForegroundInfo(
        translationId: String,
        progress: Int?,
    ): ForegroundInfo {
        val channelId = NotificationUtils.CHANNEL_ID_DOWNLOADS
        val builder = NotificationCompat
            .Builder(ctx, channelId)
            .apply {
                setAutoCancel(false)
                setOngoing(true)
                setShowWhen(false)
                setSilent(true)
                setOnlyAlertOnce(true)
                setSmallIcon(R.drawable.logo_icon)
                setContentTitle(ctx.getString(R.string.downloading))
                setContentText(TranslationUtils.getHadithTranslation(translationId).label)
                setCategory(NotificationCompat.CATEGORY_PROGRESS)
                setProgress(100, progress ?: 0, progress == null)
            }

        val flag = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val activityIntent = Intent(ctx, MainActivity::class.java).apply {
            putExtra(Keys.NAV_DESTINATION, Routes.SETTINGS_TRANSLATIONS)
        }

        builder.setContentIntent(
            PendingIntent.getActivity(
                ctx,
                translationId.hashCode(),
                activityIntent,
                flag,
            )
        )

        builder.addAction(
            R.drawable.ic_x,
            ctx.getString(R.string.cancel),
            WorkManager
                .getInstance(applicationContext)
                .createCancelPendingIntent(id)
        )

        return ForegroundInfo(
            translationId.hashCode(),
            builder.build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }
}


suspend fun downloadGithubRawContentToFile(
    url: String,
    dest: File,
    setProgress: suspend (Int?) -> Unit,
) = withContext(Dispatchers.IO) {
    val response = fetchInventoryStreamingResponse(url)

    if (!response.isSuccessful) {
        throw IOException("Download failed: HTTP ${response.code()}")
    }

    val body = response.body() ?: throw IOException("Response body is null")
    val totalBytes = body.contentLength()
    var downloaded = 0L

    body
        .byteStream()
        .use { input ->
            dest
                .outputStream()
                .buffered()
                .use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var lastUpdateTime = 0L

                    while (true) {
                        ensureActive()

                        val bytes = input.read(buffer)
                        if (bytes <= 0) break

                        output.write(buffer, 0, bytes)
                        downloaded += bytes

                        /*if (BuildConfig.DEBUG) {
                            val delayMs = (bytes * 1000L) / (100 * 1024L) // (~100 KB/s)
                            if (delayMs > 0L) delay(delayMs)
                        }*/

                        val now = System.currentTimeMillis()
                        val isFinished = totalBytes > 0L && downloaded == totalBytes

                        if (now - lastUpdateTime >= 2000L || isFinished) {
                            lastUpdateTime = now

                            val progress = if (totalBytes > 0) {
                                ((downloaded * 100) / totalBytes).toInt()
                            } else {
                                null
                            }

                            setProgress(progress)
                        }
                    }

                    output.flush()
                }
        }
}

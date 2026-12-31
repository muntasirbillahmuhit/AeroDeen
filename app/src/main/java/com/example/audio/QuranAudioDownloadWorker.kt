package com.example.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.R
import com.example.data.NetworkClient
import com.example.data.QuranRepository
import com.example.data.ReciterCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

class QuranAudioDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val httpClient by lazy {
        NetworkClient.okHttpClient.newBuilder()
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val reciterId = inputData.getString(KEY_RECITER_ID)?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure()
        val surahNumber = inputData.getInt(KEY_SURAH_NUMBER, -1)
        if (surahNumber !in 1..114) {
            return@withContext Result.failure()
        }

        val reciter = ReciterCatalog.findById(reciterId)
        val surah = QuranRepository(applicationContext).loadAllSurahsSync()
            .firstOrNull { it.number == surahNumber }
            ?: return@withContext Result.failure()

        if (surah.ayahs.isEmpty()) {
            return@withContext Result.failure()
        }

        val surahName = inputData.getString(KEY_SURAH_NAME)?.takeIf { it.isNotBlank() }
            ?: surah.englishName
        val total = surah.ayahs.size
        val dir = File(applicationContext.filesDir, "quran_audio/${reciter.id}/$surahNumber")
        if (!dir.exists()) dir.mkdirs()

        var completed = surah.ayahs.count { ayah ->
            val file = QuranAudioDownloader.localAyahFile(
                applicationContext,
                reciter.id,
                surahNumber,
                ayah.numberInSurah
            )
            file.exists() && file.length() > QuranAudioDownloader.MIN_AUDIO_BYTES
        }

        ensureNotificationChannel()
        promoteToForeground(surahNumber, surahName, completed, total)
        setProgress(progressData(reciter.id, surahNumber, completed, total))

        var retryableFailure = false
        var permanentFailure = false

        try {
            for (ayah in surah.ayahs) {
                coroutineContext.ensureActive()
                val target = QuranAudioDownloader.localAyahFile(
                    applicationContext,
                    reciter.id,
                    surahNumber,
                    ayah.numberInSurah
                )
                if (target.exists() && target.length() > QuranAudioDownloader.MIN_AUDIO_BYTES) {
                    continue
                }

                val url = reciter.audioUrl(surahNumber, ayah.numberInSurah, ayah.number)
                val request = Request.Builder().url(url).build()
                val tmpFile = File(dir, "${ayah.numberInSurah}.mp3.tmp")
                val call = httpClient.newCall(request)
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) {
                            val code = response.code()
                            if (code == 400 || code == 403 || code == 404 || code == 410) {
                                permanentFailure = true
                            } else {
                                retryableFailure = true
                            }
                            throw IOException("HTTP $code")
                        }
                        val body = response.body() ?: run {
                            retryableFailure = true
                            throw IOException("Empty audio body")
                        }
                        tmpFile.outputStream().use { out ->
                            body.byteStream().copyTo(out)
                        }
                    }
                    if (!tmpFile.renameTo(target)) {
                        tmpFile.copyTo(target, overwrite = true)
                        tmpFile.delete()
                    }
                } catch (ce: CancellationException) {
                    tmpFile.delete()
                    throw ce
                } catch (e: IOException) {
                    tmpFile.delete()
                    if (!permanentFailure) retryableFailure = true
                    throw e
                } catch (e: Exception) {
                    tmpFile.delete()
                    retryableFailure = true
                    throw e
                }

                completed++
                val progress = progressData(reciter.id, surahNumber, completed, total)
                setProgress(progress)
                updateForegroundQuietly(surahNumber, surahName, completed, total)
            }

            Result.success(progressData(reciter.id, surahNumber, total, total))
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            val out = progressData(reciter.id, surahNumber, completed, total)
            if (permanentFailure && !retryableFailure) {
                Result.failure(out)
            } else {
                Result.retry()
            }
        }
    }

    private suspend fun promoteToForeground(
        surahNumber: Int,
        surahName: String,
        completed: Int,
        total: Int
    ) {
        val info = createForegroundInfo(surahNumber, surahName, completed, total)
        runCatching { setForeground(info) }
    }

    private fun updateForegroundQuietly(
        surahNumber: Int,
        surahName: String,
        completed: Int,
        total: Int
    ) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val notification = buildNotification(surahName, completed, total)
        runCatching { manager.notify(notificationIdFor(surahNumber), notification) }
    }

    private fun createForegroundInfo(
        surahNumber: Int,
        surahName: String,
        completed: Int,
        total: Int
    ): ForegroundInfo {
        val notification = buildNotification(surahName, completed, total)
        val notificationId = notificationIdFor(surahNumber)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    private fun buildNotification(
        surahName: String,
        completed: Int,
        total: Int
    ) = NotificationCompat.Builder(applicationContext, DOWNLOAD_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_recitation)
        .setContentTitle("Downloading $surahName")
        .setContentText("$completed / $total ayahs")
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        .setProgress(total.coerceAtLeast(1), completed.coerceIn(0, total.coerceAtLeast(1)), false)
        .addAction(
            android.R.drawable.ic_menu_close_clear_cancel,
            applicationContext.getString(android.R.string.cancel),
            WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        )
        .build()

    private fun ensureNotificationChannel() {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(DOWNLOAD_CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            DOWNLOAD_CHANNEL_ID,
            "AeroDeen Quran Downloads",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Progress notifications for offline Surah recitation downloads."
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun progressData(
        reciterId: String,
        surahNumber: Int,
        completed: Int,
        total: Int
    ): Data = workDataOf(
        KEY_RECITER_ID to reciterId,
        KEY_SURAH_NUMBER to surahNumber,
        KEY_COMPLETED_AYAHS to completed,
        KEY_TOTAL_AYAHS to total
    )

    companion object {
        const val DOWNLOAD_CHANNEL_ID = "aerodeen_quran_downloads_v1"
        const val KEY_RECITER_ID = "reciter_id"
        const val KEY_SURAH_NUMBER = "surah_number"
        const val KEY_SURAH_NAME = "surah_name"
        const val KEY_COMPLETED_AYAHS = "completed_ayahs"
        const val KEY_TOTAL_AYAHS = "total_ayahs"
        const val TAG_DOWNLOAD = "quran_audio_download"

        private const val NOTIFICATION_ID_BASE = 3100

        fun uniqueWorkName(reciterId: String, surahNumber: Int): String =
            "quran_download_${reciterId}_$surahNumber"

        fun reciterTag(reciterId: String): String = "reciter:$reciterId"

        fun surahTag(surahNumber: Int): String = "surah:$surahNumber"

        private fun notificationIdFor(surahNumber: Int): Int = NOTIFICATION_ID_BASE + surahNumber
    }
}

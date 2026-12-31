package com.example.audio

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.data.Reciter
import com.example.data.Surah
import com.example.data.SurahDownloadState
import com.example.data.SurahDownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

class QuranAudioDownloader(
    context: Context,
    private val scope: CoroutineScope
) {
    private val appContext = context.applicationContext ?: context
    @Volatile
    private var activeReciterId: String? = null
    @Volatile
    private var cachedSurahs: List<Surah> = emptyList()
    @Volatile
    private var refreshJob: Job? = null
    @Volatile
    private var observerJob: Job? = null
    @Volatile
    private var latestWorkInfos: List<WorkInfo> = emptyList()

    private val _downloadStates = MutableStateFlow<Map<Int, SurahDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<Int, SurahDownloadState>> = _downloadStates.asStateFlow()

    init {
        startObservingWorkInfos()
    }

    private fun workManagerOrNull(): WorkManager? =
        runCatching { WorkManager.getInstance(appContext) }.getOrNull()

    private fun startObservingWorkInfos() {
        val workManager = workManagerOrNull() ?: return
        observerJob?.cancel()
        observerJob = scope.launch(Dispatchers.IO) {
            workManager.getWorkInfosByTagFlow(QuranAudioDownloadWorker.TAG_DOWNLOAD)
                .collect { infos ->
                    latestWorkInfos = infos
                    val reciterId = activeReciterId
                    val surahs = cachedSurahs
                    if (reciterId != null && surahs.isNotEmpty()) {
                        recomputeStates(reciterId, surahs, infos)
                    } else if (reciterId != null) {
                        applyWorkInfosOnly(reciterId, infos)
                    }
                }
        }
    }

    fun localAyahFile(reciterId: String, surahNumber: Int, ayahInSurah: Int): File =
        Companion.localAyahFile(appContext, reciterId, surahNumber, ayahInSurah)

    fun isAyahDownloaded(reciterId: String, surahNumber: Int, ayahInSurah: Int): Boolean {
        val file = localAyahFile(reciterId, surahNumber, ayahInSurah)
        return file.exists() && file.length() > MIN_AUDIO_BYTES
    }

    fun refreshStatesForReciter(reciterId: String, surahs: List<Surah>) {
        activeReciterId = reciterId
        cachedSurahs = surahs
        refreshJob?.cancel()
        refreshJob = scope.launch(Dispatchers.IO) {
            val infos = runCatching {
                workManagerOrNull()
                    ?.getWorkInfosByTag(QuranAudioDownloadWorker.TAG_DOWNLOAD)
                    ?.get()
            }.getOrNull() ?: latestWorkInfos
            latestWorkInfos = infos
            ensureActive()
            recomputeStates(reciterId, surahs, infos)
        }
    }

    private fun recomputeStates(
        reciterId: String,
        surahs: List<Surah>,
        infos: List<WorkInfo>
    ) {
        val workBySurah = indexWorkInfosForReciter(reciterId, infos)
        val next = HashMap<Int, SurahDownloadState>(surahs.size)
        val reciterRoot = File(appContext.filesDir, "quran_audio/$reciterId")
        val hasReciterRoot = reciterRoot.exists() && reciterRoot.isDirectory

        for (surah in surahs) {
            val diskCount = if (hasReciterRoot) {
                val dir = File(reciterRoot, surah.number.toString())
                val files = dir.listFiles()
                if (files != null && files.isNotEmpty()) {
                    val validNames = HashSet<String>(files.size)
                    for (file in files) {
                        if (file.length() > MIN_AUDIO_BYTES) {
                            validNames.add(file.name)
                        }
                    }
                    surah.ayahs.count { "${it.numberInSurah}.mp3" in validNames }
                } else 0
            } else 0

            val workInfo = workBySurah[surah.number]
            val mapped = mapWorkInfoToState(
                reciterId = reciterId,
                surahNumber = surah.number,
                diskCount = diskCount,
                totalAyahs = surah.numberOfAyahs,
                workInfo = workInfo
            )
            next[surah.number] = mapped
        }

        if (activeReciterId == reciterId) {
            _downloadStates.value = next
        }
    }

    private fun applyWorkInfosOnly(reciterId: String, infos: List<WorkInfo>) {
        val workBySurah = indexWorkInfosForReciter(reciterId, infos)
        if (workBySurah.isEmpty()) return
        _downloadStates.update { current ->
            val updated = current.toMutableMap()
            workBySurah.forEach { (surahNumber, workInfo) ->
                val prev = current[surahNumber]
                val total = workInfo.progress.getInt(
                    QuranAudioDownloadWorker.KEY_TOTAL_AYAHS,
                    workInfo.outputData.getInt(
                        QuranAudioDownloadWorker.KEY_TOTAL_AYAHS,
                        prev?.totalAyahs ?: 0
                    )
                )
                updated[surahNumber] = mapWorkInfoToState(
                    reciterId = reciterId,
                    surahNumber = surahNumber,
                    diskCount = prev?.downloadedAyahs ?: 0,
                    totalAyahs = total,
                    workInfo = workInfo
                )
            }
            updated
        }
    }

    private fun indexWorkInfosForReciter(
        reciterId: String,
        infos: List<WorkInfo>
    ): Map<Int, WorkInfo> {
        val reciterTag = QuranAudioDownloadWorker.reciterTag(reciterId)
        val result = HashMap<Int, WorkInfo>()
        for (info in infos) {
            if (reciterTag !in info.tags) continue
            val surahTag = info.tags.firstOrNull { it.startsWith("surah:") } ?: continue
            val surahNumber = surahTag.removePrefix("surah:").toIntOrNull() ?: continue
            val existing = result[surahNumber]
            if (existing == null || priorityOf(info.state) >= priorityOf(existing.state)) {
                result[surahNumber] = info
            }
        }
        return result
    }

    private fun priorityOf(state: WorkInfo.State): Int = when (state) {
        WorkInfo.State.RUNNING -> 4
        WorkInfo.State.ENQUEUED -> 3
        WorkInfo.State.BLOCKED -> 2
        WorkInfo.State.FAILED -> 1
        WorkInfo.State.SUCCEEDED, WorkInfo.State.CANCELLED -> 0
    }

    private fun mapWorkInfoToState(
        reciterId: String,
        surahNumber: Int,
        diskCount: Int,
        totalAyahs: Int,
        workInfo: WorkInfo?
    ): SurahDownloadState {
        val allDownloadedOnDisk = totalAyahs > 0 && diskCount >= totalAyahs
        if (workInfo == null) {
            return SurahDownloadState(
                surahNumber = surahNumber,
                reciterId = reciterId,
                status = if (allDownloadedOnDisk) SurahDownloadStatus.DOWNLOADED else SurahDownloadStatus.NOT_DOWNLOADED,
                downloadedAyahs = diskCount,
                totalAyahs = totalAyahs
            )
        }
        val progressCompleted = workInfo.progress.getInt(QuranAudioDownloadWorker.KEY_COMPLETED_AYAHS, diskCount)
        val effectiveCompleted = maxOf(diskCount, progressCompleted).coerceAtMost(totalAyahs.coerceAtLeast(diskCount))

        val status = when (workInfo.state) {
            WorkInfo.State.RUNNING, WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED ->
                SurahDownloadStatus.DOWNLOADING
            WorkInfo.State.SUCCEEDED ->
                if (allDownloadedOnDisk) {
                    SurahDownloadStatus.DOWNLOADED
                } else {
                    SurahDownloadStatus.NOT_DOWNLOADED
                }
            WorkInfo.State.FAILED ->
                if (allDownloadedOnDisk) SurahDownloadStatus.DOWNLOADED else SurahDownloadStatus.ERROR
            WorkInfo.State.CANCELLED ->
                if (allDownloadedOnDisk) SurahDownloadStatus.DOWNLOADED else SurahDownloadStatus.NOT_DOWNLOADED
        }

        val reportedCount = when (status) {
            SurahDownloadStatus.DOWNLOADED -> totalAyahs
            SurahDownloadStatus.DOWNLOADING -> effectiveCompleted
            SurahDownloadStatus.ERROR -> effectiveCompleted
            SurahDownloadStatus.NOT_DOWNLOADED -> diskCount
        }
        return SurahDownloadState(
            surahNumber = surahNumber,
            reciterId = reciterId,
            status = status,
            downloadedAyahs = reportedCount,
            totalAyahs = totalAyahs
        )
    }

    fun downloadSurah(reciter: Reciter, surah: Surah) {
        if (surah.ayahs.isEmpty()) return
        val workManager = workManagerOrNull() ?: return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<QuranAudioDownloadWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .setInputData(
                workDataOf(
                    QuranAudioDownloadWorker.KEY_RECITER_ID to reciter.id,
                    QuranAudioDownloadWorker.KEY_SURAH_NUMBER to surah.number,
                    QuranAudioDownloadWorker.KEY_SURAH_NAME to surah.englishName,
                    QuranAudioDownloadWorker.KEY_TOTAL_AYAHS to surah.numberOfAyahs
                )
            )
            .addTag(QuranAudioDownloadWorker.TAG_DOWNLOAD)
            .addTag(QuranAudioDownloadWorker.reciterTag(reciter.id))
            .addTag(QuranAudioDownloadWorker.surahTag(surah.number))
            .build()

        workManager.enqueueUniqueWork(
            QuranAudioDownloadWorker.uniqueWorkName(reciter.id, surah.number),
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun cancelDownload(reciterId: String, surahNumber: Int, totalAyahs: Int) {
        workManagerOrNull()?.cancelUniqueWork(
            QuranAudioDownloadWorker.uniqueWorkName(reciterId, surahNumber)
        )
        updateState(
            SurahDownloadState(
                surahNumber = surahNumber,
                reciterId = reciterId,
                status = SurahDownloadStatus.NOT_DOWNLOADED,
                downloadedAyahs = 0,
                totalAyahs = totalAyahs
            )
        )
    }

    fun deleteDownloadedSurah(reciterId: String, surahNumber: Int, totalAyahs: Int) {
        cancelDownload(reciterId, surahNumber, totalAyahs)
        scope.launch(Dispatchers.IO) {
            val dir = File(appContext.filesDir, "quran_audio/$reciterId/$surahNumber")
            if (dir.exists()) {
                dir.deleteRecursively()
            }
            workManagerOrNull()?.pruneWork()
            updateState(
                SurahDownloadState(
                    surahNumber = surahNumber,
                    reciterId = reciterId,
                    status = SurahDownloadStatus.NOT_DOWNLOADED,
                    downloadedAyahs = 0,
                    totalAyahs = totalAyahs
                )
            )
        }
    }

    private fun updateState(state: SurahDownloadState) {
        val selected = activeReciterId
        if (selected != null && selected != state.reciterId) return
        _downloadStates.update { current ->
            current + (state.surahNumber to state)
        }
    }

    companion object {
        internal const val MIN_AUDIO_BYTES = 128L

        internal fun localAyahFile(
            context: Context,
            reciterId: String,
            surahNumber: Int,
            ayahInSurah: Int
        ): File {
            val base = (context.applicationContext ?: context).filesDir
            val dir = File(base, "quran_audio/$reciterId/$surahNumber")
            return File(dir, "$ayahInSurah.mp3")
        }
    }
}

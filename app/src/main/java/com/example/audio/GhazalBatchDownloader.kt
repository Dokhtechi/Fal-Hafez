package com.example.audio

import android.util.Log
import com.example.data.NetworkChecker
import com.example.model.Ghazal
import com.example.util.PersianNumbers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val TAG = "GhazalBatchDownloader"

/**
 * Downloads verified Hafez ghazal audio files sequentially (ghazal 1..495)
 * into persistent app-private offline storage (`filesDir/hafez_audio_offline`).
 *
 * Key guarantees:
 * - Strictly skips ghazals that are already downloaded & verified on disk (resumable across pause/app restart).
 * - Uses verse-verified Ganjoor resolution and atomic `.part` file downloads.
 * - Polite delay between network requests + bounded per-ghazal timeouts.
 * - Halts immediately on low storage or storage I/O error without leaving corrupt files.
 * - Isolates single-ghazal errors so the rest of the queue continues cleanly.
 */
class GhazalBatchDownloader(
    private val repository: GhazalAudioRepository,
    private val networkChecker: NetworkChecker,
    private val scope: CoroutineScope,
    private val onGhazalCached: (Ghazal) -> Unit = {},
) {
    private val _state = MutableStateFlow(BatchDownloadUiState())
    val state: StateFlow<BatchDownloadUiState> = _state.asStateFlow()

    private var batchJob: Job? = null

    fun refreshStats(totalGhazalsCount: Int = _state.value.totalCount) {
        scope.launch {
            val stats = withContext(Dispatchers.IO) { repository.getOfflineCacheStats() }
            val safeTotal = totalGhazalsCount.coerceAtLeast(stats.downloadedCount)
            _state.update { current ->
                val adjustedStatus = when {
                    current.status == BatchDownloadStatus.RUNNING -> current.status
                    safeTotal > 0 && stats.downloadedCount >= safeTotal -> BatchDownloadStatus.COMPLETED
                    current.status == BatchDownloadStatus.COMPLETED && stats.downloadedCount < safeTotal -> BatchDownloadStatus.IDLE
                    else -> current.status
                }
                current.copy(
                    status = adjustedStatus,
                    totalCount = safeTotal,
                    downloadedCount = stats.downloadedCount,
                    totalBytesOnDisk = stats.totalBytes,
                )
            }
        }
    }

    fun startOrResume(allGhazals: List<Ghazal>) {
        if (allGhazals.isEmpty()) return
        if (batchJob?.isActive == true) return

        val ordered = allGhazals.sortedBy { it.number }
        val total = ordered.size

        if (!networkChecker.isOnline()) {
            scope.launch {
                val stats = withContext(Dispatchers.IO) { repository.getOfflineCacheStats() }
                if (stats.downloadedCount >= total) {
                    _state.update {
                        it.copy(
                            status = BatchDownloadStatus.COMPLETED,
                            totalCount = total,
                            downloadedCount = stats.downloadedCount,
                            totalBytesOnDisk = stats.totalBytes,
                            statusMessage = "همهٔ غزل‌ها از قبل در حافظهٔ دستگاه ذخیره شده‌اند.",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            status = BatchDownloadStatus.STOPPED_ERROR,
                            totalCount = total,
                            downloadedCount = stats.downloadedCount,
                            totalBytesOnDisk = stats.totalBytes,
                            statusMessage = "اتصال اینترنت برقرار نیست؛ پس از اتصال می‌توانید دانلود دسته‌جمعی را شروع یا ادامه دهید.",
                        )
                    }
                }
            }
            return
        }

        batchJob = scope.launch(Dispatchers.IO) {
            val initialStats = repository.getOfflineCacheStats()
            var succeeded = 0
            var skipped = 0
            var failed = 0
            var processed = 0

            _state.update {
                it.copy(
                    status = BatchDownloadStatus.RUNNING,
                    totalCount = total,
                    downloadedCount = initialStats.downloadedCount,
                    totalBytesOnDisk = initialStats.totalBytes,
                    processedInRun = 0,
                    succeededInRun = 0,
                    skippedInRun = 0,
                    failedInRun = 0,
                    currentGhazalNumber = null,
                    currentGhazalProgress = null,
                    statusMessage = "در حال بررسی و دانلود ترتیبی صوت غزلیات…",
                )
            }

            try {
                for (ghazal in ordered) {
                    ensureActive()

                    // 1. Skip already verified offline files without touching the network
                    if (repository.findVerifiedOfflineAudio(ghazal) != null) {
                        skipped++
                        processed++
                        _state.update {
                            it.copy(
                                processedInRun = processed,
                                skippedInRun = skipped,
                            )
                        }
                        continue
                    }

                    // 2. Check free storage space before each network download
                    if (!repository.hasSufficientFreeStorage()) {
                        val stats = repository.getOfflineCacheStats()
                        _state.update {
                            it.copy(
                                status = BatchDownloadStatus.STOPPED_ERROR,
                                downloadedCount = stats.downloadedCount,
                                totalBytesOnDisk = stats.totalBytes,
                                currentGhazalNumber = null,
                                currentGhazalProgress = null,
                                statusMessage = "فضای خالی حافظه دستگاه کافی نیست؛ دانلود متوقف شد و فایل‌های دانلودشده سالم باقی ماندند.",
                            )
                        }
                        return@launch
                    }

                    // 3. Check network connectivity before each request
                    if (!networkChecker.isOnline()) {
                        val stats = repository.getOfflineCacheStats()
                        _state.update {
                            it.copy(
                                status = BatchDownloadStatus.STOPPED_ERROR,
                                downloadedCount = stats.downloadedCount,
                                totalBytesOnDisk = stats.totalBytes,
                                currentGhazalNumber = null,
                                currentGhazalProgress = null,
                                statusMessage = "اتصال اینترنت قطع شد؛ فایل‌های قبلی ذخیره ماندند و پس از اتصال می‌توانید از همین‌جا ادامه دهید.",
                            )
                        }
                        return@launch
                    }

                    _state.update {
                        it.copy(
                            currentGhazalNumber = ghazal.number,
                            currentGhazalProgress = null,
                            statusMessage = "در حال دریافت صوت غزل شماره ${PersianNumbers.toPersian(ghazal.number)}…",
                        )
                    }

                    // 4. Resolve & download with strict per-ghazal bounded timeout
                    val outcome = try {
                        withTimeout(PER_GHAZAL_TOTAL_TIMEOUT_MS) {
                            when (val resolution = repository.resolveGhazalAudio(ghazal)) {
                                is AudioResolutionResult.Unavailable -> {
                                    SingleGhazalBatchOutcome.Failed(isStorageError = false, isOffline = resolution.isOffline)
                                }

                                is AudioResolutionResult.Found -> {
                                    if (resolution.source.isLocalOfflineFile) {
                                        SingleGhazalBatchOutcome.Skipped
                                    } else {
                                        when (
                                            val dl = repository.downloadToOfflineCache(
                                                ghazal = ghazal,
                                                remoteSource = resolution.source,
                                                onProgress = { progress ->
                                                    _state.update { state ->
                                                        if (state.status == BatchDownloadStatus.RUNNING &&
                                                            state.currentGhazalNumber == ghazal.number
                                                        ) {
                                                            state.copy(currentGhazalProgress = progress)
                                                        } else {
                                                            state
                                                        }
                                                    }
                                                },
                                            )
                                        ) {
                                            is AudioDownloadResult.Ready -> SingleGhazalBatchOutcome.Succeeded
                                            is AudioDownloadResult.Failed -> SingleGhazalBatchOutcome.Failed(
                                                isStorageError = dl.isStorageError,
                                                isOffline = !networkChecker.isOnline(),
                                                storageMessage = dl.persianMessage,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: TimeoutCancellationException) {
                        Log.w(TAG, "Batch item timed out for ghazal ${ghazal.number}")
                        SingleGhazalBatchOutcome.Failed(isStorageError = false, isOffline = !networkChecker.isOnline())
                    }

                    processed++

                    when (outcome) {
                        SingleGhazalBatchOutcome.Skipped -> {
                            skipped++
                        }

                        SingleGhazalBatchOutcome.Succeeded -> {
                            succeeded++
                            onGhazalCached(ghazal)
                        }

                        is SingleGhazalBatchOutcome.Failed -> {
                            if (outcome.isStorageError) {
                                val stats = repository.getOfflineCacheStats()
                                _state.update {
                                    it.copy(
                                        status = BatchDownloadStatus.STOPPED_ERROR,
                                        downloadedCount = stats.downloadedCount,
                                        totalBytesOnDisk = stats.totalBytes,
                                        processedInRun = processed,
                                        succeededInRun = succeeded,
                                        skippedInRun = skipped,
                                        failedInRun = failed + 1,
                                        currentGhazalNumber = null,
                                        currentGhazalProgress = null,
                                        statusMessage = outcome.storageMessage
                                            ?: "خطا در ذخیره‌سازی یا کمبود فضای حافظه؛ دانلود متوقف شد.",
                                    )
                                }
                                return@launch
                            }
                            if (outcome.isOffline) {
                                val stats = repository.getOfflineCacheStats()
                                _state.update {
                                    it.copy(
                                        status = BatchDownloadStatus.STOPPED_ERROR,
                                        downloadedCount = stats.downloadedCount,
                                        totalBytesOnDisk = stats.totalBytes,
                                        processedInRun = processed,
                                        succeededInRun = succeeded,
                                        skippedInRun = skipped,
                                        failedInRun = failed + 1,
                                        currentGhazalNumber = null,
                                        currentGhazalProgress = null,
                                        statusMessage = "اتصال اینترنت قطع شد؛ می‌توانید پس از اتصال دوباره ادامه دهید.",
                                    )
                                }
                                return@launch
                            }
                            failed++
                        }
                    }

                    val updatedStats = repository.getOfflineCacheStats()
                    _state.update {
                        it.copy(
                            downloadedCount = updatedStats.downloadedCount,
                            totalBytesOnDisk = updatedStats.totalBytes,
                            processedInRun = processed,
                            succeededInRun = succeeded,
                            skippedInRun = skipped,
                            failedInRun = failed,
                            currentGhazalProgress = null,
                        )
                    }

                    // Polite delay between network requests to avoid overloading Ganjoor servers
                    delay(INTER_REQUEST_DELAY_MS)
                }

                val finalStats = repository.getOfflineCacheStats()
                val summary = buildString {
                    append("بررسی همهٔ غزلیات پایان یافت (")
                    append(PersianNumbers.toPersian(finalStats.downloadedCount))
                    append(" از ")
                    append(PersianNumbers.toPersian(total))
                    append(" غزل آمادهٔ پخش")
                    if (failed > 0) {
                        append(" · ")
                        append(PersianNumbers.toPersian(failed))
                        append(" مورد ناموفق")
                    }
                    append(").")
                }
                _state.update {
                    it.copy(
                        status = BatchDownloadStatus.COMPLETED,
                        totalCount = total,
                        downloadedCount = finalStats.downloadedCount,
                        totalBytesOnDisk = finalStats.totalBytes,
                        processedInRun = processed,
                        succeededInRun = succeeded,
                        skippedInRun = skipped,
                        failedInRun = failed,
                        currentGhazalNumber = null,
                        currentGhazalProgress = null,
                        statusMessage = summary,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                Log.e(TAG, "Unexpected error during batch download", err)
                val stats = repository.getOfflineCacheStats()
                _state.update {
                    it.copy(
                        status = BatchDownloadStatus.STOPPED_ERROR,
                        downloadedCount = stats.downloadedCount,
                        totalBytesOnDisk = stats.totalBytes,
                        currentGhazalNumber = null,
                        currentGhazalProgress = null,
                        statusMessage = "دانلود دسته‌جمعی به دلیل خطای غیرمنتظره متوقف شد؛ فایل‌های دانلودشده حفظ شدند.",
                    )
                }
            }
        }
    }

    fun pause() {
        val active = batchJob
        if (active != null && active.isActive) {
            active.cancel()
            batchJob = null
            _state.update {
                it.copy(
                    status = BatchDownloadStatus.PAUSED,
                    currentGhazalNumber = null,
                    currentGhazalProgress = null,
                    statusMessage = "دانلود دسته‌جمعی به‌صورت موقت متوقف شد؛ هر زمان مایل باشید از ادامهٔ غزل‌های باقی‌مانده از سر گرفته می‌شود.",
                )
            }
            refreshStats(_state.value.totalCount)
        }
    }

    fun cancel() {
        batchJob?.cancel()
        batchJob = null
        _state.update {
            it.copy(
                status = BatchDownloadStatus.IDLE,
                currentGhazalNumber = null,
                currentGhazalProgress = null,
                statusMessage = null,
            )
        }
        refreshStats(_state.value.totalCount)
    }

    private sealed interface SingleGhazalBatchOutcome {
        data object Succeeded : SingleGhazalBatchOutcome
        data object Skipped : SingleGhazalBatchOutcome
        data class Failed(
            val isStorageError: Boolean,
            val isOffline: Boolean,
            val storageMessage: String? = null,
        ) : SingleGhazalBatchOutcome
    }

    companion object {
        const val INTER_REQUEST_DELAY_MS = 450L
        const val PER_GHAZAL_TOTAL_TIMEOUT_MS = 30_000L
    }
}

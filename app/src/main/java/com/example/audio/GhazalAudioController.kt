package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.example.data.NetworkChecker
import com.example.model.Ghazal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "GhazalAudioController"

private sealed interface PrepareOutcome {
    data class Ready(val durationMs: Long) : PrepareOutcome
    data class Failed(val message: String) : PrepareOutcome
}

/**
 * Coordinates verse-verified ghazal recitation download, local offline playback,
 * strict timeouts, per-ghazal isolation, and complete lifecycle cleanup.
 */
class GhazalAudioController(
    private val context: Context,
    private val repository: GhazalAudioRepository,
    private val scope: CoroutineScope,
    private val onOfflineCacheChanged: () -> Unit = {},
    private val onRecitationPlaybackActiveChanged: (Boolean) -> Unit = {},
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var recitationPlayer: MediaPlayer? = null
    private var preparedGhazalKey: String = ""
    private var activeTaskJob: Job? = null
    private var offlineCheckJob: Job? = null
    private var progressJob: Job? = null
    private val sessionCounter = AtomicLong(0L)

    @Suppress("DEPRECATION")
    private val audioFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> pauseForBackground()

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                if (!_audioState.value.isMuted) {
                    applyRecitationVolume(0.35f)
                }
            }

            AudioManager.AUDIOFOCUS_GAIN -> {
                applyRecitationVolume(if (_audioState.value.isMuted) 0f else 1.0f)
            }
        }
    }

    private var focusRequest: AudioFocusRequest? = null

    private val _audioState = MutableStateFlow(GhazalAudioUiState())
    val audioState: StateFlow<GhazalAudioUiState> = _audioState.asStateFlow()

    private fun ghazalKey(ghazal: Ghazal): String = "${ghazal.id}:${ghazal.number}"

    fun syncToGhazal(ghazal: Ghazal?) {
        val number = ghazal?.number ?: 0
        val current = _audioState.value
        val alreadySynced = current.ghazalNumber == number && number > 0 && preparedGhazalKey.isNotEmpty()

        if (current.ghazalNumber == number && number > 0 && !current.isBusy && !current.isPlaying) {
            refreshOfflineStatusAsync(ghazal)
            return
        }

        if (!alreadySynced || current.ghazalNumber != number) {
            stopRecitationInternal()
            abandonAudioFocus()

            _audioState.update {
                it.copy(
                    ghazalNumber = number,
                    playbackStatus = RecitationPlaybackStatus.IDLE,
                    positionMs = 0L,
                    durationMs = 0L,
                    isDownloadedOffline = false,
                    offlineFileSizeBytes = 0L,
                    downloadProgress = null,
                    narratorLabel = GhazalAudioUiState.DEFAULT_NARRATOR_NAME,
                    sourceBadge = "",
                    errorMessage = null,
                )
            }
            refreshOfflineStatusAsync(ghazal)
        }
    }

    fun refreshOfflineCacheStats() {
        scope.launch {
            val stats = withContext(Dispatchers.IO) { repository.getOfflineCacheStats() }
            _audioState.update { it.copy(offlineCacheStats = stats) }
        }
    }

    fun refreshOfflineStatus(ghazal: Ghazal?) {
        refreshOfflineStatusAsync(ghazal)
    }

    private fun refreshOfflineStatusAsync(ghazal: Ghazal?) {
        offlineCheckJob?.cancel()
        if (ghazal == null) return
        val expectedNumber = ghazal.number
        offlineCheckJob = scope.launch {
            val (offline, stats) = withContext(Dispatchers.IO) {
                repository.findVerifiedOfflineAudio(ghazal) to repository.getOfflineCacheStats()
            }
            _audioState.update { state ->
                if (state.ghazalNumber != expectedNumber) {
                    state.copy(offlineCacheStats = stats)
                } else if (offline != null) {
                    state.copy(
                        isDownloadedOffline = true,
                        offlineFileSizeBytes = offline.fileSizeBytes,
                        narratorLabel = offline.narratorName,
                        sourceBadge = offline.sourceLabel,
                        offlineCacheStats = stats,
                    )
                } else {
                    state.copy(
                        isDownloadedOffline = false,
                        offlineFileSizeBytes = 0L,
                        offlineCacheStats = stats,
                    )
                }
            }
        }
    }

    fun togglePlayPause(ghazal: Ghazal?) {
        val targetGhazal = ghazal ?: return
        if (_audioState.value.ghazalNumber != targetGhazal.number) {
            syncToGhazal(targetGhazal)
        }

        when (_audioState.value.playbackStatus) {
            RecitationPlaybackStatus.PLAYING -> pauseRecitationInternal()

            RecitationPlaybackStatus.RESOLVING,
            RecitationPlaybackStatus.DOWNLOADING,
            -> {
                // Allow immediate cancellation if user taps while loading/downloading
                stopAllAudio(targetGhazal)
            }

            RecitationPlaybackStatus.PAUSED -> {
                val mp = recitationPlayer
                if (mp != null && preparedGhazalKey == ghazalKey(targetGhazal)) {
                    onRecitationPlaybackActiveChanged(true)
                    requestAudioFocus()
                    applyCurrentVolume()
                    runCatching { mp.start() }.onSuccess {
                        _audioState.update {
                            it.copy(
                                playbackStatus = RecitationPlaybackStatus.PLAYING,
                                errorMessage = null,
                            )
                        }
                        startProgressPolling()
                    }.onFailure {
                        onRecitationPlaybackActiveChanged(false)
                        resolveDownloadAndOptionallyPlay(targetGhazal, autoPlay = true)
                    }
                } else {
                    resolveDownloadAndOptionallyPlay(targetGhazal, autoPlay = true)
                }
            }

            RecitationPlaybackStatus.IDLE,
            RecitationPlaybackStatus.ERROR,
            -> resolveDownloadAndOptionallyPlay(targetGhazal, autoPlay = true)
        }
    }

    fun downloadForOffline(ghazal: Ghazal?) {
        val targetGhazal = ghazal ?: return
        if (_audioState.value.isBusy) return
        resolveDownloadAndOptionallyPlay(targetGhazal, autoPlay = false)
    }

    fun retryRecitation(ghazal: Ghazal?) {
        val targetGhazal = ghazal ?: return
        stopRecitationInternal()
        resolveDownloadAndOptionallyPlay(targetGhazal, autoPlay = true)
    }

    fun stopAllAudio(currentGhazal: Ghazal? = null) {
        stopRecitationInternal()
        abandonAudioFocus()
        _audioState.update {
            it.copy(
                playbackStatus = RecitationPlaybackStatus.IDLE,
                positionMs = 0L,
                durationMs = 0L,
                downloadProgress = null,
                errorMessage = null,
            )
        }
        if (currentGhazal != null) {
            refreshOfflineStatusAsync(currentGhazal)
        }
    }

    suspend fun deleteOfflineAudioForGhazal(ghazal: Ghazal): Boolean {
        if (_audioState.value.ghazalNumber == ghazal.number) {
            stopRecitationInternal()
            abandonAudioFocus()
        }
        val (deleted, stats) = withContext(Dispatchers.IO) {
            val removed = repository.deleteOfflineAudio(ghazal)
            removed to repository.getOfflineCacheStats()
        }
        _audioState.update { state ->
            if (state.ghazalNumber == ghazal.number) {
                state.copy(
                    playbackStatus = RecitationPlaybackStatus.IDLE,
                    positionMs = 0L,
                    durationMs = 0L,
                    isDownloadedOffline = false,
                    offlineFileSizeBytes = 0L,
                    downloadProgress = null,
                    narratorLabel = GhazalAudioUiState.DEFAULT_NARRATOR_NAME,
                    sourceBadge = "",
                    errorMessage = null,
                    offlineCacheStats = stats,
                )
            } else {
                state.copy(offlineCacheStats = stats)
            }
        }
        if (deleted) {
            onOfflineCacheChanged()
        }
        return deleted
    }

    suspend fun clearAllOfflineAudio(): Int {
        stopRecitationInternal()
        abandonAudioFocus()
        val (count, stats) = withContext(Dispatchers.IO) {
            val removed = repository.clearAllOfflineAudio()
            removed to repository.getOfflineCacheStats()
        }
        _audioState.update {
            it.copy(
                playbackStatus = RecitationPlaybackStatus.IDLE,
                positionMs = 0L,
                durationMs = 0L,
                isDownloadedOffline = false,
                offlineFileSizeBytes = 0L,
                downloadProgress = null,
                narratorLabel = GhazalAudioUiState.DEFAULT_NARRATOR_NAME,
                sourceBadge = "",
                errorMessage = null,
                offlineCacheStats = stats,
            )
        }
        onOfflineCacheChanged()
        return count
    }

    fun toggleMute() {
        val newMuted = !_audioState.value.isMuted
        _audioState.update { it.copy(isMuted = newMuted) }
        applyCurrentVolume()
    }

    fun seekTo(positionMs: Long) {
        val mp = recitationPlayer ?: return
        val state = _audioState.value
        if (!state.hasLoadedTrack) return
        val target = positionMs.coerceIn(0L, state.durationMs)
        runCatching {
            mp.seekTo(target.toInt())
            _audioState.update { it.copy(positionMs = target) }
        }
    }

    fun pauseForBackground() {
        pauseRecitationInternal()
    }

    fun release() {
        offlineCheckJob?.cancel()
        offlineCheckJob = null
        stopRecitationInternal()
        abandonAudioFocus()
    }

    private fun resolveDownloadAndOptionallyPlay(
        ghazal: Ghazal,
        autoPlay: Boolean,
    ) {
        stopRecitationInternal()
        val sessionId = sessionCounter.incrementAndGet()

        _audioState.update {
            it.copy(
                ghazalNumber = ghazal.number,
                playbackStatus = RecitationPlaybackStatus.RESOLVING,
                positionMs = 0L,
                durationMs = 0L,
                downloadProgress = null,
                errorMessage = null,
            )
        }

        activeTaskJob = scope.launch {
            try {
                // Phase 1: Resolve verified local offline file or verified Ganjoor source (bounded <= 10s)
                val resolution = withTimeout(GhazalAudioRepository.TOTAL_RESOLVE_TIMEOUT_MS + 1_000L) {
                    repository.resolveGhazalAudio(ghazal)
                }

                if (sessionCounter.get() != sessionId) return@launch

                when (resolution) {
                    is AudioResolutionResult.Unavailable -> {
                        failSession(sessionId, resolution.persianMessage)
                        return@launch
                    }

                    is AudioResolutionResult.Found -> {
                        val resolved = resolution.source
                        val playableSource = if (resolved.isLocalOfflineFile) {
                            resolved
                        } else {
                            // Phase 2: Download remote verified MP3 atomically to local offline storage
                            _audioState.update {
                                it.copy(
                                    playbackStatus = RecitationPlaybackStatus.DOWNLOADING,
                                    downloadProgress = 0f,
                                    narratorLabel = resolved.narratorName,
                                    sourceBadge = resolved.sourceLabel,
                                    errorMessage = null,
                                )
                            }

                            val downloadResult = withTimeout(GhazalAudioRepository.DOWNLOAD_TIMEOUT_MS + 1_000L) {
                                repository.downloadToOfflineCache(
                                    ghazal = ghazal,
                                    remoteSource = resolved,
                                    onProgress = { progress ->
                                        if (sessionCounter.get() == sessionId) {
                                            _audioState.update { state ->
                                                if (state.playbackStatus == RecitationPlaybackStatus.DOWNLOADING) {
                                                    state.copy(downloadProgress = progress)
                                                } else {
                                                    state
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            if (sessionCounter.get() != sessionId) return@launch

                            when (downloadResult) {
                                is AudioDownloadResult.Failed -> {
                                    failSession(sessionId, downloadResult.persianMessage)
                                    return@launch
                                }

                                is AudioDownloadResult.Ready -> downloadResult.localSource
                            }
                        }

                        if (sessionCounter.get() != sessionId) return@launch

                        val updatedStats = withContext(Dispatchers.IO) {
                            repository.getOfflineCacheStats()
                        }

                        _audioState.update {
                            it.copy(
                                isDownloadedOffline = playableSource.isLocalOfflineFile,
                                offlineFileSizeBytes = playableSource.fileSizeBytes,
                                downloadProgress = null,
                                narratorLabel = playableSource.narratorName,
                                sourceBadge = playableSource.sourceLabel,
                                offlineCacheStats = updatedStats,
                            )
                        }
                        if (!resolved.isLocalOfflineFile && playableSource.isLocalOfflineFile) {
                            onOfflineCacheChanged()
                        }

                        if (autoPlay) {
                            prepareAndStartLocalPlayer(ghazal, playableSource, sessionId)
                        } else {
                            _audioState.update {
                                it.copy(
                                    playbackStatus = RecitationPlaybackStatus.IDLE,
                                    errorMessage = null,
                                )
                            }
                        }
                    }
                }
            } catch (_: TimeoutCancellationException) {
                Log.w(TAG, "Audio resolve/download timed out for ghazal ${ghazal.number}")
                failSession(
                    sessionId,
                    "پاسخ‌گویی سرور گنجور طولانی شد؛ لطفاً اتصال اینترنت را بررسی کرده و دوباره تلاش کنید.",
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Exception) {
                Log.e(TAG, "Unexpected error resolving/downloading ghazal audio", err)
                failSession(
                    sessionId,
                    "امکان دریافت یا پخش صوت این غزل فراهم نشد.",
                )
            }
        }
    }

    private suspend fun prepareAndStartLocalPlayer(
        ghazal: Ghazal,
        resolved: ResolvedGhazalAudio,
        sessionId: Long,
    ) {
        if (sessionCounter.get() != sessionId) return
        releaseRecitationPlayerOnly()

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
        }
        recitationPlayer = player

        val outcomeDeferred = CompletableDeferred<PrepareOutcome>()

        player.setOnPreparedListener { mp ->
            val duration = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
            outcomeDeferred.complete(PrepareOutcome.Ready(duration))
        }

        player.setOnErrorListener { _, what, extra ->
            Log.e(TAG, "MediaPlayer error what=$what extra=$extra for ghazal ${ghazal.number}")
            outcomeDeferred.complete(
                PrepareOutcome.Failed("فایل صوتی این غزل قابل پخش نیست؛ لطفاً دوباره دانلود کنید."),
            )
            true
        }

        player.setOnCompletionListener { mp ->
            if (sessionCounter.get() != sessionId || recitationPlayer !== mp) return@setOnCompletionListener
            progressJob?.cancel()
            abandonAudioFocus()
            _audioState.update {
                it.copy(
                    playbackStatus = RecitationPlaybackStatus.IDLE,
                    positionMs = 0L,
                    durationMs = 0L,
                )
            }
            releaseRecitationPlayerOnly()
            preparedGhazalKey = ""
            onRecitationPlaybackActiveChanged(false)
        }

        val setupResult = withContext(Dispatchers.IO) {
            runCatching {
                when (resolved.sourceType) {
                    AudioSourceType.LOCAL_ASSET -> {
                        context.assets.openFd(resolved.uriOrPath).use { afd ->
                            player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        }
                    }

                    else -> {
                        player.setDataSource(resolved.uriOrPath)
                    }
                }
                player.prepareAsync()
            }
        }

        if (setupResult.isFailure) {
            Log.e(TAG, "Failed to set local MediaPlayer data source", setupResult.exceptionOrNull())
            failSession(sessionId, "فایل صوتی این غزل قابل خواندن نبود.")
            return
        }

        val outcome = try {
            withTimeout(PLAYER_PREPARE_TIMEOUT_MS) {
                outcomeDeferred.await()
            }
        } catch (_: TimeoutCancellationException) {
            PrepareOutcome.Failed("آماده‌سازی فایل صوتی بیش از حد طول کشید؛ لطفاً دوباره تلاش کنید.")
        }

        if (sessionCounter.get() != sessionId || recitationPlayer !== player) {
            runCatching { player.release() }
            return
        }

        when (outcome) {
            is PrepareOutcome.Failed -> {
                // If local file failed to decode, remove corrupted file so retry downloads cleanly
                if (resolved.sourceType == AudioSourceType.OFFLINE_DOWNLOADED) {
                    withContext(Dispatchers.IO) {
                        repository.deleteOfflineAudio(ghazal)
                    }
                    _audioState.update { it.copy(isDownloadedOffline = false, offlineFileSizeBytes = 0L) }
                }
                failSession(sessionId, outcome.message)
            }

            is PrepareOutcome.Ready -> {
                preparedGhazalKey = ghazalKey(ghazal)
                onRecitationPlaybackActiveChanged(true)
                requestAudioFocus()
                applyCurrentVolume()
                runCatching { player.start() }.onSuccess {
                    _audioState.update {
                        it.copy(
                            playbackStatus = RecitationPlaybackStatus.PLAYING,
                            durationMs = outcome.durationMs,
                            positionMs = 0L,
                            downloadProgress = null,
                            narratorLabel = resolved.narratorName,
                            sourceBadge = resolved.sourceLabel,
                            errorMessage = null,
                        )
                    }
                    startProgressPolling()
                }.onFailure { err ->
                    Log.e(TAG, "MediaPlayer start failed", err)
                    onRecitationPlaybackActiveChanged(false)
                    failSession(sessionId, "امکان شروع پخش صوت این غزل فراهم نشد.")
                }
            }
        }
    }

    private fun failSession(sessionId: Long, message: String) {
        if (sessionCounter.get() != sessionId) return
        progressJob?.cancel()
        progressJob = null
        releaseRecitationPlayerOnly()
        preparedGhazalKey = ""
        abandonAudioFocus()
        _audioState.update {
            it.copy(
                playbackStatus = RecitationPlaybackStatus.ERROR,
                positionMs = 0L,
                durationMs = 0L,
                downloadProgress = null,
                errorMessage = message,
            )
        }
    }

    private fun pauseRecitationInternal() {
        val currentStatus = _audioState.value.playbackStatus
        if (currentStatus == RecitationPlaybackStatus.RESOLVING ||
            currentStatus == RecitationPlaybackStatus.DOWNLOADING
        ) {
            stopAllAudio()
            return
        }

        progressJob?.cancel()
        progressJob = null
        val mp = recitationPlayer
        var paused = false
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    paused = true
                }
            }
        }
        abandonAudioFocus()

        if (paused) {
            _audioState.update {
                it.copy(playbackStatus = RecitationPlaybackStatus.PAUSED)
            }
        }
        onRecitationPlaybackActiveChanged(false)
    }

    private fun stopRecitationInternal() {
        sessionCounter.incrementAndGet()
        activeTaskJob?.cancel()
        activeTaskJob = null
        progressJob?.cancel()
        progressJob = null
        releaseRecitationPlayerOnly()
        preparedGhazalKey = ""
        onRecitationPlaybackActiveChanged(false)
    }

    private fun startProgressPolling() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val mp = recitationPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { mp.currentPosition.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                val dur = runCatching { mp.duration.toLong().coerceAtLeast(0L) }.getOrDefault(0L)
                _audioState.update { state ->
                    state.copy(
                        positionMs = pos,
                        durationMs = if (dur > 0L) dur else state.durationMs,
                    )
                }
                delay(250L)
            }
        }
    }

    private fun applyCurrentVolume() {
        applyRecitationVolume(if (_audioState.value.isMuted) 0f else 1.0f)
    }

    private fun applyRecitationVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        runCatching {
            recitationPlayer?.setVolume(clamped, clamped)
        }
    }

    private fun releaseRecitationPlayerOnly() {
        val mp = recitationPlayer
        recitationPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build(),
                    )
                    .setOnAudioFocusChangeListener(audioFocusListener)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN,
                )
            }
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusListener)
            }
        }
    }

    companion object {
        const val PLAYER_PREPARE_TIMEOUT_MS = 8_000L

        fun create(
            context: Context,
            networkChecker: NetworkChecker,
            scope: CoroutineScope,
        ): GhazalAudioController {
            val repo = GhazalAudioRepository(context, networkChecker)
            return GhazalAudioController(
                context = context,
                repository = repo,
                scope = scope,
            )
        }
    }
}

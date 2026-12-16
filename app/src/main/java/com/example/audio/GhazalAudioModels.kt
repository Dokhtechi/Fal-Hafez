package com.example.audio

enum class RecitationPlaybackStatus {
    IDLE,
    RESOLVING,
    DOWNLOADING,
    PLAYING,
    PAUSED,
    ERROR,
}

enum class AudioSourceType {
    OFFLINE_DOWNLOADED,
    LOCAL_ASSET,
    CUSTOM_URL,
    GANJOOR_GARMAROUDI,
    GANJOOR_VERIFIED,
}

data class ResolvedGhazalAudio(
    val ghazalId: Int,
    val ghazalNumber: Int,
    val sourceType: AudioSourceType,
    val uriOrPath: String,
    val narratorName: String,
    val sourceLabel: String,
    val isGarmaroudiVoice: Boolean,
    val isLocalOfflineFile: Boolean = false,
    val fileSizeBytes: Long = 0L,
    val ganjoorPoemId: Int = 0,
    val ganjoorUrl: String = "",
)

data class OfflineAudioCacheStats(
    val downloadedCount: Int = 0,
    val totalBytes: Long = 0L,
)

enum class BatchDownloadStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    STOPPED_ERROR,
}

data class BatchDownloadUiState(
    val status: BatchDownloadStatus = BatchDownloadStatus.IDLE,
    val totalCount: Int = 495,
    val downloadedCount: Int = 0,
    val totalBytesOnDisk: Long = 0L,
    val processedInRun: Int = 0,
    val succeededInRun: Int = 0,
    val skippedInRun: Int = 0,
    val failedInRun: Int = 0,
    val currentGhazalNumber: Int? = null,
    val currentGhazalProgress: Float? = null,
    val statusMessage: String? = null,
) {
    val overallProgressFraction: Float
        get() = if (totalCount > 0) {
            (downloadedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val isCompleteOnDisk: Boolean
        get() = totalCount > 0 && downloadedCount >= totalCount

    val hasRemainingToDownload: Boolean
        get() = totalCount > 0 && downloadedCount < totalCount
}

data class GhazalAudioUiState(
    val ghazalNumber: Int = 0,
    val playbackStatus: RecitationPlaybackStatus = RecitationPlaybackStatus.IDLE,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isMuted: Boolean = false,
    val isDownloadedOffline: Boolean = false,
    val offlineFileSizeBytes: Long = 0L,
    val downloadProgress: Float? = null,
    val narratorLabel: String = DEFAULT_NARRATOR_NAME,
    val sourceBadge: String = "",
    val errorMessage: String? = null,
    val offlineCacheStats: OfflineAudioCacheStats = OfflineAudioCacheStats(),
) {
    val isPlaying: Boolean
        get() = playbackStatus == RecitationPlaybackStatus.PLAYING

    val isBusy: Boolean
        get() = playbackStatus == RecitationPlaybackStatus.RESOLVING ||
            playbackStatus == RecitationPlaybackStatus.DOWNLOADING

    val hasLoadedTrack: Boolean
        get() = durationMs > 0L &&
            (playbackStatus == RecitationPlaybackStatus.PLAYING ||
                playbackStatus == RecitationPlaybackStatus.PAUSED)

    val canStop: Boolean
        get() = playbackStatus == RecitationPlaybackStatus.PLAYING ||
            playbackStatus == RecitationPlaybackStatus.PAUSED ||
            isBusy

    val progressFraction: Float
        get() = if (hasLoadedTrack && durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    companion object {
        const val DEFAULT_NARRATOR_NAME = "استاد علی موسوی گرمارودی"
    }
}

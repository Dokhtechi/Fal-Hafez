package com.example.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val BG_MUSIC_TAG = "BackgroundMusicCtrl"

data class BackgroundMusicUiState(
    val isUserEnabled: Boolean = true,
    val isPlaying: Boolean = false,
    val isPausedForRecitation: Boolean = false,
    val isStoppedByRecitation: Boolean = false,
    val isAppInForeground: Boolean = false,
    val hasAudioTrack: Boolean = false,
) {
    val isActiveForUi: Boolean
        get() = isUserEnabled && !isStoppedByRecitation
}

/**
 * Abstraction over Android [MediaPlayer] for looping ambient traditional instrumental music.
 * Enables deterministic JVM/Robolectric testing of audio priority and lifecycle behavior.
 */
interface BackgroundMusicEngine {
    val hasAudioSource: Boolean
    val isPlaying: Boolean
    fun startLooping(volume: Float): Boolean
    fun pause()
    fun setVolume(volume: Float)
    fun release()
}

/**
 * Offline, crash-safe [MediaPlayer] implementation that resolves a bundled instrumental track from:
 * 1. `app/src/main/res/raw/bg_traditional_music.(mp3|ogg|m4a|wav)` (looked up dynamically via resource name)
 * 2. `app/src/main/assets/bg_traditional_music.mp3`
 *
 * If neither file has been bundled yet, it degrades silently without throwing or crashing.
 */
class AndroidBackgroundMusicEngine(
    private val context: Context,
) : BackgroundMusicEngine {

    private var mediaPlayer: MediaPlayer? = null
    private var isPrepared: Boolean = false
    private var lastKnownHasSource: Boolean? = null

    override val hasAudioSource: Boolean
        get() {
            val cached = lastKnownHasSource
            if (cached != null) return cached
            val found = probeAudioSourceAvailable()
            lastKnownHasSource = found
            return found
        }

    override val isPlaying: Boolean
        get() = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)

    override fun startLooping(volume: Float): Boolean {
        if (!hasAudioSource) return false

        val existing = mediaPlayer
        if (existing != null && isPrepared) {
            return runCatching {
                val clamped = volume.coerceIn(0f, 1f)
                existing.isLooping = true
                existing.setVolume(clamped, clamped)
                if (!existing.isPlaying) {
                    existing.start()
                }
                true
            }.getOrElse { err ->
                Log.w(BG_MUSIC_TAG, "Resuming background music failed; recreating player", err)
                release()
                prepareAndStartFresh(volume)
            }
        }

        return prepareAndStartFresh(volume)
    }

    override fun pause() {
        val player = mediaPlayer ?: return
        runCatching {
            if (player.isPlaying) {
                player.pause()
            }
        }.onFailure { err ->
            Log.w(BG_MUSIC_TAG, "Pausing background music failed", err)
        }
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        runCatching {
            mediaPlayer?.setVolume(clamped, clamped)
        }
    }

    override fun release() {
        val player = mediaPlayer
        mediaPlayer = null
        isPrepared = false
        if (player != null) {
            runCatching {
                if (player.isPlaying) {
                    player.stop()
                }
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
    }

    private fun prepareAndStartFresh(volume: Float): Boolean {
        val clamped = volume.coerceIn(0f, 1f)
        val afd = openBundledTrackFd()
        if (afd != null) {
            val startedFromFd = try {
                afd.use { descriptor ->
                    val player = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build(),
                        )
                        setDataSource(
                            descriptor.fileDescriptor,
                            descriptor.startOffset,
                            descriptor.length,
                        )
                        isLooping = true
                        setVolume(clamped, clamped)
                        setOnErrorListener { _, what, extra ->
                            Log.w(BG_MUSIC_TAG, "Background music MediaPlayer error what=$what extra=$extra")
                            release()
                            true
                        }
                        prepare()
                        start()
                    }
                    mediaPlayer = player
                    isPrepared = true
                    lastKnownHasSource = true
                    true
                }
            } catch (err: Throwable) {
                Log.w(BG_MUSIC_TAG, "Unable to prepare/start background music via AssetFileDescriptor", err)
                release()
                false
            }
            if (startedFromFd) return true
        }

        // Fallback: MediaPlayer.create directly from res/raw resource ID
        val rawResId = resolveRawResourceId()
        if (rawResId != 0) {
            return try {
                val player = MediaPlayer.create(context, rawResId) ?: return false
                player.apply {
                    isLooping = true
                    setVolume(clamped, clamped)
                    setOnErrorListener { _, what, extra ->
                        Log.w(BG_MUSIC_TAG, "Background music MediaPlayer(create) error what=$what extra=$extra")
                        release()
                        true
                    }
                    start()
                }
                mediaPlayer = player
                isPrepared = true
                lastKnownHasSource = true
                true
            } catch (err: Throwable) {
                Log.w(BG_MUSIC_TAG, "Unable to start background music via MediaPlayer.create", err)
                release()
                false
            }
        }

        lastKnownHasSource = false
        return false
    }

    private fun probeAudioSourceAvailable(): Boolean {
        val rawResId = resolveRawResourceId()
        if (rawResId != 0) return true
        return runCatching {
            context.assets.openFd(ASSET_TRACK_PATH).use { true }
        }.getOrDefault(false)
    }

    private fun openBundledTrackFd(): AssetFileDescriptor? {
        val rawResId = resolveRawResourceId()
        if (rawResId != 0) {
            runCatching { context.resources.openRawResourceFd(rawResId) }
                .getOrNull()
                ?.let { return it }
        }
        return runCatching { context.assets.openFd(ASSET_TRACK_PATH) }.getOrNull()
    }

    @Suppress("DiscouragedApi")
    private fun resolveRawResourceId(): Int {
        val dynamicId = runCatching {
            context.resources.getIdentifier(RAW_TRACK_RES_NAME, "raw", context.packageName)
        }.getOrDefault(0)
        return if (dynamicId != 0) dynamicId else R.raw.bg_traditional_music
    }

    companion object {
        const val RAW_TRACK_RES_NAME = "bg_traditional_music"
        const val ASSET_TRACK_PATH = "bg_traditional_music.mp3"
    }
}

/**
 * Coordinates looping soft traditional instrumental background music with strict audio priority:
 * - Auto-plays when enabled and app is in the foreground.
 * - Immediately pauses the instant ghazal recitation becomes active.
 * - Automatically resumes when ghazal recitation finishes/pauses/stops (if user has not muted it and app is foregrounded).
 * - Pauses when app enters background and releases all MediaPlayer resources on [release].
 */
class BackgroundMusicController(
    private val engine: BackgroundMusicEngine,
    private val softVolume: Float = DEFAULT_SOFT_VOLUME,
) {
    constructor(
        context: Context,
        softVolume: Float = DEFAULT_SOFT_VOLUME,
    ) : this(
        engine = AndroidBackgroundMusicEngine(context.applicationContext),
        softVolume = softVolume,
    )

    private var isUserEnabled: Boolean = true
    private var isAppInForeground: Boolean = false
    private var isRecitationActive: Boolean = false
    private var isStoppedByRecitation: Boolean = false
    private var isReleased: Boolean = false

    private val _state = MutableStateFlow(
        BackgroundMusicUiState(
            isUserEnabled = isUserEnabled,
            isPlaying = false,
            isPausedForRecitation = false,
            isStoppedByRecitation = false,
            isAppInForeground = false,
            hasAudioTrack = engine.hasAudioSource,
        ),
    )
    val state: StateFlow<BackgroundMusicUiState> = _state.asStateFlow()

    fun setUserEnabled(
        enabled: Boolean,
        clearRecitationSuppression: Boolean = true,
    ) {
        if (isReleased) return
        val suppressionChanged = enabled && clearRecitationSuppression && isStoppedByRecitation
        if (isUserEnabled == enabled && !suppressionChanged) return
        isUserEnabled = enabled
        if (enabled && clearRecitationSuppression) {
            isStoppedByRecitation = false
        }
        reconcilePlayback()
    }

    fun toggleUserEnabled(): Boolean {
        val next = !(isUserEnabled && !isStoppedByRecitation)
        setUserEnabled(enabled = next, clearRecitationSuppression = true)
        return next
    }

    fun setAppInForeground(inForeground: Boolean) {
        if (isReleased) return
        if (isAppInForeground == inForeground && (!inForeground || engine.isPlaying == shouldPlayNow())) {
            updateState()
            return
        }
        isAppInForeground = inForeground
        reconcilePlayback()
    }

    fun setRecitationActive(active: Boolean) {
        if (isReleased) return
        if (active) {
            isRecitationActive = true
            isStoppedByRecitation = true
            reconcilePlayback()
        } else {
            if (!isRecitationActive) return
            isRecitationActive = false
            // Stay stopped after recitation ends on the poem screen; do not auto-resume automatically.
            reconcilePlayback()
        }
    }

    /**
     * Called when returning to the initial Hafezieh intention screen (e.g. via Back from a poem).
     * Clears recitation suppression so the welcome music plays again if not muted by the user.
     */
    fun onEnteredIntentionScreen() {
        if (isReleased) return
        if (!isStoppedByRecitation && engine.isPlaying == shouldPlayNow()) {
            updateState()
            return
        }
        isStoppedByRecitation = false
        reconcilePlayback()
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        isAppInForeground = false
        isRecitationActive = false
        engine.release()
        _state.update {
            it.copy(
                isPlaying = false,
                isPausedForRecitation = false,
                isAppInForeground = false,
            )
        }
    }

    private fun shouldPlayNow(): Boolean =
        !isReleased &&
            isUserEnabled &&
            isAppInForeground &&
            !isRecitationActive &&
            !isStoppedByRecitation

    private fun reconcilePlayback() {
        if (shouldPlayNow()) {
            engine.startLooping(softVolume)
        } else {
            engine.pause()
        }
        updateState()
    }

    private fun updateState() {
        val pausedForRecitation = !isReleased && isUserEnabled && isAppInForeground && isRecitationActive
        _state.update {
            it.copy(
                isUserEnabled = isUserEnabled,
                isPlaying = engine.isPlaying && shouldPlayNow(),
                isPausedForRecitation = pausedForRecitation,
                isStoppedByRecitation = isStoppedByRecitation,
                isAppInForeground = isAppInForeground,
                hasAudioTrack = engine.hasAudioSource,
            )
        }
    }

    companion object {
        const val DEFAULT_SOFT_VOLUME = 0.55f
    }
}

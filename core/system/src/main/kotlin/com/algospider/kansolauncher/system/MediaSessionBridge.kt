package com.algospider.kansolauncher.system

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import com.algospider.kansolauncher.domain.MediaSessionSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks active device audio playback and dispatches standard media key controls
 * using permission-free [AudioManager] APIs so sideloaded builds remain Play Protect safe.
 */
internal object MediaSessionBridge {

    private const val PAUSED_RETAIN_WINDOW_MS = 120_000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _activeMedia = MutableStateFlow<MediaSessionSummary?>(null)
    val activeMedia: StateFlow<MediaSessionSummary?> = _activeMedia.asStateFlow()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var audioManager: AudioManager? = null

    @Volatile
    private var playbackCallback: AudioManager.AudioPlaybackCallback? = null

    @Volatile
    private var pausedUntilElapsedMs: Long = 0L

    private val delayedSyncRunnable = Runnable {
        appContextRef?.let { ensureSynced(it) }
    }

    fun attach(context: Context) {
        val appCtx = context.applicationContext ?: context
        appContextRef = appCtx
        val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        audioManager = am
        if (playbackCallback == null) {
            val cb = object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>?) {
                    publishFromAudioManager(am, configs)
                }
            }
            val registered = runCatching {
                am.registerAudioPlaybackCallback(cb, mainHandler)
                true
            }.getOrDefault(false)
            if (registered) {
                playbackCallback = cb
            }
        }
        ensureSynced(appCtx)
    }

    fun ensureSynced(context: Context) {
        val appCtx = context.applicationContext ?: context
        appContextRef = appCtx
        val am = audioManager
            ?: (appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.also { audioManager = it }
            ?: return
        val configs = runCatching { am.activePlaybackConfigurations }.getOrNull()
        publishFromAudioManager(am, configs)
    }

    fun detach() {
        mainHandler.removeCallbacks(delayedSyncRunnable)
        val am = audioManager
        val cb = playbackCallback
        if (am != null && cb != null) {
            runCatching { am.unregisterAudioPlaybackCallback(cb) }
        }
        playbackCallback = null
    }

    fun togglePlayPause(): Boolean {
        val ctx = appContextRef ?: return false
        val am = audioManager
            ?: (ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.also { audioManager = it }
            ?: return false
        val wasPlaying = isMediaPlaying(am, runCatching { am.activePlaybackConfigurations }.getOrNull())
        val dispatched = dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        if (!dispatched) return false

        val nowElapsed = SystemClock.elapsedRealtime()
        if (wasPlaying) {
            pausedUntilElapsedMs = nowElapsed + PAUSED_RETAIN_WINDOW_MS
            _activeMedia.value = pausedSummary()
        } else {
            pausedUntilElapsedMs = 0L
            _activeMedia.value = playingSummary()
        }
        mainHandler.removeCallbacks(delayedSyncRunnable)
        mainHandler.postDelayed(delayedSyncRunnable, 220L)
        return true
    }

    fun skipToNext(): Boolean {
        val ctx = appContextRef ?: return false
        val am = audioManager
            ?: (ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.also { audioManager = it }
            ?: return false
        val dispatched = dispatchMediaKey(am, KeyEvent.KEYCODE_MEDIA_NEXT)
        if (dispatched) {
            mainHandler.removeCallbacks(delayedSyncRunnable)
            mainHandler.postDelayed(delayedSyncRunnable, 220L)
        }
        return dispatched
    }

    fun openActiveMediaApp(context: Context): Boolean {
        val appCtx = context.applicationContext ?: context
        val musicSelector = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)
        return HardwareActionsBridge.startFirstResolvableActivity(appCtx, musicSelector)
    }

    private fun publishFromAudioManager(am: AudioManager, configs: List<AudioPlaybackConfiguration>?) {
        val playing = isMediaPlaying(am, configs)
        if (playing) {
            pausedUntilElapsedMs = 0L
            _activeMedia.value = playingSummary()
            return
        }
        if (SystemClock.elapsedRealtime() <= pausedUntilElapsedMs) {
            _activeMedia.value = pausedSummary()
        } else {
            pausedUntilElapsedMs = 0L
            _activeMedia.value = null
        }
    }

    private fun isMediaPlaying(am: AudioManager, configs: List<AudioPlaybackConfiguration>?): Boolean {
        if (runCatching { am.isMusicActive }.getOrDefault(false)) return true
        return configs?.any { cfg ->
            val usage = cfg.audioAttributes.usage
            usage == AudioAttributes.USAGE_MEDIA || usage == AudioAttributes.USAGE_GAME
        } == true
    }

    private fun dispatchMediaKey(am: AudioManager, keyCode: Int): Boolean = runCatching {
        val now = SystemClock.uptimeMillis()
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
        am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        true
    }.getOrDefault(false)

    private fun playingSummary(): MediaSessionSummary = MediaSessionSummary(
        packageName = "",
        appLabel = "Audio",
        title = "Now Playing",
        artist = "Tap to pause or skip",
        isPlaying = true
    )

    private fun pausedSummary(): MediaSessionSummary = MediaSessionSummary(
        packageName = "",
        appLabel = "Audio",
        title = "Playback Paused",
        artist = "Tap Play to resume",
        isPlaying = false
    )
}

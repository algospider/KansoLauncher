package com.algospider.kansolauncher.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import com.algospider.kansolauncher.domain.MediaSessionSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/** Reads active media sessions unlocked when Notification Access is granted to KansoNotificationService. */
internal object MediaSessionBridge {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val _activeMedia = MutableStateFlow<MediaSessionSummary?>(null)
    val activeMedia: StateFlow<MediaSessionSummary?> = _activeMedia.asStateFlow()

    private val labelCache = ConcurrentHashMap<String, String>()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var sessionManager: MediaSessionManager? = null

    @Volatile
    private var primaryController: MediaController? = null

    @Volatile
    private var registeredSessionsListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishFromController(primaryController)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishFromController(primaryController)
        }

        override fun onSessionDestroyed() {
            appContextRef?.let { ensureSynced(it) }
        }
    }

    fun attach(context: Context) {
        val appCtx = context.applicationContext ?: context
        appContextRef = appCtx
        if (!NotificationBadgeStore.isAccessGranted(appCtx)) {
            clearSessionLocked()
            return
        }
        val msm = appCtx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return
        sessionManager = msm
        if (registeredSessionsListener == null) {
            val component = ComponentName(appCtx, KansoNotificationService::class.java)
            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                updateControllers(controllers.orEmpty())
            }
            val ok = runCatching {
                msm.addOnActiveSessionsChangedListener(listener, component, mainHandler)
                true
            }.getOrDefault(false)
            if (ok) {
                registeredSessionsListener = listener
            }
        }
        ensureSynced(appCtx)
    }

    fun ensureSynced(context: Context) {
        val appCtx = context.applicationContext ?: context
        appContextRef = appCtx
        if (!NotificationBadgeStore.isAccessGranted(appCtx)) {
            clearSessionLocked()
            return
        }
        val msm = sessionManager
            ?: (appCtx.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager)?.also {
                sessionManager = it
            }
            ?: return
        val component = ComponentName(appCtx, KansoNotificationService::class.java)
        val controllers = runCatching { msm.getActiveSessions(component) }.getOrNull().orEmpty()
        updateControllers(controllers)
    }

    fun detach() {
        val msm = sessionManager
        val listener = registeredSessionsListener
        if (msm != null && listener != null) {
            runCatching { msm.removeOnActiveSessionsChangedListener(listener) }
        }
        registeredSessionsListener = null
        clearSessionLocked()
    }

    fun togglePlayPause(): Boolean {
        val ctrl = primaryController ?: return false
        val state = ctrl.playbackState?.state
        val playing = state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
        return runCatching {
            if (playing) {
                ctrl.transportControls.pause()
            } else {
                ctrl.transportControls.play()
            }
            true
        }.getOrDefault(false)
    }

    fun skipToNext(): Boolean {
        val ctrl = primaryController ?: return false
        return runCatching {
            ctrl.transportControls.skipToNext()
            true
        }.getOrDefault(false)
    }

    fun openActiveMediaApp(context: Context): Boolean {
        val ctrl = primaryController ?: return false
        val pending = ctrl.sessionActivity
        if (pending != null) {
            val sent = runCatching {
                pending.send()
                true
            }.getOrDefault(false)
            if (sent) return true
        }
        val pkg = ctrl.packageName ?: return false
        val appCtx = context.applicationContext ?: context
        val launch = appCtx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return HardwareActionsBridge.startActivitySafely(appCtx, launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun clearSessionLocked() {
        primaryController?.let { prev ->
            runCatching { prev.unregisterCallback(controllerCallback) }
        }
        primaryController = null
        _activeMedia.value = null
    }

    private fun updateControllers(controllers: List<MediaController>) {
        val picked = controllers.firstOrNull { isPlayingState(it.playbackState?.state) }
            ?: controllers.firstOrNull { hasTrackMetadata(it.metadata) && isPausedOrStoppedState(it.playbackState?.state) }

        if (picked == null) {
            clearSessionLocked()
            return
        }
        if (primaryController?.sessionToken != picked.sessionToken) {
            primaryController?.let { prev -> runCatching { prev.unregisterCallback(controllerCallback) } }
            primaryController = picked
            runCatching { picked.registerCallback(controllerCallback, mainHandler) }
        }
        publishFromController(picked)
    }

    private fun publishFromController(controller: MediaController?) {
        if (controller == null) {
            _activeMedia.value = null
            return
        }
        val state = controller.playbackState?.state
        val meta = controller.metadata
        val title = (meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_TITLE))
            ?.trim()
            .orEmpty()
        val artist = (meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
            ?.trim()
            .orEmpty()
        if (title.isEmpty() || (!isPlayingState(state) && !isPausedOrStoppedState(state))) {
            _activeMedia.value = null
            return
        }
        val pkg = controller.packageName.orEmpty()
        val appLabel = resolveAppLabel(pkg)
        _activeMedia.value = MediaSessionSummary(
            packageName = pkg,
            appLabel = appLabel,
            title = title.take(64),
            artist = artist.take(48),
            isPlaying = isPlayingState(state)
        )
    }

    private fun resolveAppLabel(pkg: String): String {
        if (pkg.isBlank()) return ""
        labelCache[pkg]?.let { return it }
        val appCtx = appContextRef ?: return pkg
        val resolved = runCatching {
            val pm = appCtx.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(pkg, 0)
            }
            pm.getApplicationLabel(info).toString().trim().ifEmpty { pkg }
        }.getOrDefault(pkg)
        if (labelCache.size > 24) labelCache.clear()
        labelCache[pkg] = resolved
        return resolved
    }

    private fun isPlayingState(state: Int?): Boolean =
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING

    private fun isPausedOrStoppedState(state: Int?): Boolean =
        state == PlaybackState.STATE_PAUSED

    private fun hasTrackMetadata(meta: MediaMetadata?): Boolean {
        if (meta == null) return false
        val t = meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_TITLE)
        return !t.isNullOrBlank()
    }
}

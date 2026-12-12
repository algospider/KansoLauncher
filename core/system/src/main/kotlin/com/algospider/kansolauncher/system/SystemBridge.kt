package com.algospider.kansolauncher.system

import android.app.Activity
import android.app.WallpaperManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.UserManager
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.NetworkKind
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UsageStatsGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.function.Consumer
import kotlin.math.roundToInt

/** Coordinates reactive Android telemetry, AirBridge probes, usage stats, and system actions. */
class SystemBridge(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SystemGateway, UsageStatsGateway {

    private val appContext: Context = context.applicationContext ?: context
    private val mainHandler = Handler(Looper.getMainLooper())
    private val connectivityManager: ConnectivityManager? =
        appContext.getSystemService(ConnectivityManager::class.java)
    private val cameraManager: CameraManager? =
        appContext.getSystemService(CameraManager::class.java)
    private val launcherApps: LauncherApps? =
        appContext.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager? =
        appContext.getSystemService(UserManager::class.java)
    private val wallpaperManager: WallpaperManager? = try {
        WallpaperManager.getInstance(appContext)
    } catch (_: Throwable) {
        null
    }

    private val usageStatsBridge = UsageStatsBridge(appContext)
    private val airBridgeProbe = AirBridgeProbe(appContext)
    private val hardwareActions = HardwareActionsBridge(appContext, cameraManager, airBridgeProbe)

    private val _snapshot = MutableStateFlow(SystemSnapshot())
    override val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeProbeJob: Job? = null
    private var notificationCollectJob: Job? = null
    private var mediaCollectJob: Job? = null

    private var tickReceiverRegistered = false
    private var airBridgeReceiverRegistered = false
    private var networkCallbackRegistered = false
    private var torchCallbackRegistered = false
    private var wallpaperListenerRegistered = false
    private var profileStateReceiverRegistered = false
    private var registeredBlurWindowManager: WeakReference<WindowManager>? = null
    private var registeredBlurListener: Consumer<Boolean>? = null
    private var activeActivityRef: WeakReference<Activity>? = null

    val currentDecorView: android.view.View?
        get() = activeActivityRef?.get()?.window?.decorView

    private val profileStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val (hasPrivate, locked) = PrivateProfileHelper.readState(launcherApps, userManager)
            _snapshot.update { it.copy(hasPrivateSpace = hasPrivate, isPrivateSpaceLocked = locked) }
        }
    }

    private val systemTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val now = System.currentTimeMillis()
            val (pct, charging) = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                readBatteryFromIntent(appContext, intent)
            } else {
                readBatteryFromManager(appContext)
            }
            _snapshot.update { it.copy(nowMs = now, batteryPct = pct, isCharging = charging) }
        }
    }

    private val airBridgeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!airBridgeProbe.isInstalled()) {
                _snapshot.update {
                    it.copy(airBridgeInstalled = false, airBridgeStatus = AirBridgeStatus.UNAVAILABLE)
                }
                return
            }
            if (!airBridgeProbe.hasLocalNetworkPermission()) {
                _snapshot.update {
                    it.copy(airBridgeInstalled = true, airBridgeStatus = AirBridgeStatus.PERMISSION_REQUIRED)
                }
                return
            }
            val running = intent?.getBooleanExtra("running", false) ?: false
            _snapshot.update {
                it.copy(
                    airBridgeInstalled = true,
                    airBridgeStatus = if (running) AirBridgeStatus.LIVE else AirBridgeStatus.OFF
                )
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = updateNetworkKind()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val active = connectivityManager?.activeNetwork
            if (active == null || active == network) {
                _snapshot.update { it.copy(networkKind = networkKindFromCapabilities(networkCapabilities)) }
            } else {
                updateNetworkKind()
            }
        }
        override fun onLost(network: Network) = updateNetworkKind()
        override fun onUnavailable() = _snapshot.update { it.copy(networkKind = NetworkKind.OFFLINE) }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == hardwareActions.flashCameraId) {
                _snapshot.update { it.copy(torchAvailable = false, isTorchOn = false) }
            }
        }

        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            val currentFlashId = hardwareActions.flashCameraId
            if (currentFlashId == null) {
                if (hardwareActions.hasFlashUnit(cameraId)) {
                    hardwareActions.flashCameraId = cameraId
                } else {
                    return
                }
            } else if (cameraId != currentFlashId) {
                return
            }
            _snapshot.update { it.copy(torchAvailable = true, isTorchOn = enabled) }
        }
    }

    private val wallpaperColorsListener = WallpaperManager.OnColorsChangedListener { colors, which ->
        if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
            val (supportsDarkText, primaryArgb, secondaryArgb) = extractWallpaperColorInfo(colors)
            _snapshot.update {
                it.copy(
                    wallpaperSupportsDarkText = supportsDarkText,
                    wallpaperPrimaryArgb = primaryArgb,
                    wallpaperSecondaryArgb = secondaryArgb
                )
            }
        }
    }

    init {
        refreshDynamicTelemetry(appContext)
    }

    fun startActiveSession(activity: Activity) {
        stopActiveSessionInternal(activity)
        activeActivityRef = WeakReference(activity)
        refreshDynamicTelemetry(activity)

        val tickFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        tickReceiverRegistered = registerReceiverSafely(systemTickReceiver, tickFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        airBridgeReceiverRegistered = registerReceiverSafely(airBridgeReceiver, IntentFilter(ACTION_AIRBRIDGE_STATUS), ContextCompat.RECEIVER_EXPORTED)
        networkCallbackRegistered = runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
            connectivityManager != null
        }.getOrDefault(false)
        torchCallbackRegistered = runCatching {
            cameraManager?.let { cm ->
                hardwareActions.flashCameraId = hardwareActions.resolveFlashCameraId()
                cm.registerTorchCallback(torchCallback, mainHandler)
                true
            } ?: false
        }.getOrDefault(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            registerBlurListenerApi31(activity)
        }
        wallpaperListenerRegistered = runCatching {
            wallpaperManager?.addOnColorsChangedListener(wallpaperColorsListener, mainHandler)
            wallpaperManager != null
        }.getOrDefault(false)
        val profileFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
        }
        profileStateReceiverRegistered = registerReceiverSafely(profileStateReceiver, profileFilter, ContextCompat.RECEIVER_EXPORTED)
        activeProbeJob?.cancel()
        activeProbeJob = sessionScope.launch { probeAirBridge() }
        if (notificationCollectJob?.isActive != true) {
            notificationCollectJob = sessionScope.launch {
                NotificationBadgeStore.summaries.collect { map ->
                    _snapshot.update { it.copy(activeNotifications = map) }
                }
            }
        }
        MediaSessionBridge.attach(appContext)
        if (mediaCollectJob?.isActive != true) {
            mediaCollectJob = sessionScope.launch {
                MediaSessionBridge.activeMedia.collect { media ->
                    _snapshot.update { it.copy(activeMedia = media) }
                }
            }
        }
    }

    private fun registerReceiverSafely(receiver: BroadcastReceiver, filter: IntentFilter, flags: Int): Boolean =
        runCatching { ContextCompat.registerReceiver(appContext, receiver, filter, flags); true }.getOrDefault(false)

    fun stopActiveSession(activity: Activity) {
        val currentOwner = activeActivityRef?.get()
        if (currentOwner != null && currentOwner !== activity) return
        stopActiveSessionInternal(activity)
        activeActivityRef = null
    }

    private fun stopActiveSessionInternal(activity: Activity) {
        activeProbeJob?.cancel()
        activeProbeJob = null
        notificationCollectJob?.cancel()
        notificationCollectJob = null
        mediaCollectJob?.cancel()
        mediaCollectJob = null
        MediaSessionBridge.detach()

        if (tickReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(systemTickReceiver) }
            tickReceiverRegistered = false
        }
        if (airBridgeReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(airBridgeReceiver) }
            airBridgeReceiverRegistered = false
        }
        if (networkCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }
        if (torchCallbackRegistered) {
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            torchCallbackRegistered = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            unregisterBlurListenerApi31(activity)
        }
        if (wallpaperListenerRegistered) {
            runCatching { wallpaperManager?.removeOnColorsChangedListener(wallpaperColorsListener) }
            wallpaperListenerRegistered = false
        }
        if (profileStateReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(profileStateReceiver) }
            profileStateReceiverRegistered = false
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerBlurListenerApi31(activity: Activity) {
        runCatching {
            val wm = activity.getSystemService(WindowManager::class.java) ?: return
            val listener = Consumer<Boolean> { enabled ->
                _snapshot.update { it.copy(crossWindowBlurEnabled = enabled) }
            }
            wm.addCrossWindowBlurEnabledListener(listener)
            registeredBlurWindowManager = WeakReference(wm)
            registeredBlurListener = listener
            _snapshot.update { it.copy(crossWindowBlurEnabled = wm.isCrossWindowBlurEnabled) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun unregisterBlurListenerApi31(activity: Activity) {
        val listener = registeredBlurListener ?: return
        val wm = registeredBlurWindowManager?.get() ?: activity.getSystemService(WindowManager::class.java)
        runCatching { wm?.removeCrossWindowBlurEnabledListener(listener) }
        registeredBlurWindowManager = null
        registeredBlurListener = null
    }

    fun refreshDynamicTelemetry(context: Context) {
        val now = System.currentTimeMillis()
        val (batteryPct, isCharging) = readBatteryFromManager(context)
        val networkKind = readCurrentNetworkKind(connectivityManager)
        val (freeBytes, totalBytes) = readInternalStorageStats()
        val flashId = hardwareActions.resolveFlashCameraId()
        hardwareActions.flashCameraId = flashId
        val torchAvail = flashId != null
        val airBridgeInstalled = airBridgeProbe.isInstalled()
        val defaultHome = checkIsDefaultHome(context)
        val crossWindowBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true }
                .getOrDefault(false)
        } else {
            false
        }
        val (wallpaperDarkText, wallpaperPrimaryArgb, wallpaperSecondaryArgb) = runCatching {
            extractWallpaperColorInfo(wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
        }.getOrDefault(Triple(false, null, null))
        val (hasPrivateSpace, privateSpaceLocked) = PrivateProfileHelper.readState(launcherApps, userManager)
        NotificationBadgeStore.ensureReboundIfGranted(appContext)
        MediaSessionBridge.ensureSynced(appContext)
        val notifGranted = NotificationBadgeStore.isAccessGranted(appContext)

        _snapshot.update { prev ->
            val airBridgeStatus = when {
                !airBridgeInstalled -> AirBridgeStatus.UNAVAILABLE
                !airBridgeProbe.hasLocalNetworkPermission() -> AirBridgeStatus.PERMISSION_REQUIRED
                prev.airBridgeStatus == AirBridgeStatus.LIVE -> AirBridgeStatus.LIVE
                else -> AirBridgeStatus.OFF
            }
            prev.copy(
                nowMs = now,
                batteryPct = batteryPct,
                isCharging = isCharging,
                networkKind = networkKind,
                storageFreeBytes = freeBytes,
                storageTotalBytes = totalBytes,
                torchAvailable = torchAvail,
                isTorchOn = if (torchAvail) prev.isTorchOn else false,
                airBridgeInstalled = airBridgeInstalled,
                airBridgeStatus = airBridgeStatus,
                isDefaultHome = defaultHome,
                hasPrivateSpace = hasPrivateSpace,
                isPrivateSpaceLocked = privateSpaceLocked,
                crossWindowBlurEnabled = crossWindowBlur,
                wallpaperSupportsDarkText = wallpaperDarkText,
                wallpaperPrimaryArgb = wallpaperPrimaryArgb,
                wallpaperSecondaryArgb = wallpaperSecondaryArgb,
                hasAllFilesAccess = checkAllFilesAccess(context),
                hasUsageAccess = usageStatsBridge.hasUsageAccess(),
                notificationAccessGranted = notifGranted,
                activeNotifications = NotificationBadgeStore.summaries.value,
                activeMedia = MediaSessionBridge.activeMedia.value
            )
        }
    }

    override suspend fun probeAirBridge() {
        val installed = airBridgeProbe.isInstalled()
        if (!installed) {
            _snapshot.update {
                it.copy(airBridgeInstalled = false, airBridgeStatus = AirBridgeStatus.UNAVAILABLE)
            }
            return
        }
        if (!airBridgeProbe.hasLocalNetworkPermission()) {
            _snapshot.update {
                it.copy(airBridgeInstalled = true, airBridgeStatus = AirBridgeStatus.PERMISSION_REQUIRED)
            }
            return
        }
        val probedStatus = withContext(ioDispatcher) { airBridgeProbe.probeSocketStatus() }
        _snapshot.update { it.copy(airBridgeInstalled = true, airBridgeStatus = probedStatus) }
    }

    override fun toggleTorch(): Boolean {
        val next = !_snapshot.value.isTorchOn
        val ok = hardwareActions.setTorch(next)
        if (ok) {
            _snapshot.update { it.copy(torchAvailable = true, isTorchOn = next) }
        } else if (hardwareActions.flashCameraId == null) {
            _snapshot.update { it.copy(torchAvailable = false, isTorchOn = false) }
        }
        return ok
    }

    override fun togglePrivateSpace(): Boolean {
        val (ok, locked) = PrivateProfileHelper.toggleQuietMode(launcherApps, userManager)
        if (ok) {
            _snapshot.update { it.copy(hasPrivateSpace = true, isPrivateSpaceLocked = locked) }
        }
        return ok
    }

    override fun clearPackageNotifications(packageName: String, profileId: Int): Boolean =
        NotificationBadgeStore.clearPackage(packageName, profileId)

    override fun requestNotificationAccess(): Boolean =
        hardwareActions.openNotificationAccessSettings()

    override fun toggleMediaPlayPause(): Boolean = MediaSessionBridge.togglePlayPause()
    override fun skipMediaNext(): Boolean = MediaSessionBridge.skipToNext()
    override fun openActiveMediaApp(): Boolean = MediaSessionBridge.openActiveMediaApp(appContext)

    override fun executeCommand(id: QuickCommandId): CommandExecResult {
        return hardwareActions.executeCommand(
            id = id,
            currentTorchOn = _snapshot.value.isTorchOn,
            currentPrivateLocked = _snapshot.value.isPrivateSpaceLocked,
            onToggleTorch = ::toggleTorch,
            onTorchUnavailable = { _snapshot.update { it.copy(torchAvailable = false, isTorchOn = false) } },
            onTogglePrivateSpace = ::togglePrivateSpace,
            onToggleMediaPlayPause = ::toggleMediaPlayPause,
            onSkipMediaNext = ::skipMediaNext
        )
    }

    override fun openWebSearch(query: String): Boolean = hardwareActions.openWebSearch(query)
    override fun openClockAlarms(): Boolean = hardwareActions.openClockAlarms()
    override fun openCalendar(): Boolean = hardwareActions.openCalendar()
    override fun openAirBridgeApp(): Boolean = airBridgeProbe.openApp()

    override fun formatStorageSummary(freeBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0L) return "Inspect device storage usage"
        return "${formatStorageSize(freeBytes.coerceAtLeast(0L))} free of ${formatStorageSize(totalBytes)}"
    }

    override fun hasUsageAccess(): Boolean = usageStatsBridge.hasUsageAccess()

    override fun queryRecentPackageUsage(windowMs: Long): Map<String, AppUsage> =
        usageStatsBridge.queryRecentPackageUsage(windowMs)

    fun createDefaultHomeIntent(): Intent? = buildDefaultHomeIntent(appContext)

    fun createAllFilesAccessIntent(): Intent = buildAllFilesAccessIntent(appContext)

    fun createUsageAccessIntent(): Intent = usageStatsBridge.createUsageAccessIntent()

    fun updateActivityWallpaperBlur(activity: Activity, blurPx: Int) =
        applyActivityWallpaperBlur(activity, blurPx)

    fun hasLocalNetworkPermission(): Boolean = airBridgeProbe.hasLocalNetworkPermission()

    private fun updateNetworkKind() {
        _snapshot.update { it.copy(networkKind = readCurrentNetworkKind(connectivityManager)) }
    }

    companion object {
        const val AIRBRIDGE_PACKAGE = "com.algospider.airbridge"
        const val ACTION_AIRBRIDGE_STATUS = "com.algospider.airbridge.STATUS_CHANGED"
        const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
    }
}

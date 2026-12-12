package com.algospider.kansolauncher.system

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.NetworkKind
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.ShadeResult
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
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
import java.io.IOException
import java.lang.ref.WeakReference
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.Locale
import java.util.function.Consumer
import kotlin.math.roundToInt

class SystemBridge(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SystemGateway {

    private val appContext: Context = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val connectivityManager: ConnectivityManager? =
        appContext.getSystemService(ConnectivityManager::class.java)
    private val cameraManager: CameraManager? =
        appContext.getSystemService(CameraManager::class.java)
    private val wallpaperManager: WallpaperManager? = try {
        WallpaperManager.getInstance(appContext)
    } catch (_: Throwable) {
        null
    }

    private val _snapshot = MutableStateFlow(SystemSnapshot())
    override val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

    private val sessionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeProbeJob: Job? = null

    @Volatile
    private var flashCameraId: String? = null

    private var tickReceiverRegistered = false
    private var airBridgeReceiverRegistered = false
    private var networkCallbackRegistered = false
    private var torchCallbackRegistered = false
    private var wallpaperListenerRegistered = false
    private var registeredBlurWindowManager: WeakReference<WindowManager>? = null
    private var registeredBlurListener: Consumer<Boolean>? = null
    private var activeActivityRef: WeakReference<Activity>? = null

    private val systemTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val now = System.currentTimeMillis()
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                val (pct, charging) = readBatteryFromIntent(appContext, intent)
                _snapshot.update {
                    it.copy(
                        nowMs = now,
                        batteryPct = pct,
                        isCharging = charging
                    )
                }
            } else {
                val (pct, charging) = readBatteryFromManager(appContext)
                _snapshot.update {
                    it.copy(
                        nowMs = now,
                        batteryPct = pct,
                        isCharging = charging
                    )
                }
            }
        }
    }

    private val airBridgeReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!isPackageInstalled(appContext, AIRBRIDGE_PACKAGE)) {
                _snapshot.update {
                    it.copy(
                        airBridgeInstalled = false,
                        airBridgeStatus = AirBridgeStatus.UNAVAILABLE
                    )
                }
                return
            }
            if (!hasLocalNetworkPermission()) {
                _snapshot.update {
                    it.copy(
                        airBridgeInstalled = true,
                        airBridgeStatus = AirBridgeStatus.PERMISSION_REQUIRED
                    )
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
        override fun onAvailable(network: Network) {
            updateNetworkKind()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val active = connectivityManager?.activeNetwork
            if (active == null || active == network) {
                val kind = networkKindFromCapabilities(networkCapabilities)
                _snapshot.update { it.copy(networkKind = kind) }
            } else {
                updateNetworkKind()
            }
        }

        override fun onLost(network: Network) {
            updateNetworkKind()
        }

        override fun onUnavailable() {
            _snapshot.update { it.copy(networkKind = NetworkKind.OFFLINE) }
        }
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == flashCameraId) {
                _snapshot.update { it.copy(torchAvailable = false, isTorchOn = false) }
            }
        }

        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            val currentFlashId = flashCameraId
            if (currentFlashId == null) {
                if (hasFlashUnit(cameraId)) {
                    flashCameraId = cameraId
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
        try {
            ContextCompat.registerReceiver(
                appContext,
                systemTickReceiver,
                tickFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            tickReceiverRegistered = true
        } catch (_: Throwable) {
            tickReceiverRegistered = false
        }

        try {
            ContextCompat.registerReceiver(
                appContext,
                airBridgeReceiver,
                IntentFilter(ACTION_AIRBRIDGE_STATUS),
                ContextCompat.RECEIVER_EXPORTED
            )
            airBridgeReceiverRegistered = true
        } catch (_: Throwable) {
            airBridgeReceiverRegistered = false
        }

        try {
            connectivityManager?.let { cm ->
                cm.registerDefaultNetworkCallback(networkCallback)
                networkCallbackRegistered = true
            }
        } catch (_: SecurityException) {
            networkCallbackRegistered = false
        } catch (_: Throwable) {
            networkCallbackRegistered = false
        }

        try {
            cameraManager?.let { cm ->
                flashCameraId = resolveFlashCameraId(cm)
                cm.registerTorchCallback(torchCallback, mainHandler)
                torchCallbackRegistered = true
            }
        } catch (_: Throwable) {
            torchCallbackRegistered = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            registerBlurListenerApi31(activity)
        }

        try {
            wallpaperManager?.let { wpm ->
                wpm.addOnColorsChangedListener(wallpaperColorsListener, mainHandler)
                wallpaperListenerRegistered = true
            }
        } catch (_: Throwable) {
            wallpaperListenerRegistered = false
        }

        activeProbeJob?.cancel()
        activeProbeJob = sessionScope.launch {
            probeAirBridge()
        }
    }

    fun stopActiveSession(activity: Activity) {
        val currentOwner = activeActivityRef?.get()
        if (currentOwner != null && currentOwner !== activity) {
            return
        }
        stopActiveSessionInternal(activity)
        activeActivityRef = null
    }

    private fun stopActiveSessionInternal(activity: Activity) {
        activeProbeJob?.cancel()
        activeProbeJob = null

        if (tickReceiverRegistered) {
            try {
                appContext.unregisterReceiver(systemTickReceiver)
            } catch (_: Throwable) {
            }
            tickReceiverRegistered = false
        }

        if (airBridgeReceiverRegistered) {
            try {
                appContext.unregisterReceiver(airBridgeReceiver)
            } catch (_: Throwable) {
            }
            airBridgeReceiverRegistered = false
        }

        if (networkCallbackRegistered) {
            try {
                connectivityManager?.unregisterNetworkCallback(networkCallback)
            } catch (_: Throwable) {
            }
            networkCallbackRegistered = false
        }

        if (torchCallbackRegistered) {
            try {
                cameraManager?.unregisterTorchCallback(torchCallback)
            } catch (_: Throwable) {
            }
            torchCallbackRegistered = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            unregisterBlurListenerApi31(activity)
        }

        if (wallpaperListenerRegistered) {
            try {
                wallpaperManager?.removeOnColorsChangedListener(wallpaperColorsListener)
            } catch (_: Throwable) {
            }
            wallpaperListenerRegistered = false
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun registerBlurListenerApi31(activity: Activity) {
        try {
            val wm = activity.getSystemService(WindowManager::class.java) ?: return
            val listener = Consumer<Boolean> { enabled ->
                _snapshot.update { it.copy(crossWindowBlurEnabled = enabled) }
            }
            wm.addCrossWindowBlurEnabledListener(listener)
            registeredBlurWindowManager = WeakReference(wm)
            registeredBlurListener = listener
            _snapshot.update { it.copy(crossWindowBlurEnabled = wm.isCrossWindowBlurEnabled) }
        } catch (_: Throwable) {
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun unregisterBlurListenerApi31(activity: Activity) {
        val listener = registeredBlurListener ?: return
        val wm = registeredBlurWindowManager?.get()
            ?: activity.getSystemService(WindowManager::class.java)
        try {
            wm?.removeCrossWindowBlurEnabledListener(listener)
        } catch (_: Throwable) {
        }
        registeredBlurWindowManager = null
        registeredBlurListener = null
    }

    fun refreshDynamicTelemetry(context: Context) {
        val now = System.currentTimeMillis()
        val (batteryPct, isCharging) = readBatteryFromManager(context)
        val networkKind = readCurrentNetworkKind()
        val (freeBytes, totalBytes) = readInternalStorageStats()
        val flashId = cameraManager?.let { resolveFlashCameraId(it) }
        flashCameraId = flashId
        val torchAvail = flashId != null
        val airBridgeInstalled = isPackageInstalled(context, AIRBRIDGE_PACKAGE)
        val defaultHome = checkIsDefaultHome(context)
        val accessibilityShade = KansoAccessibilityService.isConnected() || isAccessibilityServiceEnabled(context)
        val crossWindowBlur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                context.getSystemService(WindowManager::class.java)?.isCrossWindowBlurEnabled == true
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }
        val (wallpaperDarkText, wallpaperPrimaryArgb, wallpaperSecondaryArgb) = try {
            extractWallpaperColorInfo(wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM))
        } catch (_: Throwable) {
            Triple(false, null, null)
        }

        _snapshot.update { prev ->
            val airBridgeStatus = when {
                !airBridgeInstalled -> AirBridgeStatus.UNAVAILABLE
                !hasLocalNetworkPermission() -> AirBridgeStatus.PERMISSION_REQUIRED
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
                accessibilityShadeEnabled = accessibilityShade,
                crossWindowBlurEnabled = crossWindowBlur,
                wallpaperSupportsDarkText = wallpaperDarkText,
                wallpaperPrimaryArgb = wallpaperPrimaryArgb,
                wallpaperSecondaryArgb = wallpaperSecondaryArgb,
                hasAllFilesAccess = checkAllFilesAccess(context)
            )
        }
    }

    override suspend fun probeAirBridge() {
        val installed = isPackageInstalled(appContext, AIRBRIDGE_PACKAGE)
        if (!installed) {
            _snapshot.update {
                it.copy(
                    airBridgeInstalled = false,
                    airBridgeStatus = AirBridgeStatus.UNAVAILABLE
                )
            }
            return
        }
        if (!hasLocalNetworkPermission()) {
            _snapshot.update {
                it.copy(
                    airBridgeInstalled = true,
                    airBridgeStatus = AirBridgeStatus.PERMISSION_REQUIRED
                )
            }
            return
        }
        val probedStatus = withContext(ioDispatcher) {
            probeAirBridgeSocket()
        }
        _snapshot.update {
            it.copy(
                airBridgeInstalled = true,
                airBridgeStatus = probedStatus
            )
        }
    }

    override fun toggleTorch(): Boolean {
        val cm = cameraManager ?: return false
        val camId = flashCameraId ?: resolveFlashCameraId(cm)?.also { flashCameraId = it }
        if (camId == null) {
            _snapshot.update { it.copy(torchAvailable = false, isTorchOn = false) }
            return false
        }
        val next = !_snapshot.value.isTorchOn
        return try {
            cm.setTorchMode(camId, next)
            _snapshot.update { it.copy(torchAvailable = true, isTorchOn = next) }
            true
        } catch (_: Throwable) {
            false
        }
    }

    override fun expandNotificationShade(): ShadeResult {
        if (KansoAccessibilityService.expandNotifications()) {
            return ShadeResult.EXPANDED
        }
        return if (tryExpandStatusBarViaReflection(appContext)) {
            ShadeResult.EXPANDED
        } else {
            ShadeResult.NEEDS_ACCESSIBILITY_SETUP
        }
    }

    override fun executeCommand(id: QuickCommandId): CommandExecResult {
        return when (id) {
            QuickCommandId.KANSO_SETTINGS -> CommandExecResult.OpenKansoSettings
            QuickCommandId.FINDER -> CommandExecResult.OpenFinder
            QuickCommandId.DEFAULT_HOME -> CommandExecResult.RequestDefaultHomeRole
            QuickCommandId.LOCK_SCREEN -> {
                if (KansoAccessibilityService.lockScreen()) {
                    CommandExecResult.Executed
                } else {
                    CommandExecResult.Failed("Enable Kanso Accessibility helper to lock screen")
                }
            }
            QuickCommandId.TORCH_TOGGLE -> {
                val cm = cameraManager
                val camId = flashCameraId ?: cm?.let { resolveFlashCameraId(it) }
                if (camId == null) {
                    _snapshot.update { it.copy(torchAvailable = false, isTorchOn = false) }
                    CommandExecResult.Failed("Flashlight unavailable on this device")
                } else if (toggleTorch()) {
                    CommandExecResult.ToggledTorch(_snapshot.value.isTorchOn)
                } else {
                    CommandExecResult.Failed("Flashlight is in use or unavailable")
                }
            }
            QuickCommandId.TIMER -> {
                val launched = startFirstResolvableActivity(
                    Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_SKIP_UI, false),
                    Intent(AlarmClock.ACTION_SHOW_TIMERS),
                    Intent(AlarmClock.ACTION_SHOW_ALARMS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("No clock app available")
            }
            QuickCommandId.WIFI -> {
                val launched = startFirstResolvableActivity(
                    Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
                    Intent(Settings.Panel.ACTION_WIFI),
                    Intent(Settings.ACTION_WIFI_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Wi-Fi settings")
            }
            QuickCommandId.BLUETOOTH -> {
                val launched = startFirstResolvableActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Bluetooth settings")
            }
            QuickCommandId.VOLUME_PANEL -> {
                val launched = startFirstResolvableActivity(
                    Intent(Settings.Panel.ACTION_VOLUME),
                    Intent(Settings.ACTION_SOUND_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open sound controls")
            }
            QuickCommandId.DISPLAY -> {
                val launched = startFirstResolvableActivity(
                    Intent(Settings.ACTION_DISPLAY_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Display settings")
            }
            QuickCommandId.WALLPAPER -> {
                val launched = startFirstResolvableActivity(
                    Intent(Intent.ACTION_SET_WALLPAPER),
                    Intent(Settings.ACTION_DISPLAY_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("No wallpaper picker available")
            }
            QuickCommandId.BATTERY -> {
                val launched = startFirstResolvableActivity(
                    Intent(Intent.ACTION_POWER_USAGE_SUMMARY),
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Battery settings")
            }
            QuickCommandId.STORAGE -> {
                val launched = startFirstResolvableActivity(
                    Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
                    Intent(Settings.ACTION_MEMORY_CARD_SETTINGS),
                    Intent(Settings.ACTION_SETTINGS)
                )
                if (launched) CommandExecResult.Executed else CommandExecResult.Failed("Unable to open Storage settings")
            }
            QuickCommandId.ALARMS -> {
                if (openClockAlarms()) CommandExecResult.Executed else CommandExecResult.Failed("No clock app available")
            }
            QuickCommandId.SYSTEM_SETTINGS -> {
                if (startActivitySafely(Intent(Settings.ACTION_SETTINGS))) {
                    CommandExecResult.Executed
                } else {
                    CommandExecResult.Failed("Unable to open System Settings")
                }
            }
            QuickCommandId.AIRBRIDGE_SYNC -> {
                if (openAirBridgeApp()) CommandExecResult.Executed else CommandExecResult.Failed("AirBridge is not installed")
            }
            QuickCommandId.AIRBRIDGE_FILES -> {
                val filesUri = AIRBRIDGE_FILES_URI.toUri()
                val launched = startFirstResolvableActivity(
                    Intent(Intent.ACTION_VIEW, filesUri).setPackage(DOCUMENTS_UI_GOOGLE),
                    Intent(Intent.ACTION_VIEW, filesUri).setPackage(DOCUMENTS_UI_AOSP),
                    Intent(Intent.ACTION_VIEW, filesUri)
                ) || openAirBridgeApp()
                if (launched) {
                    CommandExecResult.Executed
                } else {
                    CommandExecResult.Failed("No compatible Files app available")
                }
            }
        }
    }

    override fun openWebSearch(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return false
        return try {
            val url = "https://www.google.com/search?q=" + URLEncoder.encode(trimmed, "UTF-8")
            startActivitySafely(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (_: Throwable) {
            false
        }
    }

    override fun openClockAlarms(): Boolean {
        return startFirstResolvableActivity(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent(AlarmClock.ACTION_SHOW_TIMERS)
        )
    }

    override fun openCalendar(): Boolean {
        val builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, System.currentTimeMillis())
        val timeIntent = Intent(Intent.ACTION_VIEW, builder.build())
        val fallbackSelector = Intent.makeMainSelectorActivity(
            Intent.ACTION_MAIN,
            Intent.CATEGORY_APP_CALENDAR
        )
        return startFirstResolvableActivity(timeIntent, fallbackSelector)
    }

    override fun openAirBridgeApp(): Boolean {
        if (!isPackageInstalled(appContext, AIRBRIDGE_PACKAGE)) return false
        val launchIntent = appContext.packageManager.getLaunchIntentForPackage(AIRBRIDGE_PACKAGE)
        if (launchIntent != null && startActivitySafely(launchIntent)) {
            return true
        }
        val explicit = Intent().setComponent(
            ComponentName(AIRBRIDGE_PACKAGE, "$AIRBRIDGE_PACKAGE.MainActivity")
        )
        return startActivitySafely(explicit)
    }

    override fun formatStorageSummary(freeBytes: Long, totalBytes: Long): String {
        if (totalBytes <= 0L) return "Inspect device storage usage"
        return "${formatStorageSize(freeBytes.coerceAtLeast(0L))} free of ${formatStorageSize(totalBytes)}"
    }

    fun createDefaultHomeIntent(): Intent? {
        try {
            val rm = appContext.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        } catch (_: Throwable) {
        }
        val settingsIntent = Intent(Settings.ACTION_HOME_SETTINGS)
        return if (settingsIntent.resolveActivity(appContext.packageManager) != null) settingsIntent else null
    }

    fun createAllFilesAccessIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pkgIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                .setData("package:${appContext.packageName}".toUri())
            if (pkgIntent.resolveActivity(appContext.packageManager) != null) {
                return pkgIntent
            }
            val generalIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            if (generalIntent.resolveActivity(appContext.packageManager) != null) {
                return generalIntent
            }
        }
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData("package:${appContext.packageName}".toUri())
    }

    fun updateActivityWallpaperBlur(activity: Activity, blurPx: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        try {
            val wm = activity.getSystemService(WindowManager::class.java)
            val supported = wm?.isCrossWindowBlurEnabled == true
            val density = activity.resources.displayMetrics.density
            val scaledRadius = if (supported && blurPx > 0) {
                (blurPx * density).roundToInt().coerceIn(0, MAX_BLUR_RADIUS_PX)
            } else {
                0
            }
            activity.window.setBackgroundBlurRadius(scaledRadius)
        } catch (_: Throwable) {
        }
    }

    fun hasLocalNetworkPermission(): Boolean {
        if (Build.VERSION.SDK_INT < 37) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            PERMISSION_ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateNetworkKind() {
        val kind = readCurrentNetworkKind()
        _snapshot.update { it.copy(networkKind = kind) }
    }

    private fun readCurrentNetworkKind(): NetworkKind {
        val cm = connectivityManager ?: return NetworkKind.UNKNOWN
        return try {
            val active = cm.activeNetwork ?: return NetworkKind.OFFLINE
            val caps = cm.getNetworkCapabilities(active) ?: return NetworkKind.OFFLINE
            networkKindFromCapabilities(caps)
        } catch (_: SecurityException) {
            NetworkKind.UNKNOWN
        } catch (_: Throwable) {
            NetworkKind.UNKNOWN
        }
    }

    private fun networkKindFromCapabilities(caps: NetworkCapabilities): NetworkKind {
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.ETHERNET
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.CELLULAR
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetworkKind.UNKNOWN
            else -> NetworkKind.OFFLINE
        }
    }

    private fun extractWallpaperColorInfo(colors: WallpaperColors?): Triple<Boolean, Int?, Int?> {
        if (colors == null) return Triple(false, null, null)
        val supportsDarkText = supportsDarkTextFromColors(colors)
        val primaryArgb = try {
            colors.primaryColor.toArgb()
        } catch (_: Throwable) {
            null
        }
        val secondaryArgb = try {
            colors.secondaryColor?.toArgb()
        } catch (_: Throwable) {
            null
        }
        return Triple(supportsDarkText, primaryArgb, secondaryArgb)
    }

    private fun supportsDarkTextFromColors(colors: WallpaperColors?): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || colors == null) return false
        return (colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
    }

    private fun readInternalStorageStats(): Pair<Long, Long> {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            stat.availableBytes to stat.totalBytes
        } catch (_: Throwable) {
            0L to 0L
        }
    }

    private fun resolveFlashCameraId(cm: CameraManager): String? {
        return try {
            val ids = cm.cameraIdList
            var fallbackId: String? = null
            for (id in ids) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                if (fallbackId == null) {
                    fallbackId = id
                }
            }
            fallbackId
        } catch (_: Throwable) {
            null
        }
    }

    private fun hasFlashUnit(cameraId: String): Boolean {
        val cm = cameraManager ?: return false
        return try {
            cm.getCameraCharacteristics(cameraId)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } catch (_: Throwable) {
            false
        }
    }

    private fun startFirstResolvableActivity(vararg intents: Intent): Boolean {
        val pm = appContext.packageManager
        for (intent in intents) {
            val resolved = try {
                intent.resolveActivity(pm) != null
            } catch (_: Throwable) {
                false
            }
            if (resolved && startActivitySafely(intent)) {
                return true
            }
        }
        return false
    }

    private fun startActivitySafely(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun formatStorageSize(bytes: Long): String {
        val gb = bytes.toDouble() / 1_000_000_000.0
        return when {
            gb >= 10.0 -> "%.0f GB".format(Locale.US, gb)
            gb >= 1.0 -> "%.1f GB".format(Locale.US, gb)
            else -> "%.0f MB".format(Locale.US, bytes.toDouble() / 1_000_000.0)
        }
    }

    companion object {
        const val AIRBRIDGE_PACKAGE = "com.algospider.airbridge"
        const val ACTION_AIRBRIDGE_STATUS = "com.algospider.airbridge.STATUS_CHANGED"
        const val PERMISSION_ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"

        private const val AIRBRIDGE_HOST = "127.0.0.1"
        private const val AIRBRIDGE_PORT = 8787
        private const val AIRBRIDGE_PROBE_TIMEOUT_MS = 120
        private const val AIRBRIDGE_FILES_URI = "content://com.algospider.airbridge.documents/root/mac_root"
        private const val DOCUMENTS_UI_GOOGLE = "com.google.android.documentsui"
        private const val DOCUMENTS_UI_AOSP = "com.android.documentsui"
        private const val MAX_BLUR_RADIUS_PX = 64

        fun readBatteryPercent(context: Context): Int = readBatteryFromManager(context).first

        fun probeAirBridgeAsync(onResult: (Boolean) -> Unit) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val live = probeAirBridgeSocket() == AirBridgeStatus.LIVE
                withContext(Dispatchers.Main.immediate) {
                    onResult(live)
                }
            }
        }

        fun expandNotificationShade(context: Context) {
            if (!KansoAccessibilityService.expandNotifications()) {
                tryExpandStatusBarViaReflection(context)
            }
        }

        private fun probeAirBridgeSocket(): AirBridgeStatus {
            return try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(AIRBRIDGE_HOST, AIRBRIDGE_PORT), AIRBRIDGE_PROBE_TIMEOUT_MS)
                    AirBridgeStatus.LIVE
                }
            } catch (_: SecurityException) {
                AirBridgeStatus.PERMISSION_REQUIRED
            } catch (_: IOException) {
                AirBridgeStatus.OFF
            } catch (_: Exception) {
                AirBridgeStatus.OFF
            }
        }

        @SuppressLint("WrongConstant", "PrivateApi")
        private fun tryExpandStatusBarViaReflection(context: Context): Boolean {
            return try {
                val sb = context.getSystemService("statusbar") ?: return false
                val cls = Class.forName("android.app.StatusBarManager")
                cls.getMethod("expandNotificationsPanel").invoke(sb)
                true
            } catch (_: Throwable) {
                false
            }
        }

        private fun readBatteryFromManager(context: Context): Pair<Int, Boolean> {
            return try {
                val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                    ?: return 0 to false
                val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
                val charging = bm.isCharging
                pct to charging
            } catch (_: Throwable) {
                0 to false
            }
        }

        private fun readBatteryFromIntent(context: Context, intent: Intent): Pair<Int, Boolean> {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
            val pct = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
            } else {
                readBatteryFromManager(context).first
            }
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0)
            return pct to charging
        }

        private fun isPackageInstalled(context: Context, packageName: String): Boolean {
            return try {
                val pm = context.packageManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(packageName, 0)
                }
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            } catch (_: Throwable) {
                false
            }
        }

        private fun checkAllFilesAccess(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try {
                    Environment.isExternalStorageManager()
                } catch (_: Throwable) {
                    false
                }
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_EXTERNAL_STORAGE
                ) == PackageManager.PERMISSION_GRANTED
            }
        }

        private fun checkIsDefaultHome(context: Context): Boolean {
            try {
                val rm = context.getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return rm.isRoleHeld(RoleManager.ROLE_HOME)
                }
            } catch (_: Throwable) {
            }
            return try {
                val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                resolved?.activityInfo?.packageName == context.packageName
            } catch (_: Throwable) {
                false
            }
        }

        private fun isAccessibilityServiceEnabled(context: Context): Boolean {
            return try {
                val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
                val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                val expectedPkg = context.packageName
                val expectedCls = KansoAccessibilityService::class.java.name
                enabled.any { info ->
                    val si = info.resolveInfo?.serviceInfo ?: return@any false
                    si.packageName == expectedPkg && si.name == expectedCls
                }
            } catch (_: Throwable) {
                false
            }
        }
    }
}

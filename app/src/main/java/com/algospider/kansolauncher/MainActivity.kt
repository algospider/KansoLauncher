package com.algospider.kansolauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.algospider.kansolauncher.data.AppEntry
import com.algospider.kansolauncher.data.AppUsage
import com.algospider.kansolauncher.data.LauncherPrefs
import com.algospider.kansolauncher.data.PackageCatalog
import com.algospider.kansolauncher.data.PrefsStore
import com.algospider.kansolauncher.system.SystemBridge
import com.algospider.kansolauncher.ui.components.AppActionsSheet
import com.algospider.kansolauncher.ui.components.SettingsSheet
import com.algospider.kansolauncher.ui.home.HomeScreen
import com.algospider.kansolauncher.ui.search.SearchScreen
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.updateActivityWallpaperBlur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private var reloadTick = mutableIntStateOf(0)
    private var usageTick = mutableIntStateOf(0)
    private var searchOpenState = mutableStateOf(false)
    private var airBridgeLiveState = mutableStateOf(false)
    private var clockTickMs = mutableLongStateOf(System.currentTimeMillis())
    private var batteryPctState = mutableIntStateOf(0)

    private val pkgReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            reloadTick.intValue++
        }
    }

    private val airBridgeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent != null) {
                airBridgeLiveState.value = intent.getBooleanExtra("running", false)
            }
        }
    }

    private val systemTickReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            clockTickMs.longValue = System.currentTimeMillis()
            batteryPctState.intValue = SystemBridge.readBatteryPercent(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        batteryPctState.intValue = SystemBridge.readBatteryPercent(this)
        registerReceivers()
        refreshProbe()

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = GlassTokens.CanvasObsidian,
                    surface = GlassTokens.CanvasObsidian,
                    surfaceContainerHigh = GlassTokens.GlassFillElevated,
                    primary = GlassTokens.Accent,
                    onPrimary = GlassTokens.AccentOnFill,
                    onSurface = GlassTokens.TextPrimary,
                    onSurfaceVariant = GlassTokens.TextSecondary
                )
            ) {
                KansoRoot(
                    activity = this,
                    reloadTick = reloadTick.intValue,
                    usageTick = usageTick.intValue,
                    onUsageBump = { usageTick.intValue++ },
                    nowMs = clockTickMs.longValue,
                    batteryPct = batteryPctState.intValue,
                    searchOpen = searchOpenState.value,
                    onSearchOpenChange = { searchOpenState.value = it },
                    airBridgeLive = airBridgeLiveState.value,
                    onExpandShade = { SystemBridge.expandNotificationShade(this) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        searchOpenState.value = false
        clockTickMs.longValue = System.currentTimeMillis()
        batteryPctState.intValue = SystemBridge.readBatteryPercent(this)
        refreshProbe()
    }

    override fun onResume() {
        super.onResume()
        clockTickMs.longValue = System.currentTimeMillis()
        batteryPctState.intValue = SystemBridge.readBatteryPercent(this)
        refreshProbe()
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(pkgReceiver)
            unregisterReceiver(airBridgeReceiver)
            unregisterReceiver(systemTickReceiver)
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    private fun refreshProbe() {
        SystemBridge.probeAirBridgeAsync { live -> airBridgeLiveState.value = live }
    }

    private fun registerReceivers() {
        val pkgFilter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val tickFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(pkgReceiver, pkgFilter, RECEIVER_EXPORTED)
            registerReceiver(airBridgeReceiver, IntentFilter("com.algospider.airbridge.STATUS_CHANGED"), RECEIVER_EXPORTED)
            registerReceiver(systemTickReceiver, tickFilter, RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(pkgReceiver, pkgFilter)
            @Suppress("DEPRECATION")
            registerReceiver(airBridgeReceiver, IntentFilter("com.algospider.airbridge.STATUS_CHANGED"))
            @Suppress("DEPRECATION")
            registerReceiver(systemTickReceiver, tickFilter)
        }
    }
}

@Composable
private fun KansoRoot(
    activity: ComponentActivity,
    reloadTick: Int,
    usageTick: Int,
    onUsageBump: () -> Unit,
    nowMs: Long,
    batteryPct: Int,
    searchOpen: Boolean,
    onSearchOpenChange: (Boolean) -> Unit,
    airBridgeLive: Boolean,
    onExpandShade: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var prefs by remember { mutableStateOf(LauncherPrefs()) }
    var usageMap by remember { mutableStateOf<Map<String, AppUsage>>(emptyMap()) }
    var query by remember { mutableStateOf("") }
    var actionTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(reloadTick) {
        val loaded = withContext(Dispatchers.IO) { PackageCatalog.loadLaunchableApps(context) }
        allApps = loaded
        prefs = PrefsStore.loadPrefs(context, loaded)
    }

    LaunchedEffect(reloadTick, usageTick, searchOpen) {
        usageMap = withContext(Dispatchers.IO) { PrefsStore.loadUsage(context) }
    }

    LaunchedEffect(searchOpen, showSettings, prefs.glassBlurEnabled, prefs.amoledPureBlack) {
        val blurPx = if ((searchOpen || showSettings) && prefs.glassBlurEnabled && !prefs.amoledPureBlack) 68 else 0
        updateActivityWallpaperBlur(activity, blurPx)
    }

    val visibleApps = remember(allApps, prefs.hiddenKeys) {
        allApps.filter { it.key !in prefs.hiddenKeys }
    }
    val pinnedApps = remember(visibleApps, prefs.pinnedKeys) {
        val map = visibleApps.associateBy { it.key }
        prefs.pinnedKeys.mapNotNull { map[it] }
    }

    BackHandler(enabled = searchOpen || showSettings || actionTargetApp != null) {
        when {
            actionTargetApp != null -> actionTargetApp = null
            showSettings -> showSettings = false
            searchOpen -> {
                query = ""
                onSearchOpenChange(false)
            }
        }
    }

    val bgModifier = when {
        prefs.amoledPureBlack -> Modifier.background(Color.Black)
        searchOpen -> Modifier.background(
            Brush.verticalGradient(
                0f to Color(0xBD080D14),
                0.5f to Color(0xC9090E16),
                1f to Color(0xDC06090E)
            )
        )
        else -> {
            val a = prefs.scrimStrength.coerceIn(0f, 0.95f)
            Modifier.background(
                Brush.verticalGradient(
                    0.0f to Color.Black.copy(alpha = a * 0.62f),
                    0.30f to Color.Black.copy(alpha = 0.04f),
                    0.62f to Color.Black.copy(alpha = 0.08f),
                    0.84f to Color.Black.copy(alpha = a * 0.78f),
                    1.0f to Color.Black.copy(alpha = a * 0.90f)
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(bgModifier)
    ) {
        AnimatedContent(
            targetState = searchOpen,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
            label = "kansoGlassMode"
        ) { inSearch ->
            if (!inSearch) {
                HomeScreen(
                    nowMs = nowMs,
                    batteryPct = batteryPct,
                    airBridgeLive = airBridgeLive,
                    showAirBridgePill = prefs.showAirBridgePill,
                    pinnedApps = pinnedApps,
                    onAppClick = { app ->
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (PackageCatalog.launchApp(context, app)) onUsageBump()
                    },
                    onAppLongClick = { app ->
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        actionTargetApp = app
                    },
                    onOpenSearch = {
                        query = ""
                        onSearchOpenChange(true)
                    },
                    onOpenSettings = { showSettings = true },
                    onSwipeDown = onExpandShade,
                    onOpenAirBridge = {
                        val ab = allApps.firstOrNull { it.packageName == "com.algospider.airbridge" }
                        if (ab != null && PackageCatalog.launchApp(context, ab)) onUsageBump()
                    }
                )
            } else {
                SearchScreen(
                    apps = visibleApps,
                    usage = usageMap,
                    sortMode = prefs.sortMode,
                    query = query,
                    autoLaunchSingleMatch = prefs.autoLaunchSingleMatch,
                    autoOpenKeyboard = prefs.autoOpenKeyboard,
                    onQueryChange = { query = it },
                    onSortModeChange = { next ->
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        prefs = prefs.copy(sortMode = next)
                        PrefsStore.savePrefs(context, prefs)
                    },
                    onLaunchApp = { app ->
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        if (PackageCatalog.launchApp(context, app)) onUsageBump()
                        query = ""
                        onSearchOpenChange(false)
                    },
                    onAppLongClick = { app ->
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        actionTargetApp = app
                    },
                    onOpenKansoSettings = {
                        query = ""
                        onSearchOpenChange(false)
                        showSettings = true
                    },
                    onClose = {
                        query = ""
                        onSearchOpenChange(false)
                    }
                )
            }
        }
    }

    actionTargetApp?.let { target ->
        AppActionsSheet(
            target = target,
            prefs = prefs,
            onUpdatePrefs = { updated ->
                prefs = updated
                PrefsStore.savePrefs(context, updated)
            },
            onDismiss = { actionTargetApp = null },
            context = context
        )
    }

    if (showSettings) {
        SettingsSheet(
            prefs = prefs,
            allApps = allApps,
            onUpdatePrefs = { updated ->
                prefs = updated
                PrefsStore.savePrefs(context, updated)
            },
            onDismiss = { showSettings = false }
        )
    }
}

package com.algospider.kansolauncher

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.HapticType
import com.algospider.kansolauncher.system.SystemBridge
import com.algospider.kansolauncher.ui.components.AppActionsSheet
import com.algospider.kansolauncher.ui.components.FileActionsSheet
import com.algospider.kansolauncher.ui.components.SettingsSheet
import com.algospider.kansolauncher.ui.finder.FinderScreen
import com.algospider.kansolauncher.ui.home.HomeScreen
import com.algospider.kansolauncher.ui.search.SearchScreen
import com.algospider.kansolauncher.ui.setup.SetupScreen
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.state.LauncherViewModel
import com.algospider.kansolauncher.ui.state.UiEffect
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.rememberKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.isReducedMotionEnabled
import com.algospider.kansolauncher.ui.theme.rememberAdaptiveGlassPalette
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {

    private val kansoApp: KansoApp
        get() = application as KansoApp

    private val viewModel: LauncherViewModel by viewModels {
        LauncherViewModel.factory(kansoApp)
    }

    private val reducedMotionState = mutableStateOf(false)

    private val homeRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
    }

    private val localNetworkPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        if (granted) {
            kansoApp.systemBridge.startActiveSession(this)
        }
    }

    private val storageAccessLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        viewModel.refreshFinder()
    }

    private val readStoragePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
        viewModel.refreshFinder()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        reducedMotionState.value = isReducedMotionEnabled(this)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val reducedMotion = reducedMotionState.value
            val palette = rememberAdaptiveGlassPalette(
                snapshot = uiState.systemSnapshot,
                amoledPureBlack = uiState.prefs.amoledPureBlack,
                glassBlurEnabled = uiState.prefs.glassBlurEnabled,
                scrimStrength = uiState.prefs.scrimStrength,
                glassTheme = uiState.prefs.glassTheme,
                glassTransparency = uiState.prefs.glassTransparency
            )

            val haptics = rememberKansoHaptics(enabled = uiState.prefs.hapticsEnabled)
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
                CompositionLocalProvider(
                    LocalReducedMotion provides reducedMotion,
                    LocalAdaptiveGlassPalette provides palette,
                    LocalKansoHaptics provides haptics
                ) {
                    KansoHost(
                        activity = this,
                        uiState = uiState,
                        iconCache = kansoApp.iconCache,
                        viewModel = viewModel,
                        onLaunchHomeRole = ::launchDefaultHomePicker,
                        onRequestLocalNetworkPermission = ::requestLocalNetworkPermission,
                        onRequestAllFilesAccess = ::requestAllFilesAccess,
                        onOpenAccessibilitySettings = ::openAccessibilitySettings
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        reducedMotionState.value = isReducedMotionEnabled(this)
        kansoApp.systemBridge.startActiveSession(this)
        viewModel.refreshFinder()
        viewModel.onReturnToHome()
    }

    override fun onStop() {
        kansoApp.systemBridge.stopActiveSession(this)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.onHomeIntent()
        }
        kansoApp.systemBridge.refreshDynamicTelemetry(this)
    }

    private fun launchDefaultHomePicker() {
        val intent = kansoApp.systemBridge.createDefaultHomeIntent()
        if (intent != null) {
            try {
                homeRoleLauncher.launch(intent)
                return
            } catch (_: Throwable) {
            }
        }
        Toast.makeText(this, "Open Android Default Apps to set Home", Toast.LENGTH_SHORT).show()
    }

    private fun requestLocalNetworkPermission() {
        if (Build.VERSION.SDK_INT >= 37) {
            localNetworkPermissionLauncher.launch(SystemBridge.PERMISSION_ACCESS_LOCAL_NETWORK)
        } else {
            kansoApp.systemBridge.refreshDynamicTelemetry(this)
        }
    }

    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                storageAccessLauncher.launch(kansoApp.systemBridge.createAllFilesAccessIntent())
                return
            } catch (_: Throwable) {
            }
            Toast.makeText(this, "Open Android Settings to allow file access", Toast.LENGTH_SHORT).show()
        } else {
            readStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun openAccessibilitySettings() {
        try {
            startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {
            Toast.makeText(this, "Unable to open Accessibility Settings", Toast.LENGTH_SHORT).show()
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun KansoHost(
    activity: MainActivity,
    uiState: LauncherUiState,
    iconCache: AppIconCache,
    viewModel: LauncherViewModel,
    onLaunchHomeRole: () -> Unit,
    onRequestLocalNetworkPermission: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val currentHaptics by rememberUpdatedState(LocalKansoHaptics.current)
    val app = activity.application as KansoApp

    var showAccessibilityPrompt by remember { mutableStateOf(false) }
    var hasEvaluatedInitialSetup by remember { mutableStateOf(false) }
    var searchBackProgress by remember { mutableFloatStateOf(0f) }
    var finderBackProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(uiState.prefsLoaded) {
        if (uiState.prefsLoaded && !hasEvaluatedInitialSetup) {
            hasEvaluatedInitialSetup = true
            if (!uiState.prefs.hasCompletedSetup) {
                viewModel.onOpenSetup()
            }
        }
    }

    val isFinderOpen = uiState.overlay == LauncherOverlay.Finder ||
        uiState.overlay is LauncherOverlay.FileActions
    val isSearchOpen = uiState.overlay == LauncherOverlay.Search ||
        (uiState.overlay as? LauncherOverlay.AppActions)?.fromSearch == true
    val isSetupOpen = uiState.overlay == LauncherOverlay.Setup
    val isModalOpen = isFinderOpen || isSearchOpen || isSetupOpen ||
        uiState.overlay is LauncherOverlay.Settings ||
        uiState.overlay is LauncherOverlay.AppActions

    // Clear focus, IME, and predictive back progress when leaving Search or Finder
    LaunchedEffect(uiState.overlay) {
        if (uiState.overlay != LauncherOverlay.Search) {
            searchBackProgress = 0f
        }
        if (uiState.overlay != LauncherOverlay.Finder) {
            finderBackProgress = 0f
        }
        if (uiState.overlay != LauncherOverlay.Search && uiState.overlay != LauncherOverlay.Finder) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    // Reactive cross-window wallpaper blur behind Finder, Spotlight, and translucent sheets
    LaunchedEffect(
        uiState.overlay,
        uiState.prefs.glassBlurEnabled,
        uiState.prefs.amoledPureBlack,
        uiState.systemSnapshot.crossWindowBlurEnabled
    ) {
        val amoled = uiState.prefs.amoledPureBlack || uiState.prefs.glassTheme == GlassThemeMode.AMOLED
        val blurDp = when {
            amoled || !uiState.prefs.glassBlurEnabled -> 0
            isSearchOpen || isFinderOpen -> 24
            uiState.overlay != LauncherOverlay.None -> 18
            else -> 0
        }
        app.systemBridge.updateActivityWallpaperBlur(activity, blurDp)
    }

    // One-shot UiEffect collector
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is UiEffect.Toast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is UiEffect.CopyToClipboard -> {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(effect.label, effect.text))
                }
                is UiEffect.LaunchFailed -> {
                    // Toast already emitted by LauncherStore
                }
                UiEffect.RequestDefaultHomeRole -> onLaunchHomeRole()
                UiEffect.RequestLocalNetworkPermission -> onRequestLocalNetworkPermission()
                UiEffect.RequestAllFilesAccess -> onRequestAllFilesAccess()
                UiEffect.PromptAccessibilityShade -> showAccessibilityPrompt = true
                is UiEffect.Haptic -> {
                    when (effect.type) {
                        HapticType.TAP -> currentHaptics.tap()
                        HapticType.LONG_PRESS -> currentHaptics.longPress()
                        HapticType.TICK -> currentHaptics.tick()
                    }
                }
            }
        }
    }

    // Mutually exclusive Back / Predictive Back ownership
    BackHandler(enabled = uiState.overlay == LauncherOverlay.None) {
        // Never finish a CATEGORY_HOME Activity on root Back
    }

    val canFinderStepBack = uiState.overlay == LauncherOverlay.Finder &&
        (uiState.finderQuery.isNotEmpty() || uiState.finderParentPath != null)

    BackHandler(enabled = canFinderStepBack) {
        if (uiState.finderQuery.isNotEmpty()) {
            viewModel.onFinderQueryChange("")
        } else {
            viewModel.navigateFinderUp()
        }
    }

    PredictiveBackHandler(enabled = uiState.overlay == LauncherOverlay.Finder && !canFinderStepBack) { progress ->
        try {
            progress.collect { backEvent ->
                finderBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            finderBackProgress = 0f
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            viewModel.closeFinder()
        } catch (ce: CancellationException) {
            finderBackProgress = 0f
            throw ce
        }
    }

    PredictiveBackHandler(enabled = uiState.overlay == LauncherOverlay.Search) { progress ->
        try {
            progress.collect { backEvent ->
                searchBackProgress = backEvent.progress.coerceIn(0f, 1f)
            }
            searchBackProgress = 0f
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            viewModel.closeSearch()
        } catch (ce: CancellationException) {
            searchBackProgress = 0f
            throw ce
        }
    }

    BackHandler(enabled = isSetupOpen) {
        viewModel.onCompleteSetup()
    }

    BackHandler(
        enabled = uiState.overlay is LauncherOverlay.Settings ||
            uiState.overlay is LauncherOverlay.AppActions ||
            uiState.overlay is LauncherOverlay.FileActions
    ) {
        viewModel.onDismissOverlay()
    }

    val isFloatingCoverOpen = isFinderOpen || isSearchOpen || isSetupOpen
    val amoledActive = uiState.prefs.amoledPureBlack || uiState.prefs.glassTheme == GlassThemeMode.AMOLED
    val shouldBlurHome = isFloatingCoverOpen &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        uiState.prefs.glassBlurEnabled &&
        !amoledActive

    val homeVisibilityAlpha by animateFloatAsState(
        targetValue = if (isFloatingCoverOpen) 0.90f else 1f,
        animationSpec = tween(if (reducedMotion) MotionTokens.REDUCED_FADE_MS else 160),
        label = "homeVisibilityAlpha"
    )
    val homeScale by animateFloatAsState(
        targetValue = if (isFloatingCoverOpen && !reducedMotion) 0.96f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else 180),
        label = "homeRecedeScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .background(palette.homeScrim)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isModalOpen) {
                        Modifier
                            .clearAndSetSemantics {}
                            .focusProperties { canFocus = false }
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer {
                    alpha = homeVisibilityAlpha
                    scaleX = homeScale
                    scaleY = homeScale
                }
                .then(
                    if (shouldBlurHome) {
                        Modifier.blur(12.dp, BlurredEdgeTreatment.Unbounded)
                    } else {
                        Modifier
                    }
                )
        ) {
            HomeScreen(
                uiState = uiState,
                iconCache = iconCache,
                onAppClick = viewModel::onAppClick,
                onAppLongClick = viewModel::onAppLongClick,
                onOpenSearch = viewModel::openSearch,
                onOpenSettings = viewModel::onOpenSettings,
                onSwipeDown = viewModel::onSwipeDownShade,
                onDateClick = viewModel::onDateClick,
                onAirBridgeClick = viewModel::onAirBridgeClick,
                onTorchPillClick = viewModel::onTorchPillClick,
                onDefaultHomeClick = viewModel::onDefaultHomeClick,
                onDismissDefaultHomeHint = viewModel::onDismissDefaultHomeHint,
                onOpenFinder = { viewModel.openFinder() },
                onDockCurveChange = { value ->
                    val clamped = value.coerceIn(-1f, 1f)
                    viewModel.onUpdatePrefs { it.copy(dockCurveStrength = clamped) }
                }
            )
        }

        // Backdrop scrim for Finder & Spotlight
        AnimatedVisibility(
            visible = isFloatingCoverOpen,
            enter = fadeIn(tween(if (reducedMotion) MotionTokens.REDUCED_FADE_MS else MotionTokens.SCRIM_ENTER_MS)),
            exit = fadeOut(tween(if (reducedMotion) MotionTokens.REDUCED_FADE_MS else MotionTokens.SPOTLIGHT_EXIT_MS))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.spotlightBackdrop)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    if (!change.isConsumed) {
                                        change.consume()
                                    }
                                }
                            }
                        }
                    }
            )
        }

        // Floating Finder Window
        AnimatedVisibility(
            visible = isFinderOpen,
            enter = if (reducedMotion) {
                fadeIn(tween(MotionTokens.REDUCED_FADE_MS))
            } else {
                scaleIn(
                    initialScale = 0.92f,
                    transformOrigin = TransformOrigin(0.22f, 0.92f),
                    animationSpec = MotionTokens.finderScaleInSpring()
                ) + fadeIn(tween(160))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
            } else {
                scaleOut(
                    targetScale = 0.94f,
                    transformOrigin = TransformOrigin(0.22f, 0.92f),
                    animationSpec = tween(130)
                ) + fadeOut(tween(MotionTokens.SPOTLIGHT_EXIT_MS))
            }
        ) {
            FinderScreen(
                uiState = uiState,
                onNavigateTo = viewModel::navigateFinderTo,
                onNavigateUp = viewModel::navigateFinderUp,
                onQueryChange = viewModel::onFinderQueryChange,
                onSortModeChange = viewModel::onFileSortModeChange,
                onViewModeChange = viewModel::onFinderViewModeChange,
                onToggleShowHidden = viewModel::onToggleShowHiddenFiles,
                onFileClick = viewModel::onFileItemClick,
                onFileLongClick = viewModel::onFileItemLongClick,
                onCreateFolder = viewModel::onCreateFinderFolder,
                onRequestStorageAccess = viewModel::onRequestAllFilesAccess,
                onOpenAirBridgeFiles = viewModel::onOpenMacDrive,
                onOpenSystemFiles = viewModel::onOpenSystemFiles,
                onClose = viewModel::closeFinder,
                modifier = Modifier.graphicsLayer {
                    val s = 1f - 0.06f * finderBackProgress
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.35f * finderBackProgress
                }
            )
        }

        // Floating Spotlight Window
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = if (reducedMotion) {
                fadeIn(tween(MotionTokens.REDUCED_FADE_MS))
            } else {
                scaleIn(
                    initialScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 0.90f),
                    animationSpec = MotionTokens.spotlightScaleInSpring()
                ) + fadeIn(tween(160))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
            } else {
                scaleOut(
                    targetScale = 0.95f,
                    transformOrigin = TransformOrigin(0.5f, 0.90f),
                    animationSpec = tween(120)
                ) + fadeOut(tween(MotionTokens.SPOTLIGHT_EXIT_MS))
            }
        ) {
            SearchScreen(
                uiState = uiState,
                iconCache = iconCache,
                onQueryChange = viewModel::onQueryChange,
                onMoveSelection = viewModel::onMoveSelection,
                onLaunchApp = viewModel::onAppClick,
                onAppLongClick = viewModel::onAppLongClick,
                onCommandClick = viewModel::onCommandClick,
                onCopyEvalResult = viewModel::onCopyEvalResult,
                onWebSearchClick = viewModel::onWebSearchClick,
                onSubmitSearch = viewModel::onSubmitSearch,
                onOpenSettings = viewModel::onOpenSettings,
                onClose = viewModel::closeSearch,
                modifier = Modifier.graphicsLayer {
                    val s = 1f - 0.06f * searchBackProgress
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.35f * searchBackProgress
                }
            )
        }

        // Floating Initial Setup Guide (also replayable from Settings -> Gestures & System)
        AnimatedVisibility(
            visible = isSetupOpen,
            enter = if (reducedMotion) {
                fadeIn(tween(MotionTokens.REDUCED_FADE_MS))
            } else {
                scaleIn(
                    initialScale = 0.94f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = MotionTokens.spotlightScaleInSpring()
                ) + fadeIn(tween(180))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
            } else {
                scaleOut(
                    targetScale = 0.95f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = tween(140)
                ) + fadeOut(tween(MotionTokens.SPOTLIGHT_EXIT_MS))
            }
        ) {
            SetupScreen(
                prefs = uiState.prefs,
                systemSnapshot = uiState.systemSnapshot,
                onUpdatePrefs = viewModel::onUpdatePrefs,
                onRequestDefaultHome = onLaunchHomeRole,
                onRequestAllFilesAccess = onRequestAllFilesAccess,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onFinish = viewModel::onCompleteSetup
            )
        }
    }

    when (val overlay = uiState.overlay) {
        is LauncherOverlay.AppActions -> {
            AppActionsSheet(
                overlay = overlay,
                prefs = uiState.prefs,
                maxPinned = uiState.maxPinned,
                isDefaultHome = uiState.systemSnapshot.isDefaultHome,
                iconCache = iconCache,
                onPinToggle = viewModel::onPinToggle,
                onMovePinned = viewModel::onMovePinned,
                onShortcutClick = viewModel::onShortcutClick,
                onAppInfo = viewModel::onOpenAppInfo,
                onHideApp = viewModel::onHideApp,
                onUninstall = viewModel::onUninstallApp,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        LauncherOverlay.Settings -> {
            SettingsSheet(
                prefs = uiState.prefs,
                hiddenApps = uiState.hiddenApps,
                systemSnapshot = uiState.systemSnapshot,
                onUpdatePrefs = viewModel::onUpdatePrefs,
                onRestoreHiddenApp = viewModel::onRestoreHiddenApp,
                onRequestDefaultHome = onLaunchHomeRole,
                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                onOpenSetup = viewModel::onOpenSetup,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        is LauncherOverlay.FileActions -> {
            FileActionsSheet(
                item = overlay.item,
                onOpen = viewModel::onFileItemClick,
                onOpenWith = viewModel::onOpenFileChooser,
                onShare = viewModel::onShareFile,
                onCopyPath = viewModel::onCopyFilePath,
                onRename = viewModel::onRenameFileItem,
                onDelete = viewModel::onDeleteFileItem,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        LauncherOverlay.Setup, LauncherOverlay.None, LauncherOverlay.Search, LauncherOverlay.Finder -> Unit
    }

    if (showAccessibilityPrompt) {
        AlertDialog(
            onDismissRequest = { showAccessibilityPrompt = false },
            containerColor = palette.sheetFill,
            titleContentColor = GlassTokens.TextPrimary,
            textContentColor = GlassTokens.TextSecondary,
            title = { Text("Enable Swipe-Down Shade") },
            text = {
                Text(
                    "Android blocks apps from pulling down the notification shade directly without an Accessibility service. " +
                        "Enable Kanso in Accessibility Settings to use swipe-down.\n\n" +
                        "On Android 13+, if the switch is grayed out, open Kanso's App Info → ⋮ → Allow restricted settings."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccessibilityPrompt = false
                        onOpenAccessibilitySettings()
                    }
                ) {
                    Text("Open Settings", color = GlassTokens.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityPrompt = false }) {
                    Text("Not now", color = GlassTokens.TextSecondary)
                }
            }
        )
    }
}

package com.algospider.kansolauncher

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.HapticType
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.finder.FinderScreen
import com.algospider.kansolauncher.ui.home.HomeScreen
import com.algospider.kansolauncher.ui.search.SearchScreen
import com.algospider.kansolauncher.ui.setup.SetupScreen
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.state.LauncherViewModel
import com.algospider.kansolauncher.ui.state.UiEffect
import com.algospider.kansolauncher.ui.theme.KansoGlassPhysics
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalLiquidState
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.formationOverlayEnter
import com.algospider.kansolauncher.ui.theme.formationOverlayExit
import io.github.fletchmckee.liquid.liquefiable
import io.github.fletchmckee.liquid.rememberLiquidState
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun KansoHost(
    activity: MainActivity,
    uiState: LauncherUiState,
    iconCache: AppIconResolver,
    viewModel: LauncherViewModel,
    onLaunchHomeRole: () -> Unit,
    onRequestLocalNetworkPermission: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val currentHaptics by rememberUpdatedState(LocalKansoHaptics.current)
    val app = activity.application as KansoApp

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
        uiState.overlay is LauncherOverlay.FileActions ||
        uiState.overlay is LauncherOverlay.FileQuickLook
    val isSearchOpen = uiState.overlay == LauncherOverlay.Search ||
        (uiState.overlay as? LauncherOverlay.AppActions)?.fromSearch == true
    val isSetupOpen = uiState.overlay == LauncherOverlay.Setup
    val isModalOpen = isFinderOpen || isSearchOpen || isSetupOpen ||
        uiState.overlay is LauncherOverlay.Settings ||
        uiState.overlay is LauncherOverlay.DockManager ||
        uiState.overlay is LauncherOverlay.FolderActions ||
        uiState.overlay is LauncherOverlay.AppActions

    var previousOverlay by remember { mutableStateOf(uiState.overlay) }
    BindOverlayTransitionHaptics(uiState.overlay)

    // Clear focus, IME, and predictive back progress only when actually leaving Search or Finder
    LaunchedEffect(uiState.overlay) {
        if (uiState.overlay != LauncherOverlay.Search) {
            searchBackProgress = 0f
        }
        if (uiState.overlay != LauncherOverlay.Finder) {
            finderBackProgress = 0f
        }
        val wasTextInputOverlay = previousOverlay == LauncherOverlay.Search ||
            previousOverlay == LauncherOverlay.Finder
        val isTextInputOverlay = uiState.overlay == LauncherOverlay.Search ||
            uiState.overlay == LauncherOverlay.Finder
        if (wasTextInputOverlay && !isTextInputOverlay) {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
        previousOverlay = uiState.overlay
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
            isSearchOpen || isFinderOpen -> KansoGlassPhysics.ACTIVITY_BLUR_WINDOW_DP
            uiState.overlay != LauncherOverlay.None -> KansoGlassPhysics.ACTIVITY_BLUR_SHEET_DP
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
                UiEffect.RequestUsageAccess -> onRequestUsageAccess()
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
    BackHandler(enabled = uiState.overlay == LauncherOverlay.None && uiState.openDockFolder != null) {
        viewModel.onCloseDockFolder()
    }

    BackHandler(enabled = uiState.overlay == LauncherOverlay.None && uiState.openDockFolder == null) {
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
            uiState.overlay is LauncherOverlay.DockManager ||
            uiState.overlay is LauncherOverlay.FolderActions ||
            uiState.overlay is LauncherOverlay.AppActions ||
            uiState.overlay is LauncherOverlay.FileActions ||
            uiState.overlay is LauncherOverlay.FileQuickLook
    ) { viewModel.onDismissOverlay() }

    val isFloatingCoverOpen = isFinderOpen || isSearchOpen || isSetupOpen
    val amoledActive = uiState.prefs.amoledPureBlack || uiState.prefs.glassTheme == GlassThemeMode.AMOLED
    val shouldBlurHome = isModalOpen &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        uiState.prefs.glassBlurEnabled &&
        !amoledActive

    val homeVisibilityAlpha by animateFloatAsState(
        targetValue = when {
            isFloatingCoverOpen -> 0.26f
            isModalOpen -> 0.56f
            else -> 1f
        },
        animationSpec = tween(
            if (reducedMotion) MotionTokens.REDUCED_FADE_MS else MotionTokens.scaledMs(190, animSpeed)
        ),
        label = "homeVisibilityAlpha"
    )
    val homeScale by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            isFloatingCoverOpen -> 0.90f
            isModalOpen -> 0.94f
            else -> 1f
        },
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.morphExpandSpring(animSpeed),
        label = "homeRecedeScale"
    )
    val homeTiltXDeg by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 0f
            isFloatingCoverOpen -> 4.2f
            isModalOpen -> 2.4f
            else -> 0f
        },
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.morphExpandSpring(animSpeed),
        label = "homeTiltX"
    )
    val homeShiftYPx by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 0f
            isFloatingCoverOpen -> 22f
            isModalOpen -> 12f
            else -> 0f
        },
        animationSpec = if (reducedMotion) tween(0) else MotionTokens.morphExpandSpring(animSpeed),
        label = "homeShiftY"
    )

    val homeLiquidState = rememberLiquidState()
    CompositionLocalProvider(LocalLiquidState provides homeLiquidState) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true }
            .background(palette.homeScrim)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .liquefiable(homeLiquidState)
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
                    val backBoost = if (reducedMotion) 0f else maxOf(finderBackProgress, searchBackProgress).coerceIn(0f, 1f)
                    val s = homeScale + ((1f - homeScale) * backBoost * 0.65f)
                    alpha = homeVisibilityAlpha + ((1f - homeVisibilityAlpha) * backBoost * 0.65f)
                    scaleX = s
                    scaleY = s
                    translationY = homeShiftYPx * (1f - backBoost * 0.65f)
                    rotationX = homeTiltXDeg * (1f - backBoost * 0.65f)
                    cameraDistance = 16f
                    transformOrigin = TransformOrigin(0.5f, 0.72f)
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
                uiState = uiState, iconCache = iconCache,
                onAppClick = viewModel::onAppClick, onAppLongClick = viewModel::onAppLongClick,
                onOpenDockFolder = viewModel::onOpenDockFolder, onCloseDockFolder = viewModel::onCloseDockFolder,
                onFolderLongClick = viewModel::onOpenFolderActions, onOpenSearch = viewModel::openSearch,
                onOpenSettings = { dispatchDoubleTap(uiState.prefs.homeDoubleTapAction, viewModel) },
                onSwipeDown = { dispatchSwipeDown(uiState.prefs.homeSwipeDownAction, viewModel) },
                onDateClick = viewModel::onDateClick, onAirBridgeClick = viewModel::onAirBridgeClick,
                onMediaPlayPause = viewModel::onMediaPlayPause, onMediaNext = viewModel::onMediaNext,
                onMediaAppClick = viewModel::onOpenActiveMediaApp,
                onTorchPillClick = viewModel::onTorchPillClick, onDefaultHomeClick = viewModel::onDefaultHomeClick,
                onDismissDefaultHomeHint = viewModel::onDismissDefaultHomeHint,
                onOpenFinder = { viewModel.openFinder() },
                onDockCurveChange = { v -> viewModel.onUpdatePrefs { it.copy(dockCurveStrength = v.coerceIn(-1f, 1f)) } }
            )
        }

        // Backdrop scrim for Finder & Spotlight
        AnimatedVisibility(
            visible = isFloatingCoverOpen,
            enter = fadeIn(
                tween(if (reducedMotion) MotionTokens.REDUCED_FADE_MS else MotionTokens.scaledMs(MotionTokens.SCRIM_ENTER_MS, animSpeed))
            ),
            exit = fadeOut(
                tween(if (reducedMotion) MotionTokens.REDUCED_FADE_MS else MotionTokens.scaledMs(MotionTokens.SPOTLIGHT_EXIT_MS, animSpeed))
            )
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

        // Floating Finder Window (morphs out of Finder Dock icon origin)
        AnimatedVisibility(
            visible = isFinderOpen,
            enter = formationOverlayEnter(TransformOrigin(0.20f, 0.90f), reducedMotion, animSpeed),
            exit = formationOverlayExit(TransformOrigin(0.20f, 0.90f), reducedMotion, animSpeed)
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
                    val s = 1f - 0.08f * finderBackProgress
                    scaleX = s
                    scaleY = s
                    if (!reducedMotion) {
                        rotationX = -2.6f * finderBackProgress
                        cameraDistance = 16f
                    }
                    alpha = 1f - 0.35f * finderBackProgress
                }
            )
        }

        // Floating Spotlight Window (assembles upward from Dock / Search gesture origin)
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = formationOverlayEnter(TransformOrigin(0.50f, 0.88f), reducedMotion, animSpeed),
            exit = formationOverlayExit(TransformOrigin(0.50f, 0.88f), reducedMotion, animSpeed)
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
                onOpenSettings = { viewModel.onOpenSettings() },
                onClose = viewModel::closeSearch,
                onLaunchPinnedShortcut = viewModel::onLaunchPinnedShortcut,
                onRemovePinnedShortcut = viewModel::onRemovePinnedShortcut,
                modifier = Modifier.graphicsLayer {
                    val s = 1f - 0.08f * searchBackProgress
                    scaleX = s
                    scaleY = s
                    if (!reducedMotion) {
                        rotationX = -2.6f * searchBackProgress
                        cameraDistance = 16f
                    }
                    alpha = 1f - 0.35f * searchBackProgress
                }
            )
        }

        // Floating Initial Setup Guide (also replayable from Settings -> Gestures & System)
        AnimatedVisibility(
            visible = isSetupOpen,
            enter = formationOverlayEnter(TransformOrigin.Center, reducedMotion, animSpeed),
            exit = formationOverlayExit(TransformOrigin.Center, reducedMotion, animSpeed)
        ) {
            SetupScreen(
                prefs = uiState.prefs,
                systemSnapshot = uiState.systemSnapshot,
                onUpdatePrefs = viewModel::onUpdatePrefs,
                onRequestDefaultHome = onLaunchHomeRole,
                onRequestAllFilesAccess = onRequestAllFilesAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onFinish = viewModel::onCompleteSetup
            )
        }
    }
    }

    KansoOverlayModals(
        overlay = uiState.overlay, uiState = uiState, iconCache = iconCache, viewModel = viewModel,
        onLaunchHomeRole = onLaunchHomeRole, onRequestAllFilesAccess = onRequestAllFilesAccess,
        onRequestUsageAccess = onRequestUsageAccess
    )
}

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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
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
        uiState.overlay is LauncherOverlay.FileActions
    val isSearchOpen = uiState.overlay == LauncherOverlay.Search ||
        (uiState.overlay as? LauncherOverlay.AppActions)?.fromSearch == true
    val isSetupOpen = uiState.overlay == LauncherOverlay.Setup
    val isModalOpen = isFinderOpen || isSearchOpen || isSetupOpen ||
        uiState.overlay is LauncherOverlay.Settings ||
        uiState.overlay is LauncherOverlay.DockManager ||
        uiState.overlay is LauncherOverlay.FolderActions ||
        uiState.overlay is LauncherOverlay.AppActions

    var previousOverlay by remember { mutableStateOf(uiState.overlay) }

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
            uiState.overlay is LauncherOverlay.FileActions
    ) {
        viewModel.onDismissOverlay()
    }

    val isFloatingCoverOpen = isFinderOpen || isSearchOpen || isSetupOpen
    val amoledActive = uiState.prefs.amoledPureBlack || uiState.prefs.glassTheme == GlassThemeMode.AMOLED
    val shouldBlurHome = isModalOpen &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        uiState.prefs.glassBlurEnabled &&
        !amoledActive

    val homeVisibilityAlpha by animateFloatAsState(
        targetValue = when {
            isFloatingCoverOpen -> 0.88f
            isModalOpen -> 0.72f
            else -> 1f
        },
        animationSpec = tween(if (reducedMotion) MotionTokens.REDUCED_FADE_MS else 160),
        label = "homeVisibilityAlpha"
    )
    val homeScale by animateFloatAsState(
        targetValue = if (isModalOpen && !reducedMotion) 0.96f else 1f,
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
                onOpenDockFolder = viewModel::onOpenDockFolder,
                onCloseDockFolder = viewModel::onCloseDockFolder,
                onFolderLongClick = viewModel::onOpenFolderActions,
                onOpenSearch = viewModel::openSearch,
                onOpenSettings = viewModel::onOpenSettings,
                onSwipeDown = { viewModel.openSearch(openKeyboard = true) },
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
                onRequestUsageAccess = onRequestUsageAccess,
                onFinish = viewModel::onCompleteSetup
            )
        }
    }

    KansoOverlayModals(
        overlay = uiState.overlay,
        uiState = uiState,
        iconCache = iconCache,
        viewModel = viewModel,
        onLaunchHomeRole = onLaunchHomeRole,
        onRequestAllFilesAccess = onRequestAllFilesAccess,
        onRequestUsageAccess = onRequestUsageAccess
    )
}

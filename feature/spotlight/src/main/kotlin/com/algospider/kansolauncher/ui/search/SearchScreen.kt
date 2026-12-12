package com.algospider.kansolauncher.ui.search

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    uiState: LauncherUiState,
    iconCache: AppIconResolver,
    onQueryChange: (String) -> Unit,
    onMoveSelection: (Int) -> Unit,
    onLaunchApp: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onCommandClick: (QuickCommandId) -> Unit,
    onCopyEvalResult: () -> Unit,
    onWebSearchClick: () -> Unit,
    onSubmitSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onLaunchPinnedShortcut: (PinnedShortcut, LaunchBounds?) -> Unit = { _, _ -> },
    onRemovePinnedShortcut: (String) -> Unit = {}
) {
    val gridState = rememberLazyGridState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalKansoHaptics.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val dismissDragY = remember { Animatable(0f) }
    var syncDragY by remember { mutableFloatStateOf(0f) }
    var isDraggingDismiss by remember { mutableStateOf(false) }
    var dragResetJob by remember { mutableStateOf<Job?>(null) }
    val dismissThresholdPx = remember(density) { with(density) { 80.dp.toPx() } }
    val maxDismissDragPx = remember(density) { with(density) { 170.dp.toPx() } }
    var startedAtTopForGesture by remember { mutableStateOf(false) }
    var crossedDismissHaptic by remember { mutableStateOf(false) }
    var closingFromPull by remember { mutableStateOf(false) }

    fun applyDismissPullDelta(deltaY: Float): Float {
        if (closingFromPull) return 0f
        dragResetJob?.cancel()
        val prev = if (isDraggingDismiss) syncDragY else dismissDragY.value
        val next = (prev + deltaY).coerceIn(0f, maxDismissDragPx)
        isDraggingDismiss = true
        syncDragY = next
        if (!crossedDismissHaptic && next >= dismissThresholdPx) {
            crossedDismissHaptic = true
            haptics.threshold()
        } else if (crossedDismissHaptic && next < dismissThresholdPx * 0.72f) {
            crossedDismissHaptic = false
        }
        return next - prev
    }

    fun finishDismissDrag(velocityY: Float = 0f) {
        val current = if (isDraggingDismiss) syncDragY else dismissDragY.value
        if (closingFromPull || current <= 0.5f) {
            isDraggingDismiss = false
            syncDragY = 0f
            return
        }
        val shouldClose = current >= dismissThresholdPx ||
            (startedAtTopForGesture && current > 24f && velocityY >= 700f)
        isDraggingDismiss = false
        syncDragY = 0f
        if (shouldClose) {
            closingFromPull = true
            if (!crossedDismissHaptic) haptics.threshold()
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onClose()
        } else {
            crossedDismissHaptic = false
            dragResetJob = scope.launch {
                dismissDragY.snapTo(current)
                dismissDragY.animateTo(
                    0f,
                    spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)
                )
            }
        }
    }

    val spotlightDismissNestedScroll = remember(dismissThresholdPx, maxDismissDragPx, haptics) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val activeDrag = if (isDraggingDismiss) syncDragY else dismissDragY.value
                if (source == NestedScrollSource.UserInput && activeDrag > 0f) {
                    val scaleFactor = 0.78f
                    val applied = applyDismissPullDelta(available.y * scaleFactor)
                    return Offset(0f, applied / scaleFactor)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && startedAtTopForGesture && available.y > 0f) {
                    applyDismissPullDelta(available.y * 0.78f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val activeDrag = if (isDraggingDismiss) syncDragY else dismissDragY.value
                if (activeDrag > 0f) {
                    finishDismissDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(uiState.searchSessionId, uiState.overlay) {
        dragResetJob?.cancel()
        closingFromPull = false
        crossedDismissHaptic = false
        isDraggingDismiss = false
        syncDragY = 0f
        dismissDragY.snapTo(0f)
    }

    var isTextFieldPositioned by remember { mutableStateOf(false) }
    var lastFocusedSessionId by remember { mutableLongStateOf(-1L) }

    val trimmed = uiState.query.trim()
    val isCommandMode = uiState.isCommandMode
    val evalResult = uiState.evalResult
    val matchedCommands = uiState.matchedCommands
    val filteredApps = uiState.filteredApps
    val hasWebFallback = trimmed.isNotEmpty() && !isCommandMode && evalResult == null
    val showSelectionHighlight = trimmed.isNotEmpty() || uiState.hasKeyboardSelection
    val hasAlphaRail = uiState.sectionLetters.isNotEmpty()
    val showQuickRecents = !isCommandMode &&
        evalResult == null &&
        trimmed.isEmpty() &&
        uiState.prefs.sortMode != AppSortMode.RECENT &&
        uiState.recentApps.isNotEmpty()

    BindSpotlightEffects(
        uiState = uiState,
        trimmed = trimmed,
        isCommandMode = isCommandMode,
        hasWebFallback = hasWebFallback,
        showQuickRecents = showQuickRecents,
        gridState = gridState,
        focusRequester = focusRequester,
        focusManager = focusManager,
        keyboard = keyboard,
        isTextFieldPositioned = isTextFieldPositioned,
        lastFocusedSessionId = lastFocusedSessionId,
        onLastFocusedSessionIdChange = { lastFocusedSessionId = it },
        onLaunchApp = onLaunchApp
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboard?.hide()
                    onClose()
                }
            )
    ) {
        val wideLayout = maxWidth >= 600.dp
        val maxWindowHeight = (maxHeight * 0.84f).coerceIn(280.dp, 760.dp)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(
                    horizontal = if (wideLayout) 24.dp else 12.dp,
                    vertical = if (wideLayout) 20.dp else 10.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .testTag("spotlight_window")
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .heightIn(max = maxWindowHeight)
                    .graphicsLayer {
                        val pullY = if (isDraggingDismiss) syncDragY else dismissDragY.value
                        val progress = (pullY / maxDismissDragPx).coerceIn(0f, 1f)
                        translationY = pullY
                        val pullScale = if (reducedMotion) 1f else (1f - 0.04f * progress)
                        scaleX = pullScale
                        scaleY = pullScale
                        alpha = 1f - (0.28f * progress)
                    }
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = MotionTokens.scaledStiffness(340f, animSpeed)
                                )
                            )
                        }
                    )
                    .kansoGlass(role = GlassSurfaceRole.Window)
                    .pointerInput(gridState, dismissThresholdPx, maxDismissDragPx) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            startedAtTopForGesture =
                                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                if (!event.changes.any { it.pressed }) {
                                    val activeDrag = if (isDraggingDismiss) syncDragY else dismissDragY.value
                                    if (activeDrag > 0f && !closingFromPull) {
                                        finishDismissDrag(0f)
                                    }
                                    break
                                }
                            }
                        }
                    }
                    .nestedScroll(spotlightDismissNestedScroll)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { /* absorb clicks inside Spotlight window */ }
                    )
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.Escape -> {
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                onClose()
                                true
                            }
                            Key.DirectionDown -> {
                                onMoveSelection(1)
                                true
                            }
                            Key.DirectionUp -> {
                                onMoveSelection(-1)
                                true
                            }
                            Key.Enter, Key.NumPadEnter -> {
                                onSubmitSearch()
                                true
                            }
                            else -> false
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top non-scrolling chrome supports direct downward pull-to-close from anywhere on header/search bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(dismissThresholdPx, maxDismissDragPx, haptics) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val tracker = VelocityTracker()
                                    tracker.addPosition(down.uptimeMillis, down.position)
                                    val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                        if (over > 0f) {
                                            change.consume()
                                            startedAtTopForGesture = true
                                            applyDismissPullDelta(over * 0.85f)
                                            tracker.addPosition(change.uptimeMillis, change.position)
                                        }
                                    }
                                    if (dragStart != null) {
                                        startedAtTopForGesture = true
                                        val completed = verticalDrag(dragStart.id) { change ->
                                            val dy = change.position.y - change.previousPosition.y
                                            change.consume()
                                            applyDismissPullDelta(dy * 0.85f)
                                            tracker.addPosition(change.uptimeMillis, change.position)
                                        }
                                        val velocityY = if (completed) tracker.calculateVelocity().y else 0f
                                        finishDismissDrag(velocityY)
                                    }
                                }
                            }
                    ) {
                        // Clean macOS Spotlight Window Chrome Header (sort controls grouped in Settings)
                        SpotlightWindowHeader(
                            isCommandMode = isCommandMode,
                            onOpenSettings = {
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                onOpenSettings()
                            },
                            onClose = {
                                focusManager.clearFocus(force = true)
                                keyboard?.hide()
                                onClose()
                            }
                        )

                        // Spotlight Search, Math, Units & >cmd Input Bar
                        SpotlightInputBar(
                            query = uiState.query,
                            focusRequester = focusRequester,
                            onPositioned = {
                                if (!isTextFieldPositioned) {
                                    isTextFieldPositioned = true
                                }
                            },
                            onQueryChange = onQueryChange,
                            onClear = { onQueryChange("") },
                            onEnterCommands = {
                                onQueryChange(">")
                                try {
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                } catch (_: Throwable) {
                                }
                            },
                            onFocusInput = {
                                try {
                                    focusRequester.requestFocus()
                                    keyboard?.show()
                                } catch (_: Throwable) {
                                }
                            },
                            onSubmit = onSubmitSearch
                        )
                    }

                    GlassHairline(color = GlassTokens.DividerHairline)

                    // Unified Results Viewport: Recent + Eval + Commands + Adaptive App Grid + Web Search
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                    ) {
                        val isEverythingEmpty = !isCommandMode &&
                            !showQuickRecents &&
                            uiState.pinnedShortcuts.isEmpty() &&
                            evalResult == null &&
                            matchedCommands.isEmpty() &&
                            filteredApps.isEmpty() &&
                            trimmed.isEmpty()

                        if (isEverythingEmpty) {
                            SpotlightEmptyState(
                                hasQuery = false,
                                onClear = { onQueryChange("") }
                            )
                        } else {
                            SpotlightResultsContent(
                                uiState = uiState,
                                gridState = gridState,
                                iconCache = iconCache,
                                focusManager = focusManager,
                                keyboard = keyboard,
                                onLaunchApp = onLaunchApp,
                                onAppLongClick = onAppLongClick,
                                onCommandClick = onCommandClick,
                                onCopyEvalResult = onCopyEvalResult,
                                onWebSearchClick = onWebSearchClick,
                                onLaunchPinnedShortcut = onLaunchPinnedShortcut,
                                onRemovePinnedShortcut = onRemovePinnedShortcut
                            )
                        }
                    }
                }
            }
        }
    }
}

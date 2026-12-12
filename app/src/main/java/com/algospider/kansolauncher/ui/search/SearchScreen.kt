package com.algospider.kansolauncher.ui.search

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.CommandSpec
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SpotlightEvalResult
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.GridAlphabetScrubRail
import com.algospider.kansolauncher.ui.components.WindowCloseButton
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    uiState: LauncherUiState,
    iconCache: AppIconCache,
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
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalKansoHaptics.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val dismissDragY = remember { Animatable(0f) }
    val dismissThresholdPx = remember(density) { with(density) { 80.dp.toPx() } }
    val maxDismissDragPx = remember(density) { with(density) { 170.dp.toPx() } }
    var startedAtTopForGesture by remember { mutableStateOf(false) }
    var crossedDismissHaptic by remember { mutableStateOf(false) }
    var closingFromPull by remember { mutableStateOf(false) }

    fun applyDismissPullDelta(deltaY: Float) {
        if (closingFromPull) return
        val next = (dismissDragY.value + deltaY).coerceIn(0f, maxDismissDragPx)
        scope.launch { dismissDragY.snapTo(next) }
        if (!crossedDismissHaptic && next >= dismissThresholdPx) {
            crossedDismissHaptic = true
            haptics.threshold()
        } else if (crossedDismissHaptic && next < dismissThresholdPx * 0.72f) {
            crossedDismissHaptic = false
        }
    }

    fun finishDismissDrag(velocityY: Float = 0f) {
        if (closingFromPull || dismissDragY.value <= 0.5f) return
        val shouldClose = dismissDragY.value >= dismissThresholdPx ||
            (startedAtTopForGesture && dismissDragY.value > 24f && velocityY >= 700f)
        if (shouldClose) {
            closingFromPull = true
            if (!crossedDismissHaptic) haptics.threshold()
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onClose()
        } else {
            crossedDismissHaptic = false
            scope.launch {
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
                if (source == NestedScrollSource.UserInput && dismissDragY.value > 0f) {
                    val scaleFactor = 0.78f
                    val next = (dismissDragY.value + available.y * scaleFactor).coerceIn(0f, maxDismissDragPx)
                    val consumedY = (next - dismissDragY.value) / scaleFactor
                    applyDismissPullDelta(available.y * scaleFactor)
                    return Offset(0f, consumedY)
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
                if (dismissDragY.value > 0f) {
                    finishDismissDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(uiState.searchSessionId, uiState.overlay) {
        closingFromPull = false
        crossedDismissHaptic = false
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

    // Auto-open keyboard safely when invoked from Dock Spotlight; allow browse-first on swipe-up
    LaunchedEffect(uiState.searchSessionId, uiState.searchAutoFocus, uiState.prefs.autoOpenKeyboard) {
        if (uiState.searchAutoFocus &&
            uiState.prefs.autoOpenKeyboard &&
            lastFocusedSessionId != uiState.searchSessionId
        ) {
            snapshotFlow { isTextFieldPositioned }.first { it }
            withFrameNanos { }
            try {
                focusRequester.requestFocus()
                keyboard?.show()
                lastFocusedSessionId = uiState.searchSessionId
            } catch (_: Throwable) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            focusManager.clearFocus(force = true)
            keyboard?.hide()
        }
    }

    // Anti-backspace auto-launch guard
    LaunchedEffect(
        uiState.query,
        uiState.prevQueryLength,
        filteredApps,
        evalResult,
        uiState.prefs.autoLaunchSingleMatch
    ) {
        if (uiState.prefs.autoLaunchSingleMatch &&
            uiState.isExpandingQuery &&
            trimmed.length >= 2 &&
            !isCommandMode &&
            evalResult == null &&
            filteredApps.size == 1
        ) {
            delay(180)
            focusManager.clearFocus(force = true)
            keyboard?.hide()
            onLaunchApp(filteredApps.first(), null)
        }
    }

    LaunchedEffect(uiState.prefs.sortMode, trimmed) {
        if (gridState.firstVisibleItemIndex > 0) {
            gridState.scrollToItem(0)
        }
    }

    LaunchedEffect(uiState.selectedResultIndex, showQuickRecents) {
        val quickHeaderCount = if (showQuickRecents) 1 else 0
        val totalCount = quickHeaderCount + uiState.searchHeaderItemCount + filteredApps.size + (if (hasWebFallback) 1 else 0)
        val targetGridIdx = quickHeaderCount + uiState.selectedResultIndex
        if (totalCount > 0 && targetGridIdx in 0 until totalCount) {
            val isVisible = gridState.layoutInfo.visibleItemsInfo.any { it.index == targetGridIdx }
            if (!isVisible) {
                gridState.animateScrollToItem(targetGridIdx)
            }
        }
    }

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
                        val pullY = dismissDragY.value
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
                                spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMedium)
                            )
                        }
                    )
                    .liquidGlass(
                        cornerRadius = 26.dp,
                        fill = palette.panelFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 1.dp,
                        highlightStrength = palette.borderHighlightStrength,
                        innerHighlightAlpha = palette.innerHighlightAlpha
                    )
                    .pointerInput(gridState, dismissThresholdPx, maxDismissDragPx) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            startedAtTopForGesture =
                                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                if (!event.changes.any { it.pressed }) {
                                    if (dismissDragY.value > 0f && !closingFromPull) {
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
                        val quickRecentsHeaderCount = if (showQuickRecents) 1 else 0
                        val evalOffset = if (evalResult != null) 1 else 0
                        val commandsOffset = evalOffset
                        val appsOffset = uiState.searchHeaderItemCount
                        val webFallbackIndex = appsOffset + filteredApps.size
                        val isEverythingEmpty = !isCommandMode &&
                            !showQuickRecents &&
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
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 76.dp),
                                state = gridState,
                                modifier = Modifier
                                    .testTag("spotlight_results")
                                    .fillMaxWidth()
                                    .padding(end = if (hasAlphaRail) 30.dp else 0.dp),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = if (hasAlphaRail) 6.dp else 12.dp,
                                    top = 8.dp,
                                    bottom = 14.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (showQuickRecents) {
                                    item(
                                        key = "quick_recents",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            SpotlightQuickRecentsStrip(
                                                recentApps = uiState.recentApps.take(5),
                                                iconCache = iconCache,
                                                onLaunchApp = { app, bounds ->
                                                    focusManager.clearFocus(force = true)
                                                    keyboard?.hide()
                                                    onLaunchApp(app, bounds)
                                                },
                                                onAppLongClick = onAppLongClick
                                            )
                                            GlassHairline(color = GlassTokens.DividerHairline)
                                        }
                                    }
                                }

                                if (evalResult != null) {
                                    item(
                                        key = "eval_result",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        val isSelected = showSelectionHighlight && uiState.selectedResultIndex == 0
                                        EvalResultCard(
                                            result = evalResult,
                                            selected = isSelected,
                                            showReturnHint = isSelected,
                                            onClick = onCopyEvalResult
                                        )
                                    }
                                }

                                if (matchedCommands.isNotEmpty()) {
                                    itemsIndexed(
                                        items = matchedCommands,
                                        key = { _, cmd -> "cmd_${cmd.id}" },
                                        span = { _, _ -> GridItemSpan(maxLineSpan) }
                                    ) { idx, cmd ->
                                        val isSelected = showSelectionHighlight &&
                                            uiState.selectedResultIndex == (commandsOffset + idx)
                                        CommandRow(
                                            command = cmd,
                                            selected = isSelected,
                                            showReturnHint = isSelected,
                                            onClick = { onCommandClick(cmd.id) }
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = filteredApps,
                                    key = { _, app -> app.key }
                                ) { idx, app ->
                                    val isSelected = showSelectionHighlight &&
                                        uiState.selectedResultIndex == (appsOffset + idx)
                                    SpotlightAppTile(
                                        app = app,
                                        iconCache = iconCache,
                                        selected = isSelected,
                                        onClick = { bounds ->
                                            focusManager.clearFocus(force = true)
                                            keyboard?.hide()
                                            onLaunchApp(app, bounds)
                                        },
                                        onLongClick = { onAppLongClick(app) }
                                    )
                                }

                                if (!isCommandMode &&
                                    evalResult == null &&
                                    matchedCommands.isEmpty() &&
                                    filteredApps.isEmpty() &&
                                    trimmed.isNotEmpty()
                                ) {
                                    item(
                                        key = "empty_query_state",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        Text(
                                            text = "No matching apps",
                                            color = GlassTokens.TextMuted,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                if (isCommandMode && matchedCommands.isEmpty()) {
                                    item(
                                        key = "empty_cmd_state",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        Text(
                                            text = "No matching >command",
                                            color = GlassTokens.TextMuted,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                        )
                                    }
                                }

                                if (hasWebFallback) {
                                    item(
                                        key = "web_fallback",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        val isSelected = showSelectionHighlight &&
                                            uiState.selectedResultIndex == webFallbackIndex
                                        WebSearchRow(
                                            query = trimmed,
                                            selected = isSelected,
                                            showReturnHint = isSelected,
                                            onClick = onWebSearchClick
                                        )
                                    }
                                }
                            }

                            if (hasAlphaRail) {
                                GridAlphabetScrubRail(
                                    letters = uiState.sectionLetters,
                                    apps = filteredApps,
                                    gridState = gridState,
                                    headerItemCount = quickRecentsHeaderCount,
                                    modifier = Modifier.matchParentSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotlightWindowHeader(
    isCommandMode: Boolean,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = GlassTokens.Accent,
                modifier = Modifier
                    .padding(start = 2.dp, end = 6.dp)
                    .size(17.dp)
            )

            Text(
                text = if (isCommandMode) "Commands" else "Spotlight",
                color = if (isCommandMode) GlassTokens.Accent else GlassTokens.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val settingsInteraction = remember { MutableInteractionSource() }
            val settingsScale = rememberPressScale(settingsInteraction)
            Box(
                modifier = Modifier
                    .testTag("spotlight_settings_btn")
                    .size(32.dp)
                    .graphicsLayer {
                        scaleX = settingsScale
                        scaleY = settingsScale
                    }
                    .liquidGlass(
                        cornerRadius = 10.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.8f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                    )
                    .clickable(
                        interactionSource = settingsInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptics.tap()
                            onOpenSettings()
                        }
                    )
                    .semantics { contentDescription = "Kanso Settings" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = GlassTokens.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            WindowCloseButton(
                closeTestTag = "spotlight_close_btn",
                closeDescription = "Close Spotlight",
                onClose = onClose
            )
        }
    }
}

@Composable
private fun SpotlightInputBar(
    query: String,
    focusRequester: FocusRequester,
    onPositioned: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onEnterCommands: () -> Unit,
    onFocusInput: () -> Unit,
    onSubmit: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .padding(bottom = 10.dp)
            .height(44.dp)
            .liquidGlass(
                cornerRadius = 14.dp,
                fill = palette.subtlePillFill,
                rimGlow = palette.rimGlow.copy(alpha = 0.5f),
                borderWidth = 0.85.dp,
                highlightStrength = palette.borderHighlightStrength * 0.85f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.65f
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFocusInput
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = GlassTokens.Accent,
            modifier = Modifier.size(18.dp)
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = "Search apps, math, units, or >cmd",
                    color = GlassTokens.TextMuted,
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                cursorBrush = SolidColor(GlassTokens.Accent),
                textStyle = TextStyle(
                    color = GlassTokens.TextPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Normal
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = { onSubmit() }
                ),
                modifier = Modifier
                    .testTag("spotlight_input")
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onGloballyPositioned { onPositioned() }
            )
        }

        if (query.isNotEmpty()) {
            IconButton(
                onClick = {
                    haptics.tap()
                    onClear()
                },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = GlassTokens.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .testTag("spotlight_cmd_chip")
                    .liquidGlass(
                        cornerRadius = 8.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.7f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.55f
                    )
                    .clickable(role = Role.Button) {
                        haptics.tap()
                        onEnterCommands()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = ">cmd",
                    color = GlassTokens.Accent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightQuickRecentsStrip(
    recentApps: List<AppEntry>,
    iconCache: AppIconCache,
    onLaunchApp: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Recent",
            color = GlassTokens.TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
            softWrap = false
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.Top
        ) {
            recentApps.forEach { app ->
                val interactionSource = remember { MutableInteractionSource() }
                val pressed by interactionSource.collectIsPressedAsState()
                val scale = rememberPressScale(interactionSource)
                var bounds by remember { mutableStateOf<LaunchBounds?>(null) }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (pressed) GlassTokens.AccentSubtle else Color.Transparent)
                        .onGloballyPositioned { coords ->
                            val r = coords.boundsInWindow()
                            bounds = LaunchBounds(
                                r.left.roundToInt(),
                                r.top.roundToInt(),
                                r.right.roundToInt(),
                                r.bottom.roundToInt()
                            )
                        }
                        .combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onLaunchApp(app, bounds) },
                            onLongClick = { onAppLongClick(app) }
                        )
                        .padding(horizontal = 3.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AppIconBadge(
                        app = app,
                        iconCache = iconCache,
                        size = 42.dp,
                        cornerRadius = 11.dp
                    )
                    Text(
                        text = app.label,
                        color = GlassTokens.TextPrimary.copy(alpha = 0.92f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            repeat((5 - recentApps.size).coerceAtLeast(0)) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpotlightAppTile(
    app: AppEntry,
    iconCache: AppIconCache,
    selected: Boolean,
    onClick: (LaunchBounds?) -> Unit,
    onLongClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = rememberPressScale(interactionSource)
    var bounds by remember { mutableStateOf<LaunchBounds?>(null) }

    val tileBg = when {
        pressed -> palette.rimGlow.copy(alpha = 0.18f)
        selected -> palette.rimGlow.copy(alpha = 0.14f)
        else -> Color.Transparent
    }
    val tileBorder = if (selected) palette.rimGlow.copy(alpha = 0.42f) else Color.Transparent
    val textShadow = rememberGlassTextShadow(0.8f)

    Column(
        modifier = Modifier
            .testTag("spotlight_app_${app.packageName}")
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(tileBg)
            .border(0.85.dp, tileBorder, RoundedCornerShape(14.dp))
            .onGloballyPositioned { coords ->
                val r = coords.boundsInWindow()
                bounds = LaunchBounds(
                    r.left.roundToInt(),
                    r.top.roundToInt(),
                    r.right.roundToInt(),
                    r.bottom.roundToInt()
                )
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(bounds) },
                onLongClick = onLongClick
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppIconBadge(
            app = app,
            iconCache = iconCache,
            size = 48.dp,
            cornerRadius = 12.dp
        )
        Text(
            text = app.label,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.96f),
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                shadow = textShadow
            )
        )
    }
}

@Composable
private fun SpotlightEmptyState(
    hasQuery: Boolean,
    onClear: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (hasQuery) "No matching apps" else "No installed apps found",
            color = GlassTokens.TextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        if (hasQuery) {
            Box(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 0.85.dp,
                        highlightStrength = palette.borderHighlightStrength,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.7f
                    )
                    .clickable(role = Role.Button, onClick = onClear)
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Clear search",
                    color = GlassTokens.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EvalResultCard(
    result: SpotlightEvalResult,
    selected: Boolean,
    showReturnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val selectionBorder = if (selected) GlassTokens.Accent.copy(alpha = 0.65f) else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                cornerRadius = 14.dp,
                fill = palette.elevatedFill,
                rimGlow = if (selected) GlassTokens.Accent else palette.rimGlow,
                borderWidth = 1.dp,
                highlightStrength = palette.borderHighlightStrength,
                innerHighlightAlpha = palette.innerHighlightAlpha
            )
            .border(1.dp, selectionBorder, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = null,
            tint = GlassTokens.Accent,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "= ${result.displayValue}",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = "${result.expressionLabel}  ·  Tap to copy",
                color = GlassTokens.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showReturnHint) {
            ReturnKeycapPill()
        }
    }
}

@Composable
private fun CommandRow(
    command: CommandSpec,
    selected: Boolean,
    showReturnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val icon = remember(command.id) { commandIcon(command.id) }
    val rowBg = if (selected) palette.rimGlow.copy(alpha = 0.16f) else Color.Transparent
    val rowBorder = if (selected) palette.rimGlow.copy(alpha = 0.34f) else Color.Transparent
    val tint = if (command.id == QuickCommandId.KANSO_SETTINGS || command.id == QuickCommandId.FINDER) {
        GlassTokens.Accent
    } else {
        GlassTokens.Live
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(12.dp))
                .background(rowBg)
                .border(0.75.dp, rowBorder, RoundedCornerShape(12.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = command.title,
                    color = tint,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = command.subtitle,
                    color = GlassTokens.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (showReturnHint) {
                ReturnKeycapPill()
            }
        }
        GlassHairline()
    }
}

@Composable
private fun WebSearchRow(
    query: String,
    selected: Boolean,
    showReturnHint: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val selectionBorder = if (selected) GlassTokens.Accent.copy(alpha = 0.65f) else Color.Transparent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                cornerRadius = 14.dp,
                fill = palette.subtlePillFill,
                rimGlow = if (selected) GlassTokens.Accent else palette.rimGlow.copy(alpha = 0.55f),
                borderWidth = 1.dp,
                highlightStrength = palette.borderHighlightStrength,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.85f
            )
            .border(1.dp, selectionBorder, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.ArrowOutward,
            contentDescription = null,
            tint = GlassTokens.Accent,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = "Search web for \"$query\"",
            color = GlassTokens.Accent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (showReturnHint) {
            ReturnKeycapPill()
        }
    }
}

@Composable
private fun ReturnKeycapPill() {
    val palette = LocalAdaptiveGlassPalette.current
    Box(
        modifier = Modifier
            .liquidGlass(
                cornerRadius = 6.dp,
                fill = palette.subtlePillFill,
                rimGlow = palette.rimGlow.copy(alpha = 0.5f),
                borderWidth = 0.75.dp,
                highlightStrength = palette.borderHighlightStrength * 0.75f,
                innerHighlightAlpha = palette.innerHighlightAlpha * 0.5f
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "↵",
            color = GlassTokens.Accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun commandIcon(id: QuickCommandId): ImageVector = when (id) {
    QuickCommandId.KANSO_SETTINGS -> Icons.Rounded.Tune
    QuickCommandId.FINDER -> Icons.Rounded.Folder
    QuickCommandId.DEFAULT_HOME -> Icons.Rounded.Home
    QuickCommandId.LOCK_SCREEN -> Icons.Rounded.Lock
    QuickCommandId.TORCH_TOGGLE -> Icons.Rounded.FlashlightOn
    QuickCommandId.TIMER -> Icons.Rounded.Timer
    QuickCommandId.WIFI -> Icons.Rounded.Wifi
    QuickCommandId.BLUETOOTH -> Icons.Rounded.Bluetooth
    QuickCommandId.VOLUME_PANEL -> Icons.AutoMirrored.Rounded.VolumeUp
    QuickCommandId.DISPLAY -> Icons.Rounded.Brightness6
    QuickCommandId.WALLPAPER -> Icons.Rounded.Wallpaper
    QuickCommandId.BATTERY -> Icons.Rounded.BatteryChargingFull
    QuickCommandId.STORAGE -> Icons.Rounded.Storage
    QuickCommandId.ALARMS -> Icons.Rounded.Alarm
    QuickCommandId.SYSTEM_SETTINGS -> Icons.Rounded.Settings
    QuickCommandId.AIRBRIDGE_SYNC -> Icons.Rounded.Sync
    QuickCommandId.AIRBRIDGE_FILES -> Icons.Rounded.FolderOpen
}

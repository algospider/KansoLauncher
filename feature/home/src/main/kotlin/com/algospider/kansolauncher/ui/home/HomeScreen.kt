package com.algospider.kansolauncher.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.StatusPill
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    iconCache: AppIconResolver,
    onAppClick: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenDockFolder: (String) -> Unit = {},
    onCloseDockFolder: () -> Unit = {},
    onFolderLongClick: (String) -> Unit = {},
    onOpenSearch: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeDown: () -> Unit,
    onDateClick: () -> Unit,
    onAirBridgeClick: () -> Unit,
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onMediaAppClick: () -> Unit = {},
    onTorchPillClick: () -> Unit,
    onDefaultHomeClick: () -> Unit,
    onDismissDefaultHomeHint: () -> Unit,
    onOpenFinder: () -> Unit = {},
    onDockCurveChange: (Float) -> Unit = {}
) {
    val snapshot = uiState.systemSnapshot
    val prefs = uiState.prefs
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalKansoHaptics.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
    val maxPullPx = remember(density) { with(density) { 92.dp.toPx() } }
    val pullOffsetPx = remember { Animatable(0f) }
    var syncDragPullPx by remember { mutableFloatStateOf(0f) }
    var isDraggingPull by remember { mutableStateOf(false) }
    var pullResetJob by remember { mutableStateOf<Job?>(null) }

    val entranceProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion, animSpeed) {
        if (reducedMotion) {
            entranceProgress.snapTo(1f)
        } else if (entranceProgress.value < 1f) {
            entranceProgress.animateTo(1f, MotionTokens.morphExpandSpring(animSpeed))
        }
    }

    val nowMs = snapshot.nowMs.takeIf { it > 0L } ?: System.currentTimeMillis()
    val dayBucket = nowMs / 3_600_000L
    val locale = LocalLocale.current.platformLocale
    val tzId = TimeZone.getDefault().id
    val fullDateText = remember(dayBucket, tzId, locale) {
        SimpleDateFormat("EEE, MMM d", locale).format(Date(nowMs))
    }

    val showAirBridge = snapshot.airBridgeInstalled && prefs.showAirBridgePill
    val showMediaPill = prefs.showHomeMediaPill && snapshot.notificationAccessGranted && snapshot.activeMedia != null
    val showTorchPill = snapshot.torchAvailable && snapshot.isTorchOn
    val showDefaultHomePill = !snapshot.isDefaultHome && !prefs.dismissedDefaultHomeHint

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val screenWidth = maxWidth
        val dockOuterHorizontalPadding = if (screenWidth < 368.dp) 10.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(swipeThresholdPx, maxPullPx, reducedMotion, haptics) {
                    val edgeGuardPx = 16.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Never steal edge drags that belong to OS notification shade or gesture nav bar
                        if (down.position.y < edgeGuardPx || down.position.y > size.height - edgeGuardPx) {
                            return@awaitEachGesture
                        }
                        pullResetJob?.cancel()
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)
                        var totalDy = 0f
                        var crossedThreshold = false
                        val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                            totalDy += over
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            if (!crossedThreshold && abs(totalDy) >= swipeThresholdPx) {
                                crossedThreshold = true
                                haptics.threshold()
                            }
                            if (!reducedMotion) {
                                isDraggingPull = true
                                syncDragPullPx = rubberBandOffset(totalDy, maxPullPx)
                            }
                        }
                        if (dragStart != null) {
                            val completed = verticalDrag(dragStart.id) { change ->
                                totalDy += (change.position.y - change.previousPosition.y)
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                change.consume()
                                if (!crossedThreshold && abs(totalDy) >= swipeThresholdPx) {
                                    crossedThreshold = true
                                    haptics.threshold()
                                } else if (crossedThreshold && abs(totalDy) < swipeThresholdPx * 0.65f) {
                                    crossedThreshold = false
                                }
                                if (!reducedMotion) {
                                    isDraggingPull = true
                                    syncDragPullPx = rubberBandOffset(totalDy, maxPullPx)
                                }
                            }
                            val startFrom = if (isDraggingPull) syncDragPullPx else pullOffsetPx.value
                            isDraggingPull = false
                            syncDragPullPx = 0f
                            val velocityY = if (completed) velocityTracker.calculateVelocity().y else 0f
                            when {
                                completed && (totalDy <= -swipeThresholdPx || (totalDy < -18f && velocityY <= -750f)) -> {
                                    if (!crossedThreshold) haptics.threshold()
                                    pullResetJob = scope.launch { pullOffsetPx.snapTo(0f) }
                                    onOpenSearch(false)
                                }
                                completed && (totalDy >= swipeThresholdPx || (totalDy > 18f && velocityY >= 750f)) -> {
                                    if (!crossedThreshold) haptics.threshold()
                                    pullResetJob = scope.launch {
                                        pullOffsetPx.snapTo(startFrom)
                                        pullOffsetPx.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)
                                        )
                                    }
                                    onSwipeDown()
                                }
                                else -> {
                                    pullResetJob = scope.launch {
                                        pullOffsetPx.snapTo(startFrom)
                                        pullOffsetPx.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                                        )
                                    }
                                }
                            }
                        } else if (isDraggingPull || pullOffsetPx.value != 0f) {
                            val startFrom = if (isDraggingPull) syncDragPullPx else pullOffsetPx.value
                            isDraggingPull = false
                            syncDragPullPx = 0f
                            pullResetJob = scope.launch {
                                pullOffsetPx.snapTo(startFrom)
                                pullOffsetPx.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal corner Liquid Glass utility pills (Date + Media/AirBridge when active)
            if (prefs.showHomeDatePill || showMediaPill || showAirBridge) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, start = 14.dp, end = 14.dp)
                        .graphicsLayer {
                            alpha = entranceProgress.value
                            translationY = (1f - entranceProgress.value) * -10f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    HomeCornerControls(
                        showDatePill = prefs.showHomeDatePill,
                        dateText = fullDateText,
                        activeMedia = if (showMediaPill) snapshot.activeMedia else null,
                        showAirBridge = showAirBridge,
                        airBridgeStatus = snapshot.airBridgeStatus,
                        onDateClick = {
                            haptics.tap()
                            onDateClick()
                        },
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaAppClick = onMediaAppClick,
                        onAirBridgeClick = onAirBridgeClick
                    )
                }
            }

            // Conditional secondary chips (only shown when active)
            if (showTorchPill || showDefaultHomePill) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 14.dp)
                        .graphicsLayer { alpha = entranceProgress.value },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showTorchPill) {
                        StatusPill(
                            text = "Flashlight · On",
                            modifier = Modifier.testTag("home_torch_pill"),
                            dotColor = GlassTokens.Warning,
                            trailing = {
                                Icon(
                                    imageVector = Icons.Rounded.FlashlightOn,
                                    contentDescription = null,
                                    tint = GlassTokens.Warning,
                                    modifier = Modifier.size(13.dp)
                                )
                            },
                            accessibilityLabel = "Flashlight on, tap to turn off",
                            onClick = onTorchPillClick
                        )
                    }

                    if (showDefaultHomePill) {
                        StatusPill(
                            text = "Set Default Home",
                            modifier = Modifier.testTag("home_default_home_pill"),
                            dotColor = GlassTokens.Accent,
                            trailing = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss default home prompt",
                                    tint = GlassTokens.TextSecondary,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clickable(role = Role.Button) {
                                            haptics.tap()
                                            onDismissDefaultHomeHint()
                                        }
                                )
                            },
                            onClick = onDefaultHomeClick
                        )
                    }
                }
            }

            val dockVerticalPos = prefs.dockVerticalPosition.coerceIn(0f, 1f)
            val topSpaceWeight = (1f - dockVerticalPos).coerceIn(0f, 1f)
            val bottomSpaceWeight = dockVerticalPos.coerceIn(0f, 1f)

            // Full-height open wallpaper workspace: Dock can sit anywhere from bottom (0%) to top (100%)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val latestOpenFolder by rememberUpdatedState(uiState.openDockFolder)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_wallpaper_area")
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = {
                                    if (latestOpenFolder != null) {
                                        onCloseDockFolder()
                                    }
                                },
                                onDoubleTap = { onOpenSettings() }
                            )
                        }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (topSpaceWeight > 0.001f) {
                        Spacer(Modifier.weight(topSpaceWeight))
                    }

                    // Floating Horizontal macOS Dock
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = dockOuterHorizontalPadding)
                            .graphicsLayer {
                                val pull = if (isDraggingPull) syncDragPullPx else pullOffsetPx.value
                                val upwardRatio = (-pull / swipeThresholdPx).coerceIn(0f, 1.25f)
                                val entryScale = 0.92f + (0.08f * entranceProgress.value)
                                val gestureScale = if (reducedMotion) 1f else (1f - 0.06f * upwardRatio)
                                val finalScale = entryScale * gestureScale
                                scaleX = finalScale
                                scaleY = finalScale
                                rotationX = if (reducedMotion) 0f else (-4.5f * upwardRatio)
                                cameraDistance = 16f
                                translationY = (1f - entranceProgress.value) * 20f + pull * 0.35f
                                alpha = entranceProgress.value * (1f - 0.16f * upwardRatio)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MacCurvedDock(
                            dockItems = uiState.dockItems,
                            openDockFolder = uiState.openDockFolder,
                            dockUsageWeights = uiState.dockUsageWeights,
                            dockSmartFriction = prefs.dockSmartFriction,
                            curveStrength = prefs.dockCurveStrength,
                            centerZoom = prefs.dockCenterZoom,
                            dockIconScale = prefs.dockIconScale,
                            verticalPosition = dockVerticalPos,
                            showFinder = prefs.showDockFinder,
                            showSpotlight = prefs.showDockSpotlight,
                            showCenterLabel = prefs.showDockCenterLabel,
                            homeResetToken = uiState.homeResetToken,
                            iconCache = iconCache,
                            onAppClick = onAppClick,
                            onAppLongClick = onAppLongClick,
                            onOpenDockFolder = onOpenDockFolder,
                            onCloseDockFolder = onCloseDockFolder,
                            onFolderLongClick = onFolderLongClick,
                            onOpenFinder = onOpenFinder,
                            onOpenSearch = { onOpenSearch(true) },
                            onDockCurveChange = onDockCurveChange
                        )
                    }

                    if (bottomSpaceWeight > 0.001f) {
                        Spacer(Modifier.weight(bottomSpaceWeight))
                    }
                }
            }
        }
    }
}


private fun rubberBandOffset(delta: Float, maxExtent: Float): Float {
    return if (delta < 0f) {
        val absD = abs(delta)
        -((absD * maxExtent) / (maxExtent + 0.55f * absD))
    } else {
        val capDown = maxExtent * 0.35f
        (delta * capDown) / (capDown + 0.55f * delta)
    }
}

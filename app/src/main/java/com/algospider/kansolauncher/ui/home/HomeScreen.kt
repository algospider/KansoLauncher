package com.algospider.kansolauncher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.components.AppIconBadge
import com.algospider.kansolauncher.ui.components.FinderDockIcon
import com.algospider.kansolauncher.ui.components.GlassVerticalHairline
import com.algospider.kansolauncher.ui.components.LiquidGlassDockIcon
import com.algospider.kansolauncher.ui.components.SpotlightDockIcon
import com.algospider.kansolauncher.ui.components.StatusPill
import com.algospider.kansolauncher.ui.components.rememberPressScale
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow
import com.algospider.kansolauncher.ui.theme.specularBorderBrush
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    iconCache: AppIconCache,
    onAppClick: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenSearch: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeDown: () -> Unit,
    onDateClick: () -> Unit,
    onAirBridgeClick: () -> Unit,
    onTorchPillClick: () -> Unit,
    onDefaultHomeClick: () -> Unit,
    onDismissDefaultHomeHint: () -> Unit,
    onOpenFinder: () -> Unit = {},
    onDockCurveChange: (Float) -> Unit = {}
) {
    val snapshot = uiState.systemSnapshot
    val prefs = uiState.prefs
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalKansoHaptics.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val swipeThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
    val maxPullPx = remember(density) { with(density) { 92.dp.toPx() } }
    val pullOffsetPx = remember { Animatable(0f) }

    val entranceProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            entranceProgress.snapTo(1f)
        } else if (entranceProgress.value < 1f) {
            entranceProgress.animateTo(1f, tween(durationMillis = 260))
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
    val showTorchPill = snapshot.torchAvailable && snapshot.isTorchOn
    val showDefaultHomePill = !snapshot.isDefaultHome && !prefs.dismissedDefaultHomeHint

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(swipeThresholdPx, maxPullPx, reducedMotion, haptics) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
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
                            scope.launch { pullOffsetPx.snapTo(rubberBandOffset(totalDy, maxPullPx)) }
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
                                scope.launch { pullOffsetPx.snapTo(rubberBandOffset(totalDy, maxPullPx)) }
                            }
                        }
                        val velocityY = if (completed) velocityTracker.calculateVelocity().y else 0f
                        when {
                            completed && (totalDy <= -swipeThresholdPx || (totalDy < -18f && velocityY <= -750f)) -> {
                                if (!crossedThreshold) haptics.threshold()
                                scope.launch { pullOffsetPx.snapTo(0f) }
                                onOpenSearch(false)
                            }
                            completed && (totalDy >= swipeThresholdPx || (totalDy > 18f && velocityY >= 750f)) -> {
                                if (!crossedThreshold) haptics.threshold()
                                scope.launch {
                                    pullOffsetPx.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium)
                                    )
                                }
                                onSwipeDown()
                            }
                            else -> {
                                scope.launch {
                                    pullOffsetPx.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        }
                    } else if (pullOffsetPx.value != 0f) {
                        scope.launch {
                            pullOffsetPx.animateTo(
                                0f,
                                spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    }
                }
            }
    ) {
        val screenWidth = maxWidth
        val dockOuterHorizontalPadding = if (screenWidth < 368.dp) 10.dp else 14.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal corner Liquid Glass utility pills (Date chip + AirBridge when present; Settings removed per minimalism — double-tap wallpaper or >kanso opens Settings)
            if (prefs.showHomeDatePill || showAirBridge) {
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
                        showAirBridge = showAirBridge,
                        airBridgeStatus = snapshot.airBridgeStatus,
                        onDateClick = {
                            haptics.tap()
                            onDateClick()
                        },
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("home_wallpaper_area")
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = { onOpenSettings() })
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
                                val pull = pullOffsetPx.value
                                val upwardRatio = (-pull / swipeThresholdPx).coerceIn(0f, 1.25f)
                                translationY = (1f - entranceProgress.value) * 18f + pull * 0.35f
                                alpha = entranceProgress.value * (1f - 0.14f * upwardRatio)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        MacCurvedDock(
                            dockApps = uiState.dockApps,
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
                            onOpenFinder = {
                                haptics.tap()
                                onOpenFinder()
                            },
                            onOpenSearch = {
                                haptics.tap()
                                onOpenSearch(true)
                            },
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

@Composable
private fun HomeCornerControls(
    showDatePill: Boolean,
    dateText: String,
    showAirBridge: Boolean,
    airBridgeStatus: AirBridgeStatus,
    onDateClick: () -> Unit,
    onAirBridgeClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val textShadow = rememberGlassTextShadow()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .testTag("home_menu_bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (showDatePill) {
            val dateInteraction = remember { MutableInteractionSource() }
            val dateScale = rememberPressScale(dateInteraction)
            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = dateScale
                        scaleY = dateScale
                    }
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.menuBarFill,
                        rimGlow = palette.rimGlow,
                        borderWidth = 1.dp,
                        highlightStrength = palette.borderHighlightStrength,
                        innerHighlightAlpha = palette.innerHighlightAlpha,
                        clipContent = true
                    )
                    .clickable(
                        interactionSource = dateInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = onDateClick
                    )
                    .testTag("menu_bar_date")
                    .semantics { contentDescription = "Date $dateText, open calendar" }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                KansoGeometricMark(
                    rimGlow = palette.rimGlow,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = dateText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = GlassTokens.TextPrimary.copy(alpha = 0.94f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        shadow = textShadow
                    )
                )
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }

        if (showAirBridge) {
            MenuBarAirBridgePill(
                status = airBridgeStatus,
                onClick = onAirBridgeClick
            )
        }
    }
}

@Composable
private fun KansoGeometricMark(
    rimGlow: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = (size.minDimension * 0.14f).coerceAtLeast(1.8f)
        val inset = stroke / 2f
        val arcSize = size.minDimension - stroke
        drawArc(
            color = GlassTokens.TextPrimary,
            startAngle = -55f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(arcSize, arcSize),
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawCircle(
            color = rimGlow,
            radius = size.minDimension * 0.17f,
            center = center
        )
    }
}

@Composable
private fun MenuBarAirBridgePill(
    status: AirBridgeStatus,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interactionSource)
    val textShadow = rememberGlassTextShadow()

    val (dotColor, statusDesc) = when (status) {
        AirBridgeStatus.LIVE -> GlassTokens.Live to "AirBridge live"
        AirBridgeStatus.PERMISSION_REQUIRED -> GlassTokens.Warning to "AirBridge permission needed"
        AirBridgeStatus.OFF, AirBridgeStatus.UNAVAILABLE -> GlassTokens.TextMuted to "AirBridge off"
    }

    Row(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(
                cornerRadius = 99.dp,
                fill = palette.menuBarFill,
                rimGlow = dotColor,
                borderWidth = 1.dp,
                highlightStrength = palette.borderHighlightStrength,
                innerHighlightAlpha = palette.innerHighlightAlpha,
                clipContent = true
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("menu_bar_airbridge")
            .semantics { contentDescription = statusDesc }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Icon(
            imageVector = Icons.Rounded.Sensors,
            contentDescription = null,
            tint = dotColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "AirBridge",
            maxLines = 1,
            softWrap = false,
            style = TextStyle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.92f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                shadow = textShadow
            )
        )
    }
}

@Composable
private fun MacCurvedDock(
    dockApps: List<AppEntry>,
    curveStrength: Float,
    centerZoom: Float,
    dockIconScale: Float,
    verticalPosition: Float,
    showFinder: Boolean,
    showSpotlight: Boolean,
    showCenterLabel: Boolean,
    homeResetToken: Long,
    iconCache: AppIconCache,
    onAppClick: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenFinder: () -> Unit,
    onOpenSearch: () -> Unit,
    onDockCurveChange: (Float) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalKansoHaptics.current
    val latestCurveStrength by rememberUpdatedState(curveStrength)
    val latestOnDockCurveChange by rememberUpdatedState(onDockCurveChange)
    val density = LocalDensity.current
    val rollerState = rememberLazyListState()
    val snapBehavior = rememberSnapFlingBehavior(
        lazyListState = rollerState,
        snapPosition = SnapPosition.Center
    )
    val targetCenterInViewportState = remember { mutableFloatStateOf(-1f) }

    var isAutoResetting by remember { mutableStateOf(false) }
    var showScrollLabel by remember { mutableStateOf(false) }
    var isCurveDragging by remember { mutableStateOf(false) }
    var dragCurveOverride by remember { mutableStateOf<Float?>(null) }

    val latestDockApps by rememberUpdatedState(dockApps)
    val centeredItemState = remember(rollerState) {
        derivedStateOf {
            val layoutInfo = rollerState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo
            val currentApps = latestDockApps
            if (visible.isEmpty() || currentApps.isEmpty()) {
                null
            } else {
                val targetCenterInViewport = targetCenterInViewportState.floatValue
                val closest = visible.minByOrNull { item ->
                    if (targetCenterInViewport > 0f) {
                        val visualCenter = (item.offset - layoutInfo.viewportStartOffset) + (item.size / 2f)
                        abs(visualCenter - targetCenterInViewport)
                    } else {
                        val viewportMid = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                        abs((item.offset + item.size / 2f) - viewportMid)
                    }
                }
                closest?.let { item ->
                    val app = currentApps.getOrNull(item.index)
                    if (app != null) item.index to app.label else null
                }
            }
        }
    }
    val centeredItemInfo by centeredItemState
    val centeredAppIndex = centeredItemInfo?.first ?: -1
    val centeredAppLabel = centeredItemInfo?.second
    val latestAutoResetting by rememberUpdatedState(isAutoResetting)

    val homeDefaultIndex = remember(dockApps.size) {
        when {
            dockApps.size >= 3 -> 1
            else -> 0
        }
    }

    val dockSeedSignature = remember(dockApps) { dockApps.take(3).joinToString("|") { it.key } }
    var lastAutoCenteredSignature by remember { mutableStateOf("") }
    var hasUserScrolledDock by remember { mutableStateOf(false) }

    // Center initial focus cleanly once pinned defaults finish loading and LazyRow has measured layout
    LaunchedEffect(dockSeedSignature, homeDefaultIndex) {
        if (dockApps.isNotEmpty() && !hasUserScrolledDock && lastAutoCenteredSignature != dockSeedSignature) {
            snapshotFlow { rollerState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
            lastAutoCenteredSignature = dockSeedSignature
            isAutoResetting = true
            try {
                rollerState.scrollToItem(homeDefaultIndex)
            } finally {
                isAutoResetting = false
            }
        }
    }

    // Track manual wheel interaction so async catalog refreshes never steal user's scroll position
    LaunchedEffect(rollerState) {
        snapshotFlow { rollerState.isScrollInProgress to isAutoResetting }
            .distinctUntilChanged()
            .collect { (scrolling, resetting) ->
                if (scrolling && !resetting) {
                    hasUserScrolledDock = true
                }
            }
    }

    // Auto-roll curved dock wheel back to center default app whenever returning to Home
    LaunchedEffect(homeResetToken, dockApps.size, homeDefaultIndex) {
        if (homeResetToken > 0L && dockApps.isNotEmpty() && centeredAppIndex != homeDefaultIndex) {
            hasUserScrolledDock = false
            isAutoResetting = true
            try {
                if (reducedMotion) {
                    rollerState.scrollToItem(homeDefaultIndex)
                } else {
                    rollerState.animateScrollToItem(homeDefaultIndex)
                }
            } finally {
                isAutoResetting = false
            }
        }
    }

    // Wheel detent haptics whenever focused app steps across center during manual drag/fling
    LaunchedEffect(rollerState, haptics) {
        var lastTickIndex = -1
        snapshotFlow { Triple(rollerState.isScrollInProgress, latestAutoResetting, centeredItemState.value?.first ?: -1) }
            .distinctUntilChanged()
            .collect { (scrolling, resetting, idx) ->
                if (scrolling && !resetting && idx >= 0) {
                    if (lastTickIndex != -1 && lastTickIndex != idx) {
                        haptics.wheelTick()
                    }
                    lastTickIndex = idx
                } else if (!scrolling) {
                    lastTickIndex = idx
                }
            }
    }

    // Brief floating focused app name badge while scrolling, cleanly hidden when at rest
    LaunchedEffect(rollerState.isScrollInProgress, isAutoResetting) {
        if (rollerState.isScrollInProgress && !isAutoResetting) {
            showScrollLabel = true
        } else if (showScrollLabel) {
            delay(460)
            showScrollLabel = false
        }
    }

    // Prevent 1-frame snap-back after finger release until persisted preference catches up
    LaunchedEffect(curveStrength, isCurveDragging) {
        if (!isCurveDragging && dragCurveOverride != null) {
            delay(180)
            if (!isCurveDragging) {
                dragCurveOverride = null
            }
        }
    }

    val safeCurve = (dragCurveOverride ?: curveStrength).coerceIn(-1f, 1f)
    val safeZoom = centerZoom.coerceIn(1.0f, 1.65f)
    val safeIconScale = dockIconScale.coerceIn(0.85f, 1.15f)
    val curvePercent = (safeCurve * 100f).roundToInt()
    val curveLabel = if (curvePercent > 0) "+$curvePercent%" else "$curvePercent%"
    val ribbonHeightDp = 76.dp * safeIconScale.coerceAtLeast(0.94f)
    val strokePadDp = 1.5.dp
    val capRadiusDp = ribbonHeightDp / 2f
    val centerSwellDp = 8.dp + (12.dp * ((safeZoom - 1.0f) / 0.65f).coerceIn(0f, 1f))
    val archAmplitudeDp = 76.dp
    val archDeltaDp = archAmplitudeDp * safeCurve
    val aboveEndCenterDp = capRadiusDp + (centerSwellDp + archDeltaDp).coerceAtLeast(0.dp)
    val belowEndCenterDp = capRadiusDp + (centerSwellDp - archDeltaDp).coerceAtLeast(0.dp)
    val dockVisualHeightDp = aboveEndCenterDp + belowEndCenterDp + (strokePadDp * 2f)
    val endTopOffsetDp = strokePadDp + (centerSwellDp + archDeltaDp).coerceAtLeast(0.dp)
    val gapBelowCenterGlassDp = (archDeltaDp - centerSwellDp).coerceAtLeast(0.dp)
    val extraBottomSlotDp = (18.dp - gapBelowCenterGlassDp).coerceIn(0.dp, 18.dp)
    val totalHeightDp = dockVisualHeightDp + extraBottomSlotDp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .height(totalHeightDp),
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_dock")
        ) {
            val anchorSizeDp = (46.dp * safeIconScale).coerceIn(38.dp, 54.dp)
            val outerPadDp = 15.dp
            val hairlinePadDp = 4.dp
            val anchorSlotDp = anchorSizeDp + (hairlinePadDp * 2f) + 1.dp
            val leftChromeDp = outerPadDp + if (showFinder) anchorSlotDp else 0.dp
            val rightChromeDp = outerPadDp + if (showSpotlight) anchorSlotDp else 0.dp
            val fixedEndChromeDp = leftChromeDp + rightChromeDp
            val rollerViewportDp = (maxWidth - fixedEndChromeDp).coerceAtLeast(180.dp)
            val rollerGapDp = 6.dp
            val rollerItemWidthDp = (((rollerViewportDp - (rollerGapDp * 2f)) / 3.15f) * safeIconScale)
                .coerceIn(50.dp, 68.dp)
            val rollerBaseIconDp = (44.dp * safeIconScale)
                .coerceAtMost(rollerItemWidthDp - 14.dp)
                .coerceIn(36.dp, 50.dp)
            val halfDockDp = maxWidth / 2f
            val rollerStartPadDp = (halfDockDp - leftChromeDp - (rollerItemWidthDp / 2f)).coerceAtLeast(4.dp)
            val rollerEndPadDp = (halfDockDp - rightChromeDp - (rollerItemWidthDp / 2f)).coerceAtLeast(4.dp)

            val totalWidthPx = remember(maxWidth, density) { with(density) { maxWidth.toPx() } }
            val archDeltaPx = remember(archDeltaDp, density) { with(density) { archDeltaDp.toPx() } }
            val capRadiusPx = remember(ribbonHeightDp, density) { with(density) { (ribbonHeightDp / 2f).toPx() } }
            val aboveEndCenterPx = remember(aboveEndCenterDp, density) { with(density) { aboveEndCenterDp.toPx() } }
            val centerSwellPx = remember(centerSwellDp, density) { with(density) { centerSwellDp.toPx() } }
            val strokePadPx = remember(strokePadDp, density) { with(density) { strokePadDp.toPx() } }
            val midX = totalWidthPx / 2f
            val xStart = (capRadiusPx + strokePadPx).coerceAtMost(midX * 0.5f)
            val halfSpan = (midX - xStart).coerceAtLeast(1f)
            val lazyRowStartInDockPx = remember(density, leftChromeDp) {
                with(density) { leftChromeDp.toPx() }
            }
            val nextTargetCenterInViewport = midX - lazyRowStartInDockPx
            if (targetCenterInViewportState.floatValue != nextTargetCenterInViewport) {
                targetCenterInViewportState.floatValue = nextTargetCenterInViewport
            }
            val hairlineCenterX = remember(density, outerPadDp, anchorSizeDp, hairlinePadDp) {
                with(density) { (outerPadDp + anchorSizeDp + hairlinePadDp + 0.5.dp).toPx() }
            }
            val hairlineU = ((hairlineCenterX - midX) / halfSpan).coerceIn(-1f, 1f)
            val hairlineLiftPx = archDeltaPx * (1f - hairlineU * hairlineU).coerceIn(0f, 1f)
            val dragRangePx = remember(density) { with(density) { 76.dp.toPx() } }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(dockVisualHeightDp)
            ) {
                // Concentric signed Liquid Glass lens: upward arch (+100%) or downward bowl (-100%)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawBehind {
                            val w = size.width
                            val h = size.height
                            val strokePad = strokePadPx
                            val capR = capRadiusPx.coerceAtMost((h - strokePad * 2f) * 0.45f)
                            val cxStart = (capR + strokePad).coerceAtMost(w * 0.25f)
                            val cxEnd = (w - cxStart).coerceAtLeast(cxStart + 2f)
                            val spanMid = w / 2f
                            val spanHalf = (spanMid - cxStart).coerceAtLeast(1f)
                            val minEndY = capR + strokePad
                            val maxEndY = (h - capR - strokePad).coerceAtLeast(minEndY)
                            val endCenterY = (strokePad + aboveEndCenterPx).coerceIn(minEndY, maxEndY)

                            val availUp = (endCenterY - capR - strokePad).coerceAtLeast(0f)
                            val availDown = (h - capR - strokePad - endCenterY).coerceAtLeast(0f)
                            val effectiveDelta = if (archDeltaPx >= 0f) {
                                archDeltaPx.coerceAtMost(availUp)
                            } else {
                                -((-archDeltaPx).coerceAtMost(availDown))
                            }
                            val maxSwell = minOf(
                                centerSwellPx,
                                (availUp - effectiveDelta).coerceAtLeast(0f),
                                (availDown + effectiveDelta).coerceAtLeast(0f)
                            )

                            val steps = 40
                            val topPts = ArrayList<Offset>(steps + 1)
                            val botPts = ArrayList<Offset>(steps + 1)
                            for (i in 0..steps) {
                                val t = i.toFloat() / steps.toFloat()
                                val x = cxStart + (cxEnd - cxStart) * t
                                val u = ((x - spanMid) / spanHalf).coerceIn(-1f, 1f)
                                val archW = (1f - u * u).coerceIn(0f, 1f)
                                val cy = endCenterY - effectiveDelta * archW
                                val localR = capR + maxSwell * (archW * archW)
                                val dydx = effectiveDelta * (2f * u) / spanHalf
                                val len = hypot(dydx, 1f).coerceAtLeast(1e-4f)
                                val nx = dydx / len
                                val ny = -1f / len
                                topPts.add(Offset(x + localR * nx, cy + localR * ny))
                                botPts.add(Offset(x - localR * nx, cy - localR * ny))
                            }

                            val radToDeg = 180f / PI.toFloat()
                            val rightStartAngle = atan2(topPts.last().y - endCenterY, topPts.last().x - cxEnd) * radToDeg
                            val leftStartAngle = atan2(botPts.first().y - endCenterY, botPts.first().x - cxStart) * radToDeg

                            val dockPath = Path().apply {
                                moveTo(topPts.first().x, topPts.first().y)
                                for (i in 1..steps) {
                                    lineTo(topPts[i].x, topPts[i].y)
                                }
                                arcTo(
                                    rect = Rect(cxEnd - capR, endCenterY - capR, cxEnd + capR, endCenterY + capR),
                                    startAngleDegrees = rightStartAngle,
                                    sweepAngleDegrees = 180f,
                                    forceMoveTo = false
                                )
                                for (i in steps downTo 0) {
                                    lineTo(botPts[i].x, botPts[i].y)
                                }
                                arcTo(
                                    rect = Rect(cxStart - capR, endCenterY - capR, cxStart + capR, endCenterY + capR),
                                    startAngleDegrees = leftStartAngle,
                                    sweepAngleDegrees = 180f,
                                    forceMoveTo = false
                                )
                                close()
                            }

                            val fill = palette.dockFill
                            val bottomFill = fill.copy(alpha = (fill.alpha + 0.06f).coerceAtMost(0.98f))
                            val midFill = lerp(fill, bottomFill, 0.45f)

                            clipPath(dockPath) {
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0f to fill,
                                        0.52f to midFill,
                                        1f to bottomFill
                                    )
                                )
                                val shimmerAlpha = (palette.innerHighlightAlpha * 0.36f * palette.borderHighlightStrength)
                                    .coerceIn(0f, 0.14f)
                                if (shimmerAlpha > 0f) {
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            0f to Color.White.copy(alpha = shimmerAlpha),
                                            0.45f to Color.Transparent,
                                            1f to palette.rimGlow.copy(alpha = shimmerAlpha * 0.65f)
                                        )
                                    )
                                }
                                val topSheenAlpha = (palette.innerHighlightAlpha * palette.borderHighlightStrength)
                                    .coerceIn(0f, 0.28f)
                                if (topSheenAlpha > 0f) {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0f to Color.White.copy(alpha = topSheenAlpha),
                                            0.45f to Color.Transparent
                                        )
                                    )
                                }
                                val apexY = endCenterY - effectiveDelta
                                val focusRadius = capR * 1.15f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.rimGlow.copy(alpha = if (isCurveDragging) 0.24f else 0.12f),
                                            Color.Transparent
                                        ),
                                        center = Offset(spanMid, apexY),
                                        radius = focusRadius
                                    ),
                                    center = Offset(spanMid, apexY),
                                    radius = focusRadius
                                )
                            }

                            val strokePx = with(density) { 1.dp.toPx() }
                            drawPath(
                                path = dockPath,
                                brush = specularBorderBrush(palette.borderHighlightStrength, palette.rimGlow),
                                style = Stroke(width = strokePx)
                            )
                        }
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerPadDp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (showFinder) {
                        Box(
                            modifier = Modifier
                                .padding(top = endTopOffsetDp)
                                .height(ribbonHeightDp),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassDockIcon(
                                contentDescription = "Finder",
                                testTag = "dock_finder",
                                onClick = onOpenFinder,
                                iconSize = anchorSizeDp
                            ) {
                                FinderDockIcon(size = anchorSizeDp, cornerRadius = 13.dp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(top = endTopOffsetDp)
                                .height(ribbonHeightDp)
                                .padding(horizontal = hairlinePadDp)
                                .graphicsLayer { translationY = -hairlineLiftPx },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassVerticalHairline(height = 30.dp)
                        }
                    }

                    // Center Curved Rotary Wheel across All Installed Apps (centered app magnified)
                    if (dockApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .padding(top = endTopOffsetDp)
                                .weight(1f)
                                .height(ribbonHeightDp)
                                .graphicsLayer { translationY = -archDeltaPx },
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassDockIcon(
                                contentDescription = "Browse apps in Spotlight",
                                testTag = "dock_empty_hint",
                                onClick = onOpenSearch,
                                iconSize = anchorSizeDp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(anchorSizeDp)
                                        .liquidGlass(
                                            cornerRadius = 13.dp,
                                            fill = palette.subtlePillFill,
                                            rimGlow = palette.rimGlow,
                                            borderWidth = 1.dp,
                                            highlightStrength = palette.borderHighlightStrength * 0.8f,
                                            innerHighlightAlpha = palette.innerHighlightAlpha,
                                            clipContent = true
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = GlassTokens.TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            state = rollerState,
                            flingBehavior = snapBehavior,
                            modifier = Modifier
                                .weight(1f)
                                .height(dockVisualHeightDp)
                                .testTag("dock_roller")
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    val edgeWidthPx = with(density) { 14.dp.toPx() }
                                    if (size.width > edgeWidthPx * 3f) {
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                0f to Color.Transparent,
                                                (edgeWidthPx / size.width) to Color.Black,
                                                (1f - edgeWidthPx / size.width) to Color.Black,
                                                1f to Color.Transparent
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                                },
                            contentPadding = PaddingValues(start = rollerStartPadDp, end = rollerEndPadDp),
                            horizontalArrangement = Arrangement.spacedBy(rollerGapDp),
                            verticalAlignment = Alignment.Top
                        ) {
                            items(
                                items = dockApps,
                                key = { it.key }
                            ) { app ->
                                CurvedDockRollerItem(
                                    app = app,
                                    rollerState = rollerState,
                                    archDeltaPx = archDeltaPx,
                                    centerZoom = safeZoom,
                                    ribbonHeightDp = ribbonHeightDp,
                                    endTopOffsetDp = endTopOffsetDp,
                                    dockVisualHeightDp = dockVisualHeightDp,
                                    itemWidthDp = rollerItemWidthDp,
                                    baseIconDp = rollerBaseIconDp,
                                    lazyRowStartInDockPx = lazyRowStartInDockPx,
                                    dockMidX = midX,
                                    dockHalfSpan = halfSpan,
                                    iconCache = iconCache,
                                    reducedMotion = reducedMotion,
                                    onAppClick = onAppClick,
                                    onAppLongClick = onAppLongClick
                                )
                            }
                        }
                    }

                    if (showSpotlight) {
                        Box(
                            modifier = Modifier
                                .padding(top = endTopOffsetDp)
                                .height(ribbonHeightDp)
                                .padding(horizontal = hairlinePadDp)
                                .graphicsLayer { translationY = -hairlineLiftPx },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassVerticalHairline(height = 30.dp)
                        }

                        Box(
                            modifier = Modifier
                                .padding(top = endTopOffsetDp)
                                .height(ribbonHeightDp),
                            contentAlignment = Alignment.Center
                        ) {
                            LiquidGlassDockIcon(
                                contentDescription = "Spotlight Search",
                                testTag = "dock_spotlight",
                                onClick = onOpenSearch,
                                iconSize = anchorSizeDp
                            ) {
                                SpotlightDockIcon(size = anchorSizeDp, cornerRadius = 13.dp)
                            }
                        }
                    }
                }
            }

            // Direct thumb-adjustable curve handle (-100% bowl to +100% arch), always clear of icons
            val handleVerticalLift = if (gapBelowCenterGlassDp > 18.dp) {
                (gapBelowCenterGlassDp * 0.40f).coerceIn(6.dp, 22.dp)
            } else {
                4.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .width(116.dp)
                    .height(26.dp)
                    .zIndex(2f)
                    .testTag("dock_curve_handle")
                    .semantics {
                        contentDescription = "Dock curve $curveLabel, drag up or down to adjust"
                    }
                    .pointerInput(dragRangePx, haptics) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var draggingCurve = (dragCurveOverride ?: latestCurveStrength).coerceIn(-1f, 1f)
                            var lastHapticBucket = (draggingCurve * 10f).roundToInt()
                            val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                change.consume()
                                isCurveDragging = true
                                draggingCurve = (draggingCurve - over / dragRangePx).coerceIn(-1f, 1f)
                                dragCurveOverride = draggingCurve
                                haptics.tick()
                            }
                            if (dragStart != null) {
                                var completed = false
                                try {
                                    completed = verticalDrag(dragStart.id) { change ->
                                        val dy = change.position.y - change.previousPosition.y
                                        change.consume()
                                        draggingCurve = (draggingCurve - dy / dragRangePx).coerceIn(-1f, 1f)
                                        dragCurveOverride = draggingCurve
                                        val bucket = (draggingCurve * 10f).roundToInt()
                                        if (bucket != lastHapticBucket) {
                                            lastHapticBucket = bucket
                                            if (bucket == -10 || bucket == 0 || bucket == 10) {
                                                haptics.threshold()
                                            } else {
                                                haptics.tick()
                                            }
                                        }
                                    }
                                    latestOnDockCurveChange(draggingCurve.coerceIn(-1f, 1f))
                                    if (completed) {
                                        haptics.confirm()
                                    }
                                } finally {
                                    isCurveDragging = false
                                }
                            }
                        }
                    }
                    .padding(bottom = handleVerticalLift),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .size(width = if (isCurveDragging) 38.dp else 32.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurveDragging) {
                                palette.rimGlow.copy(alpha = 0.88f)
                            } else {
                                Color.White.copy(alpha = 0.38f)
                            }
                        )
                )
            }
        }

        // Transient floating readout ONLY while actively adjusting curve height or rolling across apps
        val transientText = when {
            isCurveDragging -> "Curve · $curveLabel"
            showScrollLabel && showCenterLabel && !centeredAppLabel.isNullOrBlank() -> centeredAppLabel
            else -> null
        }
        val placeLabelBelow = verticalPosition > 0.78f
        AnimatedVisibility(
            visible = transientText != null,
            enter = fadeIn(tween(if (reducedMotion) 40 else 110)),
            exit = fadeOut(tween(if (reducedMotion) 40 else 180)),
            modifier = Modifier
                .align(if (placeLabelBelow) Alignment.BottomCenter else Alignment.TopCenter)
                .graphicsLayer {
                    translationY = with(density) { (if (placeLabelBelow) 32.dp else -36.dp).toPx() }
                }
                .zIndex(3f)
        ) {
            if (transientText != null) {
                val textShadow = rememberGlassTextShadow()
                Box(
                    modifier = Modifier
                        .liquidGlass(
                            cornerRadius = 99.dp,
                            fill = palette.elevatedFill,
                            rimGlow = palette.rimGlow,
                            borderWidth = 0.85.dp,
                            highlightStrength = palette.borderHighlightStrength,
                            innerHighlightAlpha = palette.innerHighlightAlpha
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = transientText,
                        maxLines = 1,
                        softWrap = false,
                        style = TextStyle(
                            color = GlassTokens.TextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                            shadow = textShadow
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CurvedDockRollerItem(
    app: AppEntry,
    rollerState: androidx.compose.foundation.lazy.LazyListState,
    archDeltaPx: Float,
    centerZoom: Float,
    ribbonHeightDp: androidx.compose.ui.unit.Dp,
    endTopOffsetDp: androidx.compose.ui.unit.Dp,
    dockVisualHeightDp: androidx.compose.ui.unit.Dp,
    itemWidthDp: androidx.compose.ui.unit.Dp,
    baseIconDp: androidx.compose.ui.unit.Dp,
    lazyRowStartInDockPx: Float,
    dockMidX: Float,
    dockHalfSpan: Float,
    iconCache: AppIconCache,
    reducedMotion: Boolean,
    onAppClick: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale = rememberPressScale(interactionSource)
    var bounds by remember { mutableStateOf<LaunchBounds?>(null) }

    val curveProgress by remember(app.key, rollerState, dockMidX, dockHalfSpan, lazyRowStartInDockPx) {
        derivedStateOf {
            val layoutInfo = rollerState.layoutInfo
            val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == app.key }
            if (itemInfo == null) {
                0f
            } else {
                val visualXInLazyRow = itemInfo.offset - layoutInfo.viewportStartOffset
                val itemCenterInDock = lazyRowStartInDockPx + visualXInLazyRow + (itemInfo.size / 2f)
                val u = ((itemCenterInDock - dockMidX) / dockHalfSpan).coerceIn(-1f, 1f)
                (1f - u * u).coerceIn(0f, 1f)
            }
        }
    }

    Box(
        modifier = Modifier
            .width(itemWidthDp)
            .height(dockVisualHeightDp)
            .zIndex(curveProgress),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .padding(top = endTopOffsetDp)
                .fillMaxWidth()
                .height(ribbonHeightDp)
                .graphicsLayer {
                    val p2 = curveProgress * curveProgress
                    val waveZoom = p2 * p2 * curveProgress
                    val curveScale = if (reducedMotion) {
                        1f
                    } else {
                        0.92f + ((centerZoom - 0.92f).coerceAtLeast(0f) * waveZoom)
                    }
                    val totalScale = curveScale * (if (pressed && !reducedMotion) 1.07f else pressScale)
                    scaleX = totalScale
                    scaleY = totalScale
                    translationY = if (reducedMotion) {
                        0f
                    } else {
                        -(archDeltaPx * curveProgress) - (if (pressed) 4f else 0f)
                    }
                    transformOrigin = TransformOrigin.Center
                }
                .onGloballyPositioned { coords ->
                    val r = coords.boundsInWindow()
                    bounds = LaunchBounds(
                        r.left.roundToInt(),
                        r.top.roundToInt(),
                        r.right.roundToInt(),
                        r.bottom.roundToInt()
                    )
                }
                .drawBehind {
                    if (pressed) {
                        val haloRadius = size.minDimension * 0.62f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    palette.rimGlow.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = haloRadius
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = haloRadius
                        )
                    }
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onAppClick(app, bounds) },
                    onLongClick = { onAppLongClick(app) }
                )
                .semantics { contentDescription = app.label }
                .testTag("dock_app_${app.packageName}"),
            contentAlignment = Alignment.Center
        ) {
            AppIconBadge(
                app = app,
                iconCache = iconCache,
                size = baseIconDp,
                cornerRadius = 13.dp
            )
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

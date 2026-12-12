package com.algospider.kansolauncher.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.formationDockFolderTransform
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MacCurvedDock(
    dockItems: List<DockItem>,
    openDockFolder: DockItem.Folder?,
    dockUsageWeights: Map<String, Float>,
    dockSmartFriction: Boolean,
    curveStrength: Float,
    centerZoom: Float,
    dockIconScale: Float,
    verticalPosition: Float,
    showFinder: Boolean,
    showSpotlight: Boolean,
    showCenterLabel: Boolean,
    homeResetToken: Long,
    iconCache: AppIconResolver,
    onAppClick: (AppEntry, LaunchBounds?) -> Unit,
    onAppLongClick: (AppEntry) -> Unit,
    onOpenDockFolder: (String) -> Unit,
    onCloseDockFolder: () -> Unit,
    onFolderLongClick: (String) -> Unit,
    onOpenFinder: () -> Unit,
    onOpenSearch: () -> Unit,
    onDockCurveChange: (Float) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val haptics = LocalKansoHaptics.current
    val latestCurveStrength by rememberUpdatedState(curveStrength)
    val latestOnDockCurveChange by rememberUpdatedState(onDockCurveChange)
    val density = LocalDensity.current
    val mainRollerState = rememberLazyListState()
    var activeRollerState by remember { mutableStateOf(mainRollerState) }
    val targetCenterInViewportState = remember { mutableFloatStateOf(-1f) }

    var isAutoResetting by remember { mutableStateOf(false) }
    var showScrollLabel by remember { mutableStateOf(false) }
    var isCurveDragging by remember { mutableStateOf(false) }
    var dragCurveOverride by remember { mutableStateOf<Float?>(null) }

    val activeFolderId = openDockFolder?.folder?.id
    val displayedItems: List<DockItem> = remember(dockItems, openDockFolder) {
        openDockFolder?.apps?.map { DockItem.App(it) } ?: dockItems
    }

    val latestDisplayedItems by rememberUpdatedState(displayedItems)
    val latestDockUsageWeights by rememberUpdatedState(dockUsageWeights)
    val latestSmartFriction by rememberUpdatedState(dockSmartFriction)
    val centeredItemState = remember(activeRollerState) {
        derivedStateOf {
            val layoutInfo = activeRollerState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo
            val currentItems = latestDisplayedItems
            if (visible.isEmpty() || currentItems.isEmpty()) {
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
                    val dockItem = currentItems.getOrNull(item.index)
                    if (dockItem != null) {
                        val displayLabel = when (dockItem) {
                            is DockItem.App -> dockItem.app.label
                            is DockItem.Folder -> "${dockItem.folder.name} · ${dockItem.apps.size}"
                        }
                        item.index to displayLabel
                    } else {
                        null
                    }
                }
            }
        }
    }
    val centeredItemInfo by centeredItemState
    val centeredAppIndex = centeredItemInfo?.first ?: -1
    val centeredAppLabel = centeredItemInfo?.second
    val latestCenteredIndex by rememberUpdatedState(centeredAppIndex)
    val latestAutoResetting by rememberUpdatedState(isAutoResetting)

    val homeDefaultIndex = remember(displayedItems.size) {
        if (displayedItems.size >= 3) 1 else 0
    }

    val dockSeedSignature = remember(dockItems) { dockItems.take(3).joinToString("|") { it.key } }
    var lastAutoCenteredSignature by remember { mutableStateOf("") }
    var hasUserScrolledDock by remember { mutableStateOf(false) }

    var lastActiveFolderId by remember { mutableStateOf<String?>(null) }
    BindCurvedDockEffects(
        rollerState = activeRollerState,
        displayedItems = displayedItems,
        activeFolderId = activeFolderId,
        dockSeedSignature = dockSeedSignature,
        homeDefaultIndex = homeDefaultIndex,
        homeResetToken = homeResetToken,
        centeredAppIndex = centeredAppIndex,
        centeredItemState = centeredItemState,
        dockUsageWeights = dockUsageWeights,
        dockSmartFriction = dockSmartFriction,
        reducedMotion = reducedMotion,
        isAutoResetting = isAutoResetting,
        hasUserScrolledDock = hasUserScrolledDock,
        lastActiveFolderId = lastActiveFolderId,
        lastAutoCenteredSignature = lastAutoCenteredSignature,
        showScrollLabel = showScrollLabel,
        onAutoResettingChange = { isAutoResetting = it },
        onHasUserScrolledChange = { hasUserScrolledDock = it },
        onLastActiveFolderIdChange = { lastActiveFolderId = it },
        onLastAutoCenteredSignatureChange = { lastAutoCenteredSignature = it },
        onShowScrollLabelChange = { showScrollLabel = it }
    )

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
                CurvedDockGlassSurface(
                    strokePadPx = strokePadPx,
                    capRadiusPx = capRadiusPx,
                    aboveEndCenterPx = aboveEndCenterPx,
                    centerSwellPx = centerSwellPx,
                    archDeltaPx = archDeltaPx,
                    isCurveDragging = isCurveDragging,
                    palette = palette,
                    density = density,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = outerPadDp),
                    verticalAlignment = Alignment.Top
                ) {
                    if (showFinder) {
                        DockFinderAnchorGroup(
                            endTopOffsetDp = endTopOffsetDp,
                            ribbonHeightDp = ribbonHeightDp,
                            anchorSizeDp = anchorSizeDp,
                            hairlinePadDp = hairlinePadDp,
                            hairlineLiftPx = hairlineLiftPx,
                            dimmed = activeFolderId != null,
                            onOpenFinder = onOpenFinder
                        )
                    }
                    AnimatedContent(
                        targetState = activeFolderId,
                        transitionSpec = {
                            formationDockFolderTransform(
                                opening = targetState != null,
                                reducedMotion = reducedMotion,
                                speed = animSpeed
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(dockVisualHeightDp),
                        contentAlignment = Alignment.Center,
                        label = "dockFolderFormation"
                    ) { slotFolderId ->
                        val slotItems: List<DockItem> = remember(slotFolderId, dockItems, openDockFolder) {
                            if (slotFolderId == null) {
                                dockItems
                            } else if (openDockFolder?.folder?.id == slotFolderId) {
                                openDockFolder.apps.map { DockItem.App(it) }
                            } else {
                                dockItems.filterIsInstance<DockItem.Folder>()
                                    .firstOrNull { it.folder.id == slotFolderId }
                                    ?.apps
                                    ?.map { DockItem.App(it) }
                                    ?: emptyList()
                            }
                        }
                        val slotDefaultIndex = if (slotItems.size >= 3) 1 else 0
                        val slotState = if (slotFolderId == null) {
                            mainRollerState
                        } else {
                            remember(slotFolderId) {
                                LazyListState(firstVisibleItemIndex = slotDefaultIndex)
                            }
                        }
                        if (slotFolderId == activeFolderId && activeRollerState !== slotState) {
                            SideEffect { activeRollerState = slotState }
                        }
                        val slotSnapBehavior = rememberSnapFlingBehavior(
                            lazyListState = slotState,
                            snapPosition = SnapPosition.Center
                        )
                        val slotWeightedFlingBehavior = remember(slotSnapBehavior, reducedMotion) {
                            object : FlingBehavior {
                                override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                                    if (!latestSmartFriction || reducedMotion || abs(initialVelocity) <= 220f) {
                                        return with(slotSnapBehavior) { performFling(initialVelocity) }
                                    }
                                    val centeredKey = latestDisplayedItems.getOrNull(latestCenteredIndex)?.key
                                    val weight = (latestDockUsageWeights[centeredKey] ?: 0f).coerceIn(0f, 1f)
                                    val velocityScale = 1.38f - (0.58f * weight)
                                    return with(slotSnapBehavior) { performFling(initialVelocity * velocityScale) }
                                }
                            }
                        }

                        if (slotItems.isEmpty()) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                DockEmptyFallbackSlot(
                                    endTopOffsetDp = endTopOffsetDp,
                                    ribbonHeightDp = ribbonHeightDp,
                                    archDeltaPx = archDeltaPx,
                                    anchorSizeDp = anchorSizeDp,
                                    palette = palette,
                                    onOpenSearch = onOpenSearch
                                )
                            }
                        } else {
                            LazyRow(
                                state = slotState,
                                flingBehavior = slotWeightedFlingBehavior,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(if (slotFolderId == null) "dock_roller" else "dock_folder_roller")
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
                                items(items = slotItems, key = { it.key }) { item ->
                                    CurvedDockRollerItem(
                                        item = item,
                                        rollerState = slotState,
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
                                        modifier = if (reducedMotion) {
                                            Modifier
                                        } else {
                                            Modifier.animateItem(
                                                fadeInSpec = tween(MotionTokens.scaledMs(170, animSpeed)),
                                                placementSpec = MotionTokens.morphIntOffsetSpring(animSpeed),
                                                fadeOutSpec = tween(MotionTokens.scaledMs(130, animSpeed))
                                            )
                                        },
                                        onAppClick = onAppClick,
                                        onAppLongClick = onAppLongClick,
                                        onFolderClick = onOpenDockFolder,
                                        onFolderLongClick = onFolderLongClick
                                    )
                                }
                            }
                        }
                    }

                    if (showSpotlight) {
                        DockSpotlightAnchorGroup(
                            endTopOffsetDp = endTopOffsetDp,
                            ribbonHeightDp = ribbonHeightDp,
                            anchorSizeDp = anchorSizeDp,
                            hairlinePadDp = hairlinePadDp,
                            hairlineLiftPx = hairlineLiftPx,
                            dimmed = activeFolderId != null,
                            onOpenSearch = onOpenSearch
                        )
                    }
                }
            }

            val handleVerticalLift = if (gapBelowCenterGlassDp > 18.dp) {
                (gapBelowCenterGlassDp * 0.40f).coerceIn(6.dp, 22.dp)
            } else {
                4.dp
            }
            DockCurveHandle(
                curveLabel = curveLabel,
                curveStrength = curveStrength,
                dragCurveOverride = dragCurveOverride,
                dragRangePx = dragRangePx,
                isCurveDragging = isCurveDragging,
                handleVerticalLift = handleVerticalLift,
                palette = palette,
                onDragStateChange = { isCurveDragging = it },
                onCurvePreviewChange = { dragCurveOverride = it },
                onCommitCurve = { latestOnDockCurveChange(it) }
            )
        }

        val placeLabelBelow = verticalPosition > 0.78f
        DockTransientLabelPill(
            isCurveDragging = isCurveDragging,
            curveLabel = curveLabel,
            openDockFolder = openDockFolder,
            showScrollLabel = showScrollLabel,
            showCenterLabel = showCenterLabel,
            centeredAppLabel = centeredAppLabel,
            verticalPosition = verticalPosition,
            reducedMotion = reducedMotion,
            palette = palette,
            density = density,
            onCloseDockFolder = onCloseDockFolder,
            onFolderLongClick = onFolderLongClick,
            modifier = Modifier.align(if (placeLabelBelow) Alignment.BottomCenter else Alignment.TopCenter)
        )
    }
}

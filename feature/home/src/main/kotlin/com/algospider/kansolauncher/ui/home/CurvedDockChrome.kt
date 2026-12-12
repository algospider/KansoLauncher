package com.algospider.kansolauncher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.verticalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.ui.components.FinderDockIcon
import com.algospider.kansolauncher.ui.components.GlassVerticalHairline
import com.algospider.kansolauncher.ui.components.LiquidGlassDockIcon
import com.algospider.kansolauncher.ui.components.SpotlightDockIcon
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.rememberGlassTextShadow
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.unit.Density
import com.algospider.kansolauncher.ui.theme.AdaptiveGlassPalette
import androidx.compose.foundation.layout.RowScope

@Composable
internal fun BoxScope.DockCurveHandle(
    curveLabel: String,
    curveStrength: Float,
    dragCurveOverride: Float?,
    dragRangePx: Float,
    isCurveDragging: Boolean,
    handleVerticalLift: Dp,
    palette: AdaptiveGlassPalette,
    onDragStateChange: (Boolean) -> Unit,
    onCurvePreviewChange: (Float?) -> Unit,
    onCommitCurve: (Float) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val latestCurveStrength by rememberUpdatedState(curveStrength)
    Box(
        modifier = Modifier

            .width(116.dp)
            .height(26.dp)
            .zIndex(2f)
            .testTag("dock_curve_handle")
            .semantics {
                contentDescription = "Dock curve $curveLabel, drag up or down to adjust"
            }
            .pointerInput(dragRangePx, haptics, latestCurveStrength) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var draggingCurve = (dragCurveOverride ?: latestCurveStrength).coerceIn(-1f, 1f)
                    var lastHapticBucket = (draggingCurve * 10f).roundToInt()
                    val dragStart = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                        change.consume()
                        onDragStateChange(true)
                        draggingCurve = (draggingCurve - over / dragRangePx).coerceIn(-1f, 1f)
                        onCurvePreviewChange(draggingCurve)
                        haptics.tick()
                    }
                    if (dragStart != null) {
                        var completed = false
                        try {
                            completed = verticalDrag(dragStart.id) { change ->
                                val dy = change.position.y - change.previousPosition.y
                                change.consume()
                                draggingCurve = (draggingCurve - dy / dragRangePx).coerceIn(-1f, 1f)
                                onCurvePreviewChange(draggingCurve)
                                val bucket = (draggingCurve * 10f).roundToInt()
                                if (bucket != lastHapticBucket) {
                                    lastHapticBucket = bucket
                                    when (bucket) {
                                        -10, 10 -> haptics.boundaryThud()
                                        0 -> haptics.mechanicalDetent()
                                        else -> haptics.scrollDetent(strong = false)
                                    }
                                }
                            }
                            onCommitCurve(draggingCurve.coerceIn(-1f, 1f))
                            if (completed) haptics.confirm()
                        } finally {
                            onDragStateChange(false)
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
                    if (isCurveDragging) palette.rimGlow.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.38f)
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DockTransientLabelPill(
    isCurveDragging: Boolean,
    curveLabel: String,
    openDockFolder: DockItem.Folder?,
    showScrollLabel: Boolean,
    showCenterLabel: Boolean,
    centeredAppLabel: String?,
    verticalPosition: Float,
    reducedMotion: Boolean,
    palette: AdaptiveGlassPalette,
    density: Density,
    onCloseDockFolder: () -> Unit,
    onFolderLongClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val transientText = when {
        isCurveDragging -> "Curve · $curveLabel"
        openDockFolder != null -> {
            val focusSuffix = if (showScrollLabel && !centeredAppLabel.isNullOrBlank()) {
                centeredAppLabel
            } else {
                "${openDockFolder.apps.size} ${if (openDockFolder.apps.size == 1) "app" else "apps"}"
            }
            "${openDockFolder.folder.name} · $focusSuffix"
        }
        showScrollLabel && showCenterLabel && !centeredAppLabel.isNullOrBlank() -> centeredAppLabel
        else -> null
    }
    val placeLabelBelow = verticalPosition > 0.78f
    val animSpeed = LocalAnimationSpeed.current
    AnimatedVisibility(
        visible = transientText != null,
        enter = if (reducedMotion) {
            fadeIn(tween(40))
        } else {
            scaleIn(initialScale = 0.82f, animationSpec = MotionTokens.morphExpandSpring(animSpeed)) +
                fadeIn(tween(MotionTokens.scaledMs(130, animSpeed)))
        },
        exit = if (reducedMotion) {
            fadeOut(tween(40))
        } else {
            scaleOut(targetScale = 0.84f, animationSpec = tween(MotionTokens.scaledMs(140, animSpeed))) +
                fadeOut(tween(MotionTokens.scaledMs(140, animSpeed)))
        },
        modifier = modifier
            .graphicsLayer {
                translationY = with(density) { (if (placeLabelBelow) 32.dp else -36.dp).toPx() }
            }
            .zIndex(3f)
    ) {
        if (transientText != null) {
            val textShadow = rememberGlassTextShadow()
            val activeFolderForPill = openDockFolder?.takeIf { !isCurveDragging }
            Row(
                modifier = Modifier
                    .liquidGlass(
                        cornerRadius = 99.dp,
                        fill = palette.elevatedFill,
                        rimGlow = if (activeFolderForPill != null) GlassTokens.Accent.copy(alpha = 0.75f) else palette.rimGlow,
                        borderWidth = 0.85.dp,
                        highlightStrength = palette.borderHighlightStrength,
                        innerHighlightAlpha = palette.innerHighlightAlpha
                    )
                    .then(
                        if (activeFolderForPill != null) {
                            Modifier
                                .combinedClickable(
                                    onClick = onCloseDockFolder,
                                    onLongClick = { onFolderLongClick(activeFolderForPill.folder.id) }
                                )
                                .testTag("dock_folder_back_pill")
                        } else {
                            Modifier
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (activeFolderForPill != null) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Dock",
                        tint = GlassTokens.Accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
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

@Composable
internal fun DockFinderAnchorGroup(
    endTopOffsetDp: Dp,
    ribbonHeightDp: Dp,
    anchorSizeDp: Dp,
    hairlinePadDp: Dp,
    hairlineLiftPx: Float,
    dimmed: Boolean = false,
    onOpenFinder: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scale by animateFloatAsState(
        targetValue = if (dimmed && !reducedMotion) 0.88f else 1f,
        animationSpec = MotionTokens.dockFolderMorphSpring(animSpeed),
        label = "dockFinderScale"
    )
    val anchorAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.56f else 1f,
        animationSpec = tween(if (reducedMotion) 60 else MotionTokens.scaledMs(170, animSpeed)),
        label = "dockFinderAlpha"
    )
    Box(
        modifier = Modifier
            .padding(top = endTopOffsetDp)
            .height(ribbonHeightDp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = anchorAlpha
            },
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

@Composable
internal fun RowScope.DockEmptyFallbackSlot(
    endTopOffsetDp: Dp,
    ribbonHeightDp: Dp,
    archDeltaPx: Float,
    anchorSizeDp: Dp,
    palette: AdaptiveGlassPalette,
    onOpenSearch: () -> Unit
) {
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
}

@Composable
internal fun DockSpotlightAnchorGroup(
    endTopOffsetDp: Dp,
    ribbonHeightDp: Dp,
    anchorSizeDp: Dp,
    hairlinePadDp: Dp,
    hairlineLiftPx: Float,
    dimmed: Boolean = false,
    onOpenSearch: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val scale by animateFloatAsState(
        targetValue = if (dimmed && !reducedMotion) 0.88f else 1f,
        animationSpec = MotionTokens.dockFolderMorphSpring(animSpeed),
        label = "dockSpotlightScale"
    )
    val anchorAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.56f else 1f,
        animationSpec = tween(if (reducedMotion) 60 else MotionTokens.scaledMs(170, animSpeed)),
        label = "dockSpotlightAlpha"
    )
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
            .height(ribbonHeightDp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = anchorAlpha
            },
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

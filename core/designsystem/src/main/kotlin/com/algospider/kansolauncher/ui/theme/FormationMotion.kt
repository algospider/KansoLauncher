package com.algospider.kansolauncher.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged

@Immutable
data class ScrollFormationTransform(
    val scale: Float,
    val alpha: Float,
    val tiltXDeg: Float,
    val pivotY: Float
) {
    companion object {
        val Identity = ScrollFormationTransform(
            scale = 1f,
            alpha = 1f,
            tiltXDeg = 0f,
            pivotY = 0.5f
        )
    }
}

/**
 * Computes edge-entry / exit transformation values for a list or grid item without allocating
 * during draw/graphicsLayer passes. Items inside the main viewport stay 100% sharp (`Identity`);
 * items crossing the outer 15% edges assemble/fold subtly into or out of focus.
 */
fun computeScrollEdgeFormation(
    itemStartPx: Float,
    itemSizePx: Float,
    viewportStartPx: Float,
    viewportEndPx: Float
): ScrollFormationTransform {
    val span = viewportEndPx - viewportStartPx
    if (span <= 1f || itemSizePx <= 1f) return ScrollFormationTransform.Identity
    val edgeZone = (span * 0.15f).coerceIn(28f, 108f)
    val itemCenter = itemStartPx + (itemSizePx * 0.5f)
    val topDepth = ((viewportStartPx + edgeZone - itemCenter) / edgeZone).coerceIn(0f, 1f)
    val botDepth = ((itemCenter - (viewportEndPx - edgeZone)) / edgeZone).coerceIn(0f, 1f)
    if (topDepth <= 0.001f && botDepth <= 0.001f) return ScrollFormationTransform.Identity

    val isTop = topDepth >= botDepth
    val t = if (isTop) topDepth else botDepth
    val smooth = t * t * (3f - 2f * t)
    return ScrollFormationTransform(
        scale = 1f - (0.085f * smooth),
        alpha = 1f - (0.34f * smooth),
        tiltXDeg = if (isTop) 7.5f * smooth else -7.5f * smooth,
        pivotY = if (isTop) 0.92f else 0.08f
    )
}

/**
 * Compositor-only GPU scroll formation for items in a [LazyListState].
 */
fun Modifier.formationLazyItem(
    state: LazyListState,
    key: Any,
    reducedMotion: Boolean
): Modifier = if (reducedMotion) {
    this
} else {
    this.graphicsLayer {
        val info = state.layoutInfo
        val itemInfo = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return@graphicsLayer
        val form = computeScrollEdgeFormation(
            itemStartPx = itemInfo.offset.toFloat(),
            itemSizePx = itemInfo.size.toFloat(),
            viewportStartPx = info.viewportStartOffset.toFloat(),
            viewportEndPx = info.viewportEndOffset.toFloat()
        )
        if (form.scale != 1f || form.tiltXDeg != 0f || form.alpha != 1f) {
            scaleX = form.scale
            scaleY = form.scale
            alpha = form.alpha
            rotationX = form.tiltXDeg
            cameraDistance = 16f
            transformOrigin = TransformOrigin(0.5f, form.pivotY)
        }
    }
}

/**
 * Compositor-only GPU scroll formation for items in a [LazyGridState].
 */
fun Modifier.formationGridItem(
    state: LazyGridState,
    key: Any,
    reducedMotion: Boolean
): Modifier = if (reducedMotion) {
    this
} else {
    this.graphicsLayer {
        val info = state.layoutInfo
        val itemInfo = info.visibleItemsInfo.firstOrNull { it.key == key } ?: return@graphicsLayer
        val form = computeScrollEdgeFormation(
            itemStartPx = itemInfo.offset.y.toFloat(),
            itemSizePx = itemInfo.size.height.toFloat(),
            viewportStartPx = info.viewportStartOffset.toFloat(),
            viewportEndPx = info.viewportEndOffset.toFloat()
        )
        if (form.scale != 1f || form.tiltXDeg != 0f || form.alpha != 1f) {
            scaleX = form.scale
            scaleY = form.scale
            alpha = form.alpha
            rotationX = form.tiltXDeg
            cameraDistance = 16f
            transformOrigin = TransformOrigin(0.5f, form.pivotY)
        }
    }
}

@Composable
fun BindLazyListScrollMotionAndHaptics(
    state: LazyListState,
    enabled: Boolean = true,
    tickOnItems: Boolean = false,
    stepStride: Int = 1
) {
    if (!enabled) return
    val haptics = LocalKansoHaptics.current
    var lastBucket by remember(state) { mutableIntStateOf(-1) }
    var wasScrollableBack by remember(state) { mutableStateOf(false) }
    var wasScrollableForward by remember(state) { mutableStateOf(false) }

    LaunchedEffect(state, haptics, tickOnItems, stepStride) {
        snapshotFlow {
            Triple(
                state.isScrollInProgress,
                state.firstVisibleItemIndex / stepStride.coerceAtLeast(1),
                state.canScrollBackward to state.canScrollForward
            )
        }
            .distinctUntilChanged()
            .collect { (scrolling, bucket, bounds) ->
                val (canBack, canForward) = bounds
                if (scrolling) {
                    if (tickOnItems && lastBucket != -1 && lastBucket != bucket) {
                        haptics.scrollDetent()
                    }
                    if ((wasScrollableBack && !canBack) || (wasScrollableForward && !canForward)) {
                        haptics.boundaryThud()
                    }
                    lastBucket = bucket
                } else {
                    lastBucket = -1
                }
                wasScrollableBack = canBack
                wasScrollableForward = canForward
            }
    }
}

@Composable
fun BindLazyGridScrollMotionAndHaptics(
    state: LazyGridState,
    enabled: Boolean = true,
    tickOnItems: Boolean = false
) {
    if (!enabled) return
    val haptics = LocalKansoHaptics.current
    var lastIndex by remember(state) { mutableIntStateOf(-1) }
    var wasScrollableBack by remember(state) { mutableStateOf(false) }
    var wasScrollableForward by remember(state) { mutableStateOf(false) }

    LaunchedEffect(state, haptics, tickOnItems) {
        snapshotFlow {
            Triple(
                state.isScrollInProgress,
                state.firstVisibleItemIndex,
                state.canScrollBackward to state.canScrollForward
            )
        }
            .distinctUntilChanged()
            .collect { (scrolling, idx, bounds) ->
                val (canBack, canForward) = bounds
                if (scrolling) {
                    if (tickOnItems && lastIndex != -1 && lastIndex != idx) {
                        haptics.scrollDetent()
                    }
                    if ((wasScrollableBack && !canBack) || (wasScrollableForward && !canForward)) {
                        haptics.boundaryThud()
                    }
                    lastIndex = idx
                } else {
                    lastIndex = -1
                }
                wasScrollableBack = canBack
                wasScrollableForward = canForward
            }
    }
}

@Composable
fun BindScrollStateBoundaryHaptics(
    state: ScrollState,
    enabled: Boolean = true,
    tickOnSteps: Boolean = false,
    stepPx: Int = 180
) {
    if (!enabled) return
    val haptics = LocalKansoHaptics.current
    var lastBucket by remember(state) { mutableIntStateOf(-1) }
    var wasScrollableBack by remember(state) { mutableStateOf(false) }
    var wasScrollableForward by remember(state) { mutableStateOf(false) }

    LaunchedEffect(state, haptics, tickOnSteps, stepPx) {
        snapshotFlow {
            Triple(
                state.isScrollInProgress,
                state.value / stepPx.coerceAtLeast(32),
                state.canScrollBackward to state.canScrollForward
            )
        }
            .distinctUntilChanged()
            .collect { (scrolling, bucket, bounds) ->
                val (canBack, canForward) = bounds
                if (scrolling) {
                    if (tickOnSteps && lastBucket != -1 && lastBucket != bucket) {
                        haptics.scrollDetent()
                    }
                    if ((wasScrollableBack && !canBack) || (wasScrollableForward && !canForward)) {
                        haptics.boundaryThud()
                    }
                    lastBucket = bucket
                } else {
                    lastBucket = -1
                }
                wasScrollableBack = canBack
                wasScrollableForward = canForward
            }
    }
}

fun formationOverlayEnter(
    origin: TransformOrigin,
    reducedMotion: Boolean,
    speed: Float = MotionTokens.DEFAULT_ANIMATION_SPEED
): EnterTransition = if (reducedMotion) {
    fadeIn(tween(MotionTokens.REDUCED_FADE_MS))
} else {
    scaleIn(
        initialScale = 0.64f,
        transformOrigin = origin,
        animationSpec = MotionTokens.morphExpandSpring(speed)
    ) + slideInVertically(
        animationSpec = MotionTokens.morphIntOffsetSpring(speed)
    ) { (it * 0.09f).roundToInt() } + fadeIn(
        tween(MotionTokens.scaledMs(175, speed), easing = FastOutSlowInEasing)
    )
}

fun formationOverlayExit(
    origin: TransformOrigin,
    reducedMotion: Boolean,
    speed: Float = MotionTokens.DEFAULT_ANIMATION_SPEED
): ExitTransition = if (reducedMotion) {
    fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
} else {
    val exitMs = MotionTokens.scaledMs(MotionTokens.MORPH_EXIT_MS, speed)
    scaleOut(
        targetScale = 0.68f,
        transformOrigin = origin,
        animationSpec = tween(exitMs, easing = FastOutLinearInEasing)
    ) + slideOutVertically(
        animationSpec = tween(exitMs, easing = FastOutLinearInEasing)
    ) { (it * 0.06f).roundToInt() } + fadeOut(tween(MotionTokens.scaledMs(135, speed)))
}

fun formationDirectionalMorph(
    forward: Boolean,
    reducedMotion: Boolean,
    slideFraction: Float = 0.14f,
    speed: Float = MotionTokens.DEFAULT_ANIMATION_SPEED
): ContentTransform = if (reducedMotion) {
    fadeIn(tween(MotionTokens.REDUCED_FADE_MS)) togetherWith fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
} else {
    val dir = if (forward) 1 else -1
    val exitMs = MotionTokens.scaledMs(155, speed)
    val enter = scaleIn(
        initialScale = 0.89f,
        transformOrigin = TransformOrigin(if (forward) 0.78f else 0.22f, 0.5f),
        animationSpec = MotionTokens.morphExpandSpring(speed)
    ) + slideInHorizontally(
        animationSpec = MotionTokens.morphIntOffsetSpring(speed)
    ) { dir * (it * slideFraction).roundToInt() } + fadeIn(tween(MotionTokens.scaledMs(195, speed)))
    val exit = scaleOut(
        targetScale = 0.88f,
        transformOrigin = TransformOrigin(if (forward) 0.22f else 0.78f, 0.5f),
        animationSpec = tween(exitMs, easing = FastOutLinearInEasing)
    ) + slideOutHorizontally(
        animationSpec = tween(exitMs, easing = FastOutLinearInEasing)
    ) { -dir * (it * slideFraction).roundToInt() } + fadeOut(tween(MotionTokens.scaledMs(130, speed)))
    ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = 1f,
        sizeTransform = SizeTransform(clip = false)
    )
}

fun formationDockFolderTransform(
    opening: Boolean,
    reducedMotion: Boolean,
    speed: Float = MotionTokens.DEFAULT_ANIMATION_SPEED
): ContentTransform = if (reducedMotion) {
    fadeIn(tween(MotionTokens.REDUCED_FADE_MS)) togetherWith fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
} else {
    val exitMs = MotionTokens.scaledMs(155, speed)
    val enter = scaleIn(
        initialScale = if (opening) 0.54f else 0.62f,
        transformOrigin = TransformOrigin.Center,
        animationSpec = MotionTokens.dockFolderMorphSpring(speed)
    ) + fadeIn(tween(MotionTokens.scaledMs(200, speed), easing = FastOutSlowInEasing))
    val exit = scaleOut(
        targetScale = if (opening) 0.56f else 0.54f,
        transformOrigin = TransformOrigin.Center,
        animationSpec = tween(exitMs, easing = FastOutLinearInEasing)
    ) + fadeOut(tween(MotionTokens.scaledMs(130, speed)))
    ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = if (opening) 1f else 0f,
        sizeTransform = SizeTransform(clip = false)
    )
}

fun formationModeSwap(
    reducedMotion: Boolean,
    speed: Float = MotionTokens.DEFAULT_ANIMATION_SPEED
): ContentTransform = if (reducedMotion) {
    fadeIn(tween(MotionTokens.REDUCED_FADE_MS)) togetherWith fadeOut(tween(MotionTokens.REDUCED_FADE_MS))
} else {
    val exitMs = MotionTokens.scaledMs(140, speed)
    val enter = scaleIn(
        initialScale = 0.87f,
        transformOrigin = TransformOrigin.Center,
        animationSpec = MotionTokens.morphExpandSpring(speed)
    ) + fadeIn(tween(MotionTokens.scaledMs(185, speed), easing = FastOutSlowInEasing))
    val exit = scaleOut(
        targetScale = 0.87f,
        transformOrigin = TransformOrigin.Center,
        animationSpec = tween(exitMs, easing = FastOutLinearInEasing)
    ) + fadeOut(tween(MotionTokens.scaledMs(120, speed)))
    ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = 1f,
        sizeTransform = SizeTransform(clip = false)
    )
}

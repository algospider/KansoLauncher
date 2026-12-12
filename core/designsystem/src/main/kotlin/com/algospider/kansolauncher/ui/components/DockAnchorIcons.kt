package com.algospider.kansolauncher.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoGlassPhysics
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.KansoSquircleShape
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.kansoGlass
import com.algospider.kansolauncher.ui.theme.specularBorderBrush
import kotlin.math.roundToInt

@Composable
fun FinderDockIcon(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = KansoRadii.DockIcon
) {
    val palette = LocalAdaptiveGlassPalette.current
    val shape = KansoSquircleShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val crPx = minOf(cornerRadius.toPx(), this.size.minDimension / 2f)
            val cr = CornerRadius(crPx, crPx)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.0f to GlassTokens.FinderFaceBlueTop,
                    0.55f to GlassTokens.FinderFaceBlueMid,
                    1.0f to GlassTokens.FinderFaceBlueBottom
                ),
                cornerRadius = cr
            )

            val rightPlane = Path().apply {
                moveTo(w * 0.53f, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(w * 0.50f, h)
                cubicTo(w * 0.49f, h * 0.78f, w * 0.49f, h * 0.65f, w * 0.43f, h * 0.57f)
                lineTo(w * 0.49f, h * 0.55f)
                cubicTo(w * 0.46f, h * 0.36f, w * 0.48f, h * 0.16f, w * 0.53f, 0f)
                close()
            }
            drawPath(
                path = rightPlane,
                brush = Brush.verticalGradient(
                    0.0f to GlassTokens.FinderFaceLightTop,
                    0.55f to GlassTokens.FinderFaceLightMid,
                    1.0f to GlassTokens.FinderFaceLightBottom
                )
            )

            val ridgePath = Path().apply {
                moveTo(w * 0.53f, 0f)
                cubicTo(w * 0.48f, h * 0.16f, w * 0.46f, h * 0.36f, w * 0.49f, h * 0.55f)
                lineTo(w * 0.43f, h * 0.57f)
                cubicTo(w * 0.49f, h * 0.65f, w * 0.49f, h * 0.78f, w * 0.50f, h)
            }
            drawPath(
                path = ridgePath,
                color = GlassTokens.FinderFaceRidge,
                style = Stroke(width = (w * 0.028f).coerceAtLeast(1f), cap = StrokeCap.Round)
            )

            val eyeColor = GlassTokens.FinderFaceFeature
            val eyeWidth = w * 0.082f
            val eyeHeight = h * 0.165f
            val eyeRadius = CornerRadius(eyeWidth / 2f, eyeWidth / 2f)
            val eyeTop = h * 0.285f
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(w * 0.275f, eyeTop),
                size = Size(eyeWidth, eyeHeight),
                cornerRadius = eyeRadius
            )
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(w * 0.643f, eyeTop),
                size = Size(eyeWidth, eyeHeight),
                cornerRadius = eyeRadius
            )

            val smilePath = Path().apply {
                moveTo(w * 0.25f, h * 0.665f)
                cubicTo(w * 0.38f, h * 0.81f, w * 0.62f, h * 0.81f, w * 0.75f, h * 0.665f)
            }
            drawPath(
                path = smilePath,
                color = eyeColor,
                style = Stroke(width = (w * 0.068f).coerceAtLeast(2f), cap = StrokeCap.Round)
            )

            drawRoundRect(
                brush = Brush.verticalGradient(0.0f to Color.White.copy(alpha = 0.28f), 0.38f to Color.Transparent),
                cornerRadius = cr
            )

            val strokePx = 0.9.dp.toPx()
            val half = strokePx / 2f
            val insetCr = (crPx - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = specularBorderBrush(
                    highlightAlpha = palette.borderHighlightStrength,
                    rimGlow = palette.rimGlow
                ),
                topLeft = Offset(half, half),
                size = Size((w - strokePx).coerceAtLeast(0f), (h - strokePx).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(insetCr, insetCr),
                style = Stroke(width = strokePx)
            )
        }
    }
}

@Composable
fun SpotlightDockIcon(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    cornerRadius: Dp = KansoRadii.DockIcon
) {
    val palette = LocalAdaptiveGlassPalette.current

    Box(
        modifier = modifier
            .size(size)
            .kansoGlass(
                role = GlassSurfaceRole.DockIcon,
                cornerRadius = cornerRadius
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = this.size.minDimension
            val lensCenter = Offset(this.size.width * 0.435f, this.size.height * 0.435f)
            val lensRadius = minDim * 0.215f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.rimGlow.copy(alpha = 0.22f), Color.Transparent),
                    center = lensCenter,
                    radius = lensRadius * 1.95f
                ),
                center = lensCenter,
                radius = lensRadius * 1.95f
            )

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.20f), palette.rimGlow.copy(alpha = 0.08f)),
                    start = Offset(lensCenter.x - lensRadius, lensCenter.y - lensRadius),
                    end = Offset(lensCenter.x + lensRadius, lensCenter.y + lensRadius)
                ),
                center = lensCenter,
                radius = lensRadius
            )

            val handleStart = Offset(
                x = lensCenter.x + lensRadius * 0.707f,
                y = lensCenter.y + lensRadius * 0.707f
            )
            val handleEnd = Offset(x = this.size.width * 0.765f, y = this.size.height * 0.765f)
            val strokePx = (minDim * 0.078f).coerceAtLeast(2.dp.toPx())
            drawLine(
                color = GlassTokens.TextPrimary.copy(alpha = 0.95f),
                start = handleStart,
                end = handleEnd,
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )

            drawCircle(
                color = GlassTokens.TextPrimary.copy(alpha = 0.96f),
                center = lensCenter,
                radius = lensRadius,
                style = Stroke(width = strokePx)
            )

            val glintInset = lensRadius * 0.34f
            drawArc(
                color = Color.White.copy(alpha = 0.55f),
                startAngle = 205f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = Offset(lensCenter.x - lensRadius + glintInset, lensCenter.y - lensRadius + glintInset),
                size = Size((lensRadius - glintInset) * 2f, (lensRadius - glintInset) * 2f),
                style = Stroke(width = (strokePx * 0.48f).coerceAtLeast(1f), cap = StrokeCap.Round)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LiquidGlassDockIcon(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
    onLongClick: (() -> Unit)? = null,
    onBoundsChanged: ((LaunchBounds) -> Unit)? = null,
    iconSize: Dp = 40.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val animSpeed = LocalAnimationSpeed.current
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }

    val pressed by interactionSource.collectIsPressedAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val isActive = pressed || focused || hovered

    val liftProgress by animateFloatAsState(
        targetValue = if (isActive && !reducedMotion) 1f else 0f,
        animationSpec = MotionTokens.dockLiftSpring(animSpeed),
        label = "dockLiftProgress"
    )
    val haloAlpha by animateFloatAsState(
        targetValue = when {
            isActive && reducedMotion -> 0.28f
            isActive -> 0.44f
            else -> 0f
        },
        animationSpec = if (reducedMotion) {
            tween(MotionTokens.REDUCED_FADE_MS)
        } else {
            MotionTokens.dockLiftSpring(animSpeed)
        },
        label = "dockHaloAlpha"
    )
    val liftMaxPx = remember(density) { with(density) { 4.5.dp.toPx() } }

    Box(
        modifier = modifier
            .size(iconSize)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .then(
                if (onBoundsChanged != null) {
                    Modifier.onGloballyPositioned { coords ->
                        val r = coords.boundsInWindow()
                        onBoundsChanged(
                            LaunchBounds(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
                        )
                    }
                } else {
                    Modifier
                }
            )
            .graphicsLayer {
                if (!reducedMotion) {
                    val s = 1f + (0.16f * liftProgress)
                    scaleX = s
                    scaleY = s
                    translationY = -liftMaxPx * liftProgress
                    transformOrigin = TransformOrigin(0.5f, 0.78f)
                }
            }
            .drawBehind {
                if (haloAlpha > 0.005f) {
                    val haloRadius = this.size.maxDimension * 0.92f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.rimGlow.copy(alpha = haloAlpha),
                                palette.rimGlow.copy(alpha = haloAlpha * 0.35f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = haloRadius
                        ),
                        center = center,
                        radius = haloRadius
                    )
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
        content = content
    )
}


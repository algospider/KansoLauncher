package com.algospider.kansolauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun specularBorderBrush(
    highlightAlpha: Float = 1f,
    rimGlow: Color? = null
): Brush {
    val topStartColor = if (rimGlow != null) {
        lerp(GlassTokens.SpecularTopLeft, rimGlow.copy(alpha = 1f), KansoGlassPhysics.SPECULAR_RIM_TOP_MIX)
            .copy(
                alpha = (KansoGlassPhysics.SPECULAR_TOP_LEFT_RIM_ALPHA * highlightAlpha)
                    .coerceIn(0f, KansoGlassPhysics.SPECULAR_TOP_LEFT_MAX_ALPHA)
            )
    } else {
        GlassTokens.SpecularTopLeft.copy(
            alpha = (KansoGlassPhysics.SPECULAR_TOP_LEFT_BASE_ALPHA * highlightAlpha)
                .coerceIn(0f, 0.48f)
        )
    }
    val bottomEndColor = if (rimGlow != null) {
        lerp(GlassTokens.SpecularBottomRight, rimGlow.copy(alpha = 1f), KansoGlassPhysics.SPECULAR_RIM_BOTTOM_MIX)
            .copy(
                alpha = (KansoGlassPhysics.SPECULAR_BOTTOM_RIGHT_RIM_ALPHA * highlightAlpha)
                    .coerceIn(0f, KansoGlassPhysics.SPECULAR_BOTTOM_RIGHT_MAX_ALPHA)
            )
    } else {
        GlassTokens.SpecularBottomRight.copy(
            alpha = (KansoGlassPhysics.SPECULAR_BOTTOM_RIGHT_BASE_ALPHA * highlightAlpha)
                .coerceIn(0f, 0.32f)
        )
    }
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to topStartColor,
            KansoGlassPhysics.SPECULAR_MID_STOP to GlassTokens.SpecularMid,
            1.0f to bottomEndColor
        ),
        start = Offset.Zero,
        end = Offset(
            KansoGlassPhysics.SPECULAR_END_COORD_PX,
            KansoGlassPhysics.SPECULAR_END_COORD_PX
        )
    )
}

/**
 * Single unified glass surface modifier bound to [LocalAdaptiveGlassPalette] and [GlassSurfaceRole].
 * All cards, pills, sheets, controls, and floating panes use this to ensure identical glass physics.
 */
@Composable
fun Modifier.kansoGlass(
    role: GlassSurfaceRole,
    cornerRadius: Dp = role.defaultCornerRadius,
    active: Boolean = false,
    activeRimColor: Color? = null,
    rimOverride: Color? = null,
    fillOverride: Color? = null,
    clipContent: Boolean = true,
    applyRefraction: Boolean = (role == GlassSurfaceRole.Window)
): Modifier {
    val palette = LocalAdaptiveGlassPalette.current
    val spec = palette.surfaceSpec(
        role = role,
        active = active,
        activeRimColor = activeRimColor,
        rimOverride = rimOverride,
        fillOverride = fillOverride
    )
    val base = if (applyRefraction && palette.blurActive) {
        this.liquidRefractiveLayer(
            cornerRadius = cornerRadius,
            tint = palette.refractionTint,
            enabled = true,
            frost = palette.refractionFrost
        )
    } else {
        this
    }
    return base.liquidGlass(
        cornerRadius = cornerRadius,
        fill = spec.fill,
        secondaryFill = spec.secondaryFill,
        rimGlow = spec.rimGlow,
        borderWidth = spec.borderWidth,
        highlightStrength = spec.highlightStrength,
        innerHighlightAlpha = spec.innerHighlightAlpha,
        clipContent = clipContent
    )
}

fun Modifier.liquidGlass(
    cornerRadius: Dp = 22.dp,
    fill: Color = GlassTokens.GlassFill,
    secondaryFill: Color? = null,
    rimGlow: Color? = null,
    borderWidth: Dp = 1.dp,
    highlightStrength: Float = 1f,
    innerHighlightAlpha: Float = 0.14f,
    clipContent: Boolean = true,
    cornerSmoothing: Float = KansoGlassPhysics.CORNER_SMOOTHING
): Modifier {
    val squircle = KansoSquircleShape(cornerRadius, cornerSmoothing)
    val baseModifier = if (clipContent) {
        this.clip(squircle)
    } else {
        this
    }
    return baseModifier.drawBehind {
        val radiusPx = minOf(cornerRadius.toPx(), size.minDimension / 2f)
        val outline = if (cornerSmoothing > 0.01f && size.minDimension > 2f) {
            squircle.createOutline(size, layoutDirection, this)
        } else {
            null
        }
        drawKansoGlassSurface(
            outline = outline,
            cornerRadiusPx = radiusPx,
            fill = fill,
            secondaryFill = secondaryFill,
            rimGlow = rimGlow,
            strokePx = borderWidth.toPx(),
            highlightStrength = highlightStrength,
            innerHighlightAlpha = innerHighlightAlpha
        )
    }
}

fun Modifier.glassPanel(
    cornerRadius: Dp = KansoRadii.SheetCard,
    fill: Color = GlassTokens.GlassFill,
    borderWidth: Dp = KansoGlassPhysics.WindowBorder,
    highlightStrength: Float = 1f,
    cornerSmoothing: Float = KansoGlassPhysics.CORNER_SMOOTHING
): Modifier = liquidGlass(
    cornerRadius = cornerRadius,
    fill = fill,
    rimGlow = null,
    borderWidth = borderWidth,
    highlightStrength = highlightStrength,
    innerHighlightAlpha = 0.08f,
    clipContent = true,
    cornerSmoothing = cornerSmoothing
)

/** Shared DrawScope optical glass renderer used by rectangular squircles and custom paths (Curved Dock). */
fun DrawScope.drawKansoGlassPath(
    path: Path,
    spec: GlassSurfaceSpec,
    strokePx: Float,
    focusGlowCenter: Offset? = null,
    focusGlowRadius: Float = 0f,
    focusGlowAlpha: Float = 0f
) {
    val outline = Outline.Generic(path)
    drawKansoGlassSurface(
        outline = outline,
        cornerRadiusPx = 0f,
        fill = spec.fill,
        secondaryFill = spec.secondaryFill,
        rimGlow = spec.rimGlow,
        strokePx = strokePx,
        highlightStrength = spec.highlightStrength,
        innerHighlightAlpha = spec.innerHighlightAlpha,
        focusGlowCenter = focusGlowCenter,
        focusGlowRadius = focusGlowRadius,
        focusGlowAlpha = focusGlowAlpha
    )
}

private fun DrawScope.drawKansoGlassSurface(
    outline: Outline?,
    cornerRadiusPx: Float,
    fill: Color,
    secondaryFill: Color?,
    rimGlow: Color?,
    strokePx: Float,
    highlightStrength: Float,
    innerHighlightAlpha: Float,
    focusGlowCenter: Offset? = null,
    focusGlowRadius: Float = 0f,
    focusGlowAlpha: Float = 0f
) {
    val cr = CornerRadius(cornerRadiusPx, cornerRadiusPx)
    val bottomFill = secondaryFill ?: fill.copy(
        alpha = (fill.alpha + KansoGlassPhysics.BODY_BOTTOM_ALPHA_BOOST).coerceAtMost(0.98f)
    )
    val midFill = lerp(fill, bottomFill, KansoGlassPhysics.BODY_MID_FRACTION)

    // Multi-stop translucent glass body
    val bodyBrush = Brush.verticalGradient(
        0.0f to fill,
        0.52f to midFill,
        1.0f to bottomFill
    )
    drawSurfaceFill(outline, cr, bodyBrush)

    // Subtle diagonal optical lens shimmer
    val shimmerAlpha = (innerHighlightAlpha * KansoGlassPhysics.SHIMMER_RATIO * highlightStrength)
        .coerceIn(0f, KansoGlassPhysics.SHIMMER_MAX_ALPHA)
    if (shimmerAlpha > 0f) {
        val shimmerBrush = Brush.linearGradient(
            0.0f to Color.White.copy(alpha = shimmerAlpha),
            0.42f to Color.Transparent,
            1.0f to (rimGlow ?: Color.White).copy(alpha = shimmerAlpha * 0.65f)
        )
        drawSurfaceFill(outline, cr, shimmerBrush)
    }

    // Top specular dome sheen
    val topSheenAlpha = (innerHighlightAlpha * highlightStrength)
        .coerceIn(0f, KansoGlassPhysics.TOP_SHEEN_MAX_ALPHA)
    if (topSheenAlpha > 0f) {
        val sheenBrush = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = topSheenAlpha),
            KansoGlassPhysics.TOP_SHEEN_STOP to Color.Transparent
        )
        drawSurfaceFill(outline, cr, sheenBrush)
    }

    // Subtle bottom inner bounce
    val bottomBounceAlpha = (KansoGlassPhysics.BOTTOM_BOUNCE_ALPHA * highlightStrength)
        .coerceIn(0f, 0.11f)
    if (bottomBounceAlpha > 0f) {
        val bounceColor = (rimGlow ?: Color.White).copy(alpha = bottomBounceAlpha)
        val bounceBrush = Brush.verticalGradient(
            KansoGlassPhysics.BOTTOM_BOUNCE_START to Color.Transparent,
            1.0f to bounceColor
        )
        drawSurfaceFill(outline, cr, bounceBrush)
    }

    // Optional clipped focal lens glow (used by Curved Dock apex)
    if (outline is Outline.Generic && focusGlowCenter != null && focusGlowRadius > 0f && focusGlowAlpha > 0f) {
        val glowColor = (rimGlow ?: GlassTokens.Accent).copy(alpha = focusGlowAlpha)
        clipPath(outline.path) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = focusGlowCenter,
                    radius = focusGlowRadius
                ),
                center = focusGlowCenter,
                radius = focusGlowRadius
            )
        }
    }

    // Specular rim border + faint inner hairline bevel
    if (strokePx > 0f) {
        val borderBrush = specularBorderBrush(highlightStrength, rimGlow)
        if (outline != null) {
            drawOutline(outline = outline, brush = borderBrush, style = Stroke(width = strokePx))
        } else {
            val half = strokePx / 2f
            val insetRadius = (cornerRadiusPx - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = borderBrush,
                topLeft = Offset(half, half),
                size = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(insetRadius, insetRadius),
                style = Stroke(width = strokePx)
            )
        }

        val innerOffset = strokePx * KansoGlassPhysics.INNER_BEVEL_OFFSET_FACTOR
        if (cornerRadiusPx > 0f && size.minDimension > innerOffset * 4f) {
            drawRoundRect(
                color = Color.White.copy(
                    alpha = (KansoGlassPhysics.INNER_BEVEL_ALPHA * highlightStrength)
                        .coerceIn(0f, KansoGlassPhysics.INNER_BEVEL_MAX_ALPHA)
                ),
                topLeft = Offset(innerOffset, innerOffset),
                size = Size(
                    width = (size.width - innerOffset * 2f).coerceAtLeast(0f),
                    height = (size.height - innerOffset * 2f).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius((cornerRadiusPx - innerOffset).coerceAtLeast(0f)),
                style = Stroke(width = (strokePx * KansoGlassPhysics.INNER_BEVEL_WIDTH_FACTOR).coerceAtLeast(0.5f))
            )
        }
    }
}

private fun DrawScope.drawSurfaceFill(
    outline: Outline?,
    cornerRadius: CornerRadius,
    brush: Brush
) {
    if (outline != null) {
        drawOutline(outline = outline, brush = brush)
    } else {
        drawRoundRect(brush = brush, cornerRadius = cornerRadius)
    }
}

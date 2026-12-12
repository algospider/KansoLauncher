package com.algospider.kansolauncher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun specularBorderBrush(
    highlightAlpha: Float = 1f,
    rimGlow: Color? = null
): Brush {
    val topStartColor = if (rimGlow != null) {
        lerp(GlassTokens.SpecularTopLeft, rimGlow.copy(alpha = 1f), 0.24f)
            .copy(alpha = (0.34f * highlightAlpha).coerceIn(0f, 0.54f))
    } else {
        GlassTokens.SpecularTopLeft.copy(alpha = (0.30f * highlightAlpha).coerceIn(0f, 0.48f))
    }
    val bottomEndColor = if (rimGlow != null) {
        lerp(GlassTokens.SpecularBottomRight, rimGlow.copy(alpha = 1f), 0.18f)
            .copy(alpha = (0.20f * highlightAlpha).coerceIn(0f, 0.36f))
    } else {
        GlassTokens.SpecularBottomRight.copy(alpha = (0.16f * highlightAlpha).coerceIn(0f, 0.32f))
    }
    return Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to topStartColor,
            0.48f to GlassTokens.SpecularMid,
            1.0f to bottomEndColor
        ),
        start = Offset.Zero,
        end = Offset(900f, 900f)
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
    clipContent: Boolean = true
): Modifier {
    val baseModifier = if (clipContent) {
        this.clip(RoundedCornerShape(cornerRadius))
    } else {
        this
    }
    return baseModifier.drawBehind {
        val radiusPx = minOf(cornerRadius.toPx(), size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        val bottomFill = secondaryFill ?: fill.copy(alpha = (fill.alpha + 0.06f).coerceAtMost(0.98f))
        val midFill = lerp(fill, bottomFill, 0.45f)

        // Multi-stop translucent glass body
        drawRoundRect(
            brush = Brush.verticalGradient(
                0.0f to fill,
                0.52f to midFill,
                1.0f to bottomFill
            ),
            cornerRadius = cr
        )

        // Subtle diagonal optical lens shimmer across the glass surface
        val shimmerAlpha = (innerHighlightAlpha * 0.34f * highlightStrength).coerceIn(0f, 0.12f)
        if (shimmerAlpha > 0f) {
            drawRoundRect(
                brush = Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = shimmerAlpha),
                    0.42f to Color.Transparent,
                    1.0f to (rimGlow ?: Color.White).copy(alpha = shimmerAlpha * 0.65f)
                ),
                cornerRadius = cr
            )
        }

        // Top specular dome sheen across upper 30% of surface
        val topSheenAlpha = (innerHighlightAlpha * highlightStrength).coerceIn(0f, 0.28f)
        if (topSheenAlpha > 0f) {
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = topSheenAlpha),
                    0.30f to Color.Transparent
                ),
                cornerRadius = cr
            )
        }

        // Subtle bottom inner bounce
        val bottomBounceAlpha = (0.055f * highlightStrength).coerceIn(0f, 0.11f)
        if (bottomBounceAlpha > 0f) {
            val bounceColor = (rimGlow ?: Color.White).copy(alpha = bottomBounceAlpha)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    0.80f to Color.Transparent,
                    1.0f to bounceColor
                ),
                cornerRadius = cr
            )
        }

        // 45° primary specular rim stroke + faint secondary inner hairline bevel
        val strokePx = borderWidth.toPx()
        if (strokePx > 0f) {
            val half = strokePx / 2f
            val insetRadius = (radiusPx - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = specularBorderBrush(highlightStrength, rimGlow),
                topLeft = Offset(half, half),
                size = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(insetRadius, insetRadius),
                style = Stroke(width = strokePx)
            )
            val innerOffset = strokePx * 1.35f
            if (size.minDimension > innerOffset * 4f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = (0.08f * highlightStrength).coerceIn(0f, 0.14f)),
                    topLeft = Offset(innerOffset, innerOffset),
                    size = Size(
                        width = (size.width - innerOffset * 2f).coerceAtLeast(0f),
                        height = (size.height - innerOffset * 2f).coerceAtLeast(0f)
                    ),
                    cornerRadius = CornerRadius((radiusPx - innerOffset).coerceAtLeast(0f)),
                    style = Stroke(width = (strokePx * 0.55f).coerceAtLeast(0.5f))
                )
            }
        }
    }
}

fun Modifier.glassPanel(
    cornerRadius: Dp = 18.dp,
    fill: Color = GlassTokens.GlassFill,
    borderWidth: Dp = 1.dp,
    highlightStrength: Float = 1f
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .drawBehind {
        val radiusPx = minOf(cornerRadius.toPx(), size.minDimension / 2f)
        val cr = CornerRadius(radiusPx, radiusPx)
        drawRoundRect(
            color = fill,
            cornerRadius = cr
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = (0.08f * highlightStrength).coerceIn(0f, 0.18f)),
                0.28f to Color.Transparent
            ),
            cornerRadius = cr
        )
        val strokePx = borderWidth.toPx()
        if (strokePx > 0f) {
            val half = strokePx / 2f
            val insetRadius = (radiusPx - half).coerceAtLeast(0f)
            drawRoundRect(
                brush = specularBorderBrush(highlightStrength),
                topLeft = Offset(half, half),
                size = Size(
                    width = (size.width - strokePx).coerceAtLeast(0f),
                    height = (size.height - strokePx).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(insetRadius, insetRadius),
                style = Stroke(width = strokePx)
            )
        }
    }

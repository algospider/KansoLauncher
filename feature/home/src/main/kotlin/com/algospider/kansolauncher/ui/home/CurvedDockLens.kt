package com.algospider.kansolauncher.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.ui.theme.AdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.specularBorderBrush
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
internal fun CurvedDockGlassSurface(
    strokePadPx: Float,
    capRadiusPx: Float,
    aboveEndCenterPx: Float,
    centerSwellPx: Float,
    archDeltaPx: Float,
    isCurveDragging: Boolean,
    palette: AdaptiveGlassPalette,
    density: Density,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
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
                        for (i in 1..steps) lineTo(topPts[i].x, topPts[i].y)
                        arcTo(
                            rect = Rect(cxEnd - capR, endCenterY - capR, cxEnd + capR, endCenterY + capR),
                            startAngleDegrees = rightStartAngle,
                            sweepAngleDegrees = 180f,
                            forceMoveTo = false
                        )
                        for (i in steps downTo 0) lineTo(botPts[i].x, botPts[i].y)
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
                        drawRect(brush = Brush.verticalGradient(0f to fill, 0.52f to midFill, 1f to bottomFill))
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
}

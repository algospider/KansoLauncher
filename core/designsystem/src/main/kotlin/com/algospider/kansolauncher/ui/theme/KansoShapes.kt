package com.algospider.kansolauncher.ui.theme

import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath
import io.github.fletchmckee.liquid.LiquidState
import io.github.fletchmckee.liquid.liquid

/** Holds the Activity-level [LiquidState] for live AGSL backdrop refraction under floating glass panes. */
val LocalLiquidState = compositionLocalOf<LiquidState?> { null }

/** Continuous G2-style macOS/iOS squircle shape built via AndroidX `graphics-shapes`. */
class KansoSquircleShape(
    private val cornerRadius: Dp,
    private val smoothing: Float = KansoGlassPhysics.CORNER_SMOOTHING
) : Shape {

    private var cachedSize: Size = Size.Unspecified
    private var cachedRadiusPx: Float = -1f
    private var cachedOutline: Outline? = null

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (size.width <= 0f || size.height <= 0f) {
            return RoundedCornerShape(cornerRadius).createOutline(size, layoutDirection, density)
        }
        val rawRadiusPx = with(density) { cornerRadius.toPx() }
        val maxRadius = (minOf(size.width, size.height) * 0.49f).coerceAtLeast(1f)
        val radiusPx = rawRadiusPx.coerceIn(0f, maxRadius)
        if (smoothing <= 0.01f || radiusPx <= 1f) {
            return RoundedCornerShape(cornerRadius).createOutline(size, layoutDirection, density)
        }
        if (cachedOutline != null && cachedSize == size && cachedRadiusPx == radiusPx) {
            return cachedOutline!!
        }

        val poly = RoundedPolygon.rectangle(
            width = size.width,
            height = size.height,
            rounding = CornerRounding(
                radius = radiusPx,
                smoothing = smoothing.coerceIn(0f, 1f)
            ),
            centerX = size.width / 2f,
            centerY = size.height / 2f
        )
        val composePath: Path = poly.toPath().asComposePath()
        val outline = Outline.Generic(composePath)
        cachedSize = size
        cachedRadiusPx = radiusPx
        cachedOutline = outline
        return outline
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is KansoSquircleShape) return false
        return cornerRadius == other.cornerRadius && smoothing == other.smoothing
    }

    override fun hashCode(): Int = 31 * cornerRadius.hashCode() + smoothing.hashCode()
}

/**
 * Applies hardware AGSL liquid-glass refraction and frosting over underlying [LocalLiquidState]
 * content on Android 13+, while falling back seamlessly on older APIs or when blur is disabled.
 */
@Composable
fun Modifier.liquidRefractiveLayer(
    cornerRadius: Dp = KansoRadii.Dialog,
    tint: Color = GlassTokens.GlassFill,
    enabled: Boolean = true,
    frost: Dp = KansoGlassPhysics.RefractionFrostObsidian,
    refraction: Float = KansoGlassPhysics.REFRACTION_STRENGTH,
    curve: Float = KansoGlassPhysics.REFRACTION_CURVE,
    edge: Float = KansoGlassPhysics.REFRACTION_EDGE,
    dispersion: Float = KansoGlassPhysics.REFRACTION_DISPERSION
): Modifier {
    val liquidState = LocalLiquidState.current
    if (!enabled || liquidState == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }
    val squircle = KansoSquircleShape(cornerRadius)
    val sdfShape = RoundedCornerShape(cornerRadius)
    // Clip RenderNode bounds to our continuous squircle AND pass CornerBasedShape so Liquid's AGSL SDF rounds corners accurately
    return this
        .clip(squircle)
        .liquid(liquidState) {
            this.shape = sdfShape
            this.frost = frost
            this.refraction = refraction
            this.curve = curve
            this.edge = edge
            this.dispersion = dispersion
            this.saturation = KansoGlassPhysics.REFRACTION_SATURATION
            this.contrast = KansoGlassPhysics.REFRACTION_CONTRAST
            this.tint = tint
        }
}

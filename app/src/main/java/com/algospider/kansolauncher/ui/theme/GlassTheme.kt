package com.algospider.kansolauncher.ui.theme

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GlassTokens {
    val CanvasObsidian = Color(0xFF070B10)
    val GlassFill = Color(0x78101822)
    val GlassFillSubtle = Color(0x520B121B)
    val GlassFillElevated = Color(0xA6141E2A)
    val SheetGlassFill = Color(0xCC0E151E)
    val SpecularTopLeft = Color(0x47FFFFFF)
    val SpecularMid = Color(0x12FFFFFF)
    val SpecularBottomRight = Color(0x22FFFFFF)
    val DividerHairline = Color(0x14FFFFFF)

    val Accent = Color(0xFF7CC6F8)
    val AccentOnFill = Color(0xFF05131F)
    val Live = Color(0xFF5CE0A8)
    val Danger = Color(0xFFF08A8A)

    val TextPrimary = Color(0xFFF4F8FC)
    val TextSecondary = Color(0xFF93A5B8)
    val TextMuted = Color(0xFF617488)
}

fun specularBorderBrush(highlightAlpha: Float = 1f): Brush = Brush.linearGradient(
    colorStops = arrayOf(
        0.0f to GlassTokens.SpecularTopLeft.copy(alpha = (0.28f * highlightAlpha).coerceIn(0f, 0.45f)),
        0.48f to GlassTokens.SpecularMid,
        1.0f to GlassTokens.SpecularBottomRight.copy(alpha = (0.14f * highlightAlpha).coerceIn(0f, 0.30f))
    ),
    start = Offset.Zero,
    end = Offset(900f, 900f)
)

@Composable
fun Modifier.glassPanel(
    shape: Shape,
    fill: Color = GlassTokens.GlassFill,
    borderWidth: Dp = 1.dp,
    highlightStrength: Float = 1f,
    topGlowRadiusDp: Dp = 18.dp
): Modifier = this
    .clip(shape)
    .background(fill)
    .drawBehind {
        // Subtle top-edge inner luminosity simulating thick frosted lens thickness
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = 0.08f * highlightStrength),
                0.28f to Color.Transparent
            ),
            cornerRadius = CornerRadius(topGlowRadiusDp.toPx(), topGlowRadiusDp.toPx())
        )
    }
    .border(borderWidth, specularBorderBrush(highlightStrength), shape)

fun updateActivityWallpaperBlur(activity: Activity, blurPx: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    try {
        val wm = activity.getSystemService(WindowManager::class.java)
        val supported = wm?.isCrossWindowBlurEnabled == true
        activity.window.setBackgroundBlurRadius(if (supported) blurPx.coerceAtLeast(0) else 0)
    } catch (_: Throwable) {
    }
}

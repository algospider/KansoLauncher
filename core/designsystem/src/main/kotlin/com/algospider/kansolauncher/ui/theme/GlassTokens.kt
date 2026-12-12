package com.algospider.kansolauncher.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

object GlassTokens {
    val CanvasObsidian = Color(0xFF070B10)

    // Translucent Obsidian Glass fills (when cross-window blur is active)
    val GlassFill = Color(0x8A0F1722)
    val GlassFillSubtle = Color(0x660B121B)
    val GlassFillElevated = Color(0xB8141E2B)
    val SheetGlassFill = Color(0xD80D141D)
    val DockGlassFill = Color(0x94101926)
    val MenuBarGlassFill = Color(0x7A0D1520)

    // True Liquid Transparent Glass fills (crystal refraction over live wallpaper)
    val LiquidPanelFill = Color(0x6E101926)
    val LiquidPillFill = Color(0x38192738)
    val LiquidElevatedFill = Color(0x88152334)
    val LiquidSheetFill = Color(0xB40C1520)
    val LiquidDockFill = Color(0x3F0F1A27)
    val LiquidMenuBarFill = Color(0x350E1824)

    // High-contrast Obsidian fallback fills (when cross-window blur is disabled)
    val GlassFillFallback = Color(0xD90B1118)
    val GlassFillSubtleFallback = Color(0xC70B1118)
    val GlassFillElevatedFallback = Color(0xE6111A26)
    val SheetGlassFillFallback = Color(0xEF0B1118)
    val DockGlassFillFallback = Color(0xD80C121B)
    val MenuBarGlassFillFallback = Color(0xCE0B1118)

    val SpecularTopLeft = Color(0x52FFFFFF)
    val SpecularMid = Color(0x14FFFFFF)
    val SpecularBottomRight = Color(0x26FFFFFF)
    val DividerHairline = Color(0x16FFFFFF)

    val Accent = Color(0xFF7CC6F8)
    val AccentSubtle = Color(0x247CC6F8)
    val AccentOnFill = Color(0xFF05131F)
    val Live = Color(0xFF5CE0A8)
    val Warning = Color(0xFFF3C669)
    val Danger = Color(0xFFF08A8A)

    val TextPrimary = Color(0xFFF5F8FC)
    val TextSecondary = Color(0xFF9CB0C4)
    val TextMuted = Color(0xFF6B7F94)
}

object MotionTokens {
    const val SPOTLIGHT_ENTER_MS = 180
    const val SPOTLIGHT_EXIT_MS = 120
    const val SCRIM_ENTER_MS = 180
    const val REDUCED_FADE_MS = 110
    const val MORPH_ENTER_MS = 230
    const val MORPH_EXIT_MS = 165
    const val PRESS_SCALE = 0.96f
    const val DEFAULT_ANIMATION_SPEED = 0.65f
    const val MIN_ANIMATION_SPEED = 0.35f
    const val MAX_ANIMATION_SPEED = 1.50f

    fun normalizeSpeed(speed: Float): Float =
        if (speed.isNaN()) DEFAULT_ANIMATION_SPEED else speed.coerceIn(MIN_ANIMATION_SPEED, MAX_ANIMATION_SPEED)

    fun scaledMs(baseMs: Int, speed: Float = DEFAULT_ANIMATION_SPEED): Int =
        (baseMs / normalizeSpeed(speed)).roundToInt().coerceIn(40, 1400)

    fun scaledStiffness(baseStiffness: Float, speed: Float = DEFAULT_ANIMATION_SPEED): Float {
        val s = normalizeSpeed(speed)
        return (baseStiffness * s * s).coerceIn(38f, 1800f)
    }

    fun spotlightScaleInSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.88f,
        stiffness = scaledStiffness(340f, speed)
    )

    fun finderScaleInSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.87f,
        stiffness = scaledStiffness(340f, speed)
    )

    fun morphExpandSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = scaledStiffness(350f, speed)
    )

    fun morphIntOffsetSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = 0.88f,
        stiffness = scaledStiffness(360f, speed)
    )

    fun dockFolderMorphSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.84f,
        stiffness = scaledStiffness(320f, speed)
    )

    fun dockLiftSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = scaledStiffness(380f, speed)
    )

    fun pressSpring(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = scaledStiffness(900f, speed)
    )

    fun tabTween(speed: Float = DEFAULT_ANIMATION_SPEED): FiniteAnimationSpec<Dp> =
        tween(durationMillis = scaledMs(180, speed))
}

val LocalReducedMotion = staticCompositionLocalOf { false }

val LocalAnimationSpeed = staticCompositionLocalOf { MotionTokens.DEFAULT_ANIMATION_SPEED }

fun isReducedMotionEnabled(context: Context): Boolean {
    return try {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    } catch (_: Throwable) {
        false
    }
}


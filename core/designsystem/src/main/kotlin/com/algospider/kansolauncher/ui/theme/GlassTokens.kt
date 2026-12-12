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
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Unified radius scale across Home, Dock, Finder, Spotlight, Settings, and Dialogs. */
object KansoRadii {
    val Badge = 6.dp
    val Micro = 8.dp
    val Control = 12.dp
    val DockIcon = 13.dp
    val Input = 14.dp
    val Panel = 16.dp
    val SheetCard = 18.dp
    val Dialog = 24.dp
    val Window = 26.dp
    val ScrubberHud = 35.dp
    val Pill = 99.dp
}

/** Shared optical, border, and AGSL refraction constants used by all glass surfaces. */
object KansoGlassPhysics {
    const val CORNER_SMOOTHING = 0.65f

    val WindowBorder = 1.dp
    val PanelBorder = 0.85.dp
    val ControlBorder = 0.8.dp
    val PillBorder = 0.8.dp
    val HairlineThickness = 0.75.dp
    val VerticalHairlineWidth = 0.85.dp

    const val SPECULAR_RIM_TOP_MIX = 0.24f
    const val SPECULAR_TOP_LEFT_RIM_ALPHA = 0.34f
    const val SPECULAR_TOP_LEFT_BASE_ALPHA = 0.30f
    const val SPECULAR_TOP_LEFT_MAX_ALPHA = 0.54f
    const val SPECULAR_RIM_BOTTOM_MIX = 0.18f
    const val SPECULAR_BOTTOM_RIGHT_RIM_ALPHA = 0.20f
    const val SPECULAR_BOTTOM_RIGHT_BASE_ALPHA = 0.16f
    const val SPECULAR_BOTTOM_RIGHT_MAX_ALPHA = 0.36f
    const val SPECULAR_MID_STOP = 0.48f
    const val SPECULAR_END_COORD_PX = 900f

    const val BODY_MID_FRACTION = 0.45f
    const val BODY_BOTTOM_ALPHA_BOOST = 0.05f
    const val SHIMMER_RATIO = 0.30f
    const val SHIMMER_MAX_ALPHA = 0.10f
    const val TOP_SHEEN_STOP = 0.30f
    const val TOP_SHEEN_MAX_ALPHA = 0.22f
    const val BOTTOM_BOUNCE_START = 0.82f
    const val BOTTOM_BOUNCE_ALPHA = 0.05f

    const val INNER_BEVEL_OFFSET_FACTOR = 1.35f
    const val INNER_BEVEL_ALPHA = 0.075f
    const val INNER_BEVEL_MAX_ALPHA = 0.13f
    const val INNER_BEVEL_WIDTH_FACTOR = 0.55f

    val RefractionFrostLiquidMin = 8.dp
    val RefractionFrostLiquidMax = 18.dp
    val RefractionFrostObsidian = 20.dp
    const val REFRACTION_STRENGTH = 0.075f
    const val REFRACTION_CURVE = 0.16f
    const val REFRACTION_EDGE = 0.068f
    const val REFRACTION_DISPERSION = 0.007f
    const val REFRACTION_SATURATION = 1.08f
    const val REFRACTION_CONTRAST = 1.02f

    const val ACTIVITY_BLUR_WINDOW_DP = 24
    const val ACTIVITY_BLUR_SHEET_DP = 18
}

/** Single central registry of every color token used across all modules. */
object GlassTokens {
    val CanvasObsidian = Color(0xFF070B10)
    val CanvasAmoled = Color(0xFF000000)

    // Translucent Obsidian glass fills (when cross-window blur is active)
    val GlassFill = Color(0x8A0F1722)
    val GlassFillSubtle = Color(0x660B121B)
    val GlassFillElevated = Color(0xB8141E2B)
    val SheetGlassFill = Color(0xD80D141D)
    val DockGlassFill = Color(0x94101926)
    val MenuBarGlassFill = Color(0x7A0D1520)

    // Obsidian light-wallpaper glass fills
    val ObsidianPanelFillLight = Color(0xB80E1621)
    val ObsidianPillFillLight = Color(0xA60B121B)
    val ObsidianElevatedFillLight = Color(0xD4141E2B)
    val ObsidianDockFillLight = Color(0xBE0E1621)
    val ObsidianMenuBarFillLight = Color(0xAE0D1520)

    // True Liquid crystal glass fills (refraction over live wallpaper)
    val LiquidPanelFill = Color(0x68101926)
    val LiquidPillFill = Color(0x4E162435)
    val LiquidElevatedFill = Color(0x82152334)
    val LiquidSheetFill = Color(0x920D1622)
    val LiquidDockFill = Color(0x520F1A27)
    val LiquidMenuBarFill = Color(0x460E1824)

    // Liquid light-wallpaper glass fills
    val LiquidPanelFillLight = Color(0x82101824)
    val LiquidPillFillLight = Color(0x64162231)
    val LiquidElevatedFillLight = Color(0x9814202F)
    val LiquidSheetFillLight = Color(0xA80D1622)
    val LiquidDockFillLight = Color(0x680E1824)
    val LiquidMenuBarFillLight = Color(0x5C0D1622)

    // High-contrast Obsidian fallback fills (when cross-window blur is disabled)
    val GlassFillFallback = Color(0xD90B1118)
    val GlassFillSubtleFallback = Color(0xC70B1118)
    val GlassFillElevatedFallback = Color(0xE6111A26)
    val SheetGlassFillFallback = Color(0xEF0B1118)
    val DockGlassFillFallback = Color(0xD80C121B)
    val MenuBarGlassFillFallback = Color(0xCE0B1118)

    // AMOLED pitch fills
    val AmoledPanelFill = Color(0xFF0C1118)
    val AmoledPillFill = Color(0xFF0E141C)
    val AmoledElevatedFill = Color(0xFF131B26)
    val AmoledSheetFill = Color(0xFF0B1017)
    val AmoledDockFill = Color(0xFF0A0F15)
    val AmoledMenuBarFill = Color(0xFF090D13)

    // Specular edge & scrim tokens
    val SpecularTopLeft = Color(0x52FFFFFF)
    val SpecularMid = Color(0x14FFFFFF)
    val SpecularBottomRight = Color(0x26FFFFFF)
    val DividerHairline = Color(0x16FFFFFF)
    val HandleIdle = Color(0x61FFFFFF)
    val ModalSheetScrim = Color(0x8F000000)
    val DialogBackdropScrim = Color(0x78000000)
    val LiquidBackdropDarkTop = Color(0xFF060B12)
    val LiquidBackdropDarkMid = Color(0xFF070D15)
    val LiquidBackdropDarkBottom = Color(0xFF05080E)
    val ObsidianBackdropBlurLightTop = Color(0xCC070B10)
    val ObsidianBackdropBlurLightMid = Color(0xD8080D14)
    val ObsidianBackdropBlurLightBottom = Color(0xE605080D)
    val ObsidianBackdropBlurDarkTop = Color(0xB4070B10)
    val ObsidianBackdropBlurDarkMid = Color(0xC4080D14)
    val ObsidianBackdropBlurDarkBottom = Color(0xD805080D)
    val ObsidianBackdropSolidTop = Color(0xE0070B10)
    val ObsidianBackdropSolidMid = Color(0xEB070B10)
    val ObsidianBackdropSolidBottom = Color(0xF205080D)

    // Brand, status & typography tokens
    val Accent = Color(0xFF7CC6F8)
    val AccentSubtle = Color(0x247CC6F8)
    val AccentOnFill = Color(0xFF05131F)
    val Live = Color(0xFF5CE0A8)
    val Warning = Color(0xFFF3C669)
    val Danger = Color(0xFFF08A8A)
    val DangerSubtle = Color(0x24F08A8A)

    val TextPrimary = Color(0xFFF5F8FC)
    val TextSecondary = Color(0xFF9CB0C4)
    val TextMuted = Color(0xFF6B7F94)
    val TextPlaceholder = Color(0xB8C3D5E8)

    // Profile badge, Finder folder, and dock anchor artwork colors
    val ProfileWorkBg = Color(0xFF17314A)
    val ProfilePrivateBg = Color(0xFF281D3A)
    val FinderFaceBlueTop = Color(0xFF5FC0FF)
    val FinderFaceBlueMid = Color(0xFF2B87F3)
    val FinderFaceBlueBottom = Color(0xFF155AD0)
    val FinderFaceLightTop = Color(0xFFF3F8FF)
    val FinderFaceLightMid = Color(0xFFDFECFC)
    val FinderFaceLightBottom = Color(0xFFC2D9F4)
    val FinderFaceRidge = Color(0x38082347)
    val FinderFaceFeature = Color(0xFF0E2644)
    val FinderFolderBackTop = Color(0xFF4CA5EC)
    val FinderFolderBackBottom = Color(0xFF287BC8)
    val FinderFolderFrontTop = Color(0xFF83D0FF)
    val FinderFolderFrontMid = Color(0xFF53B2F6)
    val FinderFolderFrontBottom = Color(0xFF2F8BDC)

    // Liquid Glass Clear & Badge tokens
    val IconGlyphClear = Color(0xFFF6FAFF)
    val NotificationBadgeBg = Accent
    val NotificationBadgeText = AccentOnFill

    // File type badge colors
    val FileImage = Color(0xFF6DD4FF)
    val FileVideo = Color(0xFFFF8E72)
    val FileAudio = Color(0xFF66E4B4)
    val FileDocument = Color(0xFF7CB8FF)
    val FileArchive = Color(0xFFFFCA62)
    val FileApk = Color(0xFF5CE0A8)
    val FileCode = Color(0xFFB39DFF)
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

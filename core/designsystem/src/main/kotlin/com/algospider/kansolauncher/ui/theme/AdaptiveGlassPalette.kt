package com.algospider.kansolauncher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.SystemSnapshot

/** Semantic surface hierarchy ensuring every screen renders the exact same glass physics. */
enum class GlassSurfaceRole(
    val defaultCornerRadius: Dp
) {
    Window(KansoRadii.Window),
    Sheet(KansoRadii.Dialog),
    Panel(KansoRadii.Panel),
    Control(KansoRadii.Control),
    Pill(KansoRadii.Pill),
    Elevated(KansoRadii.Panel),
    Dock(KansoRadii.Window),
    DockIcon(KansoRadii.DockIcon)
}

@Immutable
data class GlassSurfaceSpec(
    val fill: Color,
    val secondaryFill: Color,
    val rimGlow: Color,
    val borderWidth: Dp,
    val highlightStrength: Float,
    val innerHighlightAlpha: Float,
    val applyRefraction: Boolean = false
)

@Immutable
data class AdaptiveGlassPalette(
    val isLightWallpaper: Boolean,
    val blurActive: Boolean,
    val panelFill: Color,
    val subtlePillFill: Color,
    val controlFill: Color = GlassTokens.GlassFillSubtle,
    val elevatedFill: Color,
    val sheetFill: Color,
    val dockFill: Color = GlassTokens.DockGlassFill,
    val menuBarFill: Color = GlassTokens.MenuBarGlassFill,
    val rimGlow: Color = GlassTokens.Accent,
    val innerHighlightAlpha: Float = 0.14f,
    val spotlightBackdrop: Brush,
    val homeScrim: Brush,
    val modalScrim: Color = GlassTokens.ModalSheetScrim,
    val dialogBackdropScrim: Color = GlassTokens.DialogBackdropScrim,
    val refractionFrost: Dp = KansoGlassPhysics.RefractionFrostObsidian,
    val refractionTint: Color = Color.Transparent,
    val textShadowAlpha: Float,
    val borderHighlightStrength: Float
) {
    fun surfaceSpec(
        role: GlassSurfaceRole,
        active: Boolean = false,
        activeRimColor: Color? = null,
        rimOverride: Color? = null,
        fillOverride: Color? = null
    ): GlassSurfaceSpec {
        val activeRim = activeRimColor ?: GlassTokens.Accent
        val baseFill = when (role) {
            GlassSurfaceRole.Window -> panelFill
            GlassSurfaceRole.Sheet -> sheetFill
            GlassSurfaceRole.Panel -> subtlePillFill
            GlassSurfaceRole.Control -> controlFill
            GlassSurfaceRole.Pill -> menuBarFill
            GlassSurfaceRole.Elevated -> elevatedFill
            GlassSurfaceRole.Dock -> dockFill
            GlassSurfaceRole.DockIcon -> elevatedFill
        }
        val activeFill = if (active) {
            lerp(elevatedFill, activeRim, 0.18f).copy(
                alpha = maxOf(GlassTokens.AccentSubtle.alpha, (baseFill.alpha + 0.14f)).coerceIn(0.18f, 0.88f)
            )
        } else {
            baseFill
        }
        val resolvedFill = fillOverride ?: activeFill
        val resolvedSecondary = when (role) {
            GlassSurfaceRole.DockIcon -> dockFill
            else -> resolvedFill.copy(
                alpha = (resolvedFill.alpha + KansoGlassPhysics.BODY_BOTTOM_ALPHA_BOOST).coerceAtMost(0.98f)
            )
        }
        val resolvedRim = rimOverride ?: when {
            active -> activeRim
            role == GlassSurfaceRole.Window ||
                role == GlassSurfaceRole.Sheet ||
                role == GlassSurfaceRole.Elevated ||
                role == GlassSurfaceRole.Dock ||
                role == GlassSurfaceRole.DockIcon -> rimGlow
            else -> rimGlow.copy(alpha = 0.48f)
        }
        val resolvedBorder = when (role) {
            GlassSurfaceRole.Window,
            GlassSurfaceRole.Sheet,
            GlassSurfaceRole.Dock,
            GlassSurfaceRole.DockIcon -> KansoGlassPhysics.WindowBorder
            GlassSurfaceRole.Panel,
            GlassSurfaceRole.Elevated -> KansoGlassPhysics.PanelBorder
            GlassSurfaceRole.Control,
            GlassSurfaceRole.Pill -> KansoGlassPhysics.ControlBorder
        }
        val roleHighlightFactor = when (role) {
            GlassSurfaceRole.Window,
            GlassSurfaceRole.Dock,
            GlassSurfaceRole.DockIcon -> 1.0f
            GlassSurfaceRole.Sheet -> 0.92f
            GlassSurfaceRole.Elevated -> 1.08f
            GlassSurfaceRole.Panel -> 0.86f
            GlassSurfaceRole.Control,
            GlassSurfaceRole.Pill -> if (active) 0.96f else 0.78f
        }
        val roleSheenFactor = when (role) {
            GlassSurfaceRole.Window,
            GlassSurfaceRole.Dock,
            GlassSurfaceRole.DockIcon,
            GlassSurfaceRole.Elevated -> 0.92f
            GlassSurfaceRole.Sheet -> 0.75f
            GlassSurfaceRole.Panel -> 0.68f
            GlassSurfaceRole.Control,
            GlassSurfaceRole.Pill -> if (active) 0.78f else 0.58f
        }
        return GlassSurfaceSpec(
            fill = resolvedFill,
            secondaryFill = resolvedSecondary,
            rimGlow = resolvedRim,
            borderWidth = resolvedBorder,
            highlightStrength = borderHighlightStrength * roleHighlightFactor,
            innerHighlightAlpha = innerHighlightAlpha * roleSheenFactor,
            applyRefraction = role == GlassSurfaceRole.Window && blurActive
        )
    }

    companion object {
        val Default = AdaptiveGlassPalette(
            isLightWallpaper = false,
            blurActive = true,
            panelFill = GlassTokens.GlassFill,
            subtlePillFill = GlassTokens.GlassFillSubtle,
            controlFill = GlassTokens.GlassFillSubtle,
            elevatedFill = GlassTokens.GlassFillElevated,
            sheetFill = GlassTokens.SheetGlassFill,
            dockFill = GlassTokens.DockGlassFill,
            menuBarFill = GlassTokens.MenuBarGlassFill,
            rimGlow = GlassTokens.Accent,
            innerHighlightAlpha = 0.14f,
            spotlightBackdrop = Brush.verticalGradient(
                0f to GlassTokens.ObsidianBackdropBlurDarkTop,
                0.5f to GlassTokens.ObsidianBackdropBlurDarkMid,
                1f to GlassTokens.ObsidianBackdropBlurDarkBottom
            ),
            homeScrim = Brush.verticalGradient(
                0.0f to GlassTokens.CanvasAmoled.copy(alpha = 0.38f),
                0.32f to GlassTokens.CanvasAmoled.copy(alpha = 0.04f),
                0.62f to GlassTokens.CanvasAmoled.copy(alpha = 0.08f),
                0.85f to GlassTokens.CanvasAmoled.copy(alpha = 0.48f),
                1.0f to GlassTokens.CanvasAmoled.copy(alpha = 0.56f)
            ),
            modalScrim = GlassTokens.ModalSheetScrim,
            dialogBackdropScrim = GlassTokens.DialogBackdropScrim,
            refractionFrost = KansoGlassPhysics.RefractionFrostObsidian,
            refractionTint = GlassTokens.GlassFill.copy(alpha = 0.18f),
            textShadowAlpha = 0.62f,
            borderHighlightStrength = 1.0f
        )
    }
}

val LocalAdaptiveGlassPalette = staticCompositionLocalOf { AdaptiveGlassPalette.Default }

@Composable
fun rememberGlassTextShadow(strengthMultiplier: Float = 1f): Shadow? {
    val alpha = (LocalAdaptiveGlassPalette.current.textShadowAlpha * strengthMultiplier).coerceIn(0f, 1f)
    return remember(alpha) {
        if (alpha > 0.01f) {
            Shadow(
                color = GlassTokens.CanvasAmoled.copy(alpha = alpha),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f
            )
        } else {
            null
        }
    }
}

@Composable
fun rememberAdaptiveGlassPalette(
    snapshot: SystemSnapshot,
    amoledPureBlack: Boolean,
    glassBlurEnabled: Boolean,
    scrimStrength: Float,
    glassTheme: GlassThemeMode = GlassThemeMode.LIQUID,
    glassTransparency: Float = 0.65f
): AdaptiveGlassPalette {
    val effectiveTheme = if (amoledPureBlack) GlassThemeMode.AMOLED else glassTheme
    val lightWallpaper = snapshot.wallpaperSupportsDarkText
    val blurActive = effectiveTheme != GlassThemeMode.AMOLED && glassBlurEnabled && snapshot.crossWindowBlurEnabled
    val clampedScrim = scrimStrength.coerceIn(0f, 0.95f)
    val clampedTransparency = glassTransparency.coerceIn(0f, 1f)
    val primaryArgb = snapshot.wallpaperPrimaryArgb
    val secondaryArgb = snapshot.wallpaperSecondaryArgb

    return remember(effectiveTheme, lightWallpaper, blurActive, clampedScrim, clampedTransparency, primaryArgb, secondaryArgb) {
        resolveAdaptiveGlassPalette(
            snapshot = snapshot,
            amoledPureBlack = amoledPureBlack,
            glassBlurEnabled = glassBlurEnabled,
            scrimStrength = scrimStrength,
            glassTheme = glassTheme,
            glassTransparency = glassTransparency
        )
    }
}

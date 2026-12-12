package com.algospider.kansolauncher.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.LocalAppIconAppearanceKey
import com.algospider.kansolauncher.ui.components.LocalAppIconResolver
import com.algospider.kansolauncher.ui.components.LocalKansoIconStyle
import com.algospider.kansolauncher.ui.components.LocalKansoNotifications
import com.algospider.kansolauncher.ui.components.NoOpAppIconResolver

fun kansoDarkColorScheme(
    palette: AdaptiveGlassPalette,
    amoled: Boolean = false
): ColorScheme {
    val bg = if (amoled) GlassTokens.CanvasAmoled else GlassTokens.CanvasObsidian
    return darkColorScheme(
        background = bg,
        surface = bg,
        surfaceContainer = palette.panelFill,
        surfaceContainerHigh = palette.elevatedFill,
        primary = GlassTokens.Accent,
        onPrimary = GlassTokens.AccentOnFill,
        onSurface = GlassTokens.TextPrimary,
        onSurfaceVariant = GlassTokens.TextSecondary,
        error = GlassTokens.Danger,
        outline = GlassTokens.SpecularTopLeft,
        outlineVariant = GlassTokens.DividerHairline
    )
}

/**
 * Single root theme wrapper shared across launcher activities and dialog windows.
 * Centralizes color scheme, adaptive glass palette, haptics, reduced motion, animation speed,
 * and icon appearance invalidation in one place.
 */
@Composable
fun KansoTheme(
    prefs: LauncherPrefs,
    snapshot: SystemSnapshot,
    reducedMotion: Boolean = false,
    haptics: KansoHaptics? = null,
    iconResolver: AppIconResolver = NoOpAppIconResolver,
    iconAppearanceSignature: String = "",
    content: @Composable () -> Unit
) {
    val palette = rememberAdaptiveGlassPalette(
        snapshot = snapshot,
        amoledPureBlack = prefs.amoledPureBlack,
        glassBlurEnabled = prefs.glassBlurEnabled,
        scrimStrength = prefs.scrimStrength,
        glassTheme = prefs.glassTheme,
        glassTransparency = prefs.glassTransparency
    )
    val resolvedHaptics = haptics ?: rememberKansoHaptics(enabled = prefs.hapticsEnabled)
    val isAmoled = prefs.amoledPureBlack || prefs.glassTheme == GlassThemeMode.AMOLED

    MaterialTheme(
        colorScheme = kansoDarkColorScheme(palette = palette, amoled = isAmoled)
    ) {
        CompositionLocalProvider(
            LocalReducedMotion provides reducedMotion,
            LocalAnimationSpeed provides prefs.animationSpeed,
            LocalAdaptiveGlassPalette provides palette,
            LocalKansoHaptics provides resolvedHaptics,
            LocalAppIconResolver provides iconResolver,
            LocalAppIconAppearanceKey provides iconAppearanceSignature,
            LocalKansoIconStyle provides prefs.effectiveIconStyle,
            LocalKansoNotifications provides if (prefs.showNotificationBadges && snapshot.notificationAccessGranted) {
                snapshot.activeNotifications
            } else {
                emptyMap()
            },
            content = content
        )
    }
}

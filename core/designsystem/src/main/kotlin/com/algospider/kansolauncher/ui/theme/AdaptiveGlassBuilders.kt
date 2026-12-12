package com.algospider.kansolauncher.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.SystemSnapshot

/** Pure factory resolving the complete [AdaptiveGlassPalette] for any mode, wallpaper, and transparency. */
fun resolveAdaptiveGlassPalette(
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

    val fillAlphaScale = if (clampedTransparency >= 0.65f) {
        val t = ((clampedTransparency - 0.65f) / 0.35f).coerceIn(0f, 1f)
        lerpFloat(1.0f, 0.28f, t)
    } else {
        val t = ((0.65f - clampedTransparency) / 0.65f).coerceIn(0f, 1f)
        lerpFloat(1.0f, 1.95f, t)
    }
    val sheetAlphaScale = lerpFloat(0.56f, 1.24f, (1f - clampedTransparency).coerceIn(0f, 1f))
    val primaryTint = snapshot.wallpaperPrimaryArgb?.let { Color(it).copy(alpha = 1f) }
    val secondaryTint = snapshot.wallpaperSecondaryArgb?.let { Color(it).copy(alpha = 1f) }
    val combinedTint = when {
        primaryTint != null && secondaryTint != null -> lerp(primaryTint, secondaryTint, 0.25f)
        primaryTint != null -> primaryTint
        else -> secondaryTint
    }

    return when (effectiveTheme) {
        GlassThemeMode.AMOLED -> buildAmoledPalette(combinedTint)
        GlassThemeMode.LIQUID -> buildLiquidPalette(
            lightWallpaper = lightWallpaper,
            blurActive = blurActive,
            clampedScrim = clampedScrim,
            clampedTransparency = clampedTransparency,
            fillAlphaScale = fillAlphaScale,
            sheetAlphaScale = sheetAlphaScale,
            combinedTint = combinedTint
        )
        GlassThemeMode.OBSIDIAN -> buildObsidianPalette(
            lightWallpaper = lightWallpaper,
            blurActive = blurActive,
            clampedScrim = clampedScrim,
            fillAlphaScale = fillAlphaScale,
            sheetAlphaScale = sheetAlphaScale,
            combinedTint = combinedTint
        )
    }
}

private fun blendWallpaperGlassFill(
    base: Color,
    wallpaperTint: Color?,
    blendFraction: Float,
    maxLuminance: Float = 0.05f
): Color {
    if (wallpaperTint == null) return base
    val opaqueTint = wallpaperTint.copy(alpha = 1f)
    val opaqueBase = base.copy(alpha = 1f)
    val blended = lerp(opaqueBase, opaqueTint, blendFraction.coerceIn(0f, 0.25f))
    val lum = blended.luminance()
    val safeRgb = if (lum > maxLuminance && lum > 0f) {
        val scale = (maxLuminance / lum).coerceIn(0f, 1f)
        Color(
            red = blended.red * scale,
            green = blended.green * scale,
            blue = blended.blue * scale,
            alpha = 1f
        )
    } else {
        blended
    }
    return safeRgb.copy(alpha = base.alpha)
}

private fun Color.scaleAlpha(
    scale: Float,
    minAlpha: Float = 0.02f,
    maxAlpha: Float = 0.94f
): Color = copy(alpha = (alpha * scale).coerceIn(minAlpha, maxAlpha))

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction.coerceIn(0f, 1f)

private fun buildAmoledPalette(combinedTint: Color?): AdaptiveGlassPalette {
    val amoledRimGlow = if (combinedTint != null) {
        lerp(GlassTokens.Accent, combinedTint, 0.14f).copy(alpha = 0.80f)
    } else {
        GlassTokens.Accent.copy(alpha = 0.80f)
    }
    val amoledBrush = Brush.verticalGradient(
        0f to GlassTokens.CanvasAmoled,
        1f to GlassTokens.CanvasAmoled
    )
    return AdaptiveGlassPalette(
        isLightWallpaper = false,
        blurActive = false,
        panelFill = GlassTokens.AmoledPanelFill,
        subtlePillFill = GlassTokens.AmoledPillFill,
        controlFill = GlassTokens.AmoledElevatedFill.copy(alpha = 0.92f),
        elevatedFill = GlassTokens.AmoledElevatedFill,
        sheetFill = GlassTokens.AmoledSheetFill,
        dockFill = GlassTokens.AmoledDockFill,
        menuBarFill = GlassTokens.AmoledMenuBarFill,
        rimGlow = amoledRimGlow,
        innerHighlightAlpha = 0.06f,
        spotlightBackdrop = amoledBrush,
        homeScrim = amoledBrush,
        modalScrim = GlassTokens.ModalSheetScrim,
        dialogBackdropScrim = GlassTokens.DialogBackdropScrim,
        refractionFrost = 0.dp,
        refractionTint = Color.Transparent,
        textShadowAlpha = 0f,
        borderHighlightStrength = 0.85f
    )
}

private fun buildLiquidPalette(
    lightWallpaper: Boolean,
    blurActive: Boolean,
    clampedScrim: Float,
    clampedTransparency: Float,
    fillAlphaScale: Float,
    sheetAlphaScale: Float,
    combinedTint: Color?
): AdaptiveGlassPalette {
    val lightBoost = if (lightWallpaper) 0.14f else 0f
    val chromaStrength = if (blurActive) 0.16f else 0.12f

    val basePanelFill = if (lightWallpaper) GlassTokens.LiquidPanelFillLight else GlassTokens.LiquidPanelFill
    val baseSubtleFill = if (lightWallpaper) GlassTokens.LiquidPillFillLight else GlassTokens.LiquidPillFill
    val baseElevatedFill = if (lightWallpaper) GlassTokens.LiquidElevatedFillLight else GlassTokens.LiquidElevatedFill
    val baseSheetFill = if (lightWallpaper) GlassTokens.LiquidSheetFillLight else GlassTokens.LiquidSheetFill
    val baseDockFill = if (lightWallpaper) GlassTokens.LiquidDockFillLight else GlassTokens.LiquidDockFill
    val baseMenuBarFill = if (lightWallpaper) GlassTokens.LiquidMenuBarFillLight else GlassTokens.LiquidMenuBarFill

    val panelFill = blendWallpaperGlassFill(basePanelFill, combinedTint, chromaStrength)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.11f, maxAlpha = 0.90f)
    val subtleFill = blendWallpaperGlassFill(baseSubtleFill, combinedTint, chromaStrength * 0.9f)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.10f, maxAlpha = 0.86f)
    val controlFill = blendWallpaperGlassFill(baseSubtleFill, combinedTint, chromaStrength * 0.85f)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.18f, maxAlpha = 0.88f)
    val elevatedFill = blendWallpaperGlassFill(baseElevatedFill, combinedTint, chromaStrength)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.22f, maxAlpha = 0.92f)
    val sheetFill = blendWallpaperGlassFill(baseSheetFill, combinedTint, chromaStrength * 0.8f)
        .scaleAlpha(sheetAlphaScale, minAlpha = 0.48f, maxAlpha = 0.93f)
    val dockFill = blendWallpaperGlassFill(baseDockFill, combinedTint, chromaStrength)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.08f, maxAlpha = 0.88f)
    val menuBarFill = blendWallpaperGlassFill(baseMenuBarFill, combinedTint, chromaStrength * 0.95f)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.08f, maxAlpha = 0.86f)
    val rimGlow = if (combinedTint != null) {
        lerp(GlassTokens.Accent, combinedTint, 0.28f)
    } else {
        GlassTokens.Accent
    }

    val topVeilAlpha = ((0.08f + (clampedScrim * 0.28f)) + lightBoost * 0.35f).coerceIn(0.06f, 0.50f)
    val midVeilAlpha = (topVeilAlpha + 0.06f).coerceIn(0.10f, 0.56f)
    val bottomVeilAlpha = (topVeilAlpha + 0.12f).coerceIn(0.12f, 0.62f)
    val backdrop = Brush.verticalGradient(
        0f to GlassTokens.LiquidBackdropDarkTop.copy(alpha = topVeilAlpha),
        0.5f to GlassTokens.LiquidBackdropDarkMid.copy(alpha = midVeilAlpha),
        1f to GlassTokens.LiquidBackdropDarkBottom.copy(alpha = bottomVeilAlpha)
    )

    val homeScrim = Brush.verticalGradient(
        0.0f to GlassTokens.CanvasAmoled.copy(alpha = (clampedScrim * 0.24f + lightBoost * 0.35f).coerceAtMost(0.34f)),
        0.22f to Color.Transparent,
        0.84f to Color.Transparent,
        0.95f to GlassTokens.CanvasAmoled.copy(alpha = (clampedScrim * 0.14f + lightBoost * 0.2f).coerceAtMost(0.18f)),
        1.0f to GlassTokens.CanvasAmoled.copy(alpha = (clampedScrim * 0.20f + lightBoost * 0.2f).coerceAtMost(0.24f))
    )

    val refractionFrost = lerpFloat(
        KansoGlassPhysics.RefractionFrostLiquidMax.value,
        KansoGlassPhysics.RefractionFrostLiquidMin.value,
        clampedTransparency
    ).dp
    val refractionTint = panelFill.copy(alpha = (panelFill.alpha * 0.45f).coerceIn(0.04f, 0.15f))

    return AdaptiveGlassPalette(
        isLightWallpaper = lightWallpaper,
        blurActive = blurActive,
        panelFill = panelFill,
        subtlePillFill = subtleFill,
        controlFill = controlFill,
        elevatedFill = elevatedFill,
        sheetFill = sheetFill,
        dockFill = dockFill,
        menuBarFill = menuBarFill,
        rimGlow = rimGlow,
        innerHighlightAlpha = if (lightWallpaper) 0.20f else 0.17f,
        spotlightBackdrop = backdrop,
        homeScrim = homeScrim,
        modalScrim = GlassTokens.ModalSheetScrim.copy(alpha = lerpFloat(0.68f, 0.54f, clampedTransparency)),
        dialogBackdropScrim = GlassTokens.DialogBackdropScrim,
        refractionFrost = refractionFrost,
        refractionTint = refractionTint,
        textShadowAlpha = if (lightWallpaper) 0.88f else 0.78f,
        borderHighlightStrength = if (lightWallpaper) 1.24f else 1.15f
    )
}

private fun buildObsidianPalette(
    lightWallpaper: Boolean,
    blurActive: Boolean,
    clampedScrim: Float,
    fillAlphaScale: Float,
    sheetAlphaScale: Float,
    combinedTint: Color?
): AdaptiveGlassPalette {
    val lightBoost = if (lightWallpaper) 0.16f else 0f
    val effectiveScrim = (clampedScrim + if (clampedScrim > 0.02f) lightBoost else 0f).coerceIn(0f, 0.96f)
    val chromaStrength = if (blurActive) 0.11f else 0.08f

    val basePanelFill = when {
        !blurActive -> GlassTokens.GlassFillFallback
        lightWallpaper -> GlassTokens.ObsidianPanelFillLight
        else -> GlassTokens.GlassFill
    }
    val baseSubtleFill = when {
        !blurActive -> GlassTokens.GlassFillSubtleFallback
        lightWallpaper -> GlassTokens.ObsidianPillFillLight
        else -> GlassTokens.GlassFillSubtle
    }
    val baseElevatedFill = when {
        !blurActive -> GlassTokens.GlassFillElevatedFallback
        lightWallpaper -> GlassTokens.ObsidianElevatedFillLight
        else -> GlassTokens.GlassFillElevated
    }
    val baseSheetFill = if (!blurActive) GlassTokens.SheetGlassFillFallback else GlassTokens.SheetGlassFill
    val baseDockFill = when {
        !blurActive -> GlassTokens.DockGlassFillFallback
        lightWallpaper -> GlassTokens.ObsidianDockFillLight
        else -> GlassTokens.DockGlassFill
    }
    val baseMenuBarFill = when {
        !blurActive -> GlassTokens.MenuBarGlassFillFallback
        lightWallpaper -> GlassTokens.ObsidianMenuBarFillLight
        else -> GlassTokens.MenuBarGlassFill
    }

    val panelFill = blendWallpaperGlassFill(basePanelFill, combinedTint, chromaStrength)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.20f, maxAlpha = 0.94f)
    val subtleFill = blendWallpaperGlassFill(baseSubtleFill, combinedTint, chromaStrength * 0.85f)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.16f, maxAlpha = 0.90f)
    val controlFill = blendWallpaperGlassFill(baseSubtleFill, combinedTint, chromaStrength * 0.85f)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.24f, maxAlpha = 0.92f)
    val elevatedFill = blendWallpaperGlassFill(baseElevatedFill, combinedTint, chromaStrength)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.28f, maxAlpha = 0.95f)
    val sheetFill = blendWallpaperGlassFill(baseSheetFill, combinedTint, chromaStrength * 0.75f)
        .scaleAlpha(sheetAlphaScale, minAlpha = 0.65f, maxAlpha = 0.96f)
    val dockFill = blendWallpaperGlassFill(baseDockFill, combinedTint, chromaStrength)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.18f, maxAlpha = 0.94f)
    val menuBarFill = blendWallpaperGlassFill(baseMenuBarFill, combinedTint, chromaStrength * 0.9f)
        .scaleAlpha(fillAlphaScale, minAlpha = 0.16f, maxAlpha = 0.92f)
    val rimGlow = if (combinedTint != null) {
        lerp(GlassTokens.Accent, combinedTint, 0.22f)
    } else {
        GlassTokens.Accent
    }

    val backdrop = if (blurActive) {
        Brush.verticalGradient(
            0f to if (lightWallpaper) GlassTokens.ObsidianBackdropBlurLightTop else GlassTokens.ObsidianBackdropBlurDarkTop,
            0.5f to if (lightWallpaper) GlassTokens.ObsidianBackdropBlurLightMid else GlassTokens.ObsidianBackdropBlurDarkMid,
            1f to if (lightWallpaper) GlassTokens.ObsidianBackdropBlurLightBottom else GlassTokens.ObsidianBackdropBlurDarkBottom
        )
    } else {
        Brush.verticalGradient(
            0f to GlassTokens.ObsidianBackdropSolidTop,
            0.5f to GlassTokens.ObsidianBackdropSolidMid,
            1f to GlassTokens.ObsidianBackdropSolidBottom
        )
    }

    val homeScrim = Brush.verticalGradient(
        0.0f to GlassTokens.CanvasAmoled.copy(alpha = effectiveScrim * 0.68f),
        0.30f to GlassTokens.CanvasAmoled.copy(alpha = if (lightWallpaper) 0.16f else 0.04f),
        0.60f to GlassTokens.CanvasAmoled.copy(alpha = if (lightWallpaper) 0.18f else 0.08f),
        0.84f to GlassTokens.CanvasAmoled.copy(alpha = effectiveScrim * 0.82f),
        1.0f to GlassTokens.CanvasAmoled.copy(alpha = (effectiveScrim * 0.92f).coerceAtMost(0.92f))
    )

    return AdaptiveGlassPalette(
        isLightWallpaper = lightWallpaper,
        blurActive = blurActive,
        panelFill = panelFill,
        subtlePillFill = subtleFill,
        controlFill = controlFill,
        elevatedFill = elevatedFill,
        sheetFill = sheetFill,
        dockFill = dockFill,
        menuBarFill = menuBarFill,
        rimGlow = rimGlow,
        innerHighlightAlpha = when {
            !blurActive -> 0.10f
            lightWallpaper -> 0.16f
            else -> 0.14f
        },
        spotlightBackdrop = backdrop,
        homeScrim = homeScrim,
        modalScrim = GlassTokens.ModalSheetScrim,
        dialogBackdropScrim = GlassTokens.DialogBackdropScrim,
        refractionFrost = KansoGlassPhysics.RefractionFrostObsidian,
        refractionTint = panelFill.copy(alpha = 0.18f),
        textShadowAlpha = if (lightWallpaper) 0.78f else 0.62f,
        borderHighlightStrength = if (lightWallpaper) 1.15f else 1.0f
    )
}

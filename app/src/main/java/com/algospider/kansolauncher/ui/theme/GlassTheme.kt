package com.algospider.kansolauncher.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.SystemSnapshot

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
    const val PRESS_SCALE = 0.96f

    fun spotlightScaleInSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.90f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun finderScaleInSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun dockLiftSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )

    fun pressSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessHigh
    )

    fun tabTween(): FiniteAnimationSpec<Dp> = tween(durationMillis = 180)
}

val LocalReducedMotion = staticCompositionLocalOf { false }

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

@Immutable
data class AdaptiveGlassPalette(
    val isLightWallpaper: Boolean,
    val blurActive: Boolean,
    val panelFill: Color,
    val subtlePillFill: Color,
    val elevatedFill: Color,
    val sheetFill: Color,
    val dockFill: Color = GlassTokens.DockGlassFill,
    val menuBarFill: Color = GlassTokens.MenuBarGlassFill,
    val rimGlow: Color = GlassTokens.Accent,
    val innerHighlightAlpha: Float = 0.14f,
    val spotlightBackdrop: Brush,
    val homeScrim: Brush,
    val textShadowAlpha: Float,
    val borderHighlightStrength: Float
) {
    companion object {
        val Default = AdaptiveGlassPalette(
            isLightWallpaper = false,
            blurActive = true,
            panelFill = GlassTokens.GlassFill,
            subtlePillFill = GlassTokens.GlassFillSubtle,
            elevatedFill = GlassTokens.GlassFillElevated,
            sheetFill = GlassTokens.SheetGlassFill,
            dockFill = GlassTokens.DockGlassFill,
            menuBarFill = GlassTokens.MenuBarGlassFill,
            rimGlow = GlassTokens.Accent,
            innerHighlightAlpha = 0.14f,
            spotlightBackdrop = Brush.verticalGradient(
                0f to Color(0xB8070B10),
                0.5f to Color(0xC7080D14),
                1f to Color(0xDA05080D)
            ),
            homeScrim = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = 0.38f),
                0.32f to Color.Black.copy(alpha = 0.04f),
                0.62f to Color.Black.copy(alpha = 0.08f),
                0.85f to Color.Black.copy(alpha = 0.48f),
                1.0f to Color.Black.copy(alpha = 0.56f)
            ),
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
                color = Color.Black.copy(alpha = alpha),
                offset = Offset(0f, 1.5f),
                blurRadius = 6f
            )
        } else {
            null
        }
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
    val fillAlphaScale = if (clampedTransparency >= 0.65f) {
        val t = ((clampedTransparency - 0.65f) / 0.35f).coerceIn(0f, 1f)
        lerpFloat(1.0f, 0.08f, t)
    } else {
        val t = ((0.65f - clampedTransparency) / 0.65f).coerceIn(0f, 1f)
        lerpFloat(1.0f, 2.25f, t)
    }
    val sheetAlphaScale = lerpFloat(0.68f, 1.25f, (1f - clampedTransparency).coerceIn(0f, 1f))
    val primaryArgb = snapshot.wallpaperPrimaryArgb
    val secondaryArgb = snapshot.wallpaperSecondaryArgb

    return remember(effectiveTheme, lightWallpaper, blurActive, clampedScrim, clampedTransparency, primaryArgb, secondaryArgb) {
        val primaryTint = primaryArgb?.let { Color(it).copy(alpha = 1f) }
        val secondaryTint = secondaryArgb?.let { Color(it).copy(alpha = 1f) }
        val combinedTint = when {
            primaryTint != null && secondaryTint != null -> lerp(primaryTint, secondaryTint, 0.25f)
            primaryTint != null -> primaryTint
            else -> secondaryTint
        }

        if (effectiveTheme == GlassThemeMode.AMOLED) {
            val amoledRimGlow = if (combinedTint != null) {
                lerp(GlassTokens.Accent, combinedTint, 0.14f).copy(alpha = 0.80f)
            } else {
                GlassTokens.Accent.copy(alpha = 0.80f)
            }
            AdaptiveGlassPalette(
                isLightWallpaper = false,
                blurActive = false,
                panelFill = Color(0xFF0C1118),
                subtlePillFill = Color(0xFF0E141C),
                elevatedFill = Color(0xFF131B26),
                sheetFill = Color(0xFF0B1017),
                dockFill = Color(0xFF0A0F15),
                menuBarFill = Color(0xFF090D13),
                rimGlow = amoledRimGlow,
                innerHighlightAlpha = 0.06f,
                spotlightBackdrop = Brush.verticalGradient(
                    0f to Color.Black,
                    1f to Color.Black
                ),
                homeScrim = Brush.verticalGradient(
                    0f to Color.Black,
                    1f to Color.Black
                ),
                textShadowAlpha = 0f,
                borderHighlightStrength = 0.85f
            )
        } else if (effectiveTheme == GlassThemeMode.LIQUID) {
            val lightBoost = if (lightWallpaper) 0.14f else 0f
            val chromaStrength = if (blurActive) 0.16f else 0.12f

            val basePanelFill = if (lightWallpaper) Color(0x88101824) else GlassTokens.LiquidPanelFill
            val baseSubtleFill = if (lightWallpaper) Color(0x4E162231) else GlassTokens.LiquidPillFill
            val baseElevatedFill = if (lightWallpaper) Color(0x9E14202F) else GlassTokens.LiquidElevatedFill
            val baseSheetFill = if (lightWallpaper) Color(0xC60D1622) else GlassTokens.LiquidSheetFill
            val baseDockFill = if (lightWallpaper) Color(0x5E0E1824) else GlassTokens.LiquidDockFill
            val baseMenuBarFill = if (lightWallpaper) Color(0x520D1622) else GlassTokens.LiquidMenuBarFill

            val panelFill = blendWallpaperGlassFill(basePanelFill, combinedTint, chromaStrength)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.03f, maxAlpha = 0.92f)
            val subtleFill = blendWallpaperGlassFill(baseSubtleFill, combinedTint, chromaStrength * 0.9f)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.02f, maxAlpha = 0.88f)
            val elevatedFill = blendWallpaperGlassFill(baseElevatedFill, combinedTint, chromaStrength)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.06f, maxAlpha = 0.94f)
            val sheetFill = blendWallpaperGlassFill(baseSheetFill, combinedTint, chromaStrength * 0.8f)
                .scaleAlpha(sheetAlphaScale, minAlpha = 0.56f, maxAlpha = 0.95f)
            val dockFill = blendWallpaperGlassFill(baseDockFill, combinedTint, chromaStrength)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.02f, maxAlpha = 0.92f)
            val menuBarFill = blendWallpaperGlassFill(baseMenuBarFill, combinedTint, chromaStrength * 0.95f)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.02f, maxAlpha = 0.90f)
            val rimGlow = if (combinedTint != null) {
                lerp(GlassTokens.Accent, combinedTint, 0.28f)
            } else {
                GlassTokens.Accent
            }

            // Light transparent frosted veil so the live wallpaper shines right behind Finder & Spotlight
            val topVeilAlpha = ((0.06f + (clampedScrim * 0.30f)) + lightBoost * 0.35f).coerceIn(0.05f, 0.52f)
            val midVeilAlpha = (topVeilAlpha + 0.06f).coerceIn(0.08f, 0.58f)
            val bottomVeilAlpha = (topVeilAlpha + 0.12f).coerceIn(0.10f, 0.64f)
            val backdrop = Brush.verticalGradient(
                0f to Color(0xFF060B12).copy(alpha = topVeilAlpha),
                0.5f to Color(0xFF070D15).copy(alpha = midVeilAlpha),
                1f to Color(0xFF05080E).copy(alpha = bottomVeilAlpha)
            )

            // Keep bottom area crisp & transparent so bright wallpaper shines right below the Dock arch
            val homeScrim = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = (clampedScrim * 0.24f + lightBoost * 0.35f).coerceAtMost(0.34f)),
                0.22f to Color.Transparent,
                0.84f to Color.Transparent,
                0.95f to Color.Black.copy(alpha = (clampedScrim * 0.14f + lightBoost * 0.2f).coerceAtMost(0.18f)),
                1.0f to Color.Black.copy(alpha = (clampedScrim * 0.20f + lightBoost * 0.2f).coerceAtMost(0.24f))
            )

            AdaptiveGlassPalette(
                isLightWallpaper = lightWallpaper,
                blurActive = blurActive,
                panelFill = panelFill,
                subtlePillFill = subtleFill,
                elevatedFill = elevatedFill,
                sheetFill = sheetFill,
                dockFill = dockFill,
                menuBarFill = menuBarFill,
                rimGlow = rimGlow,
                innerHighlightAlpha = if (lightWallpaper) 0.24f else 0.20f,
                spotlightBackdrop = backdrop,
                homeScrim = homeScrim,
                textShadowAlpha = if (lightWallpaper) 0.88f else 0.78f,
                borderHighlightStrength = if (lightWallpaper) 1.32f else 1.22f
            )
        } else {
            val lightBoost = if (lightWallpaper) 0.16f else 0f
            val effectiveScrim = (clampedScrim + if (clampedScrim > 0.02f) lightBoost else 0f).coerceIn(0f, 0.96f)
            val chromaStrength = if (blurActive) 0.11f else 0.08f

            val basePanelFill = when {
                !blurActive -> GlassTokens.GlassFillFallback
                lightWallpaper -> Color(0xB80E1621)
                else -> GlassTokens.GlassFill
            }
            val baseSubtleFill = when {
                !blurActive -> GlassTokens.GlassFillSubtleFallback
                lightWallpaper -> Color(0xA60B121B)
                else -> GlassTokens.GlassFillSubtle
            }
            val baseElevatedFill = when {
                !blurActive -> GlassTokens.GlassFillElevatedFallback
                lightWallpaper -> Color(0xD4141E2B)
                else -> GlassTokens.GlassFillElevated
            }
            val baseSheetFill = if (!blurActive) {
                GlassTokens.SheetGlassFillFallback
            } else {
                GlassTokens.SheetGlassFill
            }
            val baseDockFill = when {
                !blurActive -> GlassTokens.DockGlassFillFallback
                lightWallpaper -> Color(0xBE0E1621)
                else -> GlassTokens.DockGlassFill
            }
            val baseMenuBarFill = when {
                !blurActive -> GlassTokens.MenuBarGlassFillFallback
                lightWallpaper -> Color(0xAE0D1520)
                else -> GlassTokens.MenuBarGlassFill
            }

            val panelFill = blendWallpaperGlassFill(basePanelFill, combinedTint, chromaStrength)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.05f, maxAlpha = 0.94f)
            val subtleFill = blendWallpaperGlassFill(baseSubtleFill, combinedTint, chromaStrength * 0.85f)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.04f, maxAlpha = 0.90f)
            val elevatedFill = blendWallpaperGlassFill(baseElevatedFill, combinedTint, chromaStrength)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.08f, maxAlpha = 0.95f)
            val sheetFill = blendWallpaperGlassFill(baseSheetFill, combinedTint, chromaStrength * 0.75f)
                .scaleAlpha(sheetAlphaScale, minAlpha = 0.65f, maxAlpha = 0.96f)
            val dockFill = blendWallpaperGlassFill(baseDockFill, combinedTint, chromaStrength)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.04f, maxAlpha = 0.94f)
            val menuBarFill = blendWallpaperGlassFill(baseMenuBarFill, combinedTint, chromaStrength * 0.9f)
                .scaleAlpha(fillAlphaScale, minAlpha = 0.04f, maxAlpha = 0.92f)
            val rimGlow = if (combinedTint != null) {
                lerp(GlassTokens.Accent, combinedTint, 0.22f)
            } else {
                GlassTokens.Accent
            }

            val backdrop = if (blurActive) {
                Brush.verticalGradient(
                    0f to Color(if (lightWallpaper) 0xCC070B10 else 0xB4070B10),
                    0.5f to Color(if (lightWallpaper) 0xD8080D14 else 0xC4080D14),
                    1f to Color(if (lightWallpaper) 0xE605080D else 0xD805080D)
                )
            } else {
                Brush.verticalGradient(
                    0f to Color(0xE0070B10),
                    0.5f to Color(0xEB070B10),
                    1f to Color(0xF205080D)
                )
            }

            val homeScrim = Brush.verticalGradient(
                0.0f to Color.Black.copy(alpha = effectiveScrim * 0.68f),
                0.30f to Color.Black.copy(alpha = if (lightWallpaper) 0.16f else 0.04f),
                0.60f to Color.Black.copy(alpha = if (lightWallpaper) 0.18f else 0.08f),
                0.84f to Color.Black.copy(alpha = effectiveScrim * 0.82f),
                1.0f to Color.Black.copy(alpha = (effectiveScrim * 0.92f).coerceAtMost(0.92f))
            )

            AdaptiveGlassPalette(
                isLightWallpaper = lightWallpaper,
                blurActive = blurActive,
                panelFill = panelFill,
                subtlePillFill = subtleFill,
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
                textShadowAlpha = if (lightWallpaper) 0.78f else 0.62f,
                borderHighlightStrength = if (lightWallpaper) 1.15f else 1.0f
            )
        }
    }
}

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

package com.algospider.kansolauncher.ui.setup

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.liquidGlass
import kotlin.math.roundToInt

@Composable
internal fun SetupAppearanceStep(
    prefs: LauncherPrefs,
    activeTheme: GlassThemeMode,
    rimGlow: Color,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    var lastBucket by remember { mutableIntStateOf(-1) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Liquid Glass clarity, tuned for focus.",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            Text(
                text = "Pick your surface finish, transparency, and Dock curve right over your wallpaper.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        // Theme selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Glass Surface",
                color = GlassTokens.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        cornerRadius = 14.dp,
                        fill = palette.panelFill,
                        rimGlow = rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.8.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.8f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                    )
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                GlassThemeMode.entries.forEach { mode ->
                    val selected = mode == activeTheme
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .testTag("setup_theme_${mode.id}")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                            .clickable(role = Role.Tab) {
                                haptics.threshold()
                                onUpdatePrefs {
                                    it.copy(
                                        glassTheme = mode,
                                        amoledPureBlack = mode == GlassThemeMode.AMOLED
                                    )
                                }
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = mode.label,
                            color = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (activeTheme != GlassThemeMode.AMOLED) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val pct = (prefs.glassTransparency * 100f).roundToInt()
                Text(
                    text = "Glass Transparency ($pct%)",
                    color = GlassTokens.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Slider(
                    value = prefs.glassTransparency,
                    onValueChange = { next ->
                        val bucket = (next * 20f).roundToInt()
                        if (bucket != lastBucket) {
                            lastBucket = bucket
                            haptics.tick()
                        }
                        onUpdatePrefs { it.copy(glassTransparency = next.coerceIn(0f, 1f)) }
                    },
                    valueRange = 0f..1f,
                    modifier = Modifier.testTag("setup_transparency_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = GlassTokens.Accent,
                        activeTrackColor = GlassTokens.Accent,
                        inactiveTrackColor = GlassTokens.DividerHairline
                    )
                )
            }
        }

        // Dock curve silhouette preset picker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Curved Dock Profile (-100% to +100%)",
                color = GlassTokens.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    Triple("Arch", 0.70f, "setup_curve_arch"),
                    Triple("Flat", 0.0f, "setup_curve_flat"),
                    Triple("Bowl", -0.75f, "setup_curve_bowl")
                )
                presets.forEach { (label, targetCurve, tag) ->
                    val isSelected = kotlin.math.abs(prefs.dockCurveStrength - targetCurve) < 0.22f
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tag)
                            .liquidGlass(
                                cornerRadius = 14.dp,
                                fill = if (isSelected) GlassTokens.AccentSubtle else palette.panelFill,
                                rimGlow = if (isSelected) GlassTokens.Accent else rimGlow.copy(alpha = 0.5f),
                                borderWidth = if (isSelected) 1.dp else 0.75.dp,
                                highlightStrength = if (isSelected) 1.15f else 0.7f,
                                innerHighlightAlpha = 0.14f
                            )
                            .clickable(role = Role.Button) {
                                haptics.threshold()
                                onUpdatePrefs { it.copy(dockCurveStrength = targetCurve) }
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .padding(horizontal = 6.dp)
                        ) {
                            val midY = size.height / 2f
                            val ctrlY = midY - (targetCurve * size.height * 0.42f)
                            val path = Path().apply {
                                moveTo(0f, midY)
                                quadraticTo(size.width / 2f, ctrlY, size.width, midY)
                            }
                            drawPath(
                                path = path,
                                color = if (isSelected) GlassTokens.Accent else GlassTokens.TextSecondary,
                                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        Text(
                            text = label,
                            color = if (isSelected) GlassTokens.Accent else GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SetupSystemBridgesStep(
    systemSnapshot: SystemSnapshot,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    val haptics = LocalKansoHaptics.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Connect Android system bridges",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            Text(
                text = "Optional permissions that unlock instant Home return, pinned shortcuts, Finder storage, and Android screen-time Dock sorting.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        SetupBridgeCard(
            icon = Icons.Rounded.Home,
            title = "Default Home Launcher",
            subtitle = if (systemSnapshot.isDefaultHome) {
                "Kanso holds ROLE_HOME — app shortcuts active"
            } else {
                "Set Kanso as Home for shortcuts & 1-tap Home navigation"
            },
            actionText = if (systemSnapshot.isDefaultHome) "Active" else "Set Home",
            isGranted = systemSnapshot.isDefaultHome,
            modifier = Modifier.testTag("setup_home_role"),
            onClick = {
                haptics.tap()
                onRequestDefaultHome()
            }
        )

        SetupBridgeCard(
            icon = Icons.Rounded.FolderOpen,
            title = "Finder Storage Access",
            subtitle = if (systemSnapshot.hasAllFilesAccess) {
                "Full storage ready in floating Finder"
            } else {
                "Allow All Files access so Finder browses internal storage cleanly"
            },
            actionText = if (systemSnapshot.hasAllFilesAccess) "Granted" else "Allow",
            isGranted = systemSnapshot.hasAllFilesAccess,
            modifier = Modifier.testTag("setup_all_files"),
            onClick = {
                haptics.tap()
                onRequestAllFilesAccess()
            }
        )

        SetupBridgeCard(
            icon = Icons.Rounded.BarChart,
            title = "App Usage Ranking Access",
            subtitle = if (systemSnapshot.hasUsageAccess) {
                "Active — Dock prioritizes your most-used Android apps"
            } else {
                "Optional permission so Android screen-time ranks your Dock wheel automatically"
            },
            actionText = if (systemSnapshot.hasUsageAccess) "Active" else "Allow",
            isGranted = systemSnapshot.hasUsageAccess,
            modifier = Modifier.testTag("setup_usage_access"),
            onClick = {
                haptics.tap()
                onRequestUsageAccess()
            }
        )
    }
}

@Composable
internal fun SetupGesturesStep(rimGlow: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Three fast ways to glide around",
                color = GlassTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 26.sp
            )
            Text(
                text = "No cluttered icons or hidden drawers — every flow starts cleanly from the Home canvas.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }

        SetupGestureRow(
            icon = Icons.Rounded.TouchApp,
            rimGlow = rimGlow,
            title = "Roll Dock & Drag Curve Handle",
            detail = "Slide the horizontal wheel to zoom any app; drag the small pill handle up or down to reshape -100% bowl to +100% arch."
        )

        SetupGestureRow(
            icon = Icons.Rounded.Search,
            rimGlow = rimGlow,
            title = "Swipe Up or Down → Spotlight",
            detail = "Swipe up for browse-first Spotlight, or pull down on wallpaper for keyboard-ready search, math (24*15%), and > commands."
        )

        SetupGestureRow(
            icon = Icons.Rounded.Tune,
            rimGlow = rimGlow,
            title = "Double-Tap Wallpaper → Settings",
            detail = "Double-tap any open wallpaper area (or type >kanso) for grouped Glass, Dock Height (Bottom–Top), and Finder controls."
        )
    }
}

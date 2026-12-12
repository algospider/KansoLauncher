package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.DockSortMode
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.IconPackInfo
import com.algospider.kansolauncher.domain.IconStyleMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.QuickPresetChip
import com.algospider.kansolauncher.ui.components.SettingSliderRow
import com.algospider.kansolauncher.ui.components.SettingToggleRow
import com.algospider.kansolauncher.ui.components.SettingsGroupCard
import com.algospider.kansolauncher.ui.components.SystemActionRow
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlin.math.roundToInt

@Composable
internal fun SettingsGlassSection(
    prefs: LauncherPrefs,
    activeTheme: GlassThemeMode,
    systemSnapshot: SystemSnapshot,
    installedIconPacks: List<IconPackInfo>,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    SettingsGroupCard(title = "Glass & Transparency") {
        Text(
            text = "Glass Theme",
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = when (activeTheme) {
                GlassThemeMode.LIQUID -> "Crystal transparent glass letting your wallpaper shine through"
                GlassThemeMode.OBSIDIAN -> "Deep smoked dark frost for extra contrast"
                GlassThemeMode.AMOLED -> "Pure black OLED canvas with zero wallpaper tint"
            },
            color = GlassTokens.TextSecondary,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .kansoGlass(
                    role = GlassSurfaceRole.Control,
                    cornerRadius = KansoRadii.Input
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GlassThemeMode.entries.forEach { mode ->
                val selected = mode == activeTheme
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_theme_${mode.id}")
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
        if (activeTheme != GlassThemeMode.AMOLED) {
            GlassHairline()
            SettingSliderRow(
                title = "Glass Transparency (${(prefs.glassTransparency * 100).roundToInt()}%)",
                subtitle = "Higher = crystal clear glass; lower = denser frosted tint",
                value = prefs.glassTransparency,
                valueRange = 0f..1f,
                hapticBuckets = 20,
                testTag = "settings_glass_transparency",
                onValueChange = { value ->
                    onUpdatePrefs { it.copy(glassTransparency = value.coerceIn(0f, 1f)) }
                }
            )
        }
        GlassHairline()
        SettingToggleRow(
            title = "Wallpaper blur",
            subtitle = if (systemSnapshot.crossWindowBlurEnabled) {
                "Hardware blur + panel frost behind Finder & Spotlight"
            } else {
                "Modal blur behind Finder & Spotlight panels"
            },
            checked = prefs.glassBlurEnabled && activeTheme != GlassThemeMode.AMOLED,
            modifier = Modifier.testTag("settings_glass_blur"),
            onCheckedChange = { enabled ->
                onUpdatePrefs {
                    val targetTheme = if (it.amoledPureBlack) GlassThemeMode.LIQUID else it.glassTheme
                    it.copy(
                        glassBlurEnabled = enabled,
                        glassTheme = targetTheme,
                        amoledPureBlack = false
                    )
                }
            }
        )
        if (activeTheme != GlassThemeMode.AMOLED) {
            SettingSliderRow(
                title = "Wallpaper Scrim (${(prefs.scrimStrength * 100).roundToInt()}%)",
                subtitle = "Edge & backdrop dimming (0% keeps wallpaper untouched)",
                value = prefs.scrimStrength,
                valueRange = 0f..0.95f,
                hapticBuckets = 19,
                testTag = "settings_scrim",
                onValueChange = { value ->
                    onUpdatePrefs { it.copy(scrimStrength = value.coerceIn(0f, 0.95f)) }
                }
            )
        }
        GlassHairline()
        val effectiveIconStyle = prefs.effectiveIconStyle
        Text(
            text = "Glass Icon Style",
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = when (effectiveIconStyle) {
                IconStyleMode.ORIGINAL -> "Full-color system icons or active icon pack"
                IconStyleMode.CLEAR -> "Translucent Liquid Glass tiles with crystal white etched glyphs"
                IconStyleMode.TINTED -> "Wallpaper-harmonized tinted glass tiles with luminous glyphs"
            },
            color = GlassTokens.TextSecondary,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .kansoGlass(
                    role = GlassSurfaceRole.Control,
                    cornerRadius = KansoRadii.Input
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconStyleMode.entries.forEach { style ->
                val selected = style == effectiveIconStyle
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_icon_style_${style.id}")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                        .clickable(role = Role.Tab) {
                            haptics.threshold()
                            onUpdatePrefs {
                                it.copy(
                                    iconStyle = style,
                                    monochromeIcons = style != IconStyleMode.ORIGINAL
                                )
                            }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = style.label,
                        color = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
        if (installedIconPacks.isNotEmpty() || prefs.iconPackPackage != null) {
            GlassHairline()
            Text(
                text = "Icon Pack",
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activePkg = prefs.iconPackPackage
                QuickPresetChip(
                    label = "System Default",
                    selected = activePkg == null,
                    modifier = Modifier.testTag("settings_icon_pack_default"),
                    onClick = { onUpdatePrefs { it.copy(iconPackPackage = null) } }
                )
                installedIconPacks.forEach { pack ->
                    QuickPresetChip(
                        label = pack.label,
                        selected = activePkg == pack.packageName,
                        modifier = Modifier.testTag("settings_icon_pack_${pack.packageName}"),
                        onClick = { onUpdatePrefs { it.copy(iconPackPackage = pack.packageName) } }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsDockSection(
    prefs: LauncherPrefs,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onOpenDockManager: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    SettingsGroupCard(title = "Curved Dock") {
        Text(
            text = "Dock App Order",
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = when (prefs.dockSortMode) {
                DockSortMode.SMART -> "Pinned favorites first, followed by your most-used apps"
                DockSortMode.MOST_USED -> "Orders the entire Dock wheel strictly by usage & screen time"
                DockSortMode.PINNED_ALPHA -> "Pinned favorites first, remaining apps alphabetical A–Z"
            },
            color = GlassTokens.TextSecondary,
            fontSize = 12.sp
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .kansoGlass(
                    role = GlassSurfaceRole.Control,
                    cornerRadius = KansoRadii.Input
                )
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DockSortMode.entries.forEach { mode ->
                val selected = mode == prefs.dockSortMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_dock_sort_${mode.id}")
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                        .clickable(role = Role.Tab) {
                            haptics.threshold()
                            onUpdatePrefs { it.copy(dockSortMode = mode) }
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
        SystemActionRow(
            icon = Icons.Rounded.ViewCarousel,
            title = "Manage Dock Apps & Usage",
            subtitle = "${prefs.pinnedKeys.size}/8 pinned · Reorder ▲/▼ & inspect most-used apps",
            actionLabel = "Manage",
            isActive = false,
            modifier = Modifier.testTag("settings_manage_dock"),
            onClick = onOpenDockManager
        )
        GlassHairline()
        Text(
            text = "Quick Curve & Position Presets",
            color = GlassTokens.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickPresetChip(
                label = "Bowl",
                selected = prefs.dockCurveStrength <= -0.50f,
                modifier = Modifier.weight(1f).testTag("settings_preset_bowl")
            ) {
                haptics.threshold()
                onUpdatePrefs { it.copy(dockCurveStrength = -0.65f) }
            }
            QuickPresetChip(
                label = "Flat",
                selected = kotlin.math.abs(prefs.dockCurveStrength) <= 0.08f,
                modifier = Modifier.weight(1f).testTag("settings_preset_flat")
            ) {
                haptics.threshold()
                onUpdatePrefs { it.copy(dockCurveStrength = 0f) }
            }
            QuickPresetChip(
                label = "Arch",
                selected = prefs.dockCurveStrength >= 0.50f,
                modifier = Modifier.weight(1f).testTag("settings_preset_arch")
            ) {
                haptics.threshold()
                onUpdatePrefs { it.copy(dockCurveStrength = 0.65f) }
            }
            QuickPresetChip(
                label = "Mid Height",
                selected = prefs.dockVerticalPosition in 0.44f..0.56f,
                modifier = Modifier.weight(1f).testTag("settings_preset_mid")
            ) {
                haptics.threshold()
                onUpdatePrefs { it.copy(dockVerticalPosition = 0.50f) }
            }
        }
        SettingSliderRow(
            title = "Dock Curve (${if ((prefs.dockCurveStrength * 100).roundToInt() > 0) "+" else ""}${(prefs.dockCurveStrength * 100).roundToInt()}%)",
            subtitle = "Drag Home curve handle or tune -100% bowl to +100% arch",
            value = prefs.dockCurveStrength,
            valueRange = -1f..1f,
            hapticBuckets = 20,
            testTag = "settings_dock_curve",
            onValueChange = { value ->
                onUpdatePrefs { it.copy(dockCurveStrength = value.coerceIn(-1f, 1f)) }
            }
        )
        val verticalPct = (prefs.dockVerticalPosition.coerceIn(0f, 1f) * 100f).roundToInt()
        val verticalTag = when {
            verticalPct <= 2 -> "Bottom"
            verticalPct >= 98 -> "Top"
            verticalPct in 48..52 -> "Middle · $verticalPct%"
            else -> "$verticalPct%"
        }
        SettingSliderRow(
            title = "Dock Height ($verticalTag)",
            subtitle = "Move the Dock freely from bottom (0%) to top (100%)",
            value = prefs.dockVerticalPosition.coerceIn(0f, 1f),
            valueRange = 0f..1f,
            hapticBuckets = 20,
            testTag = "settings_dock_height",
            onValueChange = { value ->
                onUpdatePrefs { it.copy(dockVerticalPosition = value.coerceIn(0f, 1f)) }
            }
        )
        SettingSliderRow(
            title = "Dock Center Zoom (${(prefs.dockCenterZoom * 100).roundToInt()}%)",
            subtitle = "Adjust magnification of the focused center Dock icon",
            value = prefs.dockCenterZoom,
            valueRange = 1.0f..1.65f,
            hapticBuckets = 13,
            testTag = "settings_dock_zoom",
            onValueChange = { value ->
                onUpdatePrefs { it.copy(dockCenterZoom = value.coerceIn(1.0f, 1.65f)) }
            }
        )
        SettingSliderRow(
            title = "Dock Icon Size (${(prefs.dockIconScale * 100).roundToInt()}%)",
            subtitle = "Resize overall Dock app icons and glass ribbon height",
            value = prefs.dockIconScale,
            valueRange = 0.85f..1.15f,
            hapticBuckets = 6,
            testTag = "settings_dock_icon_scale",
            onValueChange = { value ->
                onUpdatePrefs { it.copy(dockIconScale = value.coerceIn(0.85f, 1.15f)) }
            }
        )
        GlassHairline()
        SettingToggleRow(
            title = "Usage-weighted wheel rolling",
            subtitle = "Gently cushions top & pinned favorites while skimming faster past rarely used apps",
            checked = prefs.dockSmartFriction,
            modifier = Modifier.testTag("settings_dock_smart_friction"),
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(dockSmartFriction = enabled) }
            }
        )
        SettingToggleRow(
            title = "Show focused app name badge",
            subtitle = "Float the centered app label pill while rolling the Dock wheel",
            checked = prefs.showDockCenterLabel,
            modifier = Modifier.testTag("settings_dock_label"),
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(showDockCenterLabel = enabled) }
            }
        )
        SettingToggleRow(
            title = "Finder button in Dock",
            subtitle = "Show File System Finder on the left Dock end (still reachable via >finder)",
            checked = prefs.showDockFinder,
            modifier = Modifier.testTag("settings_dock_finder"),
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(showDockFinder = enabled) }
            }
        )
        SettingToggleRow(
            title = "Spotlight button in Dock",
            subtitle = "Show Search button on the right Dock end (swipe up always opens Spotlight)",
            checked = prefs.showDockSpotlight,
            modifier = Modifier.testTag("settings_dock_spotlight"),
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(showDockSpotlight = enabled) }
            }
        )
    }
}

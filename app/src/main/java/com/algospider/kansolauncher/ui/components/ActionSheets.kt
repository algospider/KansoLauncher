package com.algospider.kansolauncher.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.LocalReducedMotion
import com.algospider.kansolauncher.ui.theme.liquidGlass
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun AppActionsSheet(
    overlay: LauncherOverlay.AppActions,
    prefs: LauncherPrefs,
    maxPinned: Int,
    isDefaultHome: Boolean,
    iconCache: AppIconCache,
    onPinToggle: (AppEntry) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onShortcutClick: (AppShortcutSummary, LaunchBounds?) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onHideApp: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalKansoHaptics.current
    val target = overlay.app
    val pinnedIdx = prefs.pinnedKeys.indexOf(target.key)
    val isPinned = pinnedIdx >= 0
    val dockFull = !isPinned && prefs.pinnedKeys.size >= maxPinned

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetFill,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("app_actions_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(spring(dampingRatio = 0.9f))
                        }
                    )
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            cornerRadius = 16.dp,
                            fill = palette.subtlePillFill,
                            rimGlow = palette.rimGlow,
                            borderWidth = 0.75.dp,
                            highlightStrength = palette.borderHighlightStrength * 0.75f,
                            innerHighlightAlpha = palette.innerHighlightAlpha * 0.8f
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppIconBadge(
                        app = target,
                        iconCache = iconCache,
                        size = 40.dp,
                        cornerRadius = 10.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = target.label,
                                color = GlassTokens.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (target.profileType != ProfileType.PERSONAL) {
                                ProfileTag(target.profileType)
                            }
                        }
                        Text(
                            text = target.packageName,
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                when {
                    overlay.isLoadingShortcuts -> {
                        Text(
                            text = "Loading app shortcuts…",
                            color = GlassTokens.TextMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        GlassHairline()
                    }
                    !isDefaultHome -> {
                        Text(
                            text = "Set Kanso as Home to unlock app shortcuts",
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        GlassHairline()
                    }
                    overlay.shortcuts.isNotEmpty() -> {
                        Text(
                            text = "Shortcuts",
                            color = GlassTokens.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                        overlay.shortcuts.take(5).forEach { shortcut ->
                            var rowBounds by remember { mutableStateOf<LaunchBounds?>(null) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInWindow()
                                        rowBounds = LaunchBounds(
                                            rect.left.roundToInt(),
                                            rect.top.roundToInt(),
                                            rect.right.roundToInt(),
                                            rect.bottom.roundToInt()
                                        )
                                    }
                                    .clickable { onShortcutClick(shortcut, rowBounds) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowOutward,
                                    contentDescription = null,
                                    tint = GlassTokens.Accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = shortcut.longLabel ?: shortcut.shortLabel,
                                    color = GlassTokens.TextPrimary,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        GlassHairline()
                    }
                    else -> {
                        GlassHairline()
                    }
                }

                if (isPinned && pinnedIdx > 0) {
                    SheetActionRow(
                        label = "Move Left in Dock",
                        leadingIcon = Icons.Rounded.ChevronLeft,
                        modifier = Modifier.testTag("sheet_move_left")
                    ) {
                        onMovePinned(target.key, -1)
                        onDismiss()
                    }
                }
                if (isPinned && pinnedIdx < prefs.pinnedKeys.lastIndex) {
                    SheetActionRow(
                        label = "Move Right in Dock",
                        leadingIcon = Icons.Rounded.ChevronRight,
                        modifier = Modifier.testTag("sheet_move_right")
                    ) {
                        onMovePinned(target.key, 1)
                        onDismiss()
                    }
                }

                val pinLabel = when {
                    isPinned -> "Unpin from Dock"
                    dockFull -> "Dock full (${prefs.pinnedKeys.size}/$maxPinned)"
                    else -> "Pin to Dock (${prefs.pinnedKeys.size}/$maxPinned)"
                }
                SheetActionRow(
                    label = pinLabel,
                    textColor = if (dockFull) GlassTokens.TextMuted else GlassTokens.TextPrimary,
                    modifier = Modifier.testTag("sheet_pin_action")
                ) {
                    onPinToggle(target)
                    if (!dockFull) onDismiss()
                }

                SheetActionRow(
                    label = "App Info",
                    modifier = Modifier.testTag("sheet_app_info")
                ) {
                    haptics.tap()
                    onAppInfo(target)
                }

                SheetActionRow(
                    label = "Hide from Kanso",
                    modifier = Modifier.testTag("sheet_hide_app")
                ) {
                    onHideApp(target)
                }

                SheetActionRow(
                    label = "Uninstall",
                    textColor = GlassTokens.Danger,
                    showDivider = false,
                    modifier = Modifier.testTag("sheet_uninstall")
                ) {
                    haptics.threshold()
                    onUninstall(target)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun SettingsSheet(
    prefs: LauncherPrefs,
    hiddenApps: List<AppEntry>,
    systemSnapshot: SystemSnapshot,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onRestoreHiddenApp: (String) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalKansoHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetFill,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("settings_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateContentSize(spring(dampingRatio = 0.9f))
                        }
                    )
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Kanso Settings",
                        color = GlassTokens.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(GlassTokens.AccentSubtle)
                            .clickable(role = Role.Button) {
                                haptics.tap()
                                onDismiss()
                            }
                            .testTag("settings_done_button")
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Done",
                            color = GlassTokens.Accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "Double-tap wallpaper · Swipe up Spotlight · >kanso · >finder",
                    color = GlassTokens.TextSecondary,
                    fontSize = 12.sp
                )
                GlassHairline()

                val activeTheme = if (prefs.amoledPureBlack) GlassThemeMode.AMOLED else prefs.glassTheme

                // Group 1: Glass & Transparency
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
                            .liquidGlass(
                                cornerRadius = 14.dp,
                                fill = palette.panelFill,
                                rimGlow = palette.rimGlow.copy(alpha = 0.45f),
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
                }

                // Group 2: Curved Dock
                SettingsGroupCard(title = "Curved Dock") {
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

                // Group 3: Spotlight & Finder
                SettingsGroupCard(title = "Spotlight & Finder") {
                    Text(
                        text = "Spotlight App Sort",
                        color = GlassTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = when (prefs.sortMode) {
                            AppSortMode.SMART -> "Prioritize frequent and recently used apps first"
                            AppSortMode.ALPHA -> "Strict A–Z order with quick letter scrubber rail"
                            AppSortMode.RECENT -> "Ordered strictly by most recent app launches"
                        },
                        color = GlassTokens.TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                cornerRadius = 14.dp,
                                fill = palette.panelFill,
                                rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                                borderWidth = 0.8.dp,
                                highlightStrength = palette.borderHighlightStrength * 0.8f,
                                innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                            )
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AppSortMode.entries.forEach { mode ->
                            val selected = mode == prefs.sortMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_spotlight_sort_${mode.id}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                                    .clickable(role = Role.Tab) {
                                        haptics.threshold()
                                        onUpdatePrefs { it.copy(sortMode = mode) }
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

                    SettingToggleRow(
                        title = "Auto-launch single search match",
                        subtitle = "Launch when typing expands to 1 matching app (2+ chars)",
                        checked = prefs.autoLaunchSingleMatch,
                        modifier = Modifier.testTag("settings_auto_launch"),
                        onCheckedChange = { enabled ->
                            onUpdatePrefs { it.copy(autoLaunchSingleMatch = enabled) }
                        }
                    )

                    SettingToggleRow(
                        title = "Auto-open keyboard in Spotlight",
                        subtitle = "Start typing immediately when Spotlight opens",
                        checked = prefs.autoOpenKeyboard,
                        modifier = Modifier.testTag("settings_auto_keyboard"),
                        onCheckedChange = { enabled ->
                            onUpdatePrefs { it.copy(autoOpenKeyboard = enabled) }
                        }
                    )

                    GlassHairline()

                    Text(
                        text = "Finder Default Layout",
                        color = GlassTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                cornerRadius = 14.dp,
                                fill = palette.panelFill,
                                rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                                borderWidth = 0.8.dp,
                                highlightStrength = palette.borderHighlightStrength * 0.8f,
                                innerHighlightAlpha = palette.innerHighlightAlpha * 0.6f
                            )
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FinderViewMode.entries.forEach { mode ->
                            val selected = mode == prefs.finderViewMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_finder_view_${mode.id}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                                    .clickable(role = Role.Tab) {
                                        haptics.threshold()
                                        onUpdatePrefs { it.copy(finderViewMode = mode) }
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

                    SettingToggleRow(
                        title = "Show hidden files in Finder",
                        subtitle = "Include dotfiles starting with . across directories",
                        checked = prefs.finderShowHidden,
                        modifier = Modifier.testTag("settings_finder_hidden"),
                        onCheckedChange = { enabled ->
                            onUpdatePrefs { it.copy(finderShowHidden = enabled) }
                        }
                    )
                }

                // Group 4: Gestures & System
                SettingsGroupCard(title = "Gestures & System") {
                    SettingToggleRow(
                        title = "Date pill on Home",
                        subtitle = "Show top-left calendar pill (hide for bare wallpaper + Dock)",
                        checked = prefs.showHomeDatePill,
                        modifier = Modifier.testTag("settings_home_date_pill"),
                        onCheckedChange = { enabled ->
                            onUpdatePrefs { it.copy(showHomeDatePill = enabled) }
                        }
                    )

                    SettingToggleRow(
                        title = "Haptic feedback",
                        subtitle = "Crisp mechanical ticks on Dock wheel, gestures, and controls",
                        checked = prefs.hapticsEnabled,
                        modifier = Modifier.testTag("settings_haptics"),
                        onCheckedChange = { enabled ->
                            onUpdatePrefs { it.copy(hapticsEnabled = enabled) }
                        }
                    )

                    if (systemSnapshot.airBridgeInstalled) {
                        SettingToggleRow(
                            title = "Show AirBridge status pill",
                            subtitle = "Live wireless Mac sync pill on Home",
                            checked = prefs.showAirBridgePill,
                            modifier = Modifier.testTag("settings_airbridge_pill"),
                            onCheckedChange = { enabled ->
                                onUpdatePrefs { it.copy(showAirBridgePill = enabled) }
                            }
                        )
                    }

                    GlassHairline()

                    SystemActionRow(
                        icon = Icons.Rounded.Home,
                        title = "Default Home Launcher",
                        subtitle = if (systemSnapshot.isDefaultHome) {
                            "Active — app shortcuts and quick Home return enabled"
                        } else {
                            "Set Kanso as Home to enable app shortcuts"
                        },
                        actionLabel = if (systemSnapshot.isDefaultHome) "Active" else "Set Home",
                        isActive = systemSnapshot.isDefaultHome,
                        modifier = Modifier.testTag("settings_default_home"),
                        onClick = {
                            haptics.tap()
                            onRequestDefaultHome()
                        }
                    )

                    GlassHairline()

                    SystemActionRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "Notification Shade Helper",
                        subtitle = if (systemSnapshot.accessibilityShadeEnabled) {
                            "Active — swipe down expands notifications cleanly"
                        } else {
                            "Optional accessibility action for swipe-down. On Android 13+, allow restricted settings in App Info → ⋮ if grayed out."
                        },
                        actionLabel = if (systemSnapshot.accessibilityShadeEnabled) "Active" else "Enable",
                        isActive = systemSnapshot.accessibilityShadeEnabled,
                        modifier = Modifier.testTag("settings_accessibility_shade"),
                        onClick = {
                            haptics.tap()
                            onOpenAccessibilitySettings()
                        }
                    )

                    GlassHairline()

                    SystemActionRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Welcome & Setup Guide",
                        subtitle = "Review gestures, glass styles, and system permissions",
                        actionLabel = "Open",
                        isActive = false,
                        modifier = Modifier.testTag("settings_replay_setup"),
                        onClick = {
                            haptics.tap()
                            onOpenSetup()
                        }
                    )
                }

                if (hiddenApps.isNotEmpty()) {
                    GlassHairline()
                    Text(
                        text = "Hidden apps (${hiddenApps.size} — tap to restore)",
                        color = GlassTokens.TextSecondary,
                        fontSize = 12.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        hiddenApps.forEach { ha ->
                            Box(
                                modifier = Modifier
                                    .liquidGlass(
                                        cornerRadius = 99.dp,
                                        fill = GlassTokens.AccentSubtle,
                                        rimGlow = palette.rimGlow,
                                        borderWidth = 0.75.dp,
                                        highlightStrength = 0.8f,
                                        innerHighlightAlpha = 0.1f
                                    )
                                    .clickable(role = Role.Button) {
                                        onRestoreHiddenApp(ha.key)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = ha.label,
                                    color = GlassTokens.Accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = GlassTokens.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    cornerRadius = 18.dp,
                    fill = palette.subtlePillFill,
                    rimGlow = palette.rimGlow.copy(alpha = 0.7f),
                    borderWidth = 0.75.dp,
                    highlightStrength = palette.borderHighlightStrength * 0.75f,
                    innerHighlightAlpha = palette.innerHighlightAlpha * 0.75f
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun SheetLiquidDragHandle(rimGlow: Color) {
    Box(
        modifier = Modifier
            .padding(top = 12.dp, bottom = 8.dp)
            .size(width = 38.dp, height = 4.dp)
            .clip(CircleShape)
            .background(rimGlow.copy(alpha = 0.32f))
    )
}

@Composable
private fun ProfileTag(profileType: ProfileType) {
    val label = if (profileType == ProfileType.WORK) "Work" else "Private"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(GlassTokens.AccentSubtle)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = GlassTokens.Accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SheetActionRow(
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    textColor: Color = GlassTokens.TextPrimary,
    showDivider: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label,
            color = textColor,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
    if (showDivider) GlassHairline()
}

@Composable
private fun SystemActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isActive) GlassTokens.Live else GlassTokens.Accent,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(99.dp))
                .background(if (isActive) GlassTokens.Live.copy(alpha = 0.16f) else GlassTokens.AccentSubtle)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = actionLabel,
                color = if (isActive) GlassTokens.Live else GlassTokens.Accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { next ->
                haptics.threshold()
                onCheckedChange(next)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = GlassTokens.AccentOnFill,
                checkedTrackColor = GlassTokens.Accent
            )
        )
    }
}

@Composable
private fun SettingSliderRow(
    title: String,
    subtitle: String?,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    hapticBuckets: Int,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-4f)
    var lastBucket by remember(testTag) {
        mutableIntStateOf((((value - valueRange.start) / span) * hapticBuckets).roundToInt())
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            style = TextStyle(fontFeatureSettings = "tnum")
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = { next ->
                val clamped = next.coerceIn(valueRange.start, valueRange.endInclusive)
                val bucket = (((clamped - valueRange.start) / span) * hapticBuckets).roundToInt()
                if (bucket != lastBucket) {
                    lastBucket = bucket
                    if (bucket == 0 || bucket == hapticBuckets || bucket == hapticBuckets / 2) {
                        haptics.threshold()
                    } else {
                        haptics.tick()
                    }
                }
                onValueChange(clamped)
            },
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = GlassTokens.Accent,
                activeTrackColor = GlassTokens.Accent
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun FileActionsSheet(
    item: FileItem,
    onOpen: (FileItem) -> Unit,
    onOpenWith: (FileItem) -> Unit,
    onShare: (FileItem) -> Unit,
    onCopyPath: (FileItem) -> Unit,
    onRename: (FileItem, String) -> Unit,
    onDelete: (FileItem) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    var showRenameDialog by remember(item.path) { mutableStateOf(false) }
    var renameText by remember(item.path) { mutableStateOf(item.name) }
    var confirmDelete by remember(item.path) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetFill,
        scrimColor = Color.Black.copy(alpha = 0.56f),
        dragHandle = { SheetLiquidDragHandle(palette.rimGlow) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { testTagsAsResourceId = true }
                .testTag("file_actions_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(
                            cornerRadius = 16.dp,
                            fill = palette.subtlePillFill,
                            rimGlow = palette.rimGlow,
                            borderWidth = 0.75.dp,
                            highlightStrength = palette.borderHighlightStrength * 0.75f,
                            innerHighlightAlpha = palette.innerHighlightAlpha * 0.8f
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FinderEntryIcon(item = item, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            color = GlassTokens.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = if (item.isDirectory) {
                            val count = item.childCount
                            if (count != null) "$count items · Folder" else "Folder"
                        } else {
                            FinderEngine.formatFileSize(item.sizeBytes)
                        }
                        Text(
                            text = "$meta · ${item.path}",
                            color = GlassTokens.TextSecondary,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                SheetActionRow(
                    label = if (item.isDirectory) "Open Folder" else "Open",
                    leadingIcon = Icons.Rounded.FolderOpen,
                    modifier = Modifier.testTag("file_action_open")
                ) {
                    onOpen(item)
                    onDismiss()
                }

                if (!item.isDirectory) {
                    SheetActionRow(
                        label = "Open With…",
                        leadingIcon = Icons.Rounded.ArrowOutward,
                        modifier = Modifier.testTag("file_action_open_with")
                    ) {
                        onOpenWith(item)
                    }
                    SheetActionRow(
                        label = "Share",
                        leadingIcon = Icons.Rounded.Share,
                        modifier = Modifier.testTag("file_action_share")
                    ) {
                        onShare(item)
                    }
                }

                SheetActionRow(
                    label = "Rename",
                    leadingIcon = Icons.Rounded.DriveFileRenameOutline,
                    modifier = Modifier.testTag("file_action_rename")
                ) {
                    haptics.tap()
                    renameText = item.name
                    showRenameDialog = true
                }

                SheetActionRow(
                    label = "Copy Path",
                    leadingIcon = Icons.Rounded.ContentCopy,
                    modifier = Modifier.testTag("file_action_copy_path")
                ) {
                    onCopyPath(item)
                }

                SheetActionRow(
                    label = if (confirmDelete) "Confirm Delete '${item.name}'" else "Delete",
                    leadingIcon = Icons.Rounded.DeleteOutline,
                    textColor = GlassTokens.Danger,
                    showDivider = false,
                    modifier = Modifier.testTag("file_action_delete")
                ) {
                    if (confirmDelete) {
                        haptics.confirm()
                        onDelete(item)
                    } else {
                        haptics.threshold()
                        confirmDelete = true
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = palette.sheetFill,
            titleContentColor = GlassTokens.TextPrimary,
            textContentColor = GlassTokens.TextSecondary,
            title = { Text("Rename") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("New name") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GlassTokens.Accent,
                        unfocusedBorderColor = GlassTokens.SpecularTopLeft,
                        focusedLabelColor = GlassTokens.Accent,
                        unfocusedLabelColor = GlassTokens.TextSecondary,
                        focusedTextColor = GlassTokens.TextPrimary,
                        unfocusedTextColor = GlassTokens.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                val trimmed = renameText.trim()
                TextButton(
                    enabled = trimmed.isNotEmpty(),
                    onClick = {
                        haptics.confirm()
                        showRenameDialog = false
                        onRename(item, trimmed)
                    }
                ) {
                    Text(
                        text = "Save",
                        color = if (trimmed.isNotEmpty()) GlassTokens.Accent else GlassTokens.TextMuted
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = GlassTokens.TextSecondary)
                }
            }
        )
    }
}

package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.HomeDoubleTapAction
import com.algospider.kansolauncher.domain.HomeSwipeDownAction
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.QuickPresetChip
import com.algospider.kansolauncher.ui.components.SettingSliderRow
import com.algospider.kansolauncher.ui.components.SettingToggleRow
import com.algospider.kansolauncher.ui.components.SettingsGroupCard
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun SettingsSpotlightAndFinderSection(
    prefs: LauncherPrefs,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit
) {
    val haptics = LocalKansoHaptics.current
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
                .kansoGlass(
                    role = GlassSurfaceRole.Control,
                    cornerRadius = KansoRadii.Input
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
                .kansoGlass(
                    role = GlassSurfaceRole.Control,
                    cornerRadius = KansoRadii.Input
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
}

@Composable
internal fun SettingsGesturesAndSystemSection(
    prefs: LauncherPrefs,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    SettingsGroupCard(title = "Gestures & Motion") {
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
            title = "Now Playing pill on Home",
            subtitle = "Show compact media controls when music or podcasts play (uses Notification Access)",
            checked = prefs.showHomeMediaPill,
            modifier = Modifier.testTag("settings_home_media_pill"),
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(showHomeMediaPill = enabled) }
            }
        )
        GlassHairline()
        Text(
            text = "Double-tap Wallpaper",
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeDoubleTapAction.entries.forEach { action ->
                QuickPresetChip(
                    label = action.label,
                    selected = prefs.homeDoubleTapAction == action,
                    modifier = Modifier.weight(1f).testTag("settings_double_tap_${action.id}")
                ) {
                    haptics.threshold()
                    onUpdatePrefs { it.copy(homeDoubleTapAction = action) }
                }
            }
        }
        Text(
            text = "Swipe Down on Home",
            color = GlassTokens.TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeSwipeDownAction.entries.forEach { action ->
                QuickPresetChip(
                    label = action.label,
                    selected = prefs.homeSwipeDownAction == action,
                    modifier = Modifier.weight(1f).testTag("settings_swipe_down_${action.id}")
                ) {
                    haptics.threshold()
                    onUpdatePrefs { it.copy(homeSwipeDownAction = action) }
                }
            }
        }
        GlassHairline()
        val speedPct = (prefs.animationSpeed.coerceIn(0.35f, 1.50f) * 100f).roundToInt()
        val speedLabel = when {
            prefs.animationSpeed <= 0.50f -> "Slow Cinema"
            prefs.animationSpeed <= 0.85f -> "Mechanical"
            else -> "Crisp Fast"
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickPresetChip(
                label = "Slow 40%",
                selected = abs(prefs.animationSpeed - 0.40f) < 0.08f,
                modifier = Modifier.weight(1f).testTag("settings_speed_slow")
            ) {
                haptics.mechanicalDetent()
                onUpdatePrefs { it.copy(animationSpeed = 0.40f) }
            }
            QuickPresetChip(
                label = "Mechanical 65%",
                selected = abs(prefs.animationSpeed - 0.65f) < 0.08f,
                modifier = Modifier.weight(1f).testTag("settings_speed_balanced")
            ) {
                haptics.mechanicalDetent()
                onUpdatePrefs { it.copy(animationSpeed = 0.65f) }
            }
            QuickPresetChip(
                label = "Crisp 115%",
                selected = abs(prefs.animationSpeed - 1.15f) < 0.12f,
                modifier = Modifier.weight(1f).testTag("settings_speed_fast")
            ) {
                haptics.mechanicalDetent()
                onUpdatePrefs { it.copy(animationSpeed = 1.15f) }
            }
        }
        SettingSliderRow(
            title = "Animation Speed ($speedPct% · $speedLabel)",
            subtitle = "Slow down transitions to watch transformations step by step or speed up to 150%",
            value = prefs.animationSpeed.coerceIn(0.35f, 1.50f),
            valueRange = 0.35f..1.50f,
            hapticBuckets = 23,
            testTag = "settings_animation_speed",
            onValueChange = { value ->
                onUpdatePrefs { it.copy(animationSpeed = value.coerceIn(0.35f, 1.50f)) }
            }
        )
        GlassHairline()
        SettingToggleRow(
            title = "Haptic feedback",
            subtitle = "Mechanical LRA latches on Dock wheel, portals, sliders, and bounds",
            checked = prefs.hapticsEnabled,
            modifier = Modifier.testTag("settings_haptics"),
            onCheckedChange = { enabled ->
                onUpdatePrefs { it.copy(hapticsEnabled = enabled) }
            }
        )
    }
}

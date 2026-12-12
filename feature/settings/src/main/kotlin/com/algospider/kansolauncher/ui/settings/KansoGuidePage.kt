package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.QuickPresetChip
import com.algospider.kansolauncher.ui.components.SettingsGroupCard
import com.algospider.kansolauncher.ui.components.SystemActionRow
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics

private enum class GuideTopic(val id: String, val label: String) {
    ALL("all", "All"),
    FIXES("fixes", "Fixes"),
    DOCK("dock", "Dock"),
    GESTURES("gestures", "Gestures"),
    SPOTLIGHT("spotlight", "Spotlight"),
    FINDER("finder", "Finder"),
    GLASS("glass", "Glass")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun KansoGuidePage(
    systemSnapshot: SystemSnapshot,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenSetup: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    var selectedTopic by rememberSaveable { mutableStateOf(GuideTopic.ALL) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GuideTopic.entries.forEach { topic ->
                QuickPresetChip(
                    label = topic.label,
                    selected = selectedTopic == topic,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp)
                        .testTag("guide_filter_${topic.id}"),
                    onClick = {
                        haptics.tick()
                        selectedTopic = topic
                    }
                )
            }
        }

        if (selectedTopic == GuideTopic.ALL || selectedTopic == GuideTopic.FIXES) {
            GuideDiagnosticsAndFixesCard(
                systemSnapshot = systemSnapshot,
                onRequestDefaultHome = onRequestDefaultHome,
                onRequestAllFilesAccess = onRequestAllFilesAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onRequestNotificationAccess = onRequestNotificationAccess
            )
        }

        if (selectedTopic == GuideTopic.ALL || selectedTopic == GuideTopic.DOCK) {
            GuideTipGroupCard(
                title = "Curved Dock & Folders",
                tips = listOf(
                    "Roll & Detent Zoom" to "Slide horizontally along the curve — centered icons magnify with mechanical ticks.",
                    "Snap Back to Anchor" to "Tap Home from any app or settle idle to auto-return to your center anchor.",
                    "Dock Folders" to "Create folders under Curved Dock & Folders — open one to roll its apps right inside the curve.",
                    "Curve & Elevation" to "Customize curve from -100% bowl to +100% arch and move the dock from Bottom to Top."
                )
            )
        }

        if (selectedTopic == GuideTopic.ALL || selectedTopic == GuideTopic.GESTURES) {
            GuideTipGroupCard(
                title = "Home Gestures & Quick Controls",
                tips = listOf(
                    "Swipe Up Anywhere" to "Opens Spotlight app search, smart launcher actions, and calculators.",
                    "Swipe Down on Home" to "Pulls down the Android Notification Shade cleanly.",
                    "Double-Tap / Pinch" to "Double-tap opens Settings by default — customize both triggers in Gestures & Motion.",
                    "Long-Press Any Icon" to "Reveals Android app shortcuts, unread notification peek, and Pin or Hide actions."
                )
            )
        }

        if (selectedTopic == GuideTopic.ALL || selectedTopic == GuideTopic.SPOTLIGHT) {
            GuideTipGroupCard(
                title = "Spotlight Power Tricks",
                tips = listOf(
                    "> Quick Commands" to "Type >wifi, >bt, >torch, >dnd, >kanso, >guide, >battery, >media, or >lock.",
                    "Math & Unit Converter" to "Try 1280 * 1.18, (45 + 15) / 2, 12 km to mi, or 5 kg to lb.",
                    "Instant Color Picker" to "Type #1E88E5 or rgb(30, 136, 229) for a live swatch plus HEX, RGB, and HSL values.",
                    "Epoch & Date Math" to "Type now + 5d, epoch, or any unix timestamp such as 1735689600."
                )
            )
        }

        if (selectedTopic == GuideTopic.ALL || selectedTopic == GuideTopic.FINDER) {
            GuideTipGroupCard(
                title = "Finder & Quick Look",
                tips = listOf(
                    "Fast Root Navigation" to "Jump between Storage, Downloads, Documents, Pictures, and Recent files.",
                    "Quick Look Preview" to "Tap APKs, images, logs, JSON, or code to inspect details or share without leaving Finder.",
                    "Swipe / Tap to Close" to "Tap the dimmed backdrop outside Finder or pull down at the top to dismiss."
                )
            )
        }

        if (selectedTopic == GuideTopic.ALL || selectedTopic == GuideTopic.GLASS) {
            GuideTipGroupCard(
                title = "Liquid Glass & Icon Aesthetics",
                tips = listOf(
                    "Adaptive Palette" to "Auto adapts glass contrast to your wallpaper; Light, Dark, and pure AMOLED presets available.",
                    "Icon Finishes" to "Switch between Original, Clear frosted badges, Monochrome Ink, and pastel Tinted overlays.",
                    "Motion & Haptics" to "Dial mechanical animation speed from 0.5x to 2.0x and toggle haptic ticks in Gestures & Motion."
                )
            )
        }

        SettingsGroupCard(title = "Interactive Onboarding") {
            SystemActionRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Replay 3-Step Welcome Setup",
                subtitle = "Step back through glass presets, permissions, and Home gestures",
                actionLabel = "Open Setup",
                isActive = false,
                modifier = Modifier.testTag("guide_replay_setup"),
                onClick = {
                    haptics.tap()
                    onOpenSetup()
                }
            )
        }
    }
}

@Composable
private fun GuideDiagnosticsAndFixesCard(
    systemSnapshot: SystemSnapshot,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    SettingsGroupCard(title = "Stuck? Permissions & Quick Fixes") {
        DiagnosticActionItem(
            icon = Icons.Rounded.Home,
            title = "Default Home Launcher",
            ok = systemSnapshot.isDefaultHome,
            okSub = "Active — Home key & long-press shortcuts ready",
            missingSub = "Tap Set Home so pressing Home stays in Kanso and app shortcuts work",
            fixLabel = "Set Home",
            tag = "guide_fix_home",
            onClick = {
                haptics.tap()
                onRequestDefaultHome()
            }
        )
        GlassHairline()
        DiagnosticActionItem(
            icon = Icons.Rounded.FolderOpen,
            title = "Finder Storage Access",
            ok = systemSnapshot.hasAllFilesAccess,
            okSub = "Active — Finder can browse & Quick Look internal storage",
            missingSub = "Finder looks empty? Grant All Files Access to show your folders",
            fixLabel = "Allow",
            tag = "guide_fix_files",
            onClick = {
                haptics.tap()
                onRequestAllFilesAccess()
            }
        )
        GlassHairline()
        DiagnosticActionItem(
            icon = Icons.Rounded.BarChart,
            title = "App Usage Ranking",
            ok = systemSnapshot.hasUsageAccess,
            okSub = "Active — Smart rank & dock order reflect real 14-day usage",
            missingSub = "Grant Usage Access so Kanso puts your most-used apps first",
            fixLabel = "Allow",
            tag = "guide_fix_usage",
            onClick = {
                haptics.tap()
                onRequestUsageAccess()
            }
        )
        GlassHairline()
        DiagnosticActionItem(
            icon = Icons.Rounded.NotificationsActive,
            title = "Notifications & Now Playing",
            ok = systemSnapshot.notificationAccessGranted,
            okSub = "Active — Unread icon badges & Home media playback pill enabled",
            missingSub = "No badges or Now Playing pill? Allow Notification Access",
            fixLabel = "Allow",
            tag = "guide_fix_notifications",
            onClick = {
                haptics.tap()
                onRequestNotificationAccess()
            }
        )
        GlassHairline()
        GuideTipRow(
            badge = "Tip",
            title = "Curved Dock missing or hidden?",
            detail = "Open Settings -> Curved Dock & Folders to restore dock items, or swipe up for Spotlight anytime."
        )
        GlassHairline()
        GuideTipRow(
            badge = "Tip",
            title = "Keyboard didn't open in Spotlight?",
            detail = "Enable \"Auto-open keyboard\" in Settings -> Spotlight & Finder."
        )
    }
}

@Composable
private fun DiagnosticActionItem(
    icon: ImageVector,
    title: String,
    ok: Boolean,
    okSub: String,
    missingSub: String,
    fixLabel: String,
    tag: String,
    onClick: () -> Unit
) {
    SystemActionRow(
        icon = icon,
        title = title,
        subtitle = if (ok) okSub else missingSub,
        actionLabel = if (ok) "OK" else fixLabel,
        isActive = ok,
        modifier = Modifier.testTag(tag),
        onClick = onClick
    )
}

@Composable
private fun GuideTipGroupCard(
    title: String,
    tips: List<Pair<String, String>>
) {
    SettingsGroupCard(title = title) {
        tips.forEachIndexed { index, (tipTitle, detail) ->
            if (index > 0) GlassHairline()
            GuideTipRow(title = tipTitle, detail = detail)
        }
    }
}

@Composable
private fun GuideTipRow(
    title: String,
    detail: String,
    badge: String? = null
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (badge != null) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.subtlePillFill)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badge,
                    color = GlassTokens.Accent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(GlassTokens.Accent)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = detail,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}

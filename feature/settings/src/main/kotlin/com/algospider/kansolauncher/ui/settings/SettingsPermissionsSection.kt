package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.components.GlassHairline
import com.algospider.kansolauncher.ui.components.SettingToggleRow
import com.algospider.kansolauncher.ui.components.SettingsGroupCard
import com.algospider.kansolauncher.ui.components.SystemActionRow
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsPermissionsAndHiddenSection(
    prefs: LauncherPrefs,
    hiddenApps: List<AppEntry>,
    systemSnapshot: SystemSnapshot,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onRequestDefaultHome: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRestoreHiddenApp: (String) -> Unit,
    onOpenSetup: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroupCard(title = "Android System Bridges") {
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
                icon = Icons.Rounded.FolderOpen,
                title = "Finder Storage Access",
                subtitle = if (systemSnapshot.hasAllFilesAccess) {
                    "Active — Finder can browse & inspect folders across internal storage"
                } else {
                    "Allow All Files Access so Finder displays folders & files"
                },
                actionLabel = if (systemSnapshot.hasAllFilesAccess) "Active" else "Allow",
                isActive = systemSnapshot.hasAllFilesAccess,
                modifier = Modifier.testTag("settings_all_files"),
                onClick = {
                    haptics.tap()
                    onRequestAllFilesAccess()
                }
            )
            GlassHairline()
            SystemActionRow(
                icon = Icons.Rounded.BarChart,
                title = "App Usage Ranking Access",
                subtitle = if (systemSnapshot.hasUsageAccess) {
                    "Active — Dock ranks apps using 14-day Android screen time & launches"
                } else {
                    "Grant Usage Access so Kanso ranks your most-used apps automatically"
                },
                actionLabel = if (systemSnapshot.hasUsageAccess) "Active" else "Allow",
                isActive = systemSnapshot.hasUsageAccess,
                modifier = Modifier.testTag("settings_usage_access"),
                onClick = {
                    haptics.tap()
                    onRequestUsageAccess()
                }
            )
            GlassHairline()
            SystemActionRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Notification Badges Access",
                subtitle = if (systemSnapshot.notificationAccessGranted) {
                    "Active — live unread dots, counts, peeks, and Home Now Playing enabled"
                } else {
                    "Optional permission to show icon unread badges & media playback controls"
                },
                actionLabel = if (systemSnapshot.notificationAccessGranted) "Active" else "Allow",
                isActive = systemSnapshot.notificationAccessGranted,
                modifier = Modifier.testTag("settings_notification_access"),
                onClick = {
                    haptics.tap()
                    onRequestNotificationAccess()
                }
            )
            GlassHairline()
            SettingToggleRow(
                title = "Live icon notification badges",
                subtitle = "Show unread counts on Dock/Spotlight icons & previews on long-press",
                checked = prefs.showNotificationBadges,
                modifier = Modifier.testTag("settings_notification_badges"),
                onCheckedChange = { enabled ->
                    onUpdatePrefs { it.copy(showNotificationBadges = enabled) }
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
                icon = Icons.Rounded.AutoAwesome,
                title = "Welcome & Setup Guide",
                subtitle = "Replay the 3-step onboarding walkthrough",
                actionLabel = "Open",
                isActive = false,
                modifier = Modifier.testTag("settings_replay_setup"),
                onClick = {
                    haptics.tap()
                    onOpenSetup()
                }
            )
        }

        SettingsGroupCard(title = "Hidden Apps") {
            if (hiddenApps.isEmpty()) {
                Text(
                    text = "No apps are hidden. Long-press any app in the Dock or Spotlight and tap Hide from Kanso.",
                    color = GlassTokens.TextSecondary,
                    fontSize = 12.sp
                )
            } else {
                Text(
                    text = "${hiddenApps.size} hidden — tap any pill below to restore",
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
                                .kansoGlass(role = GlassSurfaceRole.Pill, active = true)
                                .clickable(role = Role.Button) {
                                    haptics.morphExpand()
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

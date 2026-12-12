package com.algospider.kansolauncher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.kansoGlass
import kotlin.math.roundToInt

@Composable
internal fun SettingsPageHeader(
    section: SettingsSection,
    onBackToHub: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (section != SettingsSection.HUB) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.subtlePillFill)
                    .clickable(role = Role.Button) {
                        haptics.morphCollapse()
                        onBackToHub()
                    }
                    .testTag("settings_back_to_hub")
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Settings",
                    tint = GlassTokens.Accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Settings",
                    color = GlassTokens.Accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        Text(
            text = section.title,
            color = GlassTokens.TextPrimary,
            fontSize = if (section == SettingsSection.HUB) 18.sp else 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(horizontal = if (section == SettingsSection.HUB) 0.dp else 8.dp)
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
}

@Composable
internal fun SettingsHubOverview(
    prefs: LauncherPrefs,
    activeTheme: GlassThemeMode,
    hiddenApps: List<AppEntry>,
    systemSnapshot: SystemSnapshot,
    updateState: UpdateCheckState,
    currentVersionName: String,
    onSelectSection: (SettingsSection) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Highlighted In-App Guide & Help entry so users never feel stuck
        SettingsCategoryTile(
            icon = Icons.Rounded.AutoStories,
            title = "Kanso Guide & Help",
            subtitle = "Gestures, Spotlight >cmds, Finder Quick Look & permission fixes",
            badgeText = "Guide",
            highlighted = true,
            testTag = "settings_cat_guide",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.GUIDE)
            }
        )

        val transpPct = (prefs.glassTransparency * 100f).roundToInt()
        val appearanceSub = if (activeTheme == GlassThemeMode.AMOLED) {
            "Pure AMOLED black · ${prefs.effectiveIconStyle.label} icons"
        } else {
            "${activeTheme.label} · $transpPct% glass · ${prefs.effectiveIconStyle.label} icons"
        }
        SettingsCategoryTile(
            icon = Icons.Rounded.Palette,
            title = "Glass & Icons",
            subtitle = appearanceSub,
            testTag = "settings_cat_appearance",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.APPEARANCE)
            }
        )

        val curvePct = (prefs.dockCurveStrength * 100f).roundToInt()
        val curveTag = if (curvePct > 0) "+$curvePct%" else "$curvePct%"
        SettingsCategoryTile(
            icon = Icons.Rounded.ViewCarousel,
            title = "Curved Dock & Folders",
            subtitle = "Curve $curveTag · ${prefs.pinnedKeys.size}/8 pinned · ${prefs.dockFolders.size} folders",
            testTag = "settings_cat_dock",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.DOCK)
            }
        )

        SettingsCategoryTile(
            icon = Icons.Rounded.Search,
            title = "Spotlight & Finder",
            subtitle = "${prefs.sortMode.label} search · ${prefs.finderViewMode.label} Finder layout",
            testTag = "settings_cat_search",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.SEARCH_FINDER)
            }
        )

        val speedPct = (prefs.animationSpeed * 100f).roundToInt()
        SettingsCategoryTile(
            icon = Icons.Rounded.TouchApp,
            title = "Gestures & Motion",
            subtitle = "Double-tap ${prefs.homeDoubleTapAction.label} · Swipe down ${prefs.homeSwipeDownAction.label} · $speedPct% speed",
            testTag = "settings_cat_gestures",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.GESTURES)
            }
        )

        val grantedCount = listOf(
            systemSnapshot.isDefaultHome,
            systemSnapshot.hasAllFilesAccess,
            systemSnapshot.hasUsageAccess,
            systemSnapshot.notificationAccessGranted
        ).count { it }
        val permBadge = if (grantedCount == 4) "4/4 Ready" else "$grantedCount/4 Active"
        val hiddenTag = if (hiddenApps.isEmpty()) "No hidden apps" else "${hiddenApps.size} hidden"
        SettingsCategoryTile(
            icon = Icons.Rounded.Security,
            title = "Permissions & Hidden Apps",
            subtitle = "Home, Storage, Usage, Notifications · $hiddenTag",
            badgeText = permBadge,
            badgePositive = grantedCount == 4,
            testTag = "settings_cat_permissions",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.PERMISSIONS)
            }
        )

        val updateBadge = if (updateState is UpdateCheckState.UpdateAvailable) "New" else "v$currentVersionName"
        SettingsCategoryTile(
            icon = Icons.Rounded.SystemUpdateAlt,
            title = "Updates & About",
            subtitle = "Check signed GitHub Releases & replay setup wizard",
            badgeText = updateBadge,
            badgePositive = updateState is UpdateCheckState.UpdateAvailable,
            testTag = "settings_cat_updates",
            onClick = {
                haptics.morphExpand()
                onSelectSection(SettingsSection.UPDATES)
            }
        )
    }
}

@Composable
private fun SettingsCategoryTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String? = null,
    badgePositive: Boolean = false,
    highlighted: Boolean = false,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .kansoGlass(
                role = GlassSurfaceRole.Panel,
                cornerRadius = KansoRadii.SheetCard,
                active = highlighted || badgePositive,
                activeRimColor = if (badgePositive) GlassTokens.Live else palette.rimGlow
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        badgePositive -> GlassTokens.Live.copy(alpha = 0.16f)
                        highlighted -> GlassTokens.AccentSubtle
                        else -> palette.subtlePillFill
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (badgePositive) GlassTokens.Live else GlassTokens.Accent,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = GlassTokens.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = GlassTokens.TextSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        if (badgeText != null) {
            val badgeBg = if (badgePositive) GlassTokens.Live.copy(alpha = 0.16f) else GlassTokens.AccentSubtle
            val badgeFg = if (badgePositive) GlassTokens.Live else GlassTokens.Accent
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(badgeBg)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    color = badgeFg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = GlassTokens.TextMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

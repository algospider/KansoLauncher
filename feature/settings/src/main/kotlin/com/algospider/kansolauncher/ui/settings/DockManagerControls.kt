package com.algospider.kansolauncher.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.DockSortMode
import com.algospider.kansolauncher.ui.components.QuickPresetChip
import com.algospider.kansolauncher.ui.theme.AdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAnimationSpeed
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass

@Composable
internal fun DockManagerTabStrip(
    selectedTab: Int,
    pinnedCount: Int,
    foldersCount: Int,
    visibleAppsCount: Int,
    palette: AdaptiveGlassPalette,
    onSelectTab: (Int) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val animSpeed = LocalAnimationSpeed.current
    val tabMs = MotionTokens.scaledMs(150, animSpeed)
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
        val tabs = listOf(
            "Pinned ($pinnedCount)" to "dock_tab_pinned",
            "Folders ($foldersCount)" to "dock_tab_folders",
            "Most Used" to "dock_tab_most_used",
            "All ($visibleAppsCount)" to "dock_tab_all"
        )
        tabs.forEachIndexed { idx, (label, tag) ->
            val selected = selectedTab == idx
            val tabBg by animateColorAsState(
                targetValue = if (selected) GlassTokens.AccentSubtle else Color.Transparent,
                animationSpec = tween(tabMs),
                label = "dockTabBg_$idx"
            )
            val tabFg by animateColorAsState(
                targetValue = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
                animationSpec = tween(tabMs),
                label = "dockTabFg_$idx"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .testTag(tag)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tabBg)
                    .clickable(role = Role.Tab) {
                        if (selectedTab != idx) {
                            haptics.mechanicalDetent()
                            onSelectTab(idx)
                        }
                    }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = tabFg,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
internal fun DockManagerSortStrip(
    activeMode: DockSortMode,
    onSelectMode: (DockSortMode) -> Unit
) {
    val haptics = LocalKansoHaptics.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        DockSortMode.entries.forEach { mode ->
            QuickPresetChip(
                label = mode.label,
                selected = activeMode == mode,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dock_mgr_sort_${mode.id}")
            ) {
                haptics.threshold()
                onSelectMode(mode)
            }
        }
    }
}

@Composable
internal fun DockManagerFoldersBanner(
    visible: Boolean,
    onNewFolderClick: () -> Unit
) {
    val haptics = LocalKansoHaptics.current
    val animSpeed = LocalAnimationSpeed.current
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(tween(MotionTokens.scaledMs(170, animSpeed))),
        exit = shrinkVertically() + fadeOut(tween(MotionTokens.scaledMs(130, animSpeed)))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Folders collapse apps cleanly inside your curved Dock",
                color = GlassTokens.TextSecondary,
                fontSize = 11.5.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.size(8.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(GlassTokens.AccentSubtle)
                    .clickable(role = Role.Button) {
                        haptics.tap()
                        onNewFolderClick()
                    }
                    .testTag("dock_new_folder_button")
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = GlassTokens.Accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "New Folder",
                    color = GlassTokens.Accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

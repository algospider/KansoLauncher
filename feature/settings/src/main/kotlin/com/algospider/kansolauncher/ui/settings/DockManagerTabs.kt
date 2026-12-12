package com.algospider.kansolauncher.ui.settings

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.formatAppUsageSubtitle
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.formationLazyItem
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.AdaptiveGlassPalette

internal fun LazyListScope.pinnedDockTabItems(
    pinnedApps: List<AppEntry>,
    maxPinned: Int,
    usage: Map<String, AppUsage>,
    nowMs: Long,
    iconCache: AppIconResolver,
    listState: LazyListState,
    reducedMotion: Boolean,
    animSpeed: Float,
    onMovePinned: (String, Int) -> Unit,
    onPinToggle: (AppEntry) -> Unit
) {
    if (pinnedApps.isEmpty()) {
        item(key = "pinned_empty") {
            Text(
                text = "No apps pinned yet. Switch to Most Used or All to pin up to $maxPinned Dock favorites, or open Folders to group apps.",
                color = GlassTokens.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp)
            )
        }
    } else {
        itemsIndexed(
            items = pinnedApps,
            key = { _, app -> "pinned_${app.key}" }
        ) { idx, app ->
            val rowKey = "pinned_${app.key}"
            DockManagerAppRow(
                app = app,
                rankBadge = "#${idx + 1}",
                usageSubtitle = formatAppUsageSubtitle(
                    usage = SearchEngine.mergedUsage(app, usage),
                    nowMs = nowMs
                ),
                actionLabel = "Pinned",
                isEmphasized = true,
                canMoveUp = idx > 0,
                canMoveDown = idx < pinnedApps.lastIndex,
                showReorder = true,
                iconCache = iconCache,
                onMoveUp = { onMovePinned(app.key, -1) },
                onMoveDown = { onMovePinned(app.key, +1) },
                onActionClick = { onPinToggle(app) },
                modifier = Modifier
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateItem(
                                tween(MotionTokens.scaledMs(185, animSpeed)),
                                MotionTokens.morphIntOffsetSpring(animSpeed),
                                tween(MotionTokens.scaledMs(135, animSpeed))
                            )
                        }
                    )
                    .formationLazyItem(listState, rowKey, reducedMotion)
            )
        }
    }
}

internal fun LazyListScope.foldersDockTabItems(
    dockFolders: List<DockFolder>,
    visibleAppByKey: Map<String, AppEntry>,
    visibleApps: List<AppEntry>,
    usage: Map<String, AppUsage>,
    nowMs: Long,
    expandedFolderId: String?,
    folderMemberFilter: String,
    palette: AdaptiveGlassPalette,
    iconCache: AppIconResolver,
    listState: LazyListState,
    reducedMotion: Boolean,
    animSpeed: Float,
    onToggleExpand: (String) -> Unit,
    onMemberFilterChange: (String) -> Unit,
    onMoveFolder: (String, Int) -> Unit,
    onRenameClick: (DockFolder) -> Unit,
    onDeleteClick: (DockFolder) -> Unit,
    onToggleAppInFolder: (String, String) -> Unit
) {
    if (dockFolders.isEmpty()) {
        item(key = "folders_empty") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        cornerRadius = 16.dp,
                        fill = palette.subtlePillFill,
                        rimGlow = palette.rimGlow.copy(alpha = 0.45f),
                        borderWidth = 0.75.dp,
                        highlightStrength = palette.borderHighlightStrength * 0.7f,
                        innerHighlightAlpha = palette.innerHighlightAlpha * 0.65f
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "No Dock folders yet",
                    color = GlassTokens.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Create folders like Work, Finance, or Media so grouped apps sit cleanly inside one folder tile and open right inside the curved Dock wheel.",
                    color = GlassTokens.TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
            }
        }
    } else {
        itemsIndexed(
            items = dockFolders,
            key = { _, folder -> "folder_${folder.id}" }
        ) { idx, folder ->
            val memberApps = folder.appKeys.mapNotNull { visibleAppByKey[it] }
            val isExpanded = expandedFolderId == folder.id
            val rowKey = "folder_${folder.id}"
            DockFolderManagerRow(
                folder = folder,
                allFolders = dockFolders,
                memberApps = memberApps,
                visibleApps = visibleApps,
                usage = usage,
                nowMs = nowMs,
                isExpanded = isExpanded,
                memberFilter = folderMemberFilter,
                canMoveUp = idx > 0,
                canMoveDown = idx < dockFolders.lastIndex,
                iconCache = iconCache,
                onToggleExpand = {
                    onToggleExpand(folder.id)
                },
                onMemberFilterChange = onMemberFilterChange,
                onMoveUp = { onMoveFolder(folder.id, -1) },
                onMoveDown = { onMoveFolder(folder.id, +1) },
                onRenameClick = { onRenameClick(folder) },
                onDeleteClick = { onDeleteClick(folder) },
                onToggleApp = { appKey -> onToggleAppInFolder(folder.id, appKey) },
                modifier = Modifier
                    .then(
                        if (reducedMotion) {
                            Modifier
                        } else {
                            Modifier.animateItem(
                                tween(MotionTokens.scaledMs(185, animSpeed)),
                                MotionTokens.morphIntOffsetSpring(animSpeed),
                                tween(MotionTokens.scaledMs(135, animSpeed))
                            )
                        }
                    )
                    .formationLazyItem(listState, rowKey, reducedMotion)
            )
        }
    }
}

internal fun LazyListScope.dockAppRankTabItems(
    keyPrefix: String,
    apps: List<AppEntry>,
    showRank: Boolean,
    pinnedKeySet: Set<String>,
    folderNameByAppKey: Map<String, String>,
    usage: Map<String, AppUsage>,
    nowMs: Long,
    iconCache: AppIconResolver,
    listState: LazyListState,
    reducedMotion: Boolean,
    animSpeed: Float,
    onPinToggle: (AppEntry) -> Unit
) {
    itemsIndexed(
        items = apps,
        key = { _, app -> "${keyPrefix}_${app.key}" }
    ) { idx, app ->
        val rowKey = "${keyPrefix}_${app.key}"
        val isPinned = app.key in pinnedKeySet
        val folderName = folderNameByAppKey[app.key]
        val baseSub = formatAppUsageSubtitle(
            usage = SearchEngine.mergedUsage(app, usage),
            nowMs = nowMs
        )
        val subtitle = if (folderName != null) "Folder: $folderName · $baseSub" else baseSub
        DockManagerAppRow(
            app = app,
            rankBadge = if (showRank) "#${idx + 1}" else null,
            usageSubtitle = subtitle,
            actionLabel = if (isPinned) "Pinned" else "Pin",
            isEmphasized = isPinned,
            canMoveUp = false,
            canMoveDown = false,
            showReorder = false,
            iconCache = iconCache,
            onMoveUp = {},
            onMoveDown = {},
            onActionClick = { onPinToggle(app) },
            modifier = Modifier
                .then(
                    if (reducedMotion) {
                        Modifier
                    } else {
                        Modifier.animateItem(
                            tween(MotionTokens.scaledMs(185, animSpeed)),
                            MotionTokens.morphIntOffsetSpring(animSpeed),
                            tween(MotionTokens.scaledMs(135, animSpeed))
                        )
                    }
                )
                .formationLazyItem(listState, rowKey, reducedMotion)
        )
    }
}

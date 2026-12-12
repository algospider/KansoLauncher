package com.algospider.kansolauncher.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.DockSortMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.components.QuickPresetChip
import com.algospider.kansolauncher.ui.components.SheetLiquidDragHandle
import com.algospider.kansolauncher.ui.components.SystemActionRow
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.LocalAdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics
import com.algospider.kansolauncher.ui.theme.liquidGlass

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class, ExperimentalLayoutApi::class)
@Composable
fun DockManagerSheet(
    allApps: List<AppEntry>,
    pinnedApps: List<AppEntry>,
    prefs: LauncherPrefs,
    usage: Map<String, AppUsage>,
    systemSnapshot: SystemSnapshot,
    maxPinned: Int,
    initialTab: Int = 0,
    iconCache: AppIconResolver,
    onUpdatePrefs: ((LauncherPrefs) -> LauncherPrefs) -> Unit,
    onPinToggle: (AppEntry) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onCreateFolder: (String, List<String>) -> Unit,
    onRenameFolder: (String, String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onMoveFolder: (String, Int) -> Unit,
    onToggleAppInFolder: (String, String) -> Unit,
    onRequestUsageAccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalAdaptiveGlassPalette.current
    val haptics = LocalKansoHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 3)) }
    var searchFilter by remember { mutableStateOf("") }
    var folderMemberFilter by remember { mutableStateOf("") }
    var expandedFolderId by remember { mutableStateOf<String?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var renamingFolder by remember { mutableStateOf<DockFolder?>(null) }
    var deletingFolder by remember { mutableStateOf<DockFolder?>(null) }

    val nowMs = systemSnapshot.nowMs.takeIf { it > 0L } ?: System.currentTimeMillis()
    val visibleApps = remember(allApps, prefs.hiddenKeys) {
        allApps.filter { it.key !in prefs.hiddenKeys }
    }
    val visibleAppByKey = remember(visibleApps) { visibleApps.associateBy { it.key } }
    val pinnedKeySet = remember(prefs.pinnedKeys) { prefs.pinnedKeys.toSet() }
    val folderNameByAppKey = remember(prefs.dockFolders) {
        buildMap<String, String> {
            prefs.dockFolders.forEach { folder ->
                folder.appKeys.forEach { key -> put(key, folder.name) }
            }
        }
    }
    val mostUsedApps = remember(visibleApps, usage, nowMs) {
        SearchEngine.rankDockApps(
            visibleApps = visibleApps,
            pinnedApps = emptyList(),
            dockSortMode = DockSortMode.MOST_USED,
            usage = usage,
            nowMs = nowMs
        )
    }
    val filteredAllApps = remember(visibleApps, searchFilter, usage) {
        SearchEngine.searchApps(
            apps = visibleApps,
            rawQuery = searchFilter,
            sortMode = AppSortMode.ALPHA,
            usage = usage
        )
    }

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
                .testTag("dock_manager_sheet"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 22.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Dock Apps, Folders & Usage",
                            color = GlassTokens.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${pinnedApps.size}/$maxPinned pinned · ${prefs.dockFolders.size} ${if (prefs.dockFolders.size == 1) "folder" else "folders"} · Foldered apps open inside Dock",
                            color = GlassTokens.TextSecondary,
                            fontSize = 12.sp,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    Spacer(Modifier.size(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(GlassTokens.AccentSubtle)
                            .clickable(role = Role.Button) {
                                haptics.tap()
                                onDismiss()
                            }
                            .testTag("dock_manager_done_button")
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

                if (!systemSnapshot.hasUsageAccess) {
                    SystemActionRow(
                        icon = Icons.Rounded.BarChart,
                        title = "Enable Android Usage Access",
                        subtitle = "Required to measure screen time from apps launched outside Kanso",
                        actionLabel = "Grant",
                        isActive = false,
                        modifier = Modifier
                            .liquidGlass(
                                cornerRadius = 14.dp,
                                fill = palette.subtlePillFill,
                                rimGlow = GlassTokens.Accent.copy(alpha = 0.65f),
                                borderWidth = 0.8.dp,
                                highlightStrength = palette.borderHighlightStrength * 0.8f,
                                innerHighlightAlpha = palette.innerHighlightAlpha * 0.7f
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("dock_manager_usage_banner"),
                        onClick = {
                            haptics.tap()
                            onRequestUsageAccess()
                        }
                    )
                }

                // Segmented tabs: Pinned | Folders | Most Used | All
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
                        "Pinned (${pinnedApps.size})" to "dock_tab_pinned",
                        "Folders (${prefs.dockFolders.size})" to "dock_tab_folders",
                        "Most Used" to "dock_tab_most_used",
                        "All (${visibleApps.size})" to "dock_tab_all"
                    )
                    tabs.forEachIndexed { idx, (label, tag) ->
                        val selected = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .testTag(tag)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) GlassTokens.AccentSubtle else Color.Transparent)
                                .clickable(role = Role.Tab) {
                                    haptics.threshold()
                                    selectedTab = idx
                                }
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) GlassTokens.Accent else GlassTokens.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        }
                    }
                }

                // Dock Sort Mode quick selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DockSortMode.entries.forEach { mode ->
                        QuickPresetChip(
                            label = mode.label,
                            selected = prefs.dockSortMode == mode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dock_mgr_sort_${mode.id}")
                        ) {
                            haptics.threshold()
                            onUpdatePrefs { it.copy(dockSortMode = mode) }
                        }
                    }
                }

                if (selectedTab == 1) {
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
                                    showCreateFolderDialog = true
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

                if (selectedTab == 3) {
                    DockSearchBar(
                        query = searchFilter,
                        placeholder = "Filter ${visibleApps.size} apps…",
                        testTag = "dock_manager_filter",
                        onQueryChange = { searchFilter = it },
                        onClear = {
                            haptics.tap()
                            searchFilter = ""
                        }
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (selectedTab) {
                        0 -> pinnedDockTabItems(
                            pinnedApps = pinnedApps,
                            maxPinned = maxPinned,
                            usage = usage,
                            nowMs = nowMs,
                            iconCache = iconCache,
                            onMovePinned = onMovePinned,
                            onPinToggle = onPinToggle
                        )
                        1 -> foldersDockTabItems(
                            dockFolders = prefs.dockFolders,
                            visibleAppByKey = visibleAppByKey,
                            visibleApps = visibleApps,
                            folderNameByAppKey = folderNameByAppKey,
                            usage = usage,
                            nowMs = nowMs,
                            expandedFolderId = expandedFolderId,
                            folderMemberFilter = folderMemberFilter,
                            palette = palette,
                            iconCache = iconCache,
                            onToggleExpand = { id ->
                                haptics.tap()
                                folderMemberFilter = ""
                                expandedFolderId = if (expandedFolderId == id) null else id
                            },
                            onMemberFilterChange = { folderMemberFilter = it },
                            onMoveFolder = onMoveFolder,
                            onRenameClick = { renamingFolder = it },
                            onDeleteClick = { deletingFolder = it },
                            onToggleAppInFolder = onToggleAppInFolder
                        )
                        2 -> dockAppRankTabItems(
                            keyPrefix = "used",
                            apps = mostUsedApps,
                            showRank = true,
                            pinnedKeySet = pinnedKeySet,
                            folderNameByAppKey = folderNameByAppKey,
                            usage = usage,
                            nowMs = nowMs,
                            iconCache = iconCache,
                            onPinToggle = onPinToggle
                        )
                        else -> dockAppRankTabItems(
                            keyPrefix = "all",
                            apps = filteredAllApps,
                            showRank = false,
                            pinnedKeySet = pinnedKeySet,
                            folderNameByAppKey = folderNameByAppKey,
                            usage = usage,
                            nowMs = nowMs,
                            iconCache = iconCache,
                            onPinToggle = onPinToggle
                        )
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        FolderNameDialog(
            title = "New Dock Folder",
            initialName = "",
            confirmLabel = "Create",
            onConfirm = { cleanName ->
                showCreateFolderDialog = false
                onCreateFolder(cleanName, emptyList())
            },
            onDismiss = { showCreateFolderDialog = false }
        )
    }

    renamingFolder?.let { target ->
        FolderNameDialog(
            title = "Rename Folder",
            initialName = target.name,
            confirmLabel = "Save",
            onConfirm = { cleanName ->
                val id = target.id
                renamingFolder = null
                onRenameFolder(id, cleanName)
            },
            onDismiss = { renamingFolder = null }
        )
    }

    deletingFolder?.let { target ->
        ConfirmDeleteFolderDialog(
            folderName = target.name,
            appCount = target.appKeys.size,
            onConfirm = {
                val id = target.id
                if (expandedFolderId == id) expandedFolderId = null
                deletingFolder = null
                onDeleteFolder(id)
            },
            onDismiss = { deletingFolder = null }
        )
    }
}


package com.algospider.kansolauncher.ui.state

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CommandMatcher
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.IconPackInfo
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState

internal data class InternalUiState(
    val query: String = "",
    val prevQueryLength: Int = 0,
    val searchAutoFocus: Boolean = true,
    val finderQuery: String = "",
    val searchSessionId: Long = 0L,
    val homeResetToken: Long = 0L,
    val overlay: LauncherOverlay = LauncherOverlay.None,
    val activeDockFolderId: String? = null,
    val selectedResultIndex: Int = 0,
    val hasKeyboardSelection: Boolean = false
)

internal data class PrefsAndLoaded(
    val prefs: LauncherPrefs,
    val prefsLoaded: Boolean
)

internal data class CoreStoreInputs(
    val internal: InternalUiState,
    val allApps: List<AppEntry>,
    val prefs: LauncherPrefs,
    val prefsLoaded: Boolean,
    val usage: Map<String, AppUsage>,
    val snapshot: SystemSnapshot,
    val installedIconPacks: List<IconPackInfo> = emptyList()
)

/** Pure state projection transforming raw store streams into immutable UI state. */
internal object SpotlightProjection {

    fun project(
        core: CoreStoreInputs,
        disk: FinderDiskState,
        updateState: UpdateCheckState,
        defaultRootPath: String,
        currentVersionName: String,
        maxPinned: Int
    ): LauncherUiState {
        val (internal, allApps, prefs, prefsLoaded, usage, snapshot, installedIconPacks) = core
        val visibleApps = allApps.filter { it.key !in prefs.hiddenKeys }
        val hiddenApps = allApps.filter { it.key in prefs.hiddenKeys }
        val visibleByKey = visibleApps.associateBy { it.key }
        val pinnedApps = prefs.pinnedKeys
            .asSequence()
            .mapNotNull { visibleByKey[it] }
            .take(maxPinned)
            .toList()

        val nowMs = snapshot.nowMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val dockItems = SearchEngine.rankDockItems(
            visibleApps = visibleApps,
            pinnedApps = pinnedApps,
            dockFolders = prefs.dockFolders,
            dockSortMode = prefs.dockSortMode,
            usage = usage,
            nowMs = nowMs
        )
        val openDockFolder = internal.activeDockFolderId?.let { activeId ->
            dockItems.asSequence()
                .filterIsInstance<DockItem.Folder>()
                .firstOrNull { it.folder.id == activeId }
        }
        val dockApps = dockItems.flatMap { item ->
            when (item) {
                is DockItem.App -> listOf(item.app)
                is DockItem.Folder -> item.apps
            }
        }
        val pinnedKeySet = pinnedApps.asSequence().map { it.key }.toHashSet()
        val baseDockWeights = SearchEngine.computeDockItemUsageWeights(
            dockItems = dockItems,
            pinnedKeys = pinnedKeySet,
            usage = usage,
            nowMs = nowMs
        )
        val folderMemberWeights = openDockFolder?.let { folderItem ->
            SearchEngine.computeDockUsageWeights(
                dockApps = folderItem.apps,
                pinnedKeys = emptySet(),
                usage = usage,
                nowMs = nowMs
            )
        }.orEmpty()
        val dockUsageWeights = if (folderMemberWeights.isEmpty()) {
            baseDockWeights
        } else {
            baseDockWeights + folderMemberWeights
        }

        val trimmed = internal.query.trim()
        val isCommandMode = trimmed.startsWith(">")
        val filteredApps = if (isCommandMode) {
            emptyList()
        } else {
            SearchEngine.searchApps(
                apps = visibleApps,
                rawQuery = trimmed,
                sortMode = prefs.sortMode,
                usage = usage,
                nowMs = nowMs
            )
        }

        val recentApps = visibleApps
            .asSequence()
            .filter { SearchEngine.mergedUsage(it, usage).effectiveLastUsedMs > 0L }
            .sortedByDescending { SearchEngine.mergedUsage(it, usage).effectiveLastUsedMs }
            .take(5)
            .toList()

        val evalResult = if (isCommandMode) null else SpotlightEvaluator.evaluate(trimmed)
        val rawMatchedCommands = CommandMatcher.matchCommands(trimmed, snapshot)
        val matchedCommands = if (isCommandMode || filteredApps.size <= 3) {
            rawMatchedCommands
        } else {
            emptyList()
        }

        val matchedShortcuts = if (isCommandMode || evalResult != null) {
            emptyList()
        } else {
            SearchEngine.searchPinnedShortcuts(prefs.pinnedShortcuts, trimmed)
        }
        val showAlphaLetters = prefs.sortMode == AppSortMode.ALPHA && trimmed.isEmpty() && !isCommandMode
        val sectionLetters = if (showAlphaLetters) SearchEngine.computeSectionLetters(filteredApps) else emptyList()

        val activeFinderPath = disk.path.ifBlank { defaultRootPath }
        val finderBreadcrumbs = FinderEngine.buildBreadcrumbs(activeFinderPath, defaultRootPath)
        val finderFiles = FinderEngine.sortAndFilter(
            items = disk.rawItems,
            showHidden = prefs.finderShowHidden,
            sortMode = prefs.finderSortMode,
            query = internal.finderQuery
        )

        val headerCount = (if (evalResult != null) 1 else 0) + matchedCommands.size
        val hasWebFallback = trimmed.isNotEmpty() && !isCommandMode && evalResult == null
        val totalSelectable = headerCount + filteredApps.size + (if (hasWebFallback) 1 else 0)
        val clampedSelection = if (totalSelectable <= 0) 0 else internal.selectedResultIndex.coerceIn(0, totalSelectable - 1)

        return LauncherUiState(
            query = internal.query,
            prevQueryLength = internal.prevQueryLength,
            searchAutoFocus = internal.searchAutoFocus,
            finderQuery = internal.finderQuery,
            finderPath = activeFinderPath,
            finderParentPath = disk.parentPath,
            finderLocations = disk.locations,
            finderBreadcrumbs = finderBreadcrumbs,
            finderFiles = finderFiles,
            finderIsLoading = disk.isLoading,
            finderReadable = disk.readable,
            finderError = disk.errorMessage,
            searchSessionId = internal.searchSessionId,
            homeResetToken = internal.homeResetToken,
            overlay = internal.overlay,
            allApps = allApps,
            pinnedApps = pinnedApps,
            dockItems = dockItems,
            dockApps = dockApps,
            openDockFolder = openDockFolder,
            dockUsageWeights = dockUsageWeights,
            hiddenApps = hiddenApps,
            filteredApps = filteredApps,
            recentApps = recentApps,
            pinnedShortcuts = matchedShortcuts,
            installedIconPacks = installedIconPacks,
            matchedCommands = matchedCommands,
            evalResult = evalResult,
            sectionLetters = sectionLetters,
            searchHeaderItemCount = headerCount,
            selectedResultIndex = clampedSelection,
            hasKeyboardSelection = internal.hasKeyboardSelection,
            prefs = prefs,
            prefsLoaded = prefsLoaded,
            usage = usage,
            systemSnapshot = snapshot,
            updateState = updateState,
            currentVersionName = currentVersionName,
            maxPinned = maxPinned
        )
    }

    fun dismissOverlay(prev: InternalUiState): InternalUiState = when (val current = prev.overlay) {
        is LauncherOverlay.Finder -> prev.copy(
            finderQuery = "",
            homeResetToken = prev.homeResetToken + 1L,
            overlay = LauncherOverlay.None
        )
        is LauncherOverlay.Search -> prev.copy(
            query = "",
            prevQueryLength = 0,
            homeResetToken = prev.homeResetToken + 1L,
            overlay = LauncherOverlay.None,
            selectedResultIndex = 0
        )
        is LauncherOverlay.AppActions -> if (current.fromSearch) {
            prev.copy(overlay = LauncherOverlay.Search)
        } else {
            prev.copy(homeResetToken = prev.homeResetToken + 1L, overlay = LauncherOverlay.None)
        }
        is LauncherOverlay.FileActions, is LauncherOverlay.FileQuickLook -> prev.copy(overlay = LauncherOverlay.Finder)
        is LauncherOverlay.Settings -> prev.copy(homeResetToken = prev.homeResetToken + 1L, overlay = LauncherOverlay.None)
        is LauncherOverlay.DockManager -> if (current.fromSettings) {
            prev.copy(overlay = LauncherOverlay.Settings(SettingsSection.DOCK))
        } else {
            prev.copy(homeResetToken = prev.homeResetToken + 1L, overlay = LauncherOverlay.None)
        }
        is LauncherOverlay.FolderActions -> prev.copy(overlay = LauncherOverlay.None)
        is LauncherOverlay.Setup -> prev.copy(homeResetToken = prev.homeResetToken + 1L, overlay = LauncherOverlay.None)
        LauncherOverlay.None -> prev
    }
}

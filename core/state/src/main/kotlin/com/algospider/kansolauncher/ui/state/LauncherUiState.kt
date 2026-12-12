package com.algospider.kansolauncher.ui.state

import androidx.compose.runtime.Immutable
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CommandSpec
import com.algospider.kansolauncher.domain.DockItem
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FinderBreadcrumb
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.FinderPreview
import com.algospider.kansolauncher.domain.HapticType
import com.algospider.kansolauncher.domain.IconPackInfo
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SpotlightEvalResult
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState

@Immutable
sealed interface LauncherOverlay {
    data object None : LauncherOverlay
    data object Finder : LauncherOverlay
    data object Search : LauncherOverlay
    data class Settings(val initialSection: SettingsSection = SettingsSection.HUB) : LauncherOverlay
    data class DockManager(val fromSettings: Boolean = false, val initialTab: Int = 0) : LauncherOverlay
    data class FolderActions(val folderId: String) : LauncherOverlay
    data object Setup : LauncherOverlay
    data class AppActions(
        val app: AppEntry,
        val shortcuts: List<AppShortcutSummary>,
        val isLoadingShortcuts: Boolean,
        val fromSearch: Boolean = false
    ) : LauncherOverlay
    data class FileActions(val item: FileItem) : LauncherOverlay
    data class FileQuickLook(
        val item: FileItem,
        val preview: FinderPreview?,
        val isLoading: Boolean
    ) : LauncherOverlay
}

@Immutable
data class LauncherUiState(
    val query: String = "",
    val prevQueryLength: Int = 0,
    val searchAutoFocus: Boolean = true,
    val finderQuery: String = "",
    val finderPath: String = "",
    val finderParentPath: String? = null,
    val finderLocations: List<FinderLocation> = emptyList(),
    val finderBreadcrumbs: List<FinderBreadcrumb> = emptyList(),
    val finderFiles: List<FileItem> = emptyList(),
    val finderIsLoading: Boolean = false,
    val finderReadable: Boolean = true,
    val finderError: String? = null,
    val searchSessionId: Long = 0L,
    val homeResetToken: Long = 0L,
    val overlay: LauncherOverlay = LauncherOverlay.None,
    val allApps: List<AppEntry> = emptyList(),
    val pinnedApps: List<AppEntry> = emptyList(),
    val dockItems: List<DockItem> = emptyList(),
    val dockApps: List<AppEntry> = emptyList(),
    val openDockFolder: DockItem.Folder? = null,
    val dockUsageWeights: Map<String, Float> = emptyMap(),
    val hiddenApps: List<AppEntry> = emptyList(),
    val filteredApps: List<AppEntry> = emptyList(),
    val recentApps: List<AppEntry> = emptyList(),
    val pinnedShortcuts: List<PinnedShortcut> = emptyList(),
    val installedIconPacks: List<IconPackInfo> = emptyList(),
    val matchedCommands: List<CommandSpec> = emptyList(),
    val evalResult: SpotlightEvalResult? = null,
    val sectionLetters: List<Char> = emptyList(),
    val searchHeaderItemCount: Int = 0,
    val selectedResultIndex: Int = 0,
    val hasKeyboardSelection: Boolean = false,
    val prefs: LauncherPrefs = LauncherPrefs(),
    val prefsLoaded: Boolean = false,
    val usage: Map<String, AppUsage> = emptyMap(),
    val systemSnapshot: SystemSnapshot = SystemSnapshot(),
    val updateState: UpdateCheckState = UpdateCheckState.Idle,
    val currentVersionName: String = "2.3.0",
    val maxPinned: Int = 8
) {
    val isCommandMode: Boolean get() = query.trim().startsWith(">")
    val isExpandingQuery: Boolean get() = query.length > prevQueryLength
}

@Immutable
sealed interface UiEffect {
    data class Toast(val message: String) : UiEffect
    data class CopyToClipboard(val label: String, val text: String) : UiEffect
    data class LaunchFailed(val label: String) : UiEffect
    data object RequestDefaultHomeRole : UiEffect
    data object RequestLocalNetworkPermission : UiEffect
    data object RequestAllFilesAccess : UiEffect
    data object RequestUsageAccess : UiEffect
    data class Haptic(val type: HapticType) : UiEffect
}

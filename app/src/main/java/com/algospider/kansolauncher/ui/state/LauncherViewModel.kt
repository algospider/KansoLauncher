package com.algospider.kansolauncher.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.algospider.kansolauncher.KansoApp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SettingsSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

class LauncherViewModel(app: KansoApp) : ViewModel() {

    private val store = LauncherStore(
        prefsGateway = app.prefsRepository,
        catalogGateway = app.catalogRepository,
        systemGateway = app.systemBridge,
        scope = viewModelScope,
        ioDispatcher = Dispatchers.IO,
        fileGateway = app.fileRepository,
        updateGateway = app.updateRepository
    )

    val uiState: StateFlow<LauncherUiState> = store.uiState
    val effects: SharedFlow<UiEffect> = store.effects

    fun openFinder(initialPath: String? = null) = store.openFinder(initialPath)
    fun closeFinder() = store.closeFinder()
    fun onFinderQueryChange(q: String) = store.onFinderQueryChange(q)
    fun navigateFinderTo(path: String) = store.navigateFinderTo(path)
    fun navigateFinderUp() = store.navigateFinderUp()
    fun refreshFinder() = store.refreshFinder()
    fun onFileSortModeChange(mode: FileSortMode) = store.onFileSortModeChange(mode)
    fun onFinderViewModeChange(mode: FinderViewMode) = store.onFinderViewModeChange(mode)
    fun onToggleShowHiddenFiles() = store.onToggleShowHiddenFiles()
    fun onFileItemClick(item: FileItem) = store.onFileItemClick(item)
    fun onFileQuickLook(item: FileItem) = store.onFileQuickLook(item)
    fun onFileItemLongClick(item: FileItem) = store.onFileItemLongClick(item)
    fun onOpenFileChooser(item: FileItem) = store.onOpenFileChooser(item)
    fun onShareFile(item: FileItem) = store.onShareFile(item)
    fun onCopyFilePath(item: FileItem) = store.onCopyFilePath(item)
    fun onCreateFinderFolder(name: String) = store.onCreateFinderFolder(name)
    fun onRenameFileItem(item: FileItem, newName: String) = store.onRenameFileItem(item, newName)
    fun onDeleteFileItem(item: FileItem) = store.onDeleteFileItem(item)
    fun onRequestAllFilesAccess() = store.onRequestAllFilesAccess()
    fun onOpenSystemFiles() = store.onOpenSystemFiles()
    fun onOpenMacDrive() = store.onOpenMacDrive()
    fun openSearch(openKeyboard: Boolean = true) = store.openSearch(openKeyboard)
    fun closeSearch() = store.closeSearch()
    fun onHomeIntent() = store.onHomeIntent()
    fun onReturnToHome() = store.onReturnToHome()
    fun onQueryChange(q: String) = store.onQueryChange(q)
    fun onMoveSelection(delta: Int) = store.onMoveSelection(delta)
    fun onSortModeChange(mode: AppSortMode) = store.onSortModeChange(mode)
    fun onAppClick(app: AppEntry, bounds: LaunchBounds? = null) = store.onAppClick(app, bounds)
    fun onAppLongClick(app: AppEntry) = store.onAppLongClick(app)
    fun onDismissOverlay() = store.onDismissOverlay()
    fun onOpenSettings(section: SettingsSection = SettingsSection.HUB) = store.onOpenSettings(section)
    fun onOpenDockManager(fromSettings: Boolean = false, initialTab: Int = 0) =
        store.onOpenDockManager(fromSettings, initialTab)
    fun onOpenDockFolder(folderId: String) = store.onOpenDockFolder(folderId)
    fun onCloseDockFolder() = store.onCloseDockFolder()
    fun onOpenFolderActions(folderId: String) = store.onOpenFolderActions(folderId)
    fun onCreateDockFolder(name: String, initialAppKeys: List<String> = emptyList()) =
        store.onCreateDockFolder(name, initialAppKeys)
    fun onRenameDockFolder(folderId: String, newName: String) = store.onRenameDockFolder(folderId, newName)
    fun onDeleteDockFolder(folderId: String) = store.onDeleteDockFolder(folderId)
    fun onMoveDockFolder(folderId: String, delta: Int) = store.onMoveDockFolder(folderId, delta)
    fun onToggleAppInFolder(folderId: String, appKey: String) = store.onToggleAppInFolder(folderId, appKey)
    fun refreshSystemUsage() = store.refreshSystemUsage()
    fun onRequestUsageAccess() = store.onRequestUsageAccess()
    fun onRequestNotificationAccess() = store.onRequestNotificationAccess()
    fun onClearAppNotifications(packageName: String, profileId: Int = 0) = store.onClearAppNotifications(packageName, profileId)
    fun onMediaPlayPause() = store.onMediaPlayPause()
    fun onMediaNext() = store.onMediaNext()
    fun onOpenActiveMediaApp() = store.onOpenActiveMediaApp()
    fun onCheckForUpdates() = store.onCheckForUpdates()
    fun onDownloadAndInstallUpdate() = store.onDownloadAndInstallUpdate()
    fun onInstallReadyUpdate() = store.onInstallReadyUpdate()
    fun onOpenLatestReleasePage() = store.onOpenLatestReleasePage()
    fun onDismissUpdateState() = store.onDismissUpdateState()
    fun onOpenSetup() = store.onOpenSetup()
    fun onCompleteSetup() = store.onCompleteSetup()
    fun onUpdatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) = store.onUpdatePrefs(transform)
    fun onPinToggle(app: AppEntry) = store.onPinToggle(app)
    fun onMovePinned(key: String, delta: Int) = store.onMovePinned(key, delta)
    fun onHideApp(app: AppEntry) = store.onHideApp(app)
    fun onRestoreHiddenApp(key: String) = store.onRestoreHiddenApp(key)
    fun onOpenAppInfo(app: AppEntry) = store.onOpenAppInfo(app)
    fun onUninstallApp(app: AppEntry) = store.onUninstallApp(app)
    fun onCommandClick(id: QuickCommandId) = store.onCommandClick(id)
    fun onShortcutClick(shortcut: AppShortcutSummary, bounds: LaunchBounds? = null) =
        store.onShortcutClick(shortcut, bounds)
    fun onLaunchPinnedShortcut(shortcut: PinnedShortcut, bounds: LaunchBounds? = null) =
        store.onLaunchPinnedShortcut(shortcut, bounds)
    fun onRemovePinnedShortcut(key: String) = store.onRemovePinnedShortcut(key)
    fun onSubmitSearch() = store.onSubmitSearch()
    fun onWebSearchClick() = store.onWebSearchClick()
    fun onCopyEvalResult() = store.onCopyEvalResult()
    fun onAirBridgeClick() = store.onAirBridgeClick()
    fun onClockClick() = store.onClockClick()
    fun onDateClick() = store.onDateClick()
    fun onTorchPillClick() = store.onTorchPillClick()
    fun onDefaultHomeClick() = store.onDefaultHomeClick()
    fun onDismissDefaultHomeHint() = store.onDismissDefaultHomeHint()

    companion object {
        fun factory(app: KansoApp): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
                    return LauncherViewModel(app) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }
}

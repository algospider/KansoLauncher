package com.algospider.kansolauncher

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.algospider.kansolauncher.domain.HomeDoubleTapAction
import com.algospider.kansolauncher.domain.HomeSwipeDownAction
import com.algospider.kansolauncher.domain.notificationSummaryFor
import com.algospider.kansolauncher.ui.components.AppIconResolver
import com.algospider.kansolauncher.ui.finder.FileActionsSheet
import com.algospider.kansolauncher.ui.finder.FinderQuickLookSheet
import com.algospider.kansolauncher.ui.settings.AppActionsSheet
import com.algospider.kansolauncher.ui.settings.DockManagerSheet
import com.algospider.kansolauncher.ui.settings.FolderActionsSheet
import com.algospider.kansolauncher.ui.settings.SettingsSheet
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.LauncherUiState
import com.algospider.kansolauncher.ui.state.LauncherViewModel
import com.algospider.kansolauncher.ui.theme.LocalKansoHaptics

@Composable
internal fun BindOverlayTransitionHaptics(overlay: LauncherOverlay) {
    val currentHaptics by rememberUpdatedState(LocalKansoHaptics.current)
    var previousOverlay by remember { mutableStateOf(overlay) }
    LaunchedEffect(overlay) {
        if (previousOverlay != overlay) {
            when {
                previousOverlay == LauncherOverlay.None && overlay != LauncherOverlay.None -> {
                    currentHaptics.morphExpand()
                }
                previousOverlay != LauncherOverlay.None && overlay == LauncherOverlay.None -> {
                    currentHaptics.morphCollapse()
                }
                else -> {
                    currentHaptics.mechanicalDetent()
                }
            }
            previousOverlay = overlay
        }
    }
}

@Composable
internal fun KansoOverlayModals(
    overlay: LauncherOverlay,
    uiState: LauncherUiState,
    iconCache: AppIconResolver,
    viewModel: LauncherViewModel,
    onLaunchHomeRole: () -> Unit,
    onRequestAllFilesAccess: () -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    when (overlay) {
        is LauncherOverlay.AppActions -> {
            AppActionsSheet(
                overlay = overlay,
                prefs = uiState.prefs,
                maxPinned = uiState.maxPinned,
                isDefaultHome = uiState.systemSnapshot.isDefaultHome,
                activeNotification = if (uiState.prefs.showNotificationBadges && uiState.systemSnapshot.notificationAccessGranted) {
                    notificationSummaryFor(overlay.app, uiState.systemSnapshot.activeNotifications)
                } else {
                    null
                },
                iconCache = iconCache,
                onPinToggle = viewModel::onPinToggle,
                onMovePinned = viewModel::onMovePinned,
                onCreateDockFolder = viewModel::onCreateDockFolder,
                onToggleAppInFolder = viewModel::onToggleAppInFolder,
                onShortcutClick = viewModel::onShortcutClick,
                onOpenApp = { viewModel.onAppClick(overlay.app, null) },
                onClearNotification = { viewModel.onClearAppNotifications(overlay.app.packageName, overlay.app.profileId) },
                onAppInfo = viewModel::onOpenAppInfo,
                onHideApp = viewModel::onHideApp,
                onUninstall = viewModel::onUninstallApp,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        is LauncherOverlay.Settings -> {
            SettingsSheet(
                prefs = uiState.prefs,
                hiddenApps = uiState.hiddenApps,
                systemSnapshot = uiState.systemSnapshot,
                updateState = uiState.updateState,
                currentVersionName = uiState.currentVersionName,
                installedIconPacks = uiState.installedIconPacks,
                initialSection = overlay.initialSection,
                onUpdatePrefs = viewModel::onUpdatePrefs,
                onOpenDockManager = { viewModel.onOpenDockManager(fromSettings = true) },
                onRestoreHiddenApp = viewModel::onRestoreHiddenApp,
                onRequestDefaultHome = onLaunchHomeRole,
                onRequestAllFilesAccess = onRequestAllFilesAccess,
                onRequestUsageAccess = onRequestUsageAccess,
                onRequestNotificationAccess = viewModel::onRequestNotificationAccess,
                onCheckForUpdates = viewModel::onCheckForUpdates,
                onDownloadAndInstallUpdate = viewModel::onDownloadAndInstallUpdate,
                onInstallReadyUpdate = viewModel::onInstallReadyUpdate,
                onOpenLatestReleasePage = viewModel::onOpenLatestReleasePage,
                onDismissUpdateState = viewModel::onDismissUpdateState,
                onOpenSetup = viewModel::onOpenSetup,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        is LauncherOverlay.DockManager -> {
            DockManagerSheet(
                allApps = uiState.allApps,
                pinnedApps = uiState.pinnedApps,
                prefs = uiState.prefs,
                usage = uiState.usage,
                systemSnapshot = uiState.systemSnapshot,
                maxPinned = uiState.maxPinned,
                initialTab = overlay.initialTab,
                iconCache = iconCache,
                onUpdatePrefs = viewModel::onUpdatePrefs,
                onPinToggle = viewModel::onPinToggle,
                onMovePinned = viewModel::onMovePinned,
                onCreateFolder = viewModel::onCreateDockFolder,
                onRenameFolder = viewModel::onRenameDockFolder,
                onDeleteFolder = viewModel::onDeleteDockFolder,
                onMoveFolder = viewModel::onMoveDockFolder,
                onToggleAppInFolder = viewModel::onToggleAppInFolder,
                onRequestUsageAccess = onRequestUsageAccess,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        is LauncherOverlay.FolderActions -> {
            val folder = uiState.prefs.dockFolders.firstOrNull { it.id == overlay.folderId }
            if (folder != null) {
                FolderActionsSheet(
                    folder = folder,
                    allFolders = uiState.prefs.dockFolders,
                    allApps = uiState.allApps,
                    hiddenKeys = uiState.prefs.hiddenKeys,
                    usage = uiState.usage,
                    iconCache = iconCache,
                    onOpenInDock = { viewModel.onOpenDockFolder(folder.id) },
                    onOpenManagerFolders = { viewModel.onOpenDockManager(fromSettings = false, initialTab = 1) },
                    onRenameFolder = { newName -> viewModel.onRenameDockFolder(folder.id, newName) },
                    onToggleAppInFolder = { appKey -> viewModel.onToggleAppInFolder(folder.id, appKey) },
                    onDeleteFolder = { viewModel.onDeleteDockFolder(folder.id) },
                    onDismiss = viewModel::onDismissOverlay
                )
            }
        }
        is LauncherOverlay.FileActions -> {
            FileActionsSheet(
                item = overlay.item,
                onQuickLook = viewModel::onFileQuickLook,
                onOpen = viewModel::onFileItemClick,
                onOpenWith = viewModel::onOpenFileChooser,
                onShare = viewModel::onShareFile,
                onCopyPath = viewModel::onCopyFilePath,
                onRename = viewModel::onRenameFileItem,
                onDelete = viewModel::onDeleteFileItem,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        is LauncherOverlay.FileQuickLook -> {
            FinderQuickLookSheet(
                item = overlay.item,
                preview = overlay.preview,
                isLoading = overlay.isLoading,
                onOpenWith = viewModel::onOpenFileChooser,
                onShare = viewModel::onShareFile,
                onCopyPath = viewModel::onCopyFilePath,
                onDismiss = viewModel::onDismissOverlay
            )
        }
        LauncherOverlay.Setup, LauncherOverlay.None, LauncherOverlay.Search, LauncherOverlay.Finder -> Unit
    }
}

internal fun dispatchDoubleTap(action: HomeDoubleTapAction, vm: LauncherViewModel) = when (action) {
    HomeDoubleTapAction.SETTINGS -> vm.onOpenSettings()
    HomeDoubleTapAction.SPOTLIGHT -> vm.openSearch(openKeyboard = true)
    HomeDoubleTapAction.FINDER -> vm.openFinder()
    HomeDoubleTapAction.NONE -> Unit
}

internal fun dispatchSwipeDown(action: HomeSwipeDownAction, vm: LauncherViewModel) = when (action) {
    HomeSwipeDownAction.SPOTLIGHT -> vm.openSearch(openKeyboard = true)
    HomeSwipeDownAction.FINDER -> vm.openFinder()
    HomeSwipeDownAction.TORCH -> vm.onTorchPillClick()
    HomeSwipeDownAction.NONE -> Unit
}

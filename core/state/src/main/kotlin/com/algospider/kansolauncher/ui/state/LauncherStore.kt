package com.algospider.kansolauncher.ui.state

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.FileGateway
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.HapticType
import com.algospider.kansolauncher.domain.IconPackInfo
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.NoOpFileGateway
import com.algospider.kansolauncher.domain.NoOpUpdateGateway
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.UpdateGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Central state orchestrator delegating Finder, Dock-folder, and App/Command workflows. */
class LauncherStore(
    private val prefsGateway: PrefsGateway,
    private val catalogGateway: CatalogGateway,
    private val systemGateway: SystemGateway,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    fileGateway: FileGateway = NoOpFileGateway,
    private val updateGateway: UpdateGateway = NoOpUpdateGateway
) {
    private val internalState = MutableStateFlow(InternalUiState())
    private val installedIconPacksFlow = MutableStateFlow<List<IconPackInfo>>(emptyList())
    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 32)
    val effects: SharedFlow<UiEffect> = _effects.asSharedFlow()

    private val finder = FinderCoordinator(
        fileGateway = fileGateway,
        internalState = internalState,
        uiStateProvider = { uiState.value },
        scope = scope,
        ioDispatcher = ioDispatcher,
        emitEffect = { _effects.tryEmit(it) }
    )

    private val coreInputsFlow = combine(
        internalState,
        catalogGateway.apps,
        combine(prefsGateway.prefs, prefsGateway.isPrefsLoaded, ::PrefsAndLoaded),
        prefsGateway.usage,
        combine(systemGateway.snapshot, installedIconPacksFlow, ::Pair)
    ) { internal, allApps, prefsBundle, usage, sysAndPacks ->
        CoreStoreInputs(
            internal = internal,
            allApps = allApps,
            prefs = prefsBundle.prefs,
            prefsLoaded = prefsBundle.prefsLoaded,
            usage = usage,
            snapshot = sysAndPacks.first,
            installedIconPacks = sysAndPacks.second
        )
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        coreInputsFlow,
        finder.diskState,
        updateGateway.updateState
    ) { core, disk, updateState ->
        SpotlightProjection.project(
            core = core,
            disk = disk,
            updateState = updateState,
            defaultRootPath = finder.defaultRootPath(),
            currentVersionName = updateGateway.currentVersionName,
            maxPinned = MAX_PINNED
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherUiState()
    )

    private val actions = AppAndCommandCoordinator(
        prefsGateway = prefsGateway,
        catalogGateway = catalogGateway,
        systemGateway = systemGateway,
        updateGateway = updateGateway,
        internalState = internalState,
        uiStateProvider = { uiState.value },
        scope = scope,
        ioDispatcher = ioDispatcher,
        emitEffect = { _effects.tryEmit(it) },
        onOpenFinder = { openFinder() },
        onOpenSettings = { section -> onOpenSettings(section) },
        onOpenDockManager = { onOpenDockManager(fromSettings = false) },
        onCloseSearch = { closeSearch() },
        onUpdatePrefs = ::onUpdatePrefs
    )

    init {
        scope.launch { catalogGateway.refreshCatalog() }
        scope.launch { installedIconPacksFlow.value = catalogGateway.loadInstalledIconPacks() }
        scope.launch { prefsGateway.refreshSystemUsage() }
        scope.launch {
            combine(catalogGateway.apps, catalogGateway.hasInitialLoad) { apps, loaded ->
                apps to loaded
            }.collectLatest { (apps, loaded) ->
                if (!loaded) return@collectLatest
                val seedKeys = catalogGateway.resolveDefaultSeedKeys(apps)
                prefsGateway.ensureSeeded(apps, seedKeys)
                if (apps.isNotEmpty()) {
                    val availableKeys = apps.asSequence().map { it.key }.toHashSet()
                    prefsGateway.updatePrefs { current ->
                        val pruned = current.pinnedKeys.filter { key ->
                            val isPersonalKey = !key.substringBefore('/').contains(':')
                            if (isPersonalKey) key in availableKeys else true
                        }
                        if (pruned == current.pinnedKeys) current else current.copy(pinnedKeys = pruned)
                    }
                }
            }
        }
    }

    // Finder actions
    fun openFinder(initialPath: String? = null) {
        actions.cancelShortcutLoads()
        finder.openDirectoryOverlay(initialPath)
    }

    fun closeFinder() {
        actions.cancelShortcutLoads()
        finder.closeOverlay()
    }

    fun onFinderQueryChange(q: String) = internalState.update { it.copy(finderQuery = q) }
    fun navigateFinderTo(path: String) = finder.navigateTo(path)
    fun navigateFinderUp() = finder.navigateUp()
    fun refreshFinder() = finder.refreshIfActive()

    fun onFileSortModeChange(mode: FileSortMode) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { it.copy(finderSortMode = mode) }
    }

    fun onFinderViewModeChange(mode: FinderViewMode) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { it.copy(finderViewMode = mode) }
    }

    fun onToggleShowHiddenFiles() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { it.copy(finderShowHidden = !it.finderShowHidden) }
    }

    fun onFileItemClick(item: FileItem) = finder.openItem(item = item, chooser = false)
    fun onFileQuickLook(item: FileItem) = finder.openQuickLook(item)
    fun onFileItemLongClick(item: FileItem) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.LONG_PRESS))
        internalState.update { it.copy(overlay = LauncherOverlay.FileActions(item)) }
    }

    fun onOpenFileChooser(item: FileItem) = finder.openItem(item = item, chooser = true)
    fun onShareFile(item: FileItem) = finder.shareItem(item)
    fun onCopyFilePath(item: FileItem) = finder.copyPath(item)
    fun onCreateFinderFolder(name: String) = finder.createFolder(name)
    fun onRenameFileItem(item: FileItem, newName: String) = finder.renameItem(item, newName)
    fun onDeleteFileItem(item: FileItem) = finder.deleteItem(item)

    fun onRequestAllFilesAccess() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        _effects.tryEmit(UiEffect.RequestAllFilesAccess)
    }

    fun onOpenSystemFiles() = finder.openSystemFiles()

    fun onOpenMacDrive() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        when (val res = systemGateway.executeCommand(QuickCommandId.AIRBRIDGE_FILES)) {
            is CommandExecResult.Failed -> _effects.tryEmit(UiEffect.Toast(res.message))
            else -> Unit
        }
    }

    // Spotlight, Home, and Overlay transitions
    fun openSearch(openKeyboard: Boolean = true) {
        actions.cancelShortcutLoads()
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                searchAutoFocus = openKeyboard,
                finderQuery = "",
                searchSessionId = it.searchSessionId + 1L,
                overlay = LauncherOverlay.Search,
                activeDockFolderId = null,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
    }

    fun closeSearch() {
        actions.cancelShortcutLoads()
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                homeResetToken = it.homeResetToken + 1L,
                overlay = LauncherOverlay.None,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
    }

    fun onHomeIntent() {
        actions.cancelShortcutLoads()
        finder.cancelLoads()
        internalState.update {
            val keepSetup = it.overlay == LauncherOverlay.Setup && !prefsGateway.prefs.value.hasCompletedSetup
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                homeResetToken = it.homeResetToken + 1L,
                overlay = if (keepSetup) LauncherOverlay.Setup else LauncherOverlay.None,
                activeDockFolderId = null,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
    }

    fun onReturnToHome() {
        internalState.update { prev ->
            if (prev.overlay == LauncherOverlay.None) {
                prev.copy(homeResetToken = prev.homeResetToken + 1L, activeDockFolderId = null)
            } else {
                prev
            }
        }
    }

    fun onQueryChange(q: String) {
        internalState.update { prev ->
            prev.copy(query = q, prevQueryLength = prev.query.length, selectedResultIndex = 0, hasKeyboardSelection = false)
        }
    }

    fun onMoveSelection(delta: Int) {
        val state = uiState.value
        val hasWebFallback = state.query.trim().isNotEmpty() && !state.isCommandMode && state.evalResult == null
        val total = state.searchHeaderItemCount + state.filteredApps.size + (if (hasWebFallback) 1 else 0)
        if (total <= 0) return
        internalState.update { prev ->
            prev.copy(selectedResultIndex = (prev.selectedResultIndex + delta).coerceIn(0, total - 1), hasKeyboardSelection = true)
        }
    }

    fun onSortModeChange(mode: AppSortMode) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        internalState.update { it.copy(selectedResultIndex = 0) }
        onUpdatePrefs { it.copy(sortMode = mode) }
    }

    fun onDismissOverlay() {
        actions.cancelShortcutLoads()
        internalState.update(SpotlightProjection::dismissOverlay)
    }

    // Dock folders & pinned slots
    fun onOpenDockFolder(folderId: String) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        internalState.update { prev ->
            prev.copy(
                activeDockFolderId = folderId,
                overlay = if (prev.overlay is LauncherOverlay.FolderActions) LauncherOverlay.None else prev.overlay
            )
        }
    }

    fun onCloseDockFolder() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        internalState.update { it.copy(activeDockFolderId = null, homeResetToken = it.homeResetToken + 1L) }
    }

    fun onOpenFolderActions(folderId: String) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.LONG_PRESS))
        actions.cancelShortcutLoads()
        internalState.update { it.copy(overlay = LauncherOverlay.FolderActions(folderId = folderId)) }
    }

    fun onCreateDockFolder(name: String, initialAppKeys: List<String> = emptyList()) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        onUpdatePrefs { DockFolderCoordinator.createFolder(it, name, initialAppKeys) }
    }

    fun onRenameDockFolder(folderId: String, newName: String) {
        if (newName.trim().isEmpty()) return
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        onUpdatePrefs { DockFolderCoordinator.renameFolder(it, folderId, newName) }
    }

    fun onDeleteDockFolder(folderId: String) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        internalState.update { prev ->
            prev.copy(
                activeDockFolderId = if (prev.activeDockFolderId == folderId) null else prev.activeDockFolderId,
                overlay = if ((prev.overlay as? LauncherOverlay.FolderActions)?.folderId == folderId) {
                    LauncherOverlay.None
                } else {
                    prev.overlay
                }
            )
        }
        onUpdatePrefs { DockFolderCoordinator.deleteFolder(it, folderId) }
    }

    fun onMoveDockFolder(folderId: String, delta: Int) {
        if (delta == 0) return
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { DockFolderCoordinator.moveFolder(it, folderId, delta) }
    }

    fun onToggleAppInFolder(folderId: String, appKey: String) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        onUpdatePrefs { DockFolderCoordinator.toggleAppInFolder(it, folderId, appKey) }
    }

    fun onOpenDockManager(fromSettings: Boolean = false, initialTab: Int = 0) {
        actions.cancelShortcutLoads()
        scope.launch { prefsGateway.refreshSystemUsage() }
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                activeDockFolderId = null,
                overlay = LauncherOverlay.DockManager(fromSettings = fromSettings, initialTab = initialTab),
                selectedResultIndex = 0
            )
        }
    }

    fun onPinToggle(app: AppEntry) {
        val currentPrefs = uiState.value.prefs
        val alreadyPinned = app.key in currentPrefs.pinnedKeys
        if (!alreadyPinned && currentPrefs.pinnedKeys.size >= MAX_PINNED) {
            _effects.tryEmit(UiEffect.Toast("Up to $MAX_PINNED apps can be pinned to Home"))
            return
        }
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        onUpdatePrefs { DockFolderCoordinator.togglePin(it, app.key, MAX_PINNED) }
    }

    fun onMovePinned(key: String, delta: Int) {
        if (delta == 0) return
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { DockFolderCoordinator.movePinned(it, key, delta) }
    }

    // Settings, updates, & setup
    fun refreshSystemUsage() { scope.launch { prefsGateway.refreshSystemUsage() } }

    fun onRequestUsageAccess() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        _effects.tryEmit(UiEffect.RequestUsageAccess)
    }

    fun onRequestNotificationAccess() = actions.requestNotificationAccess()
    fun onClearAppNotifications(packageName: String, profileId: Int = 0) = actions.clearAppNotifications(packageName, profileId)
    fun onMediaPlayPause() = actions.toggleMediaPlayPause()
    fun onMediaNext() = actions.skipMediaNext()
    fun onOpenActiveMediaApp() = actions.openActiveMediaApp()
    fun onCheckForUpdates() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        updateGateway.checkForUpdates()
    }

    fun onDownloadAndInstallUpdate() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        updateGateway.downloadAndInstallUpdate()
    }

    fun onInstallReadyUpdate() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        updateGateway.installReadyUpdate()
    }

    fun onOpenLatestReleasePage() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        updateGateway.openLatestReleasePage()
    }

    fun onDismissUpdateState() = updateGateway.dismissUpdateState()

    fun onOpenSettings(section: SettingsSection = SettingsSection.HUB) {
        actions.cancelShortcutLoads()
        scope.launch { installedIconPacksFlow.value = catalogGateway.loadInstalledIconPacks() }
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                overlay = LauncherOverlay.Settings(section),
                activeDockFolderId = null,
                selectedResultIndex = 0
            )
        }
    }

    fun onOpenSetup() {
        actions.cancelShortcutLoads()
        internalState.update {
            it.copy(query = "", prevQueryLength = 0, finderQuery = "", overlay = LauncherOverlay.Setup, selectedResultIndex = 0)
        }
    }

    fun onCompleteSetup() {
        onUpdatePrefs { it.copy(hasCompletedSetup = true) }
        internalState.update { it.copy(homeResetToken = it.homeResetToken + 1L, overlay = LauncherOverlay.None) }
    }

    fun onUpdatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) {
        scope.launch { prefsGateway.updatePrefs(transform) }
    }

    // Delegated app, command, & status-bar actions
    fun onAppClick(app: AppEntry, bounds: LaunchBounds? = null) = actions.launchApp(app, bounds)
    fun onAppLongClick(app: AppEntry) = actions.openAppActions(app)
    fun onHideApp(app: AppEntry) = actions.hideApp(app)
    fun onRestoreHiddenApp(key: String) = actions.restoreHiddenApp(key)
    fun onOpenAppInfo(app: AppEntry) = actions.openAppInfo(app)
    fun onUninstallApp(app: AppEntry) = actions.uninstallApp(app)
    fun onCommandClick(id: QuickCommandId) = actions.executeCommand(id)
    fun onShortcutClick(shortcut: AppShortcutSummary, bounds: LaunchBounds? = null) =
        actions.launchShortcut(shortcut, bounds)
    fun onLaunchPinnedShortcut(shortcut: PinnedShortcut, bounds: LaunchBounds? = null) =
        actions.launchShortcut(shortcut.toSummary(), bounds)
    fun onRemovePinnedShortcut(key: String) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        onUpdatePrefs { prefs ->
            prefs.copy(pinnedShortcuts = prefs.pinnedShortcuts.filterNot { it.key == key })
        }
    }
    fun onSubmitSearch() = actions.submitSearch()
    fun onWebSearchClick() = actions.openWebSearch()
    fun onCopyEvalResult() = actions.copyEvalResult()
    fun onAirBridgeClick() = actions.clickAirBridge()
    fun onClockClick() = actions.clickClock()
    fun onDateClick() = actions.clickDate()
    fun onTorchPillClick() = actions.toggleTorchPill()
    fun onDefaultHomeClick() = actions.requestDefaultHome()
    fun onDismissDefaultHomeHint() = onUpdatePrefs { it.copy(dismissedDefaultHomeHint = true) }

    companion object {
        const val MAX_PINNED = 8
    }
}

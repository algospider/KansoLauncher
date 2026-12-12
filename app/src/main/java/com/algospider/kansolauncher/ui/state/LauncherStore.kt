package com.algospider.kansolauncher.ui.state

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.CommandMatcher
import com.algospider.kansolauncher.domain.FileActionResult
import com.algospider.kansolauncher.domain.FileGateway
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileMutationResult
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderListing
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.HapticType
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.NoOpFileGateway
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.ShadeResult
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
import kotlinx.coroutines.withContext

class LauncherStore(
    private val prefsGateway: PrefsGateway,
    private val catalogGateway: CatalogGateway,
    private val systemGateway: SystemGateway,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val fileGateway: FileGateway = NoOpFileGateway
) {
    private data class InternalUi(
        val query: String = "",
        val prevQueryLength: Int = 0,
        val searchAutoFocus: Boolean = true,
        val finderQuery: String = "",
        val searchSessionId: Long = 0L,
        val homeResetToken: Long = 0L,
        val overlay: LauncherOverlay = LauncherOverlay.None,
        val selectedResultIndex: Int = 0,
        val hasKeyboardSelection: Boolean = false
    )

    private data class FinderDiskState(
        val path: String = "",
        val parentPath: String? = null,
        val locations: List<FinderLocation> = emptyList(),
        val rawItems: List<FileItem> = emptyList(),
        val isLoading: Boolean = false,
        val readable: Boolean = true,
        val errorMessage: String? = null
    )

    private val internalState = MutableStateFlow(InternalUi())
    private val finderDiskState = MutableStateFlow(FinderDiskState())

    private val _effects = MutableSharedFlow<UiEffect>(extraBufferCapacity = 32)
    val effects: SharedFlow<UiEffect> = _effects.asSharedFlow()

    private var hasPromptedAccessibilityThisSession = false
    private var shortcutLoadJob: Job? = null
    private var finderLoadJob: Job? = null

    private data class CoreInputs(
        val internal: InternalUi,
        val allApps: List<AppEntry>,
        val prefs: LauncherPrefs,
        val prefsLoaded: Boolean,
        val usage: Map<String, com.algospider.kansolauncher.domain.AppUsage>,
        val snapshot: SystemSnapshot
    )

    private data class PrefsAndLoaded(
        val prefs: LauncherPrefs,
        val prefsLoaded: Boolean
    )

    private val coreInputsFlow = combine(
        internalState,
        catalogGateway.apps,
        combine(prefsGateway.prefs, prefsGateway.isPrefsLoaded, ::PrefsAndLoaded),
        prefsGateway.usage,
        systemGateway.snapshot
    ) { internal, allApps, prefsBundle, usage, snapshot ->
        CoreInputs(internal, allApps, prefsBundle.prefs, prefsBundle.prefsLoaded, usage, snapshot)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        coreInputsFlow,
        finderDiskState
    ) { core, disk ->
        val (internal, allApps, prefs, prefsLoaded, usage, snapshot) = core
        val visibleApps = allApps.filter { it.key !in prefs.hiddenKeys }
        val hiddenApps = allApps.filter { it.key in prefs.hiddenKeys }
        val visibleByKey = visibleApps.associateBy { it.key }
        val pinnedApps = prefs.pinnedKeys
            .asSequence()
            .mapNotNull { visibleByKey[it] }
            .take(MAX_PINNED)
            .toList()

        val nowMs = snapshot.nowMs.takeIf { it > 0L } ?: System.currentTimeMillis()
        val pinnedKeySet = pinnedApps.asSequence().map { it.key }.toHashSet()
        val remainingDockApps = visibleApps
            .filter { it.key !in pinnedKeySet }
            .let { rest ->
                SearchEngine.searchApps(
                    apps = rest,
                    rawQuery = "",
                    sortMode = AppSortMode.SMART,
                    usage = usage,
                    nowMs = nowMs
                )
            }
        val dockApps = pinnedApps + remainingDockApps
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
            .filter { (usage[it.key]?.lastLaunchMs ?: 0L) > 0L }
            .sortedByDescending { usage[it.key]?.lastLaunchMs ?: 0L }
            .take(5)
            .toList()

        val evalResult = if (isCommandMode) null else SpotlightEvaluator.evaluate(trimmed)
        val rawMatchedCommands = CommandMatcher.matchCommands(trimmed, snapshot)
        val matchedCommands = if (isCommandMode || filteredApps.size <= 3) {
            rawMatchedCommands
        } else {
            emptyList()
        }

        val showAlphaLetters = prefs.sortMode == AppSortMode.ALPHA && trimmed.isEmpty() && !isCommandMode
        val sectionLetters = if (showAlphaLetters) {
            SearchEngine.computeSectionLetters(filteredApps)
        } else {
            emptyList()
        }

        val rootPath = fileGateway.defaultRootPath()
        val activeFinderPath = disk.path.ifBlank { rootPath }
        val finderBreadcrumbs = FinderEngine.buildBreadcrumbs(activeFinderPath, rootPath)
        val finderFiles = FinderEngine.sortAndFilter(
            items = disk.rawItems,
            showHidden = prefs.finderShowHidden,
            sortMode = prefs.finderSortMode,
            query = internal.finderQuery
        )

        val headerCount = (if (evalResult != null) 1 else 0) + matchedCommands.size
        val hasWebFallback = trimmed.isNotEmpty() && !isCommandMode && evalResult == null
        val totalSelectable = headerCount + filteredApps.size + (if (hasWebFallback) 1 else 0)
        val clampedSelection = if (totalSelectable <= 0) {
            0
        } else {
            internal.selectedResultIndex.coerceIn(0, totalSelectable - 1)
        }

        LauncherUiState(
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
            dockApps = dockApps,
            hiddenApps = hiddenApps,
            filteredApps = filteredApps,
            recentApps = recentApps,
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
            maxPinned = MAX_PINNED
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherUiState()
    )

    init {
        scope.launch {
            catalogGateway.refreshCatalog()
        }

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

    fun openFinder(initialPath: String? = null) {
        shortcutLoadJob?.cancel()
        val targetPath = initialPath ?: finderDiskState.value.path.ifBlank { fileGateway.defaultRootPath() }
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                overlay = LauncherOverlay.Finder,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
        loadFinderDirectory(targetPath)
    }

    fun closeFinder() {
        shortcutLoadJob?.cancel()
        finderLoadJob?.cancel()
        internalState.update {
            it.copy(
                finderQuery = "",
                homeResetToken = it.homeResetToken + 1L,
                overlay = LauncherOverlay.None
            )
        }
    }

    fun onFinderQueryChange(q: String) {
        internalState.update { prev ->
            prev.copy(finderQuery = q)
        }
    }

    fun navigateFinderTo(path: String) {
        internalState.update { it.copy(finderQuery = "") }
        loadFinderDirectory(path)
    }

    fun navigateFinderUp() {
        val parent = uiState.value.finderParentPath ?: return
        navigateFinderTo(parent)
    }

    fun refreshFinder() {
        if (uiState.value.overlay == LauncherOverlay.Finder ||
            uiState.value.overlay is LauncherOverlay.FileActions
        ) {
            loadFinderDirectory(uiState.value.finderPath.ifBlank { fileGateway.defaultRootPath() })
        }
    }

    fun onFileSortModeChange(mode: FileSortMode) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        scope.launch {
            prefsGateway.updatePrefs { it.copy(finderSortMode = mode) }
        }
    }

    fun onFinderViewModeChange(mode: FinderViewMode) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        scope.launch {
            prefsGateway.updatePrefs { it.copy(finderViewMode = mode) }
        }
    }

    fun onToggleShowHiddenFiles() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        scope.launch {
            prefsGateway.updatePrefs { it.copy(finderShowHidden = !it.finderShowHidden) }
        }
    }

    fun onFileItemClick(item: FileItem) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        if (item.isDirectory) {
            navigateFinderTo(item.path)
            return
        }
        when (val result = fileGateway.openFile(item.path, chooser = false)) {
            is FileActionResult.Opened -> Unit
            is FileActionResult.Failed -> _effects.tryEmit(UiEffect.Toast(result.reason))
        }
    }

    fun onFileItemLongClick(item: FileItem) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.LONG_PRESS))
        internalState.update { it.copy(overlay = LauncherOverlay.FileActions(item)) }
    }

    fun onOpenFileChooser(item: FileItem) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        if (item.isDirectory) {
            navigateFinderTo(item.path)
            internalState.update { it.copy(overlay = LauncherOverlay.Finder) }
            return
        }
        when (val result = fileGateway.openFile(item.path, chooser = true)) {
            is FileActionResult.Opened -> internalState.update { it.copy(overlay = LauncherOverlay.Finder) }
            is FileActionResult.Failed -> _effects.tryEmit(UiEffect.Toast(result.reason))
        }
    }

    fun onShareFile(item: FileItem) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        when (val result = fileGateway.shareFile(item.path)) {
            is FileActionResult.Opened -> internalState.update { it.copy(overlay = LauncherOverlay.Finder) }
            is FileActionResult.Failed -> _effects.tryEmit(UiEffect.Toast(result.reason))
        }
    }

    fun onCopyFilePath(item: FileItem) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        _effects.tryEmit(UiEffect.CopyToClipboard("Path", item.path))
        _effects.tryEmit(UiEffect.Toast("Copied path"))
        internalState.update { it.copy(overlay = LauncherOverlay.Finder) }
    }

    fun onCreateFinderFolder(name: String) {
        val currentDir = uiState.value.finderPath.ifBlank { fileGateway.defaultRootPath() }
        scope.launch {
            when (val res = fileGateway.createFolder(currentDir, name)) {
                is FileMutationResult.Success -> {
                    _effects.tryEmit(UiEffect.Toast(res.message))
                    loadFinderDirectory(currentDir)
                }
                is FileMutationResult.Failed -> _effects.tryEmit(UiEffect.Toast(res.reason))
            }
        }
    }

    fun onRenameFileItem(item: FileItem, newName: String) {
        val currentDir = uiState.value.finderPath.ifBlank { fileGateway.defaultRootPath() }
        scope.launch {
            when (val res = fileGateway.renameItem(item.path, newName)) {
                is FileMutationResult.Success -> {
                    _effects.tryEmit(UiEffect.Toast(res.message))
                    internalState.update { prev ->
                        if (prev.overlay is LauncherOverlay.FileActions) {
                            prev.copy(overlay = LauncherOverlay.Finder)
                        } else {
                            prev
                        }
                    }
                    loadFinderDirectory(currentDir)
                }
                is FileMutationResult.Failed -> _effects.tryEmit(UiEffect.Toast(res.reason))
            }
        }
    }

    fun onDeleteFileItem(item: FileItem) {
        val currentDir = uiState.value.finderPath.ifBlank { fileGateway.defaultRootPath() }
        scope.launch {
            when (val res = fileGateway.deleteItem(item.path)) {
                is FileMutationResult.Success -> {
                    _effects.tryEmit(UiEffect.Toast(res.message))
                    internalState.update { prev ->
                        if (prev.overlay is LauncherOverlay.FileActions) {
                            prev.copy(overlay = LauncherOverlay.Finder)
                        } else {
                            prev
                        }
                    }
                    loadFinderDirectory(currentDir)
                }
                is FileMutationResult.Failed -> _effects.tryEmit(UiEffect.Toast(res.reason))
            }
        }
    }

    fun onRequestAllFilesAccess() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        _effects.tryEmit(UiEffect.RequestAllFilesAccess)
    }

    fun onOpenSystemFiles() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        if (!fileGateway.openSystemFiles(uiState.value.finderPath)) {
            _effects.tryEmit(UiEffect.Toast("No compatible Files app available"))
        }
    }

    fun onOpenMacDrive() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        when (val res = systemGateway.executeCommand(QuickCommandId.AIRBRIDGE_FILES)) {
            is CommandExecResult.Failed -> _effects.tryEmit(UiEffect.Toast(res.message))
            else -> Unit
        }
    }

    private fun loadFinderDirectory(path: String) {
        finderLoadJob?.cancel()
        val locations = fileGateway.quickLocations()
        finderDiskState.update { prev ->
            prev.copy(
                path = path,
                locations = locations,
                isLoading = true,
                errorMessage = null
            )
        }
        finderLoadJob = scope.launch {
            val listing = withContext(ioDispatcher) {
                fileGateway.listDirectory(
                    path = path,
                    showHidden = true,
                    sortMode = FileSortMode.NAME,
                    query = ""
                )
            }
            finderDiskState.value = FinderDiskState(
                path = listing.currentPath,
                parentPath = listing.parentPath,
                locations = fileGateway.quickLocations(),
                rawItems = listing.items,
                isLoading = false,
                readable = listing.readable,
                errorMessage = listing.errorMessage
            )
        }
    }

    fun openSearch(openKeyboard: Boolean = true) {
        shortcutLoadJob?.cancel()
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                searchAutoFocus = openKeyboard,
                finderQuery = "",
                searchSessionId = it.searchSessionId + 1L,
                overlay = LauncherOverlay.Search,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
    }

    fun closeSearch() {
        shortcutLoadJob?.cancel()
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
        shortcutLoadJob?.cancel()
        finderLoadJob?.cancel()
        internalState.update {
            val keepSetup = it.overlay == LauncherOverlay.Setup &&
                !prefsGateway.prefs.value.hasCompletedSetup
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                homeResetToken = it.homeResetToken + 1L,
                overlay = if (keepSetup) LauncherOverlay.Setup else LauncherOverlay.None,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
    }

    fun onReturnToHome() {
        internalState.update { prev ->
            if (prev.overlay == LauncherOverlay.None) {
                prev.copy(homeResetToken = prev.homeResetToken + 1L)
            } else {
                prev
            }
        }
    }

    fun onQueryChange(q: String) {
        internalState.update { prev ->
            prev.copy(
                query = q,
                prevQueryLength = prev.query.length,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
    }

    fun onMoveSelection(delta: Int) {
        val state = uiState.value
        val hasWebFallback = state.query.trim().isNotEmpty() && !state.isCommandMode && state.evalResult == null
        val total = state.searchHeaderItemCount + state.filteredApps.size + (if (hasWebFallback) 1 else 0)
        if (total <= 0) return
        internalState.update { prev ->
            prev.copy(
                selectedResultIndex = (prev.selectedResultIndex + delta).coerceIn(0, total - 1),
                hasKeyboardSelection = true
            )
        }
    }

    fun onSortModeChange(mode: AppSortMode) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        internalState.update { it.copy(selectedResultIndex = 0) }
        scope.launch {
            prefsGateway.updatePrefs { it.copy(sortMode = mode) }
        }
    }

    fun onAppClick(app: AppEntry, bounds: LaunchBounds? = null) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        when (val result = catalogGateway.launchApp(app, bounds)) {
            is LaunchResult.Launched -> {
                scope.launch {
                    prefsGateway.recordLaunch(app.key)
                }
                shortcutLoadJob?.cancel()
                internalState.update {
                    it.copy(
                        query = "",
                        prevQueryLength = 0,
                        finderQuery = "",
                        overlay = LauncherOverlay.None,
                        selectedResultIndex = 0
                    )
                }
            }
            is LaunchResult.Failed -> {
                _effects.tryEmit(UiEffect.LaunchFailed(app.label))
                _effects.tryEmit(UiEffect.Toast(result.reason))
            }
        }
    }

    fun onAppLongClick(app: AppEntry) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.LONG_PRESS))
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            val fromSearch = prev.overlay == LauncherOverlay.Search ||
                (prev.overlay as? LauncherOverlay.AppActions)?.fromSearch == true
            prev.copy(
                overlay = LauncherOverlay.AppActions(
                    app = app,
                    shortcuts = emptyList(),
                    isLoadingShortcuts = true,
                    fromSearch = fromSearch
                )
            )
        }
        shortcutLoadJob = scope.launch {
            val loaded = withContext(ioDispatcher) {
                catalogGateway.loadShortcutsForApp(app)
            }
            internalState.update { current ->
                val active = current.overlay
                if (active is LauncherOverlay.AppActions && active.app.key == app.key) {
                    current.copy(overlay = active.copy(shortcuts = loaded, isLoadingShortcuts = false))
                } else {
                    current
                }
            }
        }
    }

    fun onDismissOverlay() {
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            when (val current = prev.overlay) {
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
                is LauncherOverlay.AppActions -> {
                    if (current.fromSearch) {
                        prev.copy(overlay = LauncherOverlay.Search)
                    } else {
                        prev.copy(
                            homeResetToken = prev.homeResetToken + 1L,
                            overlay = LauncherOverlay.None
                        )
                    }
                }
                is LauncherOverlay.FileActions -> prev.copy(
                    overlay = LauncherOverlay.Finder
                )
                is LauncherOverlay.Settings -> prev.copy(
                    homeResetToken = prev.homeResetToken + 1L,
                    overlay = LauncherOverlay.None
                )
                is LauncherOverlay.Setup -> prev.copy(
                    homeResetToken = prev.homeResetToken + 1L,
                    overlay = LauncherOverlay.None
                )
                LauncherOverlay.None -> prev
            }
        }
    }

    fun onOpenSettings() {
        shortcutLoadJob?.cancel()
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                overlay = LauncherOverlay.Settings,
                selectedResultIndex = 0
            )
        }
    }

    fun onOpenSetup() {
        shortcutLoadJob?.cancel()
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                overlay = LauncherOverlay.Setup,
                selectedResultIndex = 0
            )
        }
    }

    fun onCompleteSetup() {
        scope.launch {
            prefsGateway.updatePrefs { it.copy(hasCompletedSetup = true) }
        }
        internalState.update {
            it.copy(
                homeResetToken = it.homeResetToken + 1L,
                overlay = LauncherOverlay.None
            )
        }
    }

    fun onUpdatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) {
        scope.launch {
            prefsGateway.updatePrefs(transform)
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
        scope.launch {
            prefsGateway.updatePrefs { prefs ->
                if (app.key in prefs.pinnedKeys) {
                    prefs.copy(pinnedKeys = prefs.pinnedKeys - app.key)
                } else if (prefs.pinnedKeys.size < MAX_PINNED) {
                    prefs.copy(pinnedKeys = prefs.pinnedKeys + app.key)
                } else {
                    prefs
                }
            }
        }
    }

    fun onMovePinned(key: String, delta: Int) {
        if (delta == 0) return
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        scope.launch {
            prefsGateway.updatePrefs { prefs ->
                val list = prefs.pinnedKeys.toMutableList()
                val idx = list.indexOf(key)
                if (idx < 0) return@updatePrefs prefs
                val target = (idx + delta).coerceIn(0, list.lastIndex)
                if (target == idx) return@updatePrefs prefs
                val item = list.removeAt(idx)
                list.add(target, item)
                prefs.copy(pinnedKeys = list)
            }
        }
    }

    fun onHideApp(app: AppEntry) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.AppActions) {
                prev.copy(overlay = LauncherOverlay.None)
            } else {
                prev
            }
        }
        scope.launch {
            prefsGateway.updatePrefs { prefs ->
                prefs.copy(
                    pinnedKeys = prefs.pinnedKeys - app.key,
                    hiddenKeys = prefs.hiddenKeys + app.key
                )
            }
        }
    }

    fun onRestoreHiddenApp(key: String) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TICK))
        scope.launch {
            prefsGateway.updatePrefs { prefs ->
                prefs.copy(hiddenKeys = prefs.hiddenKeys - key)
            }
        }
    }

    fun onOpenAppInfo(app: AppEntry) {
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.AppActions) prev.copy(overlay = LauncherOverlay.None) else prev
        }
        if (!catalogGateway.openAppInfo(app.packageName, app.profileId)) {
            _effects.tryEmit(UiEffect.Toast("Unable to open App Info for ${app.label}"))
        }
    }

    fun onUninstallApp(app: AppEntry) {
        shortcutLoadJob?.cancel()
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.AppActions) prev.copy(overlay = LauncherOverlay.None) else prev
        }
        if (!catalogGateway.requestUninstall(app.packageName, app.profileId)) {
            _effects.tryEmit(UiEffect.Toast("Unable to uninstall ${app.label}"))
        }
    }

    fun onCommandClick(id: QuickCommandId) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        when (val result = systemGateway.executeCommand(id)) {
            is CommandExecResult.OpenKansoSettings -> onOpenSettings()
            is CommandExecResult.OpenFinder -> openFinder()
            is CommandExecResult.RequestDefaultHomeRole -> {
                closeSearch()
                _effects.tryEmit(UiEffect.RequestDefaultHomeRole)
            }
            is CommandExecResult.ToggledTorch -> {
                closeSearch()
                _effects.tryEmit(UiEffect.Toast(if (result.isOn) "Flashlight on" else "Flashlight off"))
            }
            is CommandExecResult.Executed -> closeSearch()
            is CommandExecResult.Failed -> _effects.tryEmit(UiEffect.Toast(result.message))
        }
    }

    fun onShortcutClick(shortcut: AppShortcutSummary, bounds: LaunchBounds? = null) {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        when (val result = catalogGateway.launchShortcut(shortcut, bounds)) {
            is LaunchResult.Launched -> {
                shortcutLoadJob?.cancel()
                internalState.update {
                    it.copy(
                        query = "",
                        prevQueryLength = 0,
                        finderQuery = "",
                        overlay = LauncherOverlay.None,
                        selectedResultIndex = 0
                    )
                }
            }
            is LaunchResult.Failed -> _effects.tryEmit(UiEffect.Toast(result.reason))
        }
    }

    fun onSubmitSearch() {
        val state = uiState.value
        val eval = state.evalResult
        val commands = state.matchedCommands
        val apps = state.filteredApps
        val trimmed = state.query.trim()
        val hasWebFallback = trimmed.isNotEmpty() && !state.isCommandMode && eval == null

        var cursor = state.selectedResultIndex
        if (eval != null) {
            if (cursor == 0) {
                onCopyEvalResult()
                return
            }
            cursor -= 1
        }
        if (cursor < commands.size) {
            onCommandClick(commands[cursor].id)
            return
        }
        cursor -= commands.size
        if (cursor < apps.size) {
            onAppClick(apps[cursor])
            return
        }
        if (hasWebFallback) {
            onWebSearchClick()
        }
    }

    fun onWebSearchClick() {
        val trimmed = uiState.value.query.trim()
        if (trimmed.isEmpty()) return
        if (systemGateway.openWebSearch(trimmed)) {
            closeSearch()
        } else {
            _effects.tryEmit(UiEffect.Toast("No browser available"))
        }
    }

    fun onCopyEvalResult() {
        val eval = uiState.value.evalResult ?: return
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        _effects.tryEmit(UiEffect.CopyToClipboard("Spotlight", eval.copyValue))
        _effects.tryEmit(UiEffect.Toast("Copied ${eval.copyValue}"))
    }

    fun onSwipeDownShade() {
        when (systemGateway.expandNotificationShade()) {
            ShadeResult.EXPANDED -> Unit
            ShadeResult.NEEDS_ACCESSIBILITY_SETUP -> {
                if (!hasPromptedAccessibilityThisSession) {
                    hasPromptedAccessibilityThisSession = true
                    _effects.tryEmit(UiEffect.PromptAccessibilityShade)
                }
            }
        }
    }

    fun onAirBridgeClick() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        val status = systemGateway.snapshot.value.airBridgeStatus
        if (status == AirBridgeStatus.PERMISSION_REQUIRED) {
            _effects.tryEmit(UiEffect.RequestLocalNetworkPermission)
        } else if (!systemGateway.openAirBridgeApp()) {
            _effects.tryEmit(UiEffect.Toast("Unable to open AirBridge"))
        }
    }

    fun onClockClick() {
        if (!systemGateway.openClockAlarms()) {
            _effects.tryEmit(UiEffect.Toast("No clock app available"))
        }
    }

    fun onDateClick() {
        if (!systemGateway.openCalendar()) {
            _effects.tryEmit(UiEffect.Toast("No calendar app available"))
        }
    }

    fun onTorchPillClick() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        if (!systemGateway.toggleTorch()) {
            _effects.tryEmit(UiEffect.Toast("Flashlight is in use or unavailable"))
        }
    }

    fun onDefaultHomeClick() {
        _effects.tryEmit(UiEffect.Haptic(HapticType.TAP))
        _effects.tryEmit(UiEffect.RequestDefaultHomeRole)
    }

    fun onDismissDefaultHomeHint() {
        scope.launch {
            prefsGateway.updatePrefs { it.copy(dismissedDefaultHomeHint = true) }
        }
    }

    companion object {
        const val MAX_PINNED = 8
    }
}

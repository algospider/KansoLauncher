package com.algospider.kansolauncher.ui.state

import com.algospider.kansolauncher.domain.FileActionResult
import com.algospider.kansolauncher.domain.FileGateway
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.FileMutationResult
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.HapticType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class FinderDiskState(
    val path: String = "",
    val parentPath: String? = null,
    val locations: List<FinderLocation> = emptyList(),
    val rawItems: List<FileItem> = emptyList(),
    val isLoading: Boolean = false,
    val readable: Boolean = true,
    val errorMessage: String? = null
)

/** Manages Finder directory snapshots, background listings, and file mutation actions. */
internal class FinderCoordinator(
    private val fileGateway: FileGateway,
    private val internalState: MutableStateFlow<InternalUiState>,
    private val uiStateProvider: () -> LauncherUiState,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher,
    private val emitEffect: (UiEffect) -> Unit
) {
    private val _diskState = MutableStateFlow(FinderDiskState())
    val diskState: StateFlow<FinderDiskState> = _diskState.asStateFlow()

    private var finderLoadJob: Job? = null
    private var previewLoadJob: Job? = null

    fun defaultRootPath(): String = fileGateway.defaultRootPath()

    fun currentOrDefaultPath(explicitPath: String? = null): String =
        explicitPath ?: _diskState.value.path.ifBlank { fileGateway.defaultRootPath() }

    fun cancelLoads() {
        finderLoadJob?.cancel()
        previewLoadJob?.cancel()
    }

    fun loadDirectory(path: String) {
        finderLoadJob?.cancel()
        val locations = fileGateway.quickLocations()
        _diskState.update { prev ->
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
            _diskState.value = FinderDiskState(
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

    fun openDirectoryOverlay(initialPath: String? = null) {
        val targetPath = currentOrDefaultPath(initialPath)
        internalState.update {
            it.copy(
                query = "",
                prevQueryLength = 0,
                finderQuery = "",
                overlay = LauncherOverlay.Finder,
                activeDockFolderId = null,
                selectedResultIndex = 0,
                hasKeyboardSelection = false
            )
        }
        loadDirectory(targetPath)
    }

    fun closeOverlay() {
        cancelLoads()
        internalState.update {
            it.copy(finderQuery = "", homeResetToken = it.homeResetToken + 1L, overlay = LauncherOverlay.None)
        }
    }

    fun navigateTo(path: String) {
        internalState.update { it.copy(finderQuery = "") }
        loadDirectory(path)
    }

    fun navigateUp() {
        val parent = uiStateProvider().finderParentPath ?: return
        navigateTo(parent)
    }

    fun refreshIfActive() {
        val overlay = uiStateProvider().overlay
        if (overlay == LauncherOverlay.Finder || overlay is LauncherOverlay.FileActions) {
            loadDirectory(currentOrDefaultPath())
        }
    }

    fun openItem(item: FileItem, chooser: Boolean) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        if (item.isDirectory) {
            navigateTo(item.path)
            if (chooser) restoreFinderIfActions()
            return
        }
        val preferQuickLook = !chooser &&
            (item.kind == FileKind.CODE || FinderEngine.isTextPreviewableName(item.name) || item.kind == FileKind.APK)
        if (preferQuickLook) {
            openQuickLook(item)
            return
        }
        when (val result = fileGateway.openFile(item.path, chooser = chooser)) {
            is FileActionResult.Opened -> if (chooser) restoreFinderIfActions()
            is FileActionResult.Failed -> if (!chooser && FinderEngine.supportsQuickLook(item)) {
                openQuickLook(item)
            } else {
                emitEffect(UiEffect.Toast(result.reason))
            }
        }
    }

    fun openQuickLook(item: FileItem) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        previewLoadJob?.cancel()
        internalState.update {
            it.copy(overlay = LauncherOverlay.FileQuickLook(item = item, preview = null, isLoading = true))
        }
        previewLoadJob = scope.launch {
            val loaded = withContext(ioDispatcher) { fileGateway.loadFilePreview(item) }
            internalState.update { current ->
                val active = current.overlay
                if (active is LauncherOverlay.FileQuickLook && active.item.path == item.path) {
                    current.copy(overlay = active.copy(preview = loaded, isLoading = false))
                } else {
                    current
                }
            }
        }
    }

    fun shareItem(item: FileItem) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        when (val result = fileGateway.shareFile(item.path)) {
            is FileActionResult.Opened -> internalState.update { it.copy(overlay = LauncherOverlay.Finder) }
            is FileActionResult.Failed -> emitEffect(UiEffect.Toast(result.reason))
        }
    }

    fun copyPath(item: FileItem) {
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        emitEffect(UiEffect.CopyToClipboard("Path", item.path))
        emitEffect(UiEffect.Toast("Copied path"))
        internalState.update { it.copy(overlay = LauncherOverlay.Finder) }
    }

    fun createFolder(name: String) {
        val currentPath = currentOrDefaultPath()
        scope.launch {
            when (val res = fileGateway.createFolder(currentPath, name)) {
                is FileMutationResult.Success -> {
                    emitEffect(UiEffect.Toast(res.message))
                    loadDirectory(currentPath)
                }
                is FileMutationResult.Failed -> emitEffect(UiEffect.Toast(res.reason))
            }
        }
    }

    fun renameItem(item: FileItem, newName: String) {
        val currentPath = currentOrDefaultPath()
        scope.launch {
            when (val res = fileGateway.renameItem(item.path, newName)) {
                is FileMutationResult.Success -> {
                    emitEffect(UiEffect.Toast(res.message))
                    restoreFinderIfActions()
                    loadDirectory(currentPath)
                }
                is FileMutationResult.Failed -> emitEffect(UiEffect.Toast(res.reason))
            }
        }
    }

    fun deleteItem(item: FileItem) {
        val currentPath = currentOrDefaultPath()
        scope.launch {
            when (val res = fileGateway.deleteItem(item.path)) {
                is FileMutationResult.Success -> {
                    emitEffect(UiEffect.Toast(res.message))
                    restoreFinderIfActions()
                    loadDirectory(currentPath)
                }
                is FileMutationResult.Failed -> emitEffect(UiEffect.Toast(res.reason))
            }
        }
    }

    fun openSystemFiles() {
        val currentPath = uiStateProvider().finderPath
        emitEffect(UiEffect.Haptic(HapticType.TAP))
        if (!fileGateway.openSystemFiles(currentPath)) {
            emitEffect(UiEffect.Toast("No compatible Files app available"))
        }
    }

    private fun restoreFinderIfActions() {
        internalState.update { prev ->
            if (prev.overlay is LauncherOverlay.FileActions || prev.overlay is LauncherOverlay.FileQuickLook) {
                prev.copy(overlay = LauncherOverlay.Finder)
            } else {
                prev
            }
        }
    }
}

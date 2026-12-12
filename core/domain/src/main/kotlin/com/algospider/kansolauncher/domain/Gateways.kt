package com.algospider.kansolauncher.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface UpdateGateway {
    val updateState: StateFlow<UpdateCheckState>
    val currentVersionName: String
    fun checkForUpdates()
    fun downloadAndInstallUpdate()
    fun installReadyUpdate()
    fun openLatestReleasePage()
    fun dismissUpdateState()
}

object NoOpUpdateGateway : UpdateGateway {
    override val updateState: StateFlow<UpdateCheckState> = MutableStateFlow(UpdateCheckState.Idle)
    override val currentVersionName: String = "2.3.0"
    override fun checkForUpdates() = Unit
    override fun downloadAndInstallUpdate() = Unit
    override fun installReadyUpdate() = Unit
    override fun openLatestReleasePage() = Unit
    override fun dismissUpdateState() = Unit
}

interface PrefsGateway {
    val prefs: StateFlow<LauncherPrefs>
    val usage: StateFlow<Map<String, AppUsage>>
    val isPrefsLoaded: StateFlow<Boolean>
    suspend fun ensureSeeded(availableApps: List<AppEntry>, defaultCandidateKeys: List<String> = emptyList())
    suspend fun updatePrefs(transform: (LauncherPrefs) -> LauncherPrefs)
    suspend fun recordLaunch(appKey: String, timestampMs: Long = System.currentTimeMillis())
    suspend fun refreshSystemUsage() = Unit
}

interface UsageStatsGateway {
    fun hasUsageAccess(): Boolean
    fun queryRecentPackageUsage(windowMs: Long): Map<String, AppUsage>
}

object NoOpUsageStatsGateway : UsageStatsGateway {
    override fun hasUsageAccess(): Boolean = false
    override fun queryRecentPackageUsage(windowMs: Long): Map<String, AppUsage> = emptyMap()
}

interface CatalogGateway {
    val apps: StateFlow<List<AppEntry>>
    val hasInitialLoad: StateFlow<Boolean>
    suspend fun refreshCatalog()
    suspend fun resolveDefaultSeedKeys(availableApps: List<AppEntry>): List<String>
    suspend fun loadInstalledIconPacks(): List<IconPackInfo> = emptyList()
    suspend fun loadShortcutsForApp(entry: AppEntry): List<AppShortcutSummary>
    fun launchApp(entry: AppEntry, sourceBounds: LaunchBounds? = null): LaunchResult
    fun launchShortcut(summary: AppShortcutSummary, sourceBounds: LaunchBounds? = null): LaunchResult
    fun openAppInfo(packageName: String, profileId: Int = 0): Boolean
    fun requestUninstall(packageName: String, profileId: Int = 0): Boolean
}

interface SystemGateway {
    val snapshot: StateFlow<SystemSnapshot>
    suspend fun probeAirBridge()
    fun toggleTorch(): Boolean
    fun togglePrivateSpace(): Boolean = false
    fun clearPackageNotifications(packageName: String, profileId: Int = 0): Boolean = false
    fun requestNotificationAccess(): Boolean = false
    fun toggleMediaPlayPause(): Boolean = false
    fun skipMediaNext(): Boolean = false
    fun openActiveMediaApp(): Boolean = false
    fun executeCommand(id: QuickCommandId): CommandExecResult
    fun openWebSearch(query: String): Boolean
    fun openClockAlarms(): Boolean
    fun openCalendar(): Boolean
    fun openAirBridgeApp(): Boolean
    fun formatStorageSummary(freeBytes: Long, totalBytes: Long): String
}

interface FileGateway {
    fun defaultRootPath(): String
    fun quickLocations(): List<FinderLocation>
    suspend fun listDirectory(
        path: String,
        showHidden: Boolean,
        sortMode: FileSortMode,
        query: String
    ): FinderListing
    suspend fun createFolder(parentPath: String, name: String): FileMutationResult
    suspend fun renameItem(path: String, newName: String): FileMutationResult
    suspend fun deleteItem(path: String): FileMutationResult
    fun openFile(path: String, chooser: Boolean = false): FileActionResult
    fun shareFile(path: String): FileActionResult
    fun openSystemFiles(path: String? = null): Boolean
    suspend fun loadFilePreview(item: FileItem): FinderPreview? = null
}

object NoOpFileGateway : FileGateway {
    override fun defaultRootPath(): String = "/storage/emulated/0"
    override fun quickLocations(): List<FinderLocation> = emptyList()
    override suspend fun listDirectory(
        path: String,
        showHidden: Boolean,
        sortMode: FileSortMode,
        query: String
    ): FinderListing = FinderListing(currentPath = path, parentPath = null, items = emptyList())
    override suspend fun createFolder(parentPath: String, name: String): FileMutationResult =
        FileMutationResult.Failed("File manager unavailable")
    override suspend fun renameItem(path: String, newName: String): FileMutationResult =
        FileMutationResult.Failed("File manager unavailable")
    override suspend fun deleteItem(path: String): FileMutationResult =
        FileMutationResult.Failed("File manager unavailable")
    override fun openFile(path: String, chooser: Boolean): FileActionResult =
        FileActionResult.Failed("File manager unavailable")
    override fun shareFile(path: String): FileActionResult =
        FileActionResult.Failed("File manager unavailable")
    override fun openSystemFiles(path: String?): Boolean = false
}

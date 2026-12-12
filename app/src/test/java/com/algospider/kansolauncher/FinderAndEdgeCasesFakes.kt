package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.FileActionResult
import com.algospider.kansolauncher.domain.FileGateway
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileMutationResult
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderListing
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.FinderPreview
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.state.LauncherStore
import com.algospider.kansolauncher.ui.state.UiEffect
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class FakeAppPrefsGateway(
    initialPrefs: LauncherPrefs = LauncherPrefs(),
    initialUsage: Map<String, AppUsage> = emptyMap(),
    private var seeded: Boolean = true
) : PrefsGateway {
    private val _prefs = MutableStateFlow(initialPrefs)
    override val prefs: StateFlow<LauncherPrefs> = _prefs.asStateFlow()

    private val _usage = MutableStateFlow(initialUsage)
    override val usage: StateFlow<Map<String, AppUsage>> = _usage.asStateFlow()

    override val isPrefsLoaded: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    var nextLaunchTimestampMs: Long = 10_000L

    override suspend fun ensureSeeded(availableApps: List<AppEntry>, defaultCandidateKeys: List<String>) {
        if (seeded || availableApps.isEmpty()) return
        seeded = true
        val keys = defaultCandidateKeys.ifEmpty { availableApps.take(5).map { it.key } }
        _prefs.update { it.copy(pinnedKeys = keys.take(5)) }
    }

    override suspend fun updatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) {
        _prefs.update(transform)
    }

    override suspend fun recordLaunch(appKey: String, timestampMs: Long) {
        val effectiveTs = maxOf(timestampMs, nextLaunchTimestampMs)
        nextLaunchTimestampMs = effectiveTs + 1L
        _usage.update { map ->
            val cur = map[appKey] ?: AppUsage()
            map + (appKey to AppUsage(count = cur.count + 1, lastLaunchMs = effectiveTs))
        }
    }
}

internal class FakeAppCatalogGateway(
    initialApps: List<AppEntry> = emptyList(),
    initialLoaded: Boolean = true
) : CatalogGateway {
    private val _apps = MutableStateFlow(initialApps)
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _hasInitialLoad = MutableStateFlow(initialLoaded)
    override val hasInitialLoad: StateFlow<Boolean> = _hasInitialLoad.asStateFlow()

    var shortcutDeferred: CompletableDeferred<List<AppShortcutSummary>>? = null
    var nextLaunchResult: LaunchResult = LaunchResult.Launched

    override suspend fun refreshCatalog() = Unit
    override suspend fun resolveDefaultSeedKeys(availableApps: List<AppEntry>): List<String> = emptyList()
    override suspend fun loadShortcutsForApp(entry: AppEntry): List<AppShortcutSummary> =
        shortcutDeferred?.await() ?: emptyList()

    override fun launchApp(entry: AppEntry, sourceBounds: LaunchBounds?): LaunchResult = nextLaunchResult
    override fun launchShortcut(summary: AppShortcutSummary, sourceBounds: LaunchBounds?): LaunchResult =
        LaunchResult.Launched
    override fun openAppInfo(packageName: String, profileId: Int): Boolean = true
    override fun requestUninstall(packageName: String, profileId: Int): Boolean = true
}

internal class FakeAppSystemGateway(
    initialSnapshot: SystemSnapshot = SystemSnapshot()
) : SystemGateway {
    private val _snapshot = MutableStateFlow(initialSnapshot)
    override val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

    override suspend fun probeAirBridge() = Unit
    override fun toggleTorch(): Boolean = true
    override fun executeCommand(id: QuickCommandId): CommandExecResult = CommandExecResult.Executed
    override fun openWebSearch(query: String): Boolean = true
    override fun openClockAlarms(): Boolean = true
    override fun openCalendar(): Boolean = true
    override fun openAirBridgeApp(): Boolean = true
    override fun formatStorageSummary(freeBytes: Long, totalBytes: Long): String = ""
}

internal class FakeAppFileGateway : FileGateway {
    val directories = mutableMapOf<String, MutableList<FileItem>>()
    val openedPaths = mutableListOf<String>()
    val sharedPaths = mutableListOf<String>()
    var openResult: FileActionResult = FileActionResult.Opened

    override fun defaultRootPath(): String = "/storage/emulated/0"

    override fun quickLocations(): List<FinderLocation> = listOf(
        FinderLocation("home", "Home", "/storage/emulated/0"),
        FinderLocation("downloads", "Downloads", "/storage/emulated/0/Download")
    )

    override suspend fun listDirectory(
        path: String,
        showHidden: Boolean,
        sortMode: FileSortMode,
        query: String
    ): FinderListing {
        val clean = path.trimEnd('/')
        val parent = if (clean == "/storage/emulated/0") null else "/storage/emulated/0"
        val entries = directories[clean] ?: return FinderListing(
            currentPath = clean,
            parentPath = parent,
            items = emptyList(),
            readable = false,
            errorMessage = "Folder not found"
        )
        return FinderListing(currentPath = clean, parentPath = parent, items = entries.toList())
    }

    override suspend fun createFolder(parentPath: String, name: String): FileMutationResult {
        val clean = parentPath.trimEnd('/')
        val list = directories.getOrPut(clean) { mutableListOf() }
        val path = "$clean/$name"
        list.add(FileItem(name = name, path = path, isDirectory = true, sizeBytes = 0L, lastModifiedMs = 500L))
        directories.putIfAbsent(path, mutableListOf())
        return FileMutationResult.Success("Created $name")
    }

    override suspend fun renameItem(path: String, newName: String): FileMutationResult {
        val parent = path.substringBeforeLast('/')
        val list = directories[parent] ?: return FileMutationResult.Failed("Missing parent")
        val idx = list.indexOfFirst { it.path == path }
        if (idx < 0) return FileMutationResult.Failed("Missing item")
        val old = list[idx]
        list[idx] = old.copy(name = newName, path = "$parent/$newName")
        return FileMutationResult.Success("Renamed to $newName")
    }

    override suspend fun deleteItem(path: String): FileMutationResult {
        val parent = path.substringBeforeLast('/')
        directories[parent]?.removeAll { it.path == path }
        return FileMutationResult.Success("Deleted")
    }

    override fun openFile(path: String, chooser: Boolean): FileActionResult {
        openedPaths.add(path)
        return openResult
    }

    override fun shareFile(path: String): FileActionResult {
        sharedPaths.add(path)
        return openResult
    }

    override fun openSystemFiles(path: String?): Boolean = true

    override suspend fun loadFilePreview(item: FileItem): FinderPreview =
        FinderPreview.Text(path = item.path, content = "hello kanso", truncated = false, lineCount = 1)
}

internal fun withAppStore(
    prefsGateway: PrefsGateway = FakeAppPrefsGateway(),
    catalogGateway: CatalogGateway = FakeAppCatalogGateway(),
    systemGateway: SystemGateway = FakeAppSystemGateway(),
    fileGateway: FileGateway = FakeAppFileGateway(),
    block: (store: LauncherStore, effects: MutableList<UiEffect>) -> Unit
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val store = LauncherStore(
        prefsGateway = prefsGateway,
        catalogGateway = catalogGateway,
        systemGateway = systemGateway,
        scope = scope,
        ioDispatcher = Dispatchers.Unconfined,
        fileGateway = fileGateway
    )
    val effects = mutableListOf<UiEffect>()
    scope.launch(Dispatchers.Unconfined) {
        store.effects.collect { effects.add(it) }
    }
    try {
        block(store, effects)
    } finally {
        scope.cancel()
    }
}

internal fun makeApps(count: Int): List<AppEntry> = (0 until count).map { i ->
    val letter = ('A' + (i % 26))
    AppEntry(
        label = "$letter App $i",
        packageName = "com.test.app$i",
        activityName = ".Main",
        sectionChar = letter
    )
}


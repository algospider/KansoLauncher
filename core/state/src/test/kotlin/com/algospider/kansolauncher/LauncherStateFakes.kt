package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.NoOpUpdateGateway
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.domain.UpdateGateway
import com.algospider.kansolauncher.ui.state.LauncherStore
import com.algospider.kansolauncher.ui.state.UiEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class FakePrefsGateway(
    initialPrefs: LauncherPrefs = LauncherPrefs(),
    initialUsage: Map<String, AppUsage> = emptyMap(),
    private var seeded: Boolean = false
) : PrefsGateway {
    private val _prefs = MutableStateFlow(initialPrefs)
    override val prefs: StateFlow<LauncherPrefs> = _prefs.asStateFlow()

    private val _usage = MutableStateFlow(initialUsage)
    override val usage: StateFlow<Map<String, AppUsage>> = _usage.asStateFlow()

    override val isPrefsLoaded: StateFlow<Boolean> = MutableStateFlow(true).asStateFlow()

    var ensureSeededCalls = 0
        private set
    var lastSeedCandidates: List<String> = emptyList()
        private set

    override suspend fun ensureSeeded(availableApps: List<AppEntry>, defaultCandidateKeys: List<String>) {
        ensureSeededCalls++
        lastSeedCandidates = defaultCandidateKeys
        if (seeded) return
        val availableKeys = availableApps.map { it.key }.toSet()
        val chosen = if (defaultCandidateKeys.isNotEmpty()) {
            defaultCandidateKeys.filter { it in availableKeys }.take(5)
        } else {
            availableApps.take(5).map { it.key }
        }
        if (chosen.isNotEmpty()) {
            seeded = true
            _prefs.update { it.copy(pinnedKeys = chosen) }
        }
    }

    override suspend fun updatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) {
        _prefs.update(transform)
    }

    override suspend fun recordLaunch(appKey: String, timestampMs: Long) {
        _usage.update { map ->
            val cur = map[appKey] ?: AppUsage()
            map + (appKey to AppUsage(count = cur.count + 1, lastLaunchMs = timestampMs))
        }
    }
}

internal class FakeCatalogGateway(
    initialApps: List<AppEntry> = emptyList(),
    initialLoaded: Boolean = false,
    private val defaultSeedKeys: List<String> = emptyList(),
    private val shortcutsByKey: Map<String, List<AppShortcutSummary>> = emptyMap(),
    var nextLaunchResult: LaunchResult = LaunchResult.Launched,
    var nextShortcutLaunchResult: LaunchResult = LaunchResult.Launched
) : CatalogGateway {
    private val _apps = MutableStateFlow(initialApps)
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _hasInitialLoad = MutableStateFlow(initialLoaded)
    override val hasInitialLoad: StateFlow<Boolean> = _hasInitialLoad.asStateFlow()

    val launchedApps = mutableListOf<AppEntry>()
    val launchedShortcuts = mutableListOf<AppShortcutSummary>()
    var refreshCount = 0
        private set

    fun setCatalog(apps: List<AppEntry>, loaded: Boolean = true) {
        _apps.value = apps
        _hasInitialLoad.value = loaded
    }

    override suspend fun refreshCatalog() {
        refreshCount++
    }

    override suspend fun resolveDefaultSeedKeys(availableApps: List<AppEntry>): List<String> =
        defaultSeedKeys

    override suspend fun loadShortcutsForApp(entry: AppEntry): List<AppShortcutSummary> =
        shortcutsByKey[entry.key].orEmpty()

    override fun launchApp(entry: AppEntry, sourceBounds: LaunchBounds?): LaunchResult {
        if (nextLaunchResult is LaunchResult.Launched) {
            launchedApps.add(entry)
        }
        return nextLaunchResult
    }

    override fun launchShortcut(summary: AppShortcutSummary, sourceBounds: LaunchBounds?): LaunchResult {
        if (nextShortcutLaunchResult is LaunchResult.Launched) {
            launchedShortcuts.add(summary)
        }
        return nextShortcutLaunchResult
    }

    override fun openAppInfo(packageName: String, profileId: Int): Boolean = true

    override fun requestUninstall(packageName: String, profileId: Int): Boolean = true
}

internal class FakeSystemGateway(
    initialSnapshot: SystemSnapshot = SystemSnapshot()
) : SystemGateway {
    private val _snapshot = MutableStateFlow(initialSnapshot)
    override val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

    var commandResultProvider: (QuickCommandId) -> CommandExecResult = { CommandExecResult.Executed }
    var openAirBridgeReturn: Boolean = true
    var openWebSearchReturn: Boolean = true

    val executedCommands = mutableListOf<QuickCommandId>()
    val webSearches = mutableListOf<String>()
    var openAirBridgeCalls = 0
        private set

    fun setSnapshot(value: SystemSnapshot) {
        _snapshot.value = value
    }

    override suspend fun probeAirBridge() = Unit

    override fun toggleTorch(): Boolean = true

    override fun executeCommand(id: QuickCommandId): CommandExecResult {
        executedCommands.add(id)
        return commandResultProvider(id)
    }

    override fun openWebSearch(query: String): Boolean {
        webSearches.add(query)
        return openWebSearchReturn
    }

    override fun openClockAlarms(): Boolean = true

    override fun openCalendar(): Boolean = true

    override fun openAirBridgeApp(): Boolean {
        openAirBridgeCalls++
        return openAirBridgeReturn
    }

    override fun formatStorageSummary(freeBytes: Long, totalBytes: Long): String = ""
}

internal fun sampleApps(count: Int = 10): List<AppEntry> = (1..count).map { idx ->
    val letter = ('A' + (idx - 1))
    AppEntry(
        label = "$letter App",
        packageName = "com.example.app$idx",
        activityName = ".MainActivity",
        sectionChar = letter
    )
}

internal class FakeUpdateGateway(
    initialState: UpdateCheckState = UpdateCheckState.Idle,
    override val currentVersionName: String = "2.1.0"
) : UpdateGateway {
    private val _state = MutableStateFlow(initialState)
    override val updateState: StateFlow<UpdateCheckState> = _state.asStateFlow()

    var checkCalls = 0
    var downloadCalls = 0
    var installCalls = 0
    var openPageCalls = 0
    var dismissCalls = 0

    override fun checkForUpdates() {
        checkCalls++
        _state.value = UpdateCheckState.UpToDate(currentVersionName)
    }

    override fun downloadAndInstallUpdate() {
        downloadCalls++
    }

    override fun installReadyUpdate() {
        installCalls++
    }

    override fun openLatestReleasePage() {
        openPageCalls++
    }

    override fun dismissUpdateState() {
        dismissCalls++
        _state.value = UpdateCheckState.Idle
    }
}

internal fun withStore(
    prefsGateway: PrefsGateway = FakePrefsGateway(),
    catalogGateway: CatalogGateway = FakeCatalogGateway(),
    systemGateway: SystemGateway = FakeSystemGateway(),
    updateGateway: UpdateGateway = NoOpUpdateGateway,
    block: (store: LauncherStore, effects: MutableList<UiEffect>) -> Unit
) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    val store = LauncherStore(
        prefsGateway = prefsGateway,
        catalogGateway = catalogGateway,
        systemGateway = systemGateway,
        scope = scope,
        ioDispatcher = Dispatchers.Unconfined,
        updateGateway = updateGateway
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

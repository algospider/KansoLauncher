package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.ShadeResult
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.state.LauncherOverlay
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherStateTest {

    private class FakePrefsGateway(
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

    private class FakeCatalogGateway(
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

    private class FakeSystemGateway(
        initialSnapshot: SystemSnapshot = SystemSnapshot()
    ) : SystemGateway {
        private val _snapshot = MutableStateFlow(initialSnapshot)
        override val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

        var shadeResult: ShadeResult = ShadeResult.EXPANDED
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

        override fun expandNotificationShade(): ShadeResult = shadeResult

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

    private fun sampleApps(count: Int = 10): List<AppEntry> = (1..count).map { idx ->
        val letter = ('A' + (idx - 1))
        AppEntry(
            label = "$letter App",
            packageName = "com.example.app$idx",
            activityName = ".MainActivity",
            sectionChar = letter
        )
    }

    private fun withStore(
        prefsGateway: PrefsGateway = FakePrefsGateway(),
        catalogGateway: CatalogGateway = FakeCatalogGateway(),
        systemGateway: SystemGateway = FakeSystemGateway(),
        block: (store: LauncherStore, effects: MutableList<UiEffect>) -> Unit
    ) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = LauncherStore(
            prefsGateway = prefsGateway,
            catalogGateway = catalogGateway,
            systemGateway = systemGateway,
            scope = scope,
            ioDispatcher = Dispatchers.Unconfined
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

    @Test
    fun initial_catalog_seeding_uses_resolveDefaultSeedKeys() {
        val apps = sampleApps(6)
        val seedKeys = listOf(apps[2].key, apps[4].key, apps[0].key)
        val prefs = FakePrefsGateway()
        val catalog = FakeCatalogGateway(
            initialApps = apps,
            initialLoaded = true,
            defaultSeedKeys = seedKeys
        )

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            assertEquals(1, catalog.refreshCount)
            assertEquals(seedKeys, prefs.lastSeedCandidates)
            assertEquals(seedKeys, store.uiState.value.prefs.pinnedKeys)
            assertEquals(listOf(apps[2], apps[4], apps[0]), store.uiState.value.pinnedApps)
        }
    }

    @Test
    fun personal_uninstalled_pins_pruned_while_work_and_private_pins_preserved() {
        val apps = sampleApps(3)
        val installedPersonal = apps[0].key
        val uninstalledPersonal = "com.uninstalled.app/.Main"
        val lockedWork = "10:com.work.slack/.Main"
        val lockedPrivate = "11:com.private.vault/.Main"

        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(
                pinnedKeys = listOf(installedPersonal, uninstalledPersonal, lockedWork, lockedPrivate)
            ),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = false)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            catalog.setCatalog(apps, loaded = true)
            assertEquals(
                listOf(installedPersonal, lockedWork, lockedPrivate),
                store.uiState.value.prefs.pinnedKeys
            )
            assertEquals(listOf(apps[0]), store.uiState.value.pinnedApps)

            // When work/private profile unlocks later, preserved keys resolve back into pinnedApps
            val workEntry = AppEntry("Work Slack", "com.work.slack", ".Main", 'W', profileId = 10, profileType = ProfileType.WORK)
            catalog.setCatalog(apps + workEntry, loaded = true)
            assertEquals(listOf(apps[0], workEntry), store.uiState.value.pinnedApps)
        }
    }

    @Test
    fun max_pinned_enforcement_and_move_pinned_bounds() {
        val apps = sampleApps(10)
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, effects ->
            assertEquals(8, store.uiState.value.maxPinned)

            for (i in 0 until 8) {
                store.onPinToggle(apps[i])
            }
            assertEquals(8, store.uiState.value.prefs.pinnedKeys.size)
            assertEquals(8, store.uiState.value.pinnedApps.size)

            effects.clear()
            store.onPinToggle(apps[8])
            assertEquals(8, store.uiState.value.prefs.pinnedKeys.size)
            assertFalse(apps[8].key in store.uiState.value.prefs.pinnedKeys)
            assertTrue(effects.any { it is UiEffect.Toast && it.message.contains("8") })

            // Move bounds: first -1 stays at 0, last +1 stays at 7, middle moves accurately
            val firstKey = apps[0].key
            val secondKey = apps[1].key
            val lastKey = apps[7].key

            store.onMovePinned(firstKey, -1)
            assertEquals(firstKey, store.uiState.value.prefs.pinnedKeys.first())

            store.onMovePinned(lastKey, +1)
            assertEquals(lastKey, store.uiState.value.prefs.pinnedKeys.last())

            store.onMovePinned(firstKey, +1)
            assertEquals(secondKey, store.uiState.value.prefs.pinnedKeys[0])
            assertEquals(firstKey, store.uiState.value.prefs.pinnedKeys[1])

            // Unpin works and frees a slot
            store.onPinToggle(apps[0])
            assertEquals(7, store.uiState.value.prefs.pinnedKeys.size)
            assertFalse(firstKey in store.uiState.value.prefs.pinnedKeys)
        }
    }

    @Test
    fun hide_and_restore_app_updates_pins_hidden_and_filtered_lists() {
        val apps = sampleApps(4)
        val target = apps[1]
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(pinnedKeys = listOf(apps[0].key, target.key)),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            store.onAppLongClick(target)
            assertTrue(store.uiState.value.overlay is LauncherOverlay.AppActions)

            store.onHideApp(target)
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertTrue(target.key in store.uiState.value.prefs.hiddenKeys)
            assertFalse(target.key in store.uiState.value.prefs.pinnedKeys)
            assertEquals(listOf(target), store.uiState.value.hiddenApps)
            assertFalse(target in store.uiState.value.filteredApps)

            store.onRestoreHiddenApp(target.key)
            assertFalse(target.key in store.uiState.value.prefs.hiddenKeys)
            assertTrue(store.uiState.value.hiddenApps.isEmpty())
            assertTrue(target in store.uiState.value.filteredApps)
        }
    }

    @Test
    fun home_intent_dismisses_all_overlays_and_clears_query() {
        val apps = sampleApps(3)
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            store.openSearch()
            store.onQueryChange("app")
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertEquals("app", store.uiState.value.query)

            store.onHomeIntent()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.query)
            assertEquals(0, store.uiState.value.prevQueryLength)

            store.onOpenSettings()
            assertEquals(LauncherOverlay.Settings, store.uiState.value.overlay)
            store.onHomeIntent()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)

            store.onAppLongClick(apps[0])
            assertTrue(store.uiState.value.overlay is LauncherOverlay.AppActions)
            store.onHomeIntent()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
        }
    }

    @Test
    fun query_change_tracks_expansion_headers_eval_commands_and_selection_clamping() {
        val apps = listOf(
            AppEntry("Alpha", "com.a", ".Main", 'A'),
            AppEntry("Beta", "com.b", ".Main", 'B'),
            AppEntry("Gamma", "com.g", ".Main", 'G'),
            AppEntry("Delta", "com.d", ".Main", 'D'),
            AppEntry("Wifi Analyzer", "com.w", ".Main", 'W')
        )
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(sortMode = AppSortMode.ALPHA),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)
        val system = FakeSystemGateway(SystemSnapshot(torchAvailable = true))

        withStore(prefsGateway = prefs, catalogGateway = catalog, systemGateway = system) { store, _ ->
            store.openSearch()
            assertEquals(listOf('A', 'B', 'D', 'G', 'W'), store.uiState.value.sectionLetters)

            // Expanding vs contracting query tracking
            store.onQueryChange("a")
            assertEquals(0, store.uiState.value.prevQueryLength)
            assertTrue(store.uiState.value.isExpandingQuery)
            // 5 apps match 'a' (> 3), so non-command mode hides matchedCommands
            assertTrue(store.uiState.value.filteredApps.size > 3)
            assertTrue(store.uiState.value.matchedCommands.isEmpty())

            store.onQueryChange("al")
            assertEquals(1, store.uiState.value.prevQueryLength)
            assertTrue(store.uiState.value.isExpandingQuery)

            store.onQueryChange("a")
            assertEquals(2, store.uiState.value.prevQueryLength)
            assertFalse(store.uiState.value.isExpandingQuery)

            // Math evaluation populates evalResult and searchHeaderItemCount
            store.onQueryChange("240 * 1.18")
            assertNotNull(store.uiState.value.evalResult)
            assertEquals("283.2", store.uiState.value.evalResult?.copyValue)
            assertTrue(store.uiState.value.searchHeaderItemCount >= 1)

            // Command mode clears filteredApps & evalResult, exposes matchedCommands
            store.onQueryChange(">")
            assertTrue(store.uiState.value.isCommandMode)
            assertNull(store.uiState.value.evalResult)
            assertTrue(store.uiState.value.filteredApps.isEmpty())
            assertTrue(store.uiState.value.matchedCommands.isNotEmpty())
            assertEquals(store.uiState.value.matchedCommands.size, store.uiState.value.searchHeaderItemCount)

            // Move selection to index 3, then narrow to single command -> selection clamps to 0
            store.onMoveSelection(3)
            assertEquals(3, store.uiState.value.selectedResultIndex)
            store.onQueryChange(">timer")
            assertEquals(1, store.uiState.value.matchedCommands.size)
            assertEquals(0, store.uiState.value.selectedResultIndex)
        }
    }

    @Test
    fun move_selection_and_submit_search_handles_eval_commands_and_app_launch() {
        val apps = listOf(
            AppEntry("Alpha", "com.alpha", ".Main", 'A'),
            AppEntry("Alpine", "com.alpine", ".Main", 'A')
        )
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)
        val system = FakeSystemGateway(SystemSnapshot(torchAvailable = true))

        withStore(prefsGateway = prefs, catalogGateway = catalog, systemGateway = system) { store, effects ->
            // 1. Eval copy via submit
            store.openSearch()
            store.onQueryChange("15% of 200")
            store.onSubmitSearch()
            assertTrue(effects.any { it == UiEffect.CopyToClipboard("Spotlight", "30") })
            assertTrue(effects.any { it == UiEffect.Toast("Copied 30") })

            // 2. Command execution via submit (>timer)
            store.onQueryChange(">timer")
            store.onSubmitSearch()
            assertEquals(listOf(QuickCommandId.TIMER), system.executedCommands)
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)

            // 3. Command opening Settings (>kanso)
            system.commandResultProvider = { id ->
                when (id) {
                    QuickCommandId.KANSO_SETTINGS -> CommandExecResult.OpenKansoSettings
                    QuickCommandId.DEFAULT_HOME -> CommandExecResult.RequestDefaultHomeRole
                    else -> CommandExecResult.Executed
                }
            }
            store.openSearch()
            store.onQueryChange(">kanso")
            store.onSubmitSearch()
            assertEquals(LauncherOverlay.Settings, store.uiState.value.overlay)

            // 4. Move selection to second matching app and launch
            effects.clear()
            store.openSearch()
            store.onQueryChange("alp")
            assertEquals(0, store.uiState.value.searchHeaderItemCount)
            store.onMoveSelection(-1) // clamps at 0
            assertEquals(0, store.uiState.value.selectedResultIndex)
            store.onMoveSelection(1) // selects Alpine
            assertEquals(1, store.uiState.value.selectedResultIndex)
            store.onSubmitSearch()
            assertEquals(listOf(apps[1]), catalog.launchedApps)
            assertEquals(1, store.uiState.value.usage[apps[1].key]?.count)
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)

            // 5. Launch failure emits LaunchFailed + Toast and preserves Search overlay
            effects.clear()
            catalog.nextLaunchResult = LaunchResult.Failed("Activity missing")
            store.openSearch()
            store.onQueryChange("alpha")
            store.onSubmitSearch()
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertTrue(effects.contains(UiEffect.LaunchFailed("Alpha")))
            assertTrue(effects.contains(UiEffect.Toast("Activity missing")))
        }
    }

    @Test
    fun swipe_down_shade_prompts_accessibility_at_most_once_per_session() {
        val system = FakeSystemGateway()
        withStore(systemGateway = system) { store, effects ->
            system.shadeResult = ShadeResult.EXPANDED
            store.onSwipeDownShade()
            assertFalse(effects.any { it is UiEffect.PromptAccessibilityShade })

            system.shadeResult = ShadeResult.NEEDS_ACCESSIBILITY_SETUP
            store.onSwipeDownShade()
            store.onSwipeDownShade()
            store.onSwipeDownShade()
            val promptCount = effects.count { it is UiEffect.PromptAccessibilityShade }
            assertEquals(1, promptCount)
        }
    }

    @Test
    fun airbridge_click_handles_permission_required_and_app_launch() {
        val system = FakeSystemGateway(
            SystemSnapshot(
                airBridgeInstalled = true,
                airBridgeStatus = AirBridgeStatus.PERMISSION_REQUIRED
            )
        )
        withStore(systemGateway = system) { store, effects ->
            store.onAirBridgeClick()
            assertEquals(0, system.openAirBridgeCalls)
            assertEquals(1, effects.count { it is UiEffect.RequestLocalNetworkPermission })

            effects.clear()
            system.setSnapshot(
                SystemSnapshot(
                    airBridgeInstalled = true,
                    airBridgeStatus = AirBridgeStatus.LIVE
                )
            )
            system.openAirBridgeReturn = true
            store.onAirBridgeClick()
            assertEquals(1, system.openAirBridgeCalls)
            assertFalse(effects.any { it is UiEffect.RequestLocalNetworkPermission })
            assertFalse(effects.any { it is UiEffect.Toast })

            system.openAirBridgeReturn = false
            store.onAirBridgeClick()
            assertEquals(2, system.openAirBridgeCalls)
            assertTrue(effects.any { it == UiEffect.Toast("Unable to open AirBridge") })
        }
    }

    @Test
    fun long_press_from_search_returns_to_search_on_dismiss_and_increments_session_id() {
        val apps = sampleApps(3)
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            val initialSession = store.uiState.value.searchSessionId
            store.openSearch()
            assertTrue(store.uiState.value.searchSessionId > initialSession)
            assertFalse(store.uiState.value.hasKeyboardSelection)
            val firstSession = store.uiState.value.searchSessionId

            store.onQueryChange("app")
            assertFalse(store.uiState.value.hasKeyboardSelection)
            store.onMoveSelection(1)
            assertTrue(store.uiState.value.hasKeyboardSelection)
            store.onAppLongClick(apps[0])
            val overlay = store.uiState.value.overlay
            assertTrue(overlay is LauncherOverlay.AppActions && overlay.fromSearch)

            // Dismissing AppActions returns cleanly to Search with query preserved
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertEquals("app", store.uiState.value.query)

            // Re-opening search bumps session id so focus/IME re-attaches reliably
            store.closeSearch()
            store.openSearch()
            assertTrue(store.uiState.value.searchSessionId > firstSession)
        }
    }

    @Test
    fun open_finder_clears_query_sets_overlay_and_computes_finder_and_recent_apps() {
        val apps = sampleApps(8) // A..H
        val hiddenHighestRecent = apps[7]
        val unlaunched = apps[6]
        val now = 1_000_000_000L
        val usage = mapOf(
            apps[0].key to AppUsage(count = 2, lastLaunchMs = now - 60_000L),
            apps[1].key to AppUsage(count = 5, lastLaunchMs = now - 10_000L), // #2
            apps[2].key to AppUsage(count = 1, lastLaunchMs = now - 40_000L), // #5
            apps[3].key to AppUsage(count = 9, lastLaunchMs = now - 20_000L), // #3
            apps[4].key to AppUsage(count = 3, lastLaunchMs = now - 5_000L),  // #1
            apps[5].key to AppUsage(count = 4, lastLaunchMs = now - 30_000L), // #4
            unlaunched.key to AppUsage(count = 1, lastLaunchMs = 0L),
            hiddenHighestRecent.key to AppUsage(count = 99, lastLaunchMs = now - 1_000L)
        )
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(
                hiddenKeys = setOf(hiddenHighestRecent.key),
                sortMode = AppSortMode.ALPHA
            ),
            initialUsage = usage,
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            store.openSearch(openKeyboard = false)
            val state = store.uiState.value
            assertEquals("", state.query)
            assertFalse(state.searchAutoFocus)
            assertEquals(LauncherOverlay.Search, state.overlay)

            // filteredApps contains all visible apps (excludes hidden)
            assertEquals(7, state.filteredApps.size)
            assertFalse(hiddenHighestRecent in state.filteredApps)

            // recentApps: max 5 sorted by lastLaunchMs desc, excluding hidden and unlaunched (lastLaunchMs == 0)
            assertEquals(
                listOf(apps[4], apps[1], apps[3], apps[5], apps[2]),
                state.recentApps
            )
            assertFalse(hiddenHighestRecent in state.recentApps)
            assertFalse(unlaunched in state.recentApps)
            assertFalse(apps[0] in state.recentApps)
        }
    }

    @Test
    fun spotlight_query_filters_apps_and_gates_section_letters() {
        val apps = listOf(
            AppEntry("Alpha", "com.alpha", ".Main", 'A'),
            AppEntry("Alpine", "com.alpine", ".Main", 'A'),
            AppEntry("Beta", "com.beta", ".Main", 'B'),
            AppEntry("Gamma", "com.gamma", ".Main", 'G')
        )
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(sortMode = AppSortMode.ALPHA),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            store.openSearch(openKeyboard = true)
            assertTrue(store.uiState.value.searchAutoFocus)
            assertEquals(listOf('A', 'B', 'G'), store.uiState.value.sectionLetters)
            assertEquals(4, store.uiState.value.filteredApps.size)

            // Non-blank query filters filteredApps and hides A-Z scrubber
            store.onQueryChange("alp")
            val filteredState = store.uiState.value
            assertEquals(LauncherOverlay.Search, filteredState.overlay)
            assertEquals(listOf("Alpha", "Alpine"), filteredState.filteredApps.map { it.label })
            assertTrue(filteredState.sectionLetters.isEmpty())

            // Whitespace-only query restores section letters in ALPHA
            store.onQueryChange("   ")
            assertEquals(listOf('A', 'B', 'G'), store.uiState.value.sectionLetters)
            assertEquals(4, store.uiState.value.filteredApps.size)

            // Non-ALPHA sort modes keep sectionLetters empty even when query is blank
            store.onQueryChange("")
            store.onSortModeChange(AppSortMode.SMART)
            assertEquals(AppSortMode.SMART, store.uiState.value.prefs.sortMode)
            assertTrue(store.uiState.value.sectionLetters.isEmpty())

            store.onSortModeChange(AppSortMode.RECENT)
            assertEquals(AppSortMode.RECENT, store.uiState.value.prefs.sortMode)
            assertTrue(store.uiState.value.sectionLetters.isEmpty())
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
        }
    }

    @Test
    fun long_press_from_search_opens_app_actions_and_dismiss_returns_preserving_query() {
        val apps = sampleApps(3)
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            store.openSearch()
            store.onQueryChange("B App")
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)

            store.onAppLongClick(apps[1])
            val overlay = store.uiState.value.overlay
            assertTrue(overlay is LauncherOverlay.AppActions && overlay.fromSearch)
            assertEquals(apps[1], (overlay as LauncherOverlay.AppActions).app)

            // Dismissing AppActions returns cleanly to Spotlight with query preserved
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertEquals("B App", store.uiState.value.query)

            // Dismissing directly from Spotlight clears query and returns to Home
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.query)
        }
    }

    @Test
    fun overlay_transitions_and_launch_actions_reset_finder_query_and_overlay() {
        val apps = sampleApps(4)
        val shortcut = AppShortcutSummary(
            id = "sc1",
            packageName = apps[0].packageName,
            shortLabel = "New Note",
            longLabel = "Create New Note"
        )
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(
            initialApps = apps,
            initialLoaded = true,
            shortcutsByKey = mapOf(apps[0].key to listOf(shortcut))
        )
        val system = FakeSystemGateway().apply {
            commandResultProvider = { id ->
                when (id) {
                    QuickCommandId.FINDER -> CommandExecResult.OpenFinder
                    else -> CommandExecResult.Executed
                }
            }
        }

        withStore(prefsGateway = prefs, catalogGateway = catalog, systemGateway = system) { store, effects ->
            // 1. openSearch() clears finderQuery
            store.openFinder()
            store.onFinderQueryChange("alpha")
            store.openSearch()
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.finderQuery)

            // 2. >finder command opens Finder overlay directly
            store.onCommandClick(QuickCommandId.FINDER)
            assertEquals(LauncherOverlay.Finder, store.uiState.value.overlay)

            // 3. onOpenSettings() clears finderQuery
            store.openFinder()
            store.onFinderQueryChange("beta")
            store.onOpenSettings()
            assertEquals(LauncherOverlay.Settings, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.finderQuery)

            // 4. closeFinder() resets finderQuery, query, and overlay
            store.openFinder()
            store.onFinderQueryChange("gamma")
            store.closeFinder()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.finderQuery)
            assertEquals("", store.uiState.value.query)

            // 5. onHomeIntent() resets finderQuery, query, and overlay
            store.openFinder()
            store.onFinderQueryChange("delta")
            store.onHomeIntent()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.finderQuery)
            assertEquals("", store.uiState.value.query)

            // 6. Failed onAppClick() preserves Search and query; successful onAppClick() resets them
            store.openSearch()
            store.onQueryChange("A App")
            catalog.nextLaunchResult = LaunchResult.Failed("Missing activity")
            store.onAppClick(apps[0])
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertEquals("A App", store.uiState.value.query)
            assertTrue(effects.contains(UiEffect.LaunchFailed(apps[0].label)))

            catalog.nextLaunchResult = LaunchResult.Launched
            store.onAppClick(apps[0])
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.finderQuery)
            assertEquals("", store.uiState.value.query)
            assertEquals(listOf(apps[0]), catalog.launchedApps)

            // 7. Successful onShortcutClick() from Search AppActions resets query and overlay
            store.openSearch()
            store.onQueryChange("A App")
            store.onAppLongClick(apps[0])
            assertTrue(store.uiState.value.overlay is LauncherOverlay.AppActions)
            store.onShortcutClick(shortcut)
            assertEquals(listOf(shortcut), catalog.launchedShortcuts)
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals("", store.uiState.value.finderQuery)
            assertEquals("", store.uiState.value.query)
        }
    }

    @Test
    fun dock_prefs_pin_unpin_reorder_and_max_pinned_invariants_hold() {
        val apps = sampleApps(10)
        val prefs = FakePrefsGateway(seeded = true)
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, effects ->
            // Pin 8 apps via Finder long-press flow and verify exact Dock order + maxPinned
            store.openFinder()
            for (i in 0 until LauncherStore.MAX_PINNED) {
                store.onPinToggle(apps[i])
            }
            assertEquals(8, store.uiState.value.maxPinned)
            assertEquals(apps.take(8).map { it.key }, store.uiState.value.prefs.pinnedKeys)
            assertEquals(apps.take(8), store.uiState.value.pinnedApps)

            // 9th pin rejected with toast without mutating pinnedKeys or Finder overlay
            effects.clear()
            store.onPinToggle(apps[8])
            assertEquals(8, store.uiState.value.prefs.pinnedKeys.size)
            assertFalse(apps[8].key in store.uiState.value.prefs.pinnedKeys)
            assertEquals(LauncherOverlay.Finder, store.uiState.value.overlay)
            assertTrue(effects.any { it is UiEffect.Toast && it.message.contains("8") })

            // Reorder moves both prefs.pinnedKeys and resolved pinnedApps consistently
            store.onMovePinned(apps[2].key, -1)
            assertEquals(apps[2].key, store.uiState.value.prefs.pinnedKeys[1])
            assertEquals(apps[1].key, store.uiState.value.prefs.pinnedKeys[2])
            assertEquals(apps[2], store.uiState.value.pinnedApps[1])
            assertEquals(apps[1], store.uiState.value.pinnedApps[2])

            // Unpin frees a Dock slot and allows pinning a new app
            store.onPinToggle(apps[7])
            assertEquals(7, store.uiState.value.prefs.pinnedKeys.size)
            assertFalse(apps[7] in store.uiState.value.pinnedApps)

            store.onPinToggle(apps[8])
            assertEquals(8, store.uiState.value.prefs.pinnedKeys.size)
            assertEquals(apps[8], store.uiState.value.pinnedApps.last())
        }
    }
}

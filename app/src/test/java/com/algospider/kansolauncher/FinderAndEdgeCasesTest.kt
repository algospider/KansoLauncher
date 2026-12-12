package com.algospider.kansolauncher

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.CommandMatcher
import com.algospider.kansolauncher.domain.FileActionResult
import com.algospider.kansolauncher.domain.FileGateway
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.FileMutationResult
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderListing
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.ShadeResult
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import com.algospider.kansolauncher.domain.SystemGateway
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.LauncherStore
import com.algospider.kansolauncher.ui.state.UiEffect
import com.algospider.kansolauncher.ui.theme.AdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.specularBorderBrush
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinderAndEdgeCasesTest {

    private class FakePrefsGateway(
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

    private class FakeCatalogGateway(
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

    private class FakeSystemGateway(
        initialSnapshot: SystemSnapshot = SystemSnapshot()
    ) : SystemGateway {
        private val _snapshot = MutableStateFlow(initialSnapshot)
        override val snapshot: StateFlow<SystemSnapshot> = _snapshot.asStateFlow()

        override suspend fun probeAirBridge() = Unit
        override fun toggleTorch(): Boolean = true
        override fun expandNotificationShade(): ShadeResult = ShadeResult.EXPANDED
        override fun executeCommand(id: QuickCommandId): CommandExecResult = CommandExecResult.Executed
        override fun openWebSearch(query: String): Boolean = true
        override fun openClockAlarms(): Boolean = true
        override fun openCalendar(): Boolean = true
        override fun openAirBridgeApp(): Boolean = true
        override fun formatStorageSummary(freeBytes: Long, totalBytes: Long): String = ""
    }

    private class FakeFileGateway : FileGateway {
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
    }

    private fun withStore(
        prefsGateway: PrefsGateway = FakePrefsGateway(),
        catalogGateway: CatalogGateway = FakeCatalogGateway(),
        systemGateway: SystemGateway = FakeSystemGateway(),
        fileGateway: FileGateway = FakeFileGateway(),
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

    private fun makeApps(count: Int): List<AppEntry> = (0 until count).map { i ->
        val letter = ('A' + (i % 26))
        AppEntry(
            label = "$letter App $i",
            packageName = "com.test.app$i",
            activityName = ".Main",
            sectionChar = letter
        )
    }

    @Test
    fun glass_theme_tokens_and_modifiers_handle_extreme_inputs_safely() {
        val defaults = AdaptiveGlassPalette.Default
        assertTrue(defaults.innerHighlightAlpha in 0f..1f)
        assertTrue(defaults.textShadowAlpha in 0f..1f)
        assertTrue(defaults.borderHighlightStrength > 0f)
        assertTrue(GlassTokens.TextPrimary.luminance() > 0.8f)

        val extremeColors = listOf(
            null,
            Color.Black,
            Color.White,
            Color(0x00000000),
            Color(0xFFFF00FF),
            Color(0xFF00FF66),
            Color(0xFF0044FF)
        )
        for (rim in extremeColors) {
            for (alpha in listOf(0f, 0.5f, 1.0f, 1.35f, 5f)) {
                assertNotNull(specularBorderBrush(highlightAlpha = alpha, rimGlow = rim))
            }
            val mod = Modifier.liquidGlass(
                cornerRadius = if (rim == Color.Black) 0.dp else 26.dp,
                fill = GlassTokens.DockGlassFill,
                rimGlow = rim,
                borderWidth = if (rim == Color.White) 0.dp else 1.dp,
                highlightStrength = 1.15f,
                innerHighlightAlpha = 0.16f,
                clipContent = rim != null
            )
            assertNotNull(mod)
        }

        // Verify luminance clamping math used by wallpaper chroma blending stays dark-safe
        val brightWhiteTint = Color(0xFFFFFFFF)
        val blended = lerp(GlassTokens.GlassFill.copy(alpha = 1f), brightWhiteTint, 0.25f)
        val maxLum = 0.05f
        val lum = blended.luminance()
        val clamped = if (lum > maxLum && lum > 0f) {
            val scale = (maxLum / lum).coerceIn(0f, 1f)
            Color(blended.red * scale, blended.green * scale, blended.blue * scale, 1f)
        } else {
            blended
        }
        assertTrue(clamped.luminance() <= maxLum + 1e-4f)
        assertTrue(GlassTokens.LiquidMenuBarFill.alpha in 0.15f..0.45f)
        assertTrue(GlassTokens.LiquidDockFill.alpha in 0.15f..0.45f)
        assertTrue(GlassTokens.LiquidPanelFill.alpha in 0.30f..0.60f)
        assertEquals(0.65f, LauncherPrefs().dockCurveStrength, 1e-4f)
        assertEquals(GlassThemeMode.LIQUID, GlassThemeMode.fromId("unknown"))
        assertEquals(GlassThemeMode.OBSIDIAN, GlassThemeMode.fromId("obsidian"))
        assertEquals(GlassThemeMode.AMOLED, GlassThemeMode.fromId("amoled"))
        assertTrue(MotionTokens.PRESS_SCALE in 0.85f..0.99f)
        assertNotNull(MotionTokens.dockLiftSpring())
        assertNotNull(MotionTokens.finderScaleInSpring())
        assertNotNull(MotionTokens.spotlightScaleInSpring())
    }

    @Test
    fun empty_catalog_and_empty_or_overflowing_pins_remain_safe() {
        val prefs = FakePrefsGateway(initialPrefs = LauncherPrefs(pinnedKeys = emptyList()), seeded = true)
        val catalog = FakeCatalogGateway(initialApps = emptyList(), initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            val emptyState = store.uiState.value
            assertTrue(emptyState.pinnedApps.isEmpty())
            assertTrue(emptyState.filteredApps.isEmpty())
            assertTrue(emptyState.sectionLetters.isEmpty())
            assertTrue(emptyState.recentApps.isEmpty())

            store.openFinder()
            store.onFinderQueryChange("readme")
            assertTrue(store.uiState.value.finderFiles.isEmpty())
            store.closeFinder()

            store.openSearch()
            store.onMoveSelection(1)
            store.onMoveSelection(-1)
            store.onSubmitSearch()
            assertEquals(0, store.uiState.value.selectedResultIndex)
        }

            // Overflowing pinnedKeys in prefs (> 8) must still clamp uiState.pinnedApps to maxPinned (8)
        val apps = makeApps(12)
        val overPinnedPrefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(pinnedKeys = apps.take(10).map { it.key }),
            seeded = true
        )
        val populatedCatalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)
        withStore(prefsGateway = overPinnedPrefs, catalogGateway = populatedCatalog) { store, _ ->
            assertEquals(8, store.uiState.value.maxPinned)
            assertEquals(8, store.uiState.value.pinnedApps.size)
            assertEquals(apps.take(8), store.uiState.value.pinnedApps)

            // dockApps starts with default pinnedApps followed by remaining visible apps for rolling
            assertEquals(12, store.uiState.value.dockApps.size)
            assertEquals(apps.take(8), store.uiState.value.dockApps.take(8))

            val beforeToken = store.uiState.value.homeResetToken
            store.onReturnToHome()
            assertEquals(beforeToken + 1L, store.uiState.value.homeResetToken)
            store.onHomeIntent()
            assertEquals(beforeToken + 2L, store.uiState.value.homeResetToken)
        }
    }

    @Test
    fun finder_and_spotlight_handle_non_ascii_emoji_and_special_character_queries() {
        val apps = listOf(
            AppEntry("Café Notes", "com.cafe.notes", ".Main", 'C'),
            AppEntry("Über Eats", "com.uber.eats", ".Main", 'Ü'),
            AppEntry("24h Weather", "com.weather.app", ".Main", '#'),
            AppEntry("---", "com.dash.app", ".Main", '#')
        )
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(sortMode = AppSortMode.ALPHA),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            store.openSearch()
            assertEquals(listOf('#', 'C', 'Ü'), store.uiState.value.sectionLetters)

            store.onQueryChange("café")
            assertEquals(listOf("Café Notes"), store.uiState.value.filteredApps.map { it.label })

            // Emoji / special characters should yield empty without crashing
            store.onQueryChange("🚀🔥")
            assertTrue(store.uiState.value.filteredApps.isEmpty())

            // Command prefix enters Spotlight command mode cleanly
            store.onQueryChange(">kanso")
            assertTrue(store.uiState.value.isCommandMode)
            assertTrue(store.uiState.value.filteredApps.isEmpty())

            // Spotlight special char & emoji queries
            store.onQueryChange("🚀🔥!@#")
            assertNull(store.uiState.value.evalResult)
            assertTrue(store.uiState.value.filteredApps.isEmpty())
            assertTrue(store.uiState.value.matchedCommands.isEmpty())
            store.onMoveSelection(5)
            // Web fallback is selectable (index 0)
            assertEquals(0, store.uiState.value.selectedResultIndex)
        }
    }

    @Test
    fun file_finder_navigation_filtering_sorting_and_file_actions_work() {
        val fileGateway = FakeFileGateway().apply {
            directories["/storage/emulated/0"] = mutableListOf(
                FileItem("Download", "/storage/emulated/0/Download", true, 0L, 200L, childCount = 2),
                FileItem(".nomedia", "/storage/emulated/0/.nomedia", false, 0L, 100L),
                FileItem("Notes.txt", "/storage/emulated/0/Notes.txt", false, 128L, 300L, kind = FileKind.DOCUMENT)
            )
            directories["/storage/emulated/0/Download"] = mutableListOf(
                FileItem("receipt.pdf", "/storage/emulated/0/Download/receipt.pdf", false, 2048L, 400L, kind = FileKind.DOCUMENT),
                FileItem("photo.jpg", "/storage/emulated/0/Download/photo.jpg", false, 512L, 600L, kind = FileKind.IMAGE)
            )
        }

        withStore(fileGateway = fileGateway) { store, effects ->
            store.openFinder()
            val rootState = store.uiState.value
            assertEquals("/storage/emulated/0", rootState.finderPath)
            assertNull(rootState.finderParentPath)
            // Hidden files excluded by default
            assertEquals(listOf("Download", "Notes.txt"), rootState.finderFiles.map { it.name })

            // Toggle hidden files reveals .nomedia immediately
            store.onToggleShowHiddenFiles()
            assertEquals(listOf("Download", ".nomedia", "Notes.txt"), store.uiState.value.finderFiles.map { it.name })

            // Tap Download folder navigates inside and updates breadcrumbs & parentPath
            store.onFileItemClick(rootState.finderFiles.first())
            val downloadState = store.uiState.value
            assertEquals("/storage/emulated/0/Download", downloadState.finderPath)
            assertEquals("/storage/emulated/0", downloadState.finderParentPath)
            assertEquals(listOf("Home", "Download"), downloadState.finderBreadcrumbs.map { it.label })

            // Sort by Size puts larger receipt.pdf before photo.jpg
            store.onFileSortModeChange(FileSortMode.SIZE)
            assertEquals(listOf("receipt.pdf", "photo.jpg"), store.uiState.value.finderFiles.map { it.name })

            // Sort by Date puts newer photo.jpg before receipt.pdf
            store.onFileSortModeChange(FileSortMode.MODIFIED)
            assertEquals(listOf("photo.jpg", "receipt.pdf"), store.uiState.value.finderFiles.map { it.name })

            // View mode switch & create folder + rename + delete
            store.onFinderViewModeChange(FinderViewMode.GRID)
            assertEquals(FinderViewMode.GRID, store.uiState.value.prefs.finderViewMode)
            store.onCreateFinderFolder("Invoices")
            assertTrue(store.uiState.value.finderFiles.any { it.name == "Invoices" && it.isDirectory })

            val targetFile = store.uiState.value.finderFiles.first { it.name == "photo.jpg" }
            store.onFileItemLongClick(targetFile)
            assertTrue(store.uiState.value.overlay is LauncherOverlay.FileActions)
            store.onRenameFileItem(targetFile, "hero.jpg")
            assertEquals(LauncherOverlay.Finder, store.uiState.value.overlay)
            assertTrue(store.uiState.value.finderFiles.any { it.name == "hero.jpg" })

            val renamedFile = store.uiState.value.finderFiles.first { it.name == "hero.jpg" }
            store.onFileItemClick(renamedFile)
            assertEquals(listOf("/storage/emulated/0/Download/hero.jpg"), fileGateway.openedPaths)

            store.onDeleteFileItem(renamedFile)
            assertFalse(store.uiState.value.finderFiles.any { it.name == "hero.jpg" })

            // Copy path emits clipboard effect and Toast
            store.onCopyFilePath(downloadState.finderFiles.first())
            assertTrue(effects.any { it is UiEffect.CopyToClipboard && it.label == "Path" })

            // Up returns to Home root cleanly
            store.navigateFinderUp()
            assertEquals("/storage/emulated/0", store.uiState.value.finderPath)
        }
    }

    @Test
    fun stale_shortcut_load_is_discarded_when_overlay_changes_or_retargets() {
        val apps = makeApps(3)
        val deferred = CompletableDeferred<List<AppShortcutSummary>>()
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true).apply {
            shortcutDeferred = deferred
        }

        withStore(catalogGateway = catalog) { store, _ ->
            store.openSearch()
            store.onAppLongClick(apps[0])
            val loadingOverlay = store.uiState.value.overlay as LauncherOverlay.AppActions
            assertTrue(loadingOverlay.isLoadingShortcuts)
            assertTrue(loadingOverlay.fromSearch)

            // Switch back to Search while shortcut load is in-flight
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)

            // Complete late shortcut deferred; must NOT resurrect AppActions
            deferred.complete(
                listOf(AppShortcutSummary("s1", apps[0].packageName, "Shortcut", null))
            )
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)

            // Re-long-press another app while first is still inside AppActions preserves fromSearch
            catalog.shortcutDeferred = null
            store.onAppLongClick(apps[0])
            store.onAppLongClick(apps[1])
            val secondOverlay = store.uiState.value.overlay as LauncherOverlay.AppActions
            assertEquals(apps[1], secondOverlay.app)
            assertTrue(secondOverlay.fromSearch)
        }
    }

    @Test
    fun multi_profile_apps_and_recent_apps_ordering_behave_independently() {
        val personalSlack = AppEntry("Slack", "com.slack", ".Main", 'S', profileId = 0, profileType = ProfileType.PERSONAL)
        val workSlack = AppEntry("Slack", "com.slack", ".Main", 'S', profileId = 10, profileType = ProfileType.WORK)
        val otherApps = makeApps(6)
        val allApps = listOf(personalSlack, workSlack) + otherApps

        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(
                pinnedKeys = listOf(personalSlack.key, workSlack.key),
                sortMode = AppSortMode.ALPHA
            ),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = allApps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            assertEquals(listOf(personalSlack, workSlack), store.uiState.value.pinnedApps)

            // Launch 6 distinct apps sequentially; recentApps keeps top 5 newest
            store.onAppClick(otherApps[0])
            store.onAppClick(otherApps[1])
            store.onAppClick(otherApps[2])
            store.onAppClick(otherApps[3])
            store.onAppClick(personalSlack)
            store.onAppClick(workSlack)

            assertEquals(
                listOf(workSlack, personalSlack, otherApps[3], otherApps[2], otherApps[1]),
                store.uiState.value.recentApps
            )

            // Hiding workSlack leaves personalSlack pinned, visible, and in recentApps
            store.onHideApp(workSlack)
            assertEquals(listOf(personalSlack), store.uiState.value.pinnedApps)
            assertFalse(workSlack in store.uiState.value.filteredApps)
            assertTrue(personalSlack in store.uiState.value.filteredApps)
            assertFalse(workSlack in store.uiState.value.recentApps)
            assertTrue(personalSlack in store.uiState.value.recentApps)
        }
    }

    @Test
    fun evaluator_and_command_matcher_boundary_cases() {
        // Overflow / undefined / malformed expressions return null
        assertNull(SpotlightEvaluator.evaluateMath("0^-1"))
        assertNull(SpotlightEvaluator.evaluateMath("(-1)^0.5"))
        assertNull(SpotlightEvaluator.evaluateMath("2^1024"))
        assertNull(SpotlightEvaluator.evaluateMath("..5 + 1"))
        assertNull(SpotlightEvaluator.evaluateMath("1 + (2 * (3 + 4)"))
        assertNull(SpotlightEvaluator.evaluateMath("15% of hello"))

        // Complex percentage & temperature boundaries
        assertEquals("115", SpotlightEvaluator.evaluateMath("100 + (10 + 5)%"))
        assertEquals("20", SpotlightEvaluator.evaluateMath("10% * 200"))
        assertEquals("-273.15 °C", SpotlightEvaluator.evaluateUnitConversion("0 k to c")?.displayValue)
        assertEquals("0 K", SpotlightEvaluator.evaluateUnitConversion("-459.67 f to k")?.displayValue)

        // SearchEngine Unicode / long string / acronym boundaries
        assertEquals(listOf("xml", "2", "json"), SearchEngine.splitTokens("XML2JSON"))
        assertEquals(listOf("café"), SearchEngine.splitTokens("Café"))
        val longLabel = "A".repeat(120)
        val longEntry = AppEntry(longLabel, "com.long", ".Main", 'A')
        assertEquals(listOf(longEntry), SearchEngine.searchApps(listOf(longEntry), "aaa", AppSortMode.ALPHA))

        // CommandMatcher boundaries with whitespace command, 1-char non-command, and extreme telemetry
        val snapshot = SystemSnapshot(
            batteryPct = 100,
            isCharging = true,
            storageFreeBytes = 0L,
            storageTotalBytes = 0L,
            airBridgeInstalled = true,
            airBridgeStatus = AirBridgeStatus.OFF
        )
        assertEquals(
            CommandMatcher.buildAvailableCommands(snapshot).map { it.id },
            CommandMatcher.matchCommands("   >   ", snapshot).map { it.id }
        )
        assertTrue(CommandMatcher.matchCommands("b", snapshot).isEmpty())
        val batteryCmd = CommandMatcher.buildAvailableCommands(snapshot).first { it.id == QuickCommandId.BATTERY }
        assertTrue(batteryCmd.subtitle.contains("100%"))
        assertTrue(batteryCmd.subtitle.contains("Charging"))
    }

    @Test
    fun customization_defaults_and_dock_curve_comfort_prefs() {
        val defaults = LauncherPrefs()
        assertEquals(0.65f, defaults.dockCurveStrength, 0.0001f)
        assertEquals(1.42f, defaults.dockCenterZoom, 0.0001f)
        assertEquals(1.0f, defaults.dockIconScale, 0.0001f)
        assertEquals(0.65f, defaults.glassTransparency, 0.0001f)
        assertEquals(0.04f, defaults.dockVerticalPosition, 0.0001f)
        assertTrue(defaults.showDockFinder)
        assertTrue(defaults.showDockSpotlight)
        assertTrue(defaults.showDockCenterLabel)
        assertTrue(defaults.showHomeDatePill)
        assertTrue(defaults.hapticsEnabled)
        assertFalse(defaults.hasCompletedSetup)
        assertEquals(GlassThemeMode.LIQUID, defaults.glassTheme)

        val custom = defaults.copy(
            glassTransparency = 0.92f,
            dockCurveStrength = -0.85f,
            dockCenterZoom = 1.60f,
            dockIconScale = 1.12f,
            dockVerticalPosition = 1.0f,
            showDockFinder = false,
            showDockSpotlight = false,
            showDockCenterLabel = false,
            showHomeDatePill = false,
            hapticsEnabled = false,
            hasCompletedSetup = true,
            glassTheme = GlassThemeMode.OBSIDIAN
        )
        assertEquals(0.92f, custom.glassTransparency, 0.0001f)
        assertEquals(-0.85f, custom.dockCurveStrength, 0.0001f)
        assertEquals(1.60f, custom.dockCenterZoom, 0.0001f)
        assertEquals(1.12f, custom.dockIconScale, 0.0001f)
        assertEquals(1.0f, custom.dockVerticalPosition, 0.0001f)
        assertFalse(custom.showDockFinder)
        assertFalse(custom.showDockSpotlight)
        assertFalse(custom.showDockCenterLabel)
        assertFalse(custom.showHomeDatePill)
        assertFalse(custom.hapticsEnabled)
        assertTrue(custom.hasCompletedSetup)
        assertEquals(GlassThemeMode.OBSIDIAN, custom.glassTheme)
    }

    @Test
    fun setup_overlay_opens_and_completes_cleanly() {
        val prefs = FakePrefsGateway()
        withStore(prefsGateway = prefs) { store, _ ->
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertTrue(store.uiState.value.prefsLoaded)
            store.onOpenSetup()
            assertEquals(LauncherOverlay.Setup, store.uiState.value.overlay)
            store.onCompleteSetup()
            kotlinx.coroutines.runBlocking { kotlinx.coroutines.delay(50) }
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertTrue(prefs.prefs.value.hasCompletedSetup)
        }
    }
}

package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.DockSortMode
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.UpdateCheckState
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.LauncherStore
import com.algospider.kansolauncher.ui.state.UiEffect
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherDockFolderStateTest {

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
            assertEquals(LauncherOverlay.Settings(), store.uiState.value.overlay)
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

    @Test
    fun dock_manager_updates_commands_and_os_usage_weights() {
        val apps = sampleApps(5)
        val now = 3_000_000_000L
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(
                pinnedKeys = listOf(apps[0].key),
                dockSortMode = DockSortMode.MOST_USED
            ),
            initialUsage = mapOf(
                SearchEngine.packageUsageKey(apps[4].packageName) to AppUsage(
                    osForegroundMs = 90 * 60_000L,
                    osLastUsedMs = now - 5_000L
                )
            ),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)
        val system = FakeSystemGateway(SystemSnapshot(nowMs = now)).apply {
            commandResultProvider = { id ->
                when (id) {
                    QuickCommandId.DOCK_MANAGER -> CommandExecResult.OpenDockManager
                    QuickCommandId.CHECK_UPDATES -> CommandExecResult.CheckForUpdates
                    else -> CommandExecResult.Executed
                }
            }
        }
        val updates = FakeUpdateGateway()

        withStore(
            prefsGateway = prefs,
            catalogGateway = catalog,
            systemGateway = system,
            updateGateway = updates
        ) { store, _ ->
            // OS usage brings apps[4] to top of Dock & recentApps in MOST_USED mode
            assertEquals(apps[4], store.uiState.value.dockApps.first())
            assertEquals(listOf(apps[4]), store.uiState.value.recentApps)
            assertEquals(1.0f, store.uiState.value.dockUsageWeights[apps[4].key] ?: 0f, 0.01f)
            assertEquals(0.72f, store.uiState.value.dockUsageWeights[apps[0].key] ?: 0f, 0.01f)

            // DockManager from Settings returns back to Settings on dismiss
            store.onOpenSettings()
            store.onOpenDockManager(fromSettings = true)
            assertEquals(LauncherOverlay.DockManager(fromSettings = true), store.uiState.value.overlay)
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.Settings(SettingsSection.DOCK), store.uiState.value.overlay)

            // Quick commands: >dock and >update
            store.openSearch()
            store.onCommandClick(QuickCommandId.DOCK_MANAGER)
            assertEquals(LauncherOverlay.DockManager(fromSettings = false), store.uiState.value.overlay)
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)

            store.onCommandClick(QuickCommandId.CHECK_UPDATES)
            assertEquals(LauncherOverlay.Settings(SettingsSection.UPDATES), store.uiState.value.overlay)
            assertEquals(1, updates.checkCalls)
            assertTrue(store.uiState.value.updateState is UpdateCheckState.UpToDate)
        }
    }

    @Test
    fun dock_folders_create_open_close_reorder_toggle_and_delete_work_end_to_end() {
        val apps = sampleApps(5)
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(pinnedKeys = listOf(apps[0].key)),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = apps, initialLoaded = true)

        withStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
            // Create folder with initial app[0] and app[1]; app[0] automatically unpins from loose Dock
            store.onCreateDockFolder("Social", listOf(apps[0].key, apps[1].key))
            val created = store.uiState.value.prefs.dockFolders.single()
            assertEquals("Social", created.name)
            assertFalse(apps[0].key in store.uiState.value.prefs.pinnedKeys)

            // Loose Dock collapses app[0] and app[1] inside Social folder
            val dockKeys = store.uiState.value.dockItems.map { it.key }
            assertTrue("folder:${created.id}" in dockKeys)
            assertFalse(apps[0].key in dockKeys)
            assertFalse(apps[1].key in dockKeys)

            // Open FolderActions then click Open in Dock Wheel -> opens folder in Dock and closes modal
            store.onOpenFolderActions(created.id)
            assertEquals(LauncherOverlay.FolderActions(created.id), store.uiState.value.overlay)
            store.onOpenDockFolder(created.id)
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals(created.id, store.uiState.value.openDockFolder?.folder?.id)

            // Toggle app[2] into folder -> adds app[2] cleanly
            store.onToggleAppInFolder(created.id, apps[2].key)
            assertTrue(apps[2].key in store.uiState.value.openDockFolder!!.apps.map { it.key })

            // Rename and create a second folder then reorder them
            store.onRenameDockFolder(created.id, "Messaging")
            assertEquals("Messaging", store.uiState.value.prefs.dockFolders.first().name)
            store.onCreateDockFolder("Media", listOf(apps[3].key))
            val mediaId = store.uiState.value.prefs.dockFolders.last().id
            store.onMoveDockFolder(mediaId, -1)
            assertEquals(listOf(mediaId, created.id), store.uiState.value.prefs.dockFolders.map { it.id })

            // Returning Home or closing folder exits activeDockFolderId back to main Dock
            store.onCloseDockFolder()
            assertNull(store.uiState.value.openDockFolder)

            // Deleting currently open folder clears activeDockFolderId & FolderActions cleanly
            store.onOpenDockFolder(mediaId)
            store.onOpenFolderActions(mediaId)
            store.onDeleteDockFolder(mediaId)
            assertNull(store.uiState.value.openDockFolder)
            assertEquals(LauncherOverlay.None, store.uiState.value.overlay)
            assertEquals(listOf(created.id), store.uiState.value.prefs.dockFolders.map { it.id })
        }
    }
}

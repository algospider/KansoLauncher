package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.CommandExecResult
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SettingsSection
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.UiEffect
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherStateTest {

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
            assertEquals(LauncherOverlay.Settings(), store.uiState.value.overlay)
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
            assertEquals(LauncherOverlay.Settings(), store.uiState.value.overlay)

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
    fun home_search_open_respects_keyboard_focus_flag() {
        withStore { store, _ ->
            store.openSearch(openKeyboard = false)
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertFalse(store.uiState.value.searchAutoFocus)

            store.openSearch(openKeyboard = true)
            assertEquals(LauncherOverlay.Search, store.uiState.value.overlay)
            assertTrue(store.uiState.value.searchAutoFocus)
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
    fun pinned_shortcuts_and_private_space_command_update_state() {
        val sc1 = PinnedShortcut(id = "s1", packageName = "com.android.chrome", shortLabel = "Hacker News")
        val sc2 = PinnedShortcut(id = "s2", packageName = "com.whatsapp", shortLabel = "Design Group")
        val prefs = FakePrefsGateway(
            initialPrefs = LauncherPrefs(pinnedShortcuts = listOf(sc1, sc2)),
            seeded = true
        )
        val catalog = FakeCatalogGateway(initialApps = sampleApps(2), initialLoaded = true)
        val system = FakeSystemGateway(SystemSnapshot(hasPrivateSpace = true, isPrivateSpaceLocked = false)).apply {
            commandResultProvider = { id ->
                if (id == QuickCommandId.PRIVATE_SPACE_TOGGLE) {
                    CommandExecResult.ToggledPrivateSpace(isLocked = true)
                } else {
                    CommandExecResult.Executed
                }
            }
        }

        withStore(prefsGateway = prefs, catalogGateway = catalog, systemGateway = system) { store, effects ->
            store.openSearch()
            assertEquals(listOf("s1", "s2"), store.uiState.value.pinnedShortcuts.map { it.id })

            store.onQueryChange("hacker")
            assertEquals(listOf("s1"), store.uiState.value.pinnedShortcuts.map { it.id })

            store.onLaunchPinnedShortcut(sc1)
            assertEquals(listOf("s1"), catalog.launchedShortcuts.map { it.id })

            store.onRemovePinnedShortcut(sc2.key)
            assertEquals(listOf("s1"), store.uiState.value.prefs.pinnedShortcuts.map { it.id })

            store.openSearch()
            store.onCommandClick(QuickCommandId.PRIVATE_SPACE_TOGGLE)
            assertTrue(effects.contains(UiEffect.Toast("Private Space locked")))
        }
    }

    @Test
    fun guide_command_and_onOpenSettings_route_to_exact_section() {
        val system = FakeSystemGateway().apply {
            commandResultProvider = { id ->
                when (id) {
                    QuickCommandId.KANSO_GUIDE -> CommandExecResult.OpenKansoGuide
                    QuickCommandId.KANSO_SETTINGS -> CommandExecResult.OpenKansoSettings
                    else -> CommandExecResult.Executed
                }
            }
        }
        withStore(systemGateway = system) { store, _ ->
            store.onCommandClick(QuickCommandId.KANSO_GUIDE)
            assertEquals(LauncherOverlay.Settings(SettingsSection.GUIDE), store.uiState.value.overlay)

            store.onOpenSettings(SettingsSection.PERMISSIONS)
            assertEquals(LauncherOverlay.Settings(SettingsSection.PERMISSIONS), store.uiState.value.overlay)

            store.onCommandClick(QuickCommandId.KANSO_SETTINGS)
            assertEquals(LauncherOverlay.Settings(SettingsSection.HUB), store.uiState.value.overlay)
        }
    }
}

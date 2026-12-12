package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.CommandMatcher
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.IconStyleMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SearchEngine
import com.algospider.kansolauncher.domain.SpotlightEvaluator
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.theme.GlassSurfaceRole
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.KansoGlassPhysics
import com.algospider.kansolauncher.ui.theme.KansoRadii
import com.algospider.kansolauncher.ui.theme.resolveAdaptiveGlassPalette
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndShortcutsEdgeTest {

    @Test
    fun stale_shortcut_load_is_discarded_when_overlay_changes_or_retargets() {
        val apps = makeApps(3)
        val deferred = CompletableDeferred<List<AppShortcutSummary>>()
        val catalog = FakeAppCatalogGateway(initialApps = apps, initialLoaded = true).apply {
            shortcutDeferred = deferred
        }

        withAppStore(catalogGateway = catalog) { store, _ ->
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

        val prefs = FakeAppPrefsGateway(
            initialPrefs = LauncherPrefs(
                pinnedKeys = listOf(personalSlack.key, workSlack.key),
                sortMode = AppSortMode.ALPHA
            ),
            seeded = true
        )
        val catalog = FakeAppCatalogGateway(initialApps = allApps, initialLoaded = true)

        withAppStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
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
        val prefs = FakeAppPrefsGateway()
        withAppStore(prefsGateway = prefs) { store, _ ->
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

    @Test
    fun unified_theme_surface_roles_stay_consistent_and_legible_across_modes() {
        val snap = SystemSnapshot(crossWindowBlurEnabled = true, wallpaperSupportsDarkText = true)
        val liquidClear = resolveAdaptiveGlassPalette(
            snapshot = snap,
            amoledPureBlack = false,
            glassBlurEnabled = true,
            scrimStrength = 0.62f,
            glassTheme = GlassThemeMode.LIQUID,
            glassTransparency = 1.0f
        )
        val windowSpec = liquidClear.surfaceSpec(GlassSurfaceRole.Window)
        val panelSpec = liquidClear.surfaceSpec(GlassSurfaceRole.Panel)
        val controlSpec = liquidClear.surfaceSpec(GlassSurfaceRole.Control)
        val sheetSpec = liquidClear.surfaceSpec(GlassSurfaceRole.Sheet)
        val activeControlSpec = liquidClear.surfaceSpec(GlassSurfaceRole.Control, active = true)

        assertTrue(windowSpec.applyRefraction)
        assertTrue(controlSpec.fill.alpha >= 0.18f)
        assertTrue(panelSpec.fill.alpha >= 0.10f)
        assertTrue(sheetSpec.fill.alpha >= 0.45f)
        assertEquals(GlassTokens.Accent, activeControlSpec.rimGlow)
        assertEquals(KansoRadii.Window, GlassSurfaceRole.Window.defaultCornerRadius)
        assertEquals(KansoGlassPhysics.WindowBorder, windowSpec.borderWidth)

        val amoled = resolveAdaptiveGlassPalette(
            snapshot = snap,
            amoledPureBlack = true,
            glassBlurEnabled = true,
            scrimStrength = 0.62f,
            glassTheme = GlassThemeMode.LIQUID,
            glassTransparency = 1.0f
        )
        assertFalse(amoled.blurActive)
        assertFalse(amoled.surfaceSpec(GlassSurfaceRole.Window).applyRefraction)
        assertEquals(0f, amoled.textShadowAlpha, 0.0001f)

        // Legacy monochrome boolean seamlessly migrates to Clear Liquid Glass icon style
        assertEquals(IconStyleMode.ORIGINAL, LauncherPrefs().effectiveIconStyle)
        assertEquals(IconStyleMode.CLEAR, LauncherPrefs(monochromeIcons = true).effectiveIconStyle)
        assertEquals(IconStyleMode.TINTED, LauncherPrefs(iconStyle = IconStyleMode.TINTED).effectiveIconStyle)
    }
}

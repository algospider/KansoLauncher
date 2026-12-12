package com.algospider.kansolauncher

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderPreview
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.ui.state.LauncherOverlay
import com.algospider.kansolauncher.ui.state.UiEffect
import com.algospider.kansolauncher.ui.theme.AdaptiveGlassPalette
import com.algospider.kansolauncher.ui.theme.GlassTokens
import com.algospider.kansolauncher.ui.theme.MotionTokens
import com.algospider.kansolauncher.ui.theme.liquidGlass
import com.algospider.kansolauncher.ui.theme.specularBorderBrush
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinderStoreTest {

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
        val prefs = FakeAppPrefsGateway(initialPrefs = LauncherPrefs(pinnedKeys = emptyList()), seeded = true)
        val catalog = FakeAppCatalogGateway(initialApps = emptyList(), initialLoaded = true)

        withAppStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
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
        val overPinnedPrefs = FakeAppPrefsGateway(
            initialPrefs = LauncherPrefs(pinnedKeys = apps.take(10).map { it.key }),
            seeded = true
        )
        val populatedCatalog = FakeAppCatalogGateway(initialApps = apps, initialLoaded = true)
        withAppStore(prefsGateway = overPinnedPrefs, catalogGateway = populatedCatalog) { store, _ ->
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
        val prefs = FakeAppPrefsGateway(
            initialPrefs = LauncherPrefs(sortMode = AppSortMode.ALPHA),
            seeded = true
        )
        val catalog = FakeAppCatalogGateway(initialApps = apps, initialLoaded = true)

        withAppStore(prefsGateway = prefs, catalogGateway = catalog) { store, _ ->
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
        val fileGateway = FakeAppFileGateway().apply {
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

        withAppStore(fileGateway = fileGateway) { store, effects ->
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

            // Quick Look preview on text & capped folder badge formatting
            val notes = store.uiState.value.finderFiles.first { it.name == "Notes.txt" }
            assertTrue(FinderEngine.supportsQuickLook(notes))
            store.onFileItemClick(notes)
            val quickOverlay = store.uiState.value.overlay as? LauncherOverlay.FileQuickLook
            assertNotNull(quickOverlay)
            assertFalse(quickOverlay!!.isLoading)
            assertEquals("hello kanso", (quickOverlay.preview as? FinderPreview.Text)?.content)
            store.onDismissOverlay()
            assertEquals(LauncherOverlay.Finder, store.uiState.value.overlay)
            assertEquals("100+ items", FinderEngine.formatFolderCount(101))
        }
    }

}

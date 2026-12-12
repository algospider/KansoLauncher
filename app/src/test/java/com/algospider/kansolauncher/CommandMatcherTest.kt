package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.CommandMatcher
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SystemSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandMatcherTest {

    @Test
    fun airbridge_capability_gates_sync_and_files_commands() {
        val withoutAirBridge = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(airBridgeInstalled = false)
        )
        assertFalse(withoutAirBridge.any { it.id == QuickCommandId.AIRBRIDGE_SYNC })
        assertFalse(withoutAirBridge.any { it.id == QuickCommandId.AIRBRIDGE_FILES })
        assertTrue(CommandMatcher.matchCommands(">sync", SystemSnapshot(airBridgeInstalled = false)).isEmpty())
        assertTrue(CommandMatcher.matchCommands(">files", SystemSnapshot(airBridgeInstalled = false)).isEmpty())
        assertEquals(
            listOf(QuickCommandId.FINDER),
            CommandMatcher.matchCommands(">finder", SystemSnapshot(airBridgeInstalled = false)).map { it.id }
        )

        val withLiveAirBridge = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(airBridgeInstalled = true, airBridgeStatus = AirBridgeStatus.LIVE)
        )
        val syncLive = withLiveAirBridge.first { it.id == QuickCommandId.AIRBRIDGE_SYNC }
        assertTrue(withLiveAirBridge.any { it.id == QuickCommandId.AIRBRIDGE_FILES })
        assertTrue(syncLive.subtitle.contains("localhost:8787"))

        val withPermRequired = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(airBridgeInstalled = true, airBridgeStatus = AirBridgeStatus.PERMISSION_REQUIRED)
        )
        val syncPerm = withPermRequired.first { it.id == QuickCommandId.AIRBRIDGE_SYNC }
        assertTrue(syncPerm.subtitle.contains("permission", ignoreCase = true))
    }

    @Test
    fun torch_capability_gates_flashlight_command() {
        val noTorch = CommandMatcher.buildAvailableCommands(SystemSnapshot(torchAvailable = false))
        assertFalse(noTorch.any { it.id == QuickCommandId.TORCH_TOGGLE })
        assertTrue(CommandMatcher.matchCommands(">torch", SystemSnapshot(torchAvailable = false)).isEmpty())

        val torchOff = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(torchAvailable = true, isTorchOn = false)
        )
        val offSpec = torchOff.first { it.id == QuickCommandId.TORCH_TOGGLE }
        assertTrue(offSpec.subtitle.contains("on", ignoreCase = true))

        val torchOn = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(torchAvailable = true, isTorchOn = true)
        )
        val onSpec = torchOn.first { it.id == QuickCommandId.TORCH_TOGGLE }
        assertTrue(onSpec.subtitle.contains("ON"))
    }

    @Test
    fun default_home_state_gates_default_home_command() {
        val alreadyDefault = CommandMatcher.buildAvailableCommands(SystemSnapshot(isDefaultHome = true))
        assertFalse(alreadyDefault.any { it.id == QuickCommandId.DEFAULT_HOME })
        assertTrue(CommandMatcher.matchCommands(">default", SystemSnapshot(isDefaultHome = true)).isEmpty())

        val notDefault = CommandMatcher.buildAvailableCommands(SystemSnapshot(isDefaultHome = false))
        assertTrue(notDefault.any { it.id == QuickCommandId.DEFAULT_HOME })
        assertEquals(
            listOf(QuickCommandId.DEFAULT_HOME),
            CommandMatcher.matchCommands(">default", SystemSnapshot(isDefaultHome = false)).map { it.id }
        )
    }

    @Test
    fun storage_command_surfaces_real_gb_summary_without_hardcoded_device_models() {
        val populatedSnapshot = SystemSnapshot(
            storageFreeBytes = 142_000_000_000L,
            storageTotalBytes = 256_000_000_000L
        )
        val storageCmd = CommandMatcher.buildAvailableCommands(populatedSnapshot)
            .first { it.id == QuickCommandId.STORAGE }
        assertEquals("142 GB free of 256 GB", storageCmd.subtitle)
        assertFalse(storageCmd.subtitle.contains("Galaxy", ignoreCase = true))
        assertFalse(storageCmd.subtitle.contains("S25", ignoreCase = true))
        assertFalse(storageCmd.subtitle.contains("Pixel", ignoreCase = true))

        val fractionalFree = SystemSnapshot(
            storageFreeBytes = 5_500_000_000L,
            storageTotalBytes = 64_000_000_000L
        )
        val fractionalCmd = CommandMatcher.buildAvailableCommands(fractionalFree)
            .first { it.id == QuickCommandId.STORAGE }
        assertEquals("5.5 GB free of 64 GB", fractionalCmd.subtitle)

        val unknownStorage = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(storageFreeBytes = 0L, storageTotalBytes = 0L)
        ).first { it.id == QuickCommandId.STORAGE }
        assertEquals("Inspect device storage usage", unknownStorage.subtitle)
    }

    @Test
    fun command_mode_matching_and_non_command_queries() {
        val snapshot = SystemSnapshot(
            torchAvailable = true,
            airBridgeInstalled = true,
            isDefaultHome = false
        )

        assertEquals(
            CommandMatcher.buildAvailableCommands(snapshot).map { it.id },
            CommandMatcher.matchCommands(">", snapshot).map { it.id }
        )
        assertEquals(
            listOf(QuickCommandId.TIMER),
            CommandMatcher.matchCommands(">timer", snapshot).map { it.id }
        )
        assertEquals(
            listOf(QuickCommandId.TORCH_TOGGLE),
            CommandMatcher.matchCommands(">torch", snapshot).map { it.id }
        )
        val kansoMatches = CommandMatcher.matchCommands("  >KANSO  ", snapshot).map { it.id }
        assertEquals(QuickCommandId.KANSO_SETTINGS, kansoMatches.first())
        assertEquals(
            listOf(QuickCommandId.KANSO_SETTINGS),
            CommandMatcher.matchCommands("  >KANSO  ", snapshot.copy(isDefaultHome = true)).map { it.id }
        )

        assertTrue(CommandMatcher.matchCommands("", snapshot).isEmpty())
        assertTrue(CommandMatcher.matchCommands("   ", snapshot).isEmpty())
        assertTrue(CommandMatcher.matchCommands("k", snapshot).isEmpty())
        assertTrue(CommandMatcher.matchCommands("t", snapshot).isEmpty())
        assertTrue(CommandMatcher.matchCommands("whatsapp", snapshot).isEmpty())
        assertTrue(CommandMatcher.matchCommands("camera", snapshot).isEmpty())
        assertTrue(CommandMatcher.matchCommands("240 * 1.18", snapshot).isEmpty())
    }

    @Test
    fun accessibility_gates_lock_screen_and_system_utilities_available() {
        val withoutAccessibility = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(accessibilityShadeEnabled = false)
        )
        assertFalse(withoutAccessibility.any { it.id == QuickCommandId.LOCK_SCREEN })
        assertTrue(CommandMatcher.matchCommands(">lock", SystemSnapshot(accessibilityShadeEnabled = false)).isEmpty())

        val withAccessibility = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(accessibilityShadeEnabled = true)
        )
        assertTrue(withAccessibility.any { it.id == QuickCommandId.LOCK_SCREEN })
        assertEquals(
            listOf(QuickCommandId.LOCK_SCREEN),
            CommandMatcher.matchCommands(">lock", SystemSnapshot(accessibilityShadeEnabled = true)).map { it.id }
        )

        assertTrue(withAccessibility.any { it.id == QuickCommandId.WALLPAPER })
        assertTrue(withAccessibility.any { it.id == QuickCommandId.BATTERY })
        assertEquals(
            listOf(QuickCommandId.WALLPAPER),
            CommandMatcher.matchCommands(">wallpaper", withAccessibility.let { SystemSnapshot() }).map { it.id }
        )
        assertEquals(
            listOf(QuickCommandId.BATTERY),
            CommandMatcher.matchCommands(">battery", SystemSnapshot()).map { it.id }
        )
    }
}

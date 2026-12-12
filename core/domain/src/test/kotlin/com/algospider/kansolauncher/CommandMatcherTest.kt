package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.AirBridgeStatus
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.CommandMatcher
import com.algospider.kansolauncher.domain.MediaSessionSummary
import com.algospider.kansolauncher.domain.NotificationSummary
import com.algospider.kansolauncher.domain.ProfileType
import com.algospider.kansolauncher.domain.QuickCommandId
import com.algospider.kansolauncher.domain.SystemSnapshot
import com.algospider.kansolauncher.domain.notificationSummaryFor
import com.algospider.kansolauncher.domain.notificationSummaryKey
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
    fun system_utilities_and_dock_commands_match_cleanly() {
        val utilities = CommandMatcher.buildAvailableCommands(SystemSnapshot())
        assertTrue(utilities.any { it.id == QuickCommandId.WALLPAPER })
        assertTrue(utilities.any { it.id == QuickCommandId.BATTERY })
        assertEquals(
            listOf(QuickCommandId.WALLPAPER),
            CommandMatcher.matchCommands(">wallpaper", SystemSnapshot()).map { it.id }
        )
        assertEquals(
            listOf(QuickCommandId.BATTERY),
            CommandMatcher.matchCommands(">battery", SystemSnapshot()).map { it.id }
        )
        assertTrue(CommandMatcher.matchCommands(">dock", SystemSnapshot()).any { it.id == QuickCommandId.DOCK_MANAGER })
        assertTrue(CommandMatcher.matchCommands(">update", SystemSnapshot()).any { it.id == QuickCommandId.CHECK_UPDATES })
    }

    @Test
    fun private_space_command_reflects_availability_and_lock_state() {
        val noPrivate = CommandMatcher.buildAvailableCommands(SystemSnapshot(hasPrivateSpace = false))
        assertFalse(noPrivate.any { it.id == QuickCommandId.PRIVATE_SPACE_TOGGLE })

        val locked = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(hasPrivateSpace = true, isPrivateSpaceLocked = true)
        ).first { it.id == QuickCommandId.PRIVATE_SPACE_TOGGLE }
        assertTrue(locked.title.contains("Unlock"))

        val unlocked = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(hasPrivateSpace = true, isPrivateSpaceLocked = false)
        ).first { it.id == QuickCommandId.PRIVATE_SPACE_TOGGLE }
        assertTrue(unlocked.title.contains("Lock"))
        assertTrue(CommandMatcher.matchCommands(">private", SystemSnapshot(hasPrivateSpace = true)).isNotEmpty())
    }

    @Test
    fun notification_badges_command_tracks_access_and_active_counts() {
        val disabled = CommandMatcher.buildAvailableCommands(SystemSnapshot(notificationAccessGranted = false))
            .first { it.id == QuickCommandId.NOTIFICATION_ACCESS }
        assertTrue(disabled.subtitle.contains("Enable Notification Access"))

        val withAlerts = CommandMatcher.buildAvailableCommands(
            SystemSnapshot(
                notificationAccessGranted = true,
                activeNotifications = mapOf(
                    "com.msg" to com.algospider.kansolauncher.domain.NotificationSummary(
                        packageName = "com.msg",
                        count = 3,
                        latestTitle = "Alex",
                        latestText = "Hey",
                        postTimeMs = 1L
                    )
                )
            )
        ).first { it.id == QuickCommandId.NOTIFICATION_ACCESS }
        assertTrue(withAlerts.subtitle.contains("3 active across 1 apps"))
        assertTrue(CommandMatcher.matchCommands(">notif", SystemSnapshot()).any { it.id == QuickCommandId.NOTIFICATION_ACCESS })
    }

    @Test
    fun media_commands_appear_only_when_session_active_and_notifications_are_profile_scoped() {
        val noMedia = CommandMatcher.buildAvailableCommands(SystemSnapshot(activeMedia = null))
        assertFalse(noMedia.any { it.id == QuickCommandId.MEDIA_PLAY_PAUSE })
        assertFalse(noMedia.any { it.id == QuickCommandId.MEDIA_NEXT })

        val withMedia = SystemSnapshot(
            activeMedia = MediaSessionSummary(
                packageName = "com.music",
                appLabel = "Metrolist",
                title = "Night Drive",
                artist = "Kavinsky",
                isPlaying = true
            )
        )
        val cmds = CommandMatcher.matchCommands(">play", withMedia)
        assertTrue(cmds.any { it.id == QuickCommandId.MEDIA_PLAY_PAUSE && it.title.contains("Pause · Night Drive") })
        assertTrue(CommandMatcher.matchCommands(">next", withMedia).any { it.id == QuickCommandId.MEDIA_NEXT })

        val personalApp = AppEntry("WhatsApp", "com.whatsapp", ".Home", 'W', profileId = 0, profileType = ProfileType.PERSONAL)
        val workApp = AppEntry("WhatsApp", "com.whatsapp", ".Home", 'W', profileId = 10, profileType = ProfileType.WORK)
        val map = mapOf(
            notificationSummaryKey(0, "com.whatsapp") to NotificationSummary("com.whatsapp", 2, "Alex", "Hi", 10L, profileId = 0),
            notificationSummaryKey(10, "com.whatsapp") to NotificationSummary("com.whatsapp", 5, "Boss", "Report", 20L, profileId = 10)
        )
        assertEquals(2, notificationSummaryFor(personalApp, map)?.count)
        assertEquals(5, notificationSummaryFor(workApp, map)?.count)
    }

    @Test
    fun guide_command_matches_help_and_manual_keywords() {
        val available = CommandMatcher.buildAvailableCommands(SystemSnapshot())
        assertTrue(available.any { it.id == QuickCommandId.KANSO_GUIDE })
        assertTrue(CommandMatcher.matchCommands(">guide", SystemSnapshot()).any { it.id == QuickCommandId.KANSO_GUIDE })
        assertTrue(CommandMatcher.matchCommands(">help", SystemSnapshot()).any { it.id == QuickCommandId.KANSO_GUIDE })
        assertTrue(CommandMatcher.matchCommands(">stuck", SystemSnapshot()).any { it.id == QuickCommandId.KANSO_GUIDE })
    }
}

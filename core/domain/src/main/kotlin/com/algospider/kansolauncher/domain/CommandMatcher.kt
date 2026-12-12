package com.algospider.kansolauncher.domain

import java.util.Locale

object CommandMatcher {

    fun buildAvailableCommands(snapshot: SystemSnapshot): List<CommandSpec> {
        val list = ArrayList<CommandSpec>(16)
        list.add(
            CommandSpec(
                id = QuickCommandId.KANSO_SETTINGS,
                title = "> Kanso Settings",
                subtitle = "Glass transparency, Dock curve/height & system bridges",
                keywords = listOf("kanso", "settings", "launcher", "theme", "blur", "hidden", "pins")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.KANSO_GUIDE,
                title = "> User Guide & Help",
                subtitle = "Gestures, shortcuts, troubleshooting & quick fixes",
                keywords = listOf("guide", "help", "manual", "tips", "tutorial", "stuck", "faq", "docs")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.DOCK_MANAGER,
                title = "> Manage Dock Apps",
                subtitle = "Reorder pinned icons & rank apps by usage",
                keywords = listOf("dock", "pin", "order", "apps", "usage", "favorites")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.CHECK_UPDATES,
                title = "> Check for Updates",
                subtitle = "Fetch latest release APK from GitHub",
                keywords = listOf("update", "version", "github", "upgrade", "release")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.FINDER,
                title = "> Finder",
                subtitle = "Browse device folders, Downloads & documents",
                keywords = listOf("finder", "folders", "downloads", "explorer", "directory")
            )
        )
        if (!snapshot.isDefaultHome) {
            list.add(
                CommandSpec(
                    id = QuickCommandId.DEFAULT_HOME,
                    title = "> Set Default Home",
                    subtitle = "Make Kanso your default home launcher",
                    keywords = listOf("default", "home", "launcher", "role")
                )
            )
        }
        if (snapshot.torchAvailable) {
            list.add(
                CommandSpec(
                    id = QuickCommandId.TORCH_TOGGLE,
                    title = "> Flashlight",
                    subtitle = if (snapshot.isTorchOn) "Currently ON — tap to turn off" else "Turn flashlight on",
                    keywords = listOf("torch", "flashlight", "flash", "light")
                )
            )
        }
        if (snapshot.hasPrivateSpace) {
            val locked = snapshot.isPrivateSpaceLocked
            list.add(
                CommandSpec(
                    id = QuickCommandId.PRIVATE_SPACE_TOGGLE,
                    title = if (locked) "> Unlock Private Space" else "> Lock Private Space",
                    subtitle = if (locked) {
                        "Authenticate to reveal hidden Private apps"
                    } else {
                        "Hide Private Space apps & require auth"
                    },
                    keywords = listOf("private", "space", "lock", "unlock", "vault", "hide")
                )
            )
        }
        list.add(
            CommandSpec(
                id = QuickCommandId.TIMER,
                title = "> Set Timer",
                subtitle = "Start a countdown timer in Clock",
                keywords = listOf("timer", "countdown", "clock")
            )
        )
        if (snapshot.airBridgeInstalled) {
            val airBridgeSub = when (snapshot.airBridgeStatus) {
                AirBridgeStatus.LIVE -> "Connected on localhost:8787"
                AirBridgeStatus.PERMISSION_REQUIRED -> "Local network permission needed"
                AirBridgeStatus.OFF -> "Open wireless Mac sync & Files bridge"
                AirBridgeStatus.UNAVAILABLE -> "Open wireless Mac sync & Files bridge"
            }
            list.add(
                CommandSpec(
                    id = QuickCommandId.AIRBRIDGE_SYNC,
                    title = "> AirBridge Sync",
                    subtitle = airBridgeSub,
                    keywords = listOf("sync", "airbridge", "mac")
                )
            )
            list.add(
                CommandSpec(
                    id = QuickCommandId.AIRBRIDGE_FILES,
                    title = "> Mac Files Drive",
                    subtitle = "Browse Mac storage via Android Files",
                    keywords = listOf("files", "mac", "drive", "browse", "airbridge")
                )
            )
        }
        list.add(
            CommandSpec(
                id = QuickCommandId.WIFI,
                title = "> Wi-Fi & Internet",
                subtitle = "Network, Wi-Fi & hotspot panel",
                keywords = listOf("wifi", "network", "internet", "hotspot")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.BLUETOOTH,
                title = "> Bluetooth Settings",
                subtitle = "Pair or switch audio devices",
                keywords = listOf("bluetooth", "bt", "earbuds", "audio")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.VOLUME_PANEL,
                title = "> Volume & Sound",
                subtitle = "Media, call & ringtone sliders",
                keywords = listOf("volume", "sound", "audio", "mute")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.DISPLAY,
                title = "> Display & Brightness",
                subtitle = "Screen, dark mode & font size",
                keywords = listOf("display", "brightness", "font", "screen")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.WALLPAPER,
                title = "> Wallpaper & Style",
                subtitle = "Choose live or static wallpaper",
                keywords = listOf("wallpaper", "background", "style", "theme")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.BATTERY,
                title = "> Battery & Power",
                subtitle = "${snapshot.batteryPct}%${if (snapshot.isCharging) " · Charging" else ""} — usage & battery saver",
                keywords = listOf("battery", "power", "charge", "saver")
            )
        )
        val storageSubtitle = if (snapshot.storageTotalBytes > 0L) {
            "${formatGigabytes(snapshot.storageFreeBytes)} free of ${formatGigabytes(snapshot.storageTotalBytes)}"
        } else {
            "Inspect device storage usage"
        }
        list.add(
            CommandSpec(
                id = QuickCommandId.STORAGE,
                title = "> Storage Manager",
                subtitle = storageSubtitle,
                keywords = listOf("storage", "space", "clean", "disk")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.ALARMS,
                title = "> Alarms & Clock",
                subtitle = "View alarms and world clock",
                keywords = listOf("alarms", "alarm", "clock", "wake")
            )
        )
        val media = snapshot.activeMedia
        if (media != null) {
            val actionTitle = if (media.isPlaying) "> Pause · ${media.title}" else "> Play · ${media.title}"
            val mediaSub = listOf(media.artist, media.appLabel).filter { it.isNotBlank() }.joinToString(" · ")
                .ifEmpty { "Active media playback" }
            list.add(
                CommandSpec(
                    id = QuickCommandId.MEDIA_PLAY_PAUSE,
                    title = actionTitle,
                    subtitle = mediaSub,
                    keywords = listOf("media", "music", "play", "pause", "playing", "track", media.appLabel.lowercase(Locale.US))
                )
            )
            list.add(
                CommandSpec(
                    id = QuickCommandId.MEDIA_NEXT,
                    title = "> Next Track",
                    subtitle = "Skip ahead in ${media.appLabel.ifBlank { "player" }}",
                    keywords = listOf("next", "skip", "track", "music", "media")
                )
            )
        }
        val totalNotifications = snapshot.activeNotifications.values.sumOf { it.count }
        val notifSubtitle = when {
            !snapshot.notificationAccessGranted -> "Enable Notification Access for live icon badges & previews"
            totalNotifications > 0 -> "$totalNotifications active across ${snapshot.activeNotifications.size} apps · Manage access"
            else -> "Live badges enabled · Manage Notification Access"
        }
        list.add(
            CommandSpec(
                id = QuickCommandId.NOTIFICATION_ACCESS,
                title = "> Notification Badges",
                subtitle = notifSubtitle,
                keywords = listOf("notification", "notifications", "badges", "unread", "alerts")
            )
        )
        list.add(
            CommandSpec(
                id = QuickCommandId.SYSTEM_SETTINGS,
                title = "> System Settings",
                subtitle = "Open Android Settings",
                keywords = listOf("settings", "system", "android")
            )
        )
        return list
    }

    fun matchCommands(rawQuery: String, snapshot: SystemSnapshot): List<CommandSpec> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()

        val available = buildAvailableCommands(snapshot)
        val isCommandMode = trimmed.startsWith(">")
        val q = trimmed.removePrefix(">").trim().lowercase(Locale.US)

        if (isCommandMode && q.isEmpty()) return available
        if (!isCommandMode && q.length < 2) return emptyList()

        return available.filter { cmd ->
            if (isCommandMode) {
                matchesWordPrefix(cmd.title, q) ||
                    matchesWordPrefix(cmd.subtitle, q) ||
                    cmd.keywords.any { it.startsWith(q) }
            } else {
                matchesWordPrefix(cmd.title, q) ||
                    cmd.keywords.any { it.startsWith(q) }
            }
        }
    }

    private val tokenSplitRegex = Regex("""[\s>&\-·,/]+""")

    private fun matchesWordPrefix(text: String, q: String): Boolean =
        text.lowercase(Locale.US)
            .split(tokenSplitRegex)
            .any { it.isNotEmpty() && it.startsWith(q) }

    private fun formatGigabytes(bytes: Long): String {
        val gb = bytes.toDouble() / 1_000_000_000.0
        return if (gb >= 10.0) {
            "%.0f GB".format(Locale.US, gb)
        } else {
            "%.1f GB".format(Locale.US, gb)
        }
    }
}

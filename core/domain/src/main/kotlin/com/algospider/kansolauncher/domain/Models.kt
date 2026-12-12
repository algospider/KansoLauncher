package com.algospider.kansolauncher.domain

data class AppEntry(
    val label: String,
    val packageName: String,
    val activityName: String,
    val sectionChar: Char,
    val profileId: Int = 0,
    val profileType: ProfileType = ProfileType.PERSONAL
) {
    val key: String
        get() = if (profileId == 0) "$packageName/$activityName" else "$profileId:$packageName/$activityName"
}

enum class ProfileType { PERSONAL, WORK, PRIVATE }

data class LaunchBounds(val left: Int, val top: Int, val right: Int, val bottom: Int)

sealed interface LaunchResult {
    data object Launched : LaunchResult
    data class Failed(val reason: String) : LaunchResult
}

sealed interface CommandExecResult {
    data object Executed : CommandExecResult
    data object OpenKansoSettings : CommandExecResult
    data object OpenKansoGuide : CommandExecResult
    data object OpenDockManager : CommandExecResult
    data object CheckForUpdates : CommandExecResult
    data object OpenFinder : CommandExecResult
    data object RequestDefaultHomeRole : CommandExecResult
    data object OpenedNotificationAccess : CommandExecResult
    data class ToggledTorch(val isOn: Boolean) : CommandExecResult
    data class ToggledPrivateSpace(val isLocked: Boolean) : CommandExecResult
    data class Failed(val message: String) : CommandExecResult
}

enum class HapticType { TAP, LONG_PRESS, TICK }

enum class AppSortMode(val id: String, val label: String) {
    SMART("smart", "Smart"),
    ALPHA("alpha", "A-Z"),
    RECENT("recent", "Recent");

    companion object {
        fun fromId(id: String?): AppSortMode = entries.firstOrNull { it.id == id } ?: SMART
    }
}

enum class DockSortMode(val id: String, val label: String) {
    SMART("smart", "Smart"),
    MOST_USED("most_used", "Most Used"),
    PINNED_ALPHA("pinned_alpha", "Pinned + A-Z");

    companion object {
        fun fromId(id: String?): DockSortMode = entries.firstOrNull { it.id == id } ?: SMART
    }
}

enum class GlassThemeMode(val id: String, val label: String) {
    LIQUID("liquid", "Liquid"),
    OBSIDIAN("obsidian", "Obsidian"),
    AMOLED("amoled", "AMOLED");

    companion object {
        fun fromId(id: String?): GlassThemeMode = entries.firstOrNull { it.id == id } ?: LIQUID
    }
}

enum class HomeDoubleTapAction(val id: String, val label: String) {
    SETTINGS("settings", "Settings"),
    SPOTLIGHT("spotlight", "Spotlight"),
    FINDER("finder", "Finder"),
    NONE("none", "Off");

    companion object {
        fun fromId(id: String?): HomeDoubleTapAction = entries.firstOrNull { it.id == id } ?: SETTINGS
    }
}

enum class HomeSwipeDownAction(val id: String, val label: String) {
    SPOTLIGHT("spotlight", "Search"),
    FINDER("finder", "Finder"),
    TORCH("torch", "Flashlight"),
    NONE("none", "Off");

    companion object {
        fun fromId(id: String?): HomeSwipeDownAction = entries.firstOrNull { it.id == id } ?: SPOTLIGHT
    }
}

enum class IconStyleMode(val id: String, val label: String) {
    ORIGINAL("original", "Original"),
    CLEAR("clear", "Clear"),
    TINTED("tinted", "Tinted");

    companion object {
        fun fromId(id: String?): IconStyleMode = entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}

data class NotificationSummary(
    val packageName: String,
    val count: Int,
    val latestTitle: String,
    val latestText: String,
    val postTimeMs: Long,
    val profileId: Int = 0
)

fun notificationSummaryKey(profileId: Int, packageName: String): String = "$profileId:$packageName"

fun notificationSummaryFor(app: AppEntry, map: Map<String, NotificationSummary>): NotificationSummary? =
    map[notificationSummaryKey(app.profileId, app.packageName)]
        ?: if (app.profileId == 0) map[app.packageName] else null

data class MediaSessionSummary(
    val packageName: String,
    val appLabel: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean
)

sealed interface FinderPreview {
    val path: String

    data class Image(
        override val path: String,
        val widthPx: Int,
        val heightPx: Int
    ) : FinderPreview

    data class Text(
        override val path: String,
        val content: String,
        val truncated: Boolean,
        val lineCount: Int
    ) : FinderPreview

    data class Apk(
        override val path: String,
        val appLabel: String,
        val packageName: String,
        val versionName: String,
        val versionCode: Long,
        val minSdk: Int?,
        val targetSdk: Int?
    ) : FinderPreview
}

enum class FileSortMode(val id: String, val label: String) {
    NAME("name", "Name"),
    MODIFIED("modified", "Date"),
    SIZE("size", "Size");

    companion object {
        fun fromId(id: String?): FileSortMode = entries.firstOrNull { it.id == id } ?: NAME
    }
}

enum class FinderViewMode(val id: String, val label: String) {
    LIST("list", "List"),
    GRID("grid", "Grid");

    companion object {
        fun fromId(id: String?): FinderViewMode = entries.firstOrNull { it.id == id } ?: LIST
    }
}

enum class FileKind {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    ARCHIVE,
    APK,
    CODE,
    OTHER
}

data class FileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val childCount: Int? = null,
    val kind: FileKind = if (isDirectory) FileKind.FOLDER else FileKind.OTHER,
    val isHidden: Boolean = name.startsWith(".")
)

data class FinderLocation(
    val id: String,
    val label: String,
    val path: String
)

data class FinderListing(
    val currentPath: String,
    val parentPath: String?,
    val items: List<FileItem>,
    val readable: Boolean = true,
    val errorMessage: String? = null
)

sealed interface FileActionResult {
    data object Opened : FileActionResult
    data class Failed(val reason: String) : FileActionResult
}

sealed interface FileMutationResult {
    data class Success(val message: String) : FileMutationResult
    data class Failed(val reason: String) : FileMutationResult
}

data class DockFolder(
    val id: String,
    val name: String,
    val appKeys: List<String> = emptyList()
)

sealed interface DockItem {
    val key: String
    val label: String

    data class App(val app: AppEntry) : DockItem {
        override val key: String get() = app.key
        override val label: String get() = app.label
    }

    data class Folder(
        val folder: DockFolder,
        val apps: List<AppEntry>
    ) : DockItem {
        override val key: String get() = "folder:${folder.id}"
        override val label: String get() = folder.name
    }
}

data class AppUsage(
    val count: Int = 0,
    val lastLaunchMs: Long = 0L,
    val osForegroundMs: Long = 0L,
    val osLastUsedMs: Long = 0L
) {
    val effectiveLastUsedMs: Long
        get() = maxOf(lastLaunchMs, osLastUsedMs)
}

data class AppShortcutSummary(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String?,
    val profileId: Int = 0
)

data class PinnedShortcut(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val profileId: Int = 0
) {
    val key: String get() = "$profileId:$packageName#$id"

    fun toSummary(): AppShortcutSummary = AppShortcutSummary(
        id = id,
        packageName = packageName,
        shortLabel = shortLabel,
        longLabel = null,
        profileId = profileId
    )
}

data class IconPackInfo(
    val packageName: String,
    val label: String
)

data class LauncherPrefs(
    val pinnedKeys: List<String> = emptyList(),
    val hiddenKeys: Set<String> = emptySet(),
    val glassTheme: GlassThemeMode = GlassThemeMode.LIQUID,
    val amoledPureBlack: Boolean = false,
    val glassBlurEnabled: Boolean = true,
    val scrimStrength: Float = 0.62f,
    val glassTransparency: Float = 0.65f,
    val iconPackPackage: String? = null,
    val monochromeIcons: Boolean = false,
    val iconStyle: IconStyleMode = IconStyleMode.ORIGINAL,
    val showNotificationBadges: Boolean = true,
    val pinnedShortcuts: List<PinnedShortcut> = emptyList(),
    val dockCurveStrength: Float = 0.65f,
    val dockCenterZoom: Float = 1.42f,
    val dockIconScale: Float = 1.0f,
    val dockVerticalPosition: Float = 0.04f,
    val showDockFinder: Boolean = true,
    val showDockSpotlight: Boolean = true,
    val showDockCenterLabel: Boolean = true,
    val showHomeDatePill: Boolean = true,
    val showHomeMediaPill: Boolean = true,
    val homeDoubleTapAction: HomeDoubleTapAction = HomeDoubleTapAction.SETTINGS,
    val homeSwipeDownAction: HomeSwipeDownAction = HomeSwipeDownAction.SPOTLIGHT,
    val dockSortMode: DockSortMode = DockSortMode.SMART,
    val dockSmartFriction: Boolean = true,
    val dockFolders: List<DockFolder> = emptyList(),
    val animationSpeed: Float = 0.65f,
    val hapticsEnabled: Boolean = true,
    val hasCompletedSetup: Boolean = false,
    val autoLaunchSingleMatch: Boolean = false,
    val autoOpenKeyboard: Boolean = true,
    val showAirBridgePill: Boolean = true,
    val dismissedDefaultHomeHint: Boolean = false,
    val sortMode: AppSortMode = AppSortMode.SMART,
    val finderSortMode: FileSortMode = FileSortMode.NAME,
    val finderViewMode: FinderViewMode = FinderViewMode.LIST,
    val finderShowHidden: Boolean = false
) {
    val effectiveIconStyle: IconStyleMode
        get() = when {
            iconStyle != IconStyleMode.ORIGINAL -> iconStyle
            monochromeIcons -> IconStyleMode.CLEAR
            else -> IconStyleMode.ORIGINAL
        }
}

enum class SettingsSection(val title: String) {
    HUB("Kanso Settings"),
    APPEARANCE("Glass & Icons"),
    DOCK("Curved Dock & Folders"),
    SEARCH_FINDER("Spotlight & Finder"),
    GESTURES("Gestures & Motion"),
    PERMISSIONS("Permissions & Hidden"),
    GUIDE("Kanso Guide"),
    UPDATES("Updates & About")
}

enum class QuickCommandId {
    KANSO_SETTINGS,
    KANSO_GUIDE,
    DOCK_MANAGER,
    CHECK_UPDATES,
    FINDER,
    DEFAULT_HOME,
    TORCH_TOGGLE,
    PRIVATE_SPACE_TOGGLE,
    NOTIFICATION_ACCESS,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    TIMER,
    WIFI,
    BLUETOOTH,
    VOLUME_PANEL,
    DISPLAY,
    WALLPAPER,
    BATTERY,
    STORAGE,
    ALARMS,
    SYSTEM_SETTINGS,
    AIRBRIDGE_SYNC,
    AIRBRIDGE_FILES
}

data class CommandSpec(
    val id: QuickCommandId,
    val title: String,
    val subtitle: String,
    val keywords: List<String>
)

data class SpotlightEvalResult(
    val displayValue: String,
    val expressionLabel: String,
    val copyValue: String,
    val swatchArgb: Long? = null
)

enum class NetworkKind { WIFI, CELLULAR, ETHERNET, OFFLINE, UNKNOWN }

enum class AirBridgeStatus { UNAVAILABLE, OFF, LIVE, PERMISSION_REQUIRED }

data class SystemSnapshot(
    val nowMs: Long = 0L,
    val batteryPct: Int = 0,
    val isCharging: Boolean = false,
    val networkKind: NetworkKind = NetworkKind.UNKNOWN,
    val storageFreeBytes: Long = 0L,
    val storageTotalBytes: Long = 0L,
    val torchAvailable: Boolean = false,
    val isTorchOn: Boolean = false,
    val airBridgeInstalled: Boolean = false,
    val airBridgeStatus: AirBridgeStatus = AirBridgeStatus.UNAVAILABLE,
    val isDefaultHome: Boolean = false,
    val hasPrivateSpace: Boolean = false,
    val isPrivateSpaceLocked: Boolean = false,
    val crossWindowBlurEnabled: Boolean = false,
    val wallpaperSupportsDarkText: Boolean = false,
    val wallpaperPrimaryArgb: Int? = null,
    val wallpaperSecondaryArgb: Int? = null,
    val hasAllFilesAccess: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val notificationAccessGranted: Boolean = false,
    val activeNotifications: Map<String, NotificationSummary> = emptyMap(),
    val activeMedia: MediaSessionSummary? = null
)

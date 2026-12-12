package com.algospider.kansolauncher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppSortMode
import com.algospider.kansolauncher.domain.AppUsage
import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.DockSortMode
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderViewMode
import com.algospider.kansolauncher.domain.GlassThemeMode
import com.algospider.kansolauncher.domain.HomeDoubleTapAction
import com.algospider.kansolauncher.domain.HomeSwipeDownAction
import com.algospider.kansolauncher.domain.IconStyleMode
import com.algospider.kansolauncher.domain.LauncherPrefs
import com.algospider.kansolauncher.domain.NoOpUsageStatsGateway
import com.algospider.kansolauncher.domain.PinnedShortcut
import com.algospider.kansolauncher.domain.PrefsGateway
import com.algospider.kansolauncher.domain.UsageStatsGateway
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PrefsRepository(
    context: Context,
    private val usageStatsGateway: UsageStatsGateway = NoOpUsageStatsGateway,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : PrefsGateway {

    private val appContext: Context = context.applicationContext ?: context
    private val mutex = Mutex()

    private val prefsSp: SharedPreferences by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val usageSp: SharedPreferences by lazy {
        appContext.getSharedPreferences(USAGE_PREFS, Context.MODE_PRIVATE)
    }

    private var loaded = false

    private val _prefs = MutableStateFlow(LauncherPrefs())
    override val prefs: StateFlow<LauncherPrefs> = _prefs.asStateFlow()

    private val _usage = MutableStateFlow<Map<String, AppUsage>>(emptyMap())
    override val usage: StateFlow<Map<String, AppUsage>> = _usage.asStateFlow()

    private val _isPrefsLoaded = MutableStateFlow(false)
    override val isPrefsLoaded: StateFlow<Boolean> = _isPrefsLoaded.asStateFlow()

    init {
        scope.launch {
            ensureLoaded()
        }
    }

    private suspend fun ensureLoaded() {
        if (loaded) return
        withContext(ioDispatcher) {
            mutex.withLock {
                ensureLoadedLocked()
            }
        }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return

        val pinnedRaw = prefsSp.getString(KEY_PINNED, "").orEmpty()
        val pinned = pinnedRaw
            .split('\n')
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        val hidden = (prefsSp.getStringSet(KEY_HIDDEN, emptySet()) ?: emptySet())
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()

        val amoled = prefsSp.getBoolean(KEY_AMOLED, false)
        val savedThemeRaw = prefsSp.getString(KEY_GLASS_THEME, null)
        val resolvedTheme = if (savedThemeRaw != null) {
            GlassThemeMode.fromId(savedThemeRaw)
        } else if (amoled) {
            GlassThemeMode.AMOLED
        } else {
            GlassThemeMode.LIQUID
        }

        val dockVerticalPos = if (prefsSp.contains(KEY_DOCK_VERTICAL_POS)) {
            sanitizeUnitFloat(prefsSp.getFloat(KEY_DOCK_VERTICAL_POS, 0.04f), 0.04f, 0f, 1f)
        } else if (prefsSp.contains(KEY_DOCK_BOTTOM_MARGIN)) {
            val legacyDp = sanitizeUnitFloat(prefsSp.getFloat(KEY_DOCK_BOTTOM_MARGIN, 28f), 28f, 0f, 180f)
            (legacyDp / 520f).coerceIn(0f, 1f)
        } else {
            0.04f
        }

        val legacyMonochrome = prefsSp.getBoolean(KEY_MONOCHROME_ICONS, false)
        val rawIconStyle = prefsSp.getString(KEY_ICON_STYLE, null)
        val resolvedIconStyle = if (rawIconStyle != null) {
            IconStyleMode.fromId(rawIconStyle)
        } else if (legacyMonochrome) {
            IconStyleMode.CLEAR
        } else {
            IconStyleMode.ORIGINAL
        }

        _prefs.value = LauncherPrefs(
            pinnedKeys = pinned,
            hiddenKeys = hidden,
            glassTheme = resolvedTheme,
            amoledPureBlack = resolvedTheme == GlassThemeMode.AMOLED,
            glassBlurEnabled = prefsSp.getBoolean(KEY_BLUR, true),
            scrimStrength = sanitizeUnitFloat(prefsSp.getFloat(KEY_SCRIM, 0.62f), 0.62f, 0f, 0.95f),
            glassTransparency = sanitizeUnitFloat(prefsSp.getFloat(KEY_GLASS_TRANSPARENCY, 0.65f), 0.65f, 0f, 1f),
            iconPackPackage = prefsSp.getString(KEY_ICON_PACK_PKG, null)?.trim()?.takeIf { it.isNotEmpty() },
            monochromeIcons = resolvedIconStyle != IconStyleMode.ORIGINAL,
            iconStyle = resolvedIconStyle,
            showNotificationBadges = prefsSp.getBoolean(KEY_SHOW_NOTIFICATION_BADGES, true),
            pinnedShortcuts = decodePinnedShortcuts(prefsSp.getString(KEY_PINNED_SHORTCUTS, null)),
            dockCurveStrength = sanitizeUnitFloat(prefsSp.getFloat(KEY_DOCK_CURVE, 0.65f), 0.65f, -1f, 1f),
            dockCenterZoom = sanitizeUnitFloat(prefsSp.getFloat(KEY_DOCK_CENTER_ZOOM, 1.42f), 1.42f, 1f, 1.65f),
            dockIconScale = sanitizeUnitFloat(prefsSp.getFloat(KEY_DOCK_ICON_SCALE, 1.0f), 1.0f, 0.85f, 1.15f),
            dockVerticalPosition = dockVerticalPos,
            showDockFinder = prefsSp.getBoolean(KEY_SHOW_DOCK_FINDER, true),
            showDockSpotlight = prefsSp.getBoolean(KEY_SHOW_DOCK_SPOTLIGHT, true),
            showDockCenterLabel = prefsSp.getBoolean(KEY_SHOW_DOCK_CENTER_LABEL, true),
            showHomeDatePill = prefsSp.getBoolean(KEY_SHOW_HOME_DATE_PILL, true),
            showHomeMediaPill = prefsSp.getBoolean(KEY_SHOW_HOME_MEDIA_PILL, true),
            homeDoubleTapAction = HomeDoubleTapAction.fromId(
                prefsSp.getString(KEY_HOME_DOUBLE_TAP, HomeDoubleTapAction.SETTINGS.id)
            ),
            homeSwipeDownAction = HomeSwipeDownAction.fromId(
                prefsSp.getString(KEY_HOME_SWIPE_DOWN, HomeSwipeDownAction.SPOTLIGHT.id)
            ),
            dockSortMode = DockSortMode.fromId(prefsSp.getString(KEY_DOCK_SORT_MODE, DockSortMode.SMART.id)),
            dockSmartFriction = prefsSp.getBoolean(KEY_DOCK_SMART_FRICTION, true),
            dockFolders = decodeDockFolders(prefsSp.getString(KEY_DOCK_FOLDERS, null)),
            animationSpeed = sanitizeUnitFloat(prefsSp.getFloat(KEY_ANIMATION_SPEED, 0.65f), 0.65f, 0.35f, 1.50f),
            hapticsEnabled = prefsSp.getBoolean(KEY_HAPTICS, true),
            hasCompletedSetup = prefsSp.getBoolean(KEY_SETUP_DONE, false),
            autoLaunchSingleMatch = prefsSp.getBoolean(KEY_AUTO_LAUNCH, false),
            autoOpenKeyboard = prefsSp.getBoolean(KEY_AUTO_KB, true),
            showAirBridgePill = prefsSp.getBoolean(KEY_AIRBRIDGE, true),
            dismissedDefaultHomeHint = prefsSp.getBoolean(KEY_DISMISSED_DEFAULT_HOME, false),
            sortMode = AppSortMode.fromId(prefsSp.getString(KEY_SORT_MODE, AppSortMode.SMART.id)),
            finderSortMode = FileSortMode.fromId(prefsSp.getString(KEY_FINDER_SORT_MODE, FileSortMode.NAME.id)),
            finderViewMode = FinderViewMode.fromId(prefsSp.getString(KEY_FINDER_VIEW_MODE, FinderViewMode.LIST.id)),
            finderShowHidden = prefsSp.getBoolean(KEY_FINDER_SHOW_HIDDEN, false)
        )

        val usageOut = HashMap<String, AppUsage>()
        for ((k, v) in usageSp.all) {
            val raw = v as? String ?: continue
            val sep = raw.indexOf('|')
            if (sep <= 0 || sep >= raw.lastIndex) continue
            val count = raw.substring(0, sep).toIntOrNull()?.coerceAtLeast(0) ?: continue
            val ts = raw.substring(sep + 1).toLongOrNull()?.coerceAtLeast(0L) ?: continue
            usageOut[k] = AppUsage(count = count, lastLaunchMs = ts)
        }
        _usage.value = usageOut
        loaded = true
        _isPrefsLoaded.value = true
    }

    override suspend fun ensureSeeded(
        availableApps: List<AppEntry>,
        defaultCandidateKeys: List<String>
    ) {
        if (availableApps.isEmpty()) return
        withContext(ioDispatcher) {
            mutex.withLock {
                ensureLoadedLocked()
                if (prefsSp.getBoolean(KEY_SEEDED, false)) return@withLock

                val current = _prefs.value
                val seeded = if (current.pinnedKeys.isNotEmpty()) {
                    current.pinnedKeys
                } else {
                    val availableKeySet = availableApps.asSequence().map { it.key }.toHashSet()
                    val fromCandidates = defaultCandidateKeys
                        .asSequence()
                        .filter { it in availableKeySet }
                        .distinct()
                        .take(MAX_SEED_COUNT)
                        .toList()
                    if (fromCandidates.isNotEmpty()) {
                        fromCandidates
                    } else {
                        availableApps
                            .asSequence()
                            .map { it.key }
                            .distinct()
                            .take(MAX_SEED_COUNT)
                            .toList()
                    }
                }

                prefsSp.edit {
                    putString(KEY_PINNED, seeded.joinToString("\n"))
                    putBoolean(KEY_SEEDED, true)
                }
                if (seeded != current.pinnedKeys) {
                    _prefs.value = current.copy(pinnedKeys = seeded)
                }
            }
        }
    }

    override suspend fun updatePrefs(transform: (LauncherPrefs) -> LauncherPrefs) {
        withContext(ioDispatcher) {
            mutex.withLock {
                ensureLoadedLocked()
                val current = _prefs.value
                val next = transform(current)
                if (next == current) return@withLock

                prefsSp.edit {
                    putString(KEY_PINNED, next.pinnedKeys.joinToString("\n"))
                    putStringSet(KEY_HIDDEN, next.hiddenKeys.toSet())
                    putString(KEY_GLASS_THEME, next.glassTheme.id)
                    putBoolean(KEY_AMOLED, next.amoledPureBlack || next.glassTheme == GlassThemeMode.AMOLED)
                    putBoolean(KEY_BLUR, next.glassBlurEnabled)
                    putFloat(KEY_SCRIM, sanitizeUnitFloat(next.scrimStrength, 0.62f, 0f, 0.95f))
                    putFloat(KEY_GLASS_TRANSPARENCY, sanitizeUnitFloat(next.glassTransparency, 0.65f, 0f, 1f))
                    if (next.iconPackPackage.isNullOrBlank()) remove(KEY_ICON_PACK_PKG) else putString(KEY_ICON_PACK_PKG, next.iconPackPackage)
                    val normalizedStyle = next.effectiveIconStyle
                    putString(KEY_ICON_STYLE, normalizedStyle.id)
                    putBoolean(KEY_MONOCHROME_ICONS, normalizedStyle != IconStyleMode.ORIGINAL)
                    putBoolean(KEY_SHOW_NOTIFICATION_BADGES, next.showNotificationBadges)
                    putString(KEY_PINNED_SHORTCUTS, encodePinnedShortcuts(next.pinnedShortcuts))
                    putFloat(KEY_DOCK_CURVE, sanitizeUnitFloat(next.dockCurveStrength, 0.65f, -1f, 1f))
                    putFloat(KEY_DOCK_CENTER_ZOOM, sanitizeUnitFloat(next.dockCenterZoom, 1.42f, 1f, 1.65f))
                    putFloat(KEY_DOCK_ICON_SCALE, sanitizeUnitFloat(next.dockIconScale, 1.0f, 0.85f, 1.15f))
                    putFloat(KEY_DOCK_VERTICAL_POS, sanitizeUnitFloat(next.dockVerticalPosition, 0.04f, 0f, 1f))
                    putBoolean(KEY_SHOW_DOCK_FINDER, next.showDockFinder)
                    putBoolean(KEY_SHOW_DOCK_SPOTLIGHT, next.showDockSpotlight)
                    putBoolean(KEY_SHOW_DOCK_CENTER_LABEL, next.showDockCenterLabel)
                    putBoolean(KEY_SHOW_HOME_DATE_PILL, next.showHomeDatePill)
                    putBoolean(KEY_SHOW_HOME_MEDIA_PILL, next.showHomeMediaPill)
                    putString(KEY_HOME_DOUBLE_TAP, next.homeDoubleTapAction.id)
                    putString(KEY_HOME_SWIPE_DOWN, next.homeSwipeDownAction.id)
                    putString(KEY_DOCK_SORT_MODE, next.dockSortMode.id)
                    putBoolean(KEY_DOCK_SMART_FRICTION, next.dockSmartFriction)
                    putString(KEY_DOCK_FOLDERS, encodeDockFolders(next.dockFolders))
                    putFloat(KEY_ANIMATION_SPEED, sanitizeUnitFloat(next.animationSpeed, 0.65f, 0.35f, 1.50f))
                    putBoolean(KEY_HAPTICS, next.hapticsEnabled)
                    putBoolean(KEY_SETUP_DONE, next.hasCompletedSetup)
                    putBoolean(KEY_AUTO_LAUNCH, next.autoLaunchSingleMatch)
                    putBoolean(KEY_AUTO_KB, next.autoOpenKeyboard)
                    putBoolean(KEY_AIRBRIDGE, next.showAirBridgePill)
                    putBoolean(KEY_DISMISSED_DEFAULT_HOME, next.dismissedDefaultHomeHint)
                    putString(KEY_SORT_MODE, next.sortMode.id)
                    putString(KEY_FINDER_SORT_MODE, next.finderSortMode.id)
                    putString(KEY_FINDER_VIEW_MODE, next.finderViewMode.id)
                    putBoolean(KEY_FINDER_SHOW_HIDDEN, next.finderShowHidden)
                }
                _prefs.value = next
            }
        }
    }

    override suspend fun recordLaunch(appKey: String, timestampMs: Long) {
        if (appKey.isBlank()) return
        withContext(ioDispatcher) {
            mutex.withLock {
                ensureLoadedLocked()
                val currentMap = _usage.value
                val prevEntry = currentMap[appKey]
                val prevCount = prevEntry?.count
                    ?: usageSp.getString(appKey, null)?.substringBefore('|')?.toIntOrNull()
                    ?: 0
                val nextCount = prevCount + 1
                val safeTs = timestampMs.coerceAtLeast(0L)

                usageSp.edit {
                    putString(appKey, "$nextCount|$safeTs")
                }
                _usage.value = currentMap + (
                    appKey to AppUsage(
                        count = nextCount,
                        lastLaunchMs = safeTs,
                        osForegroundMs = prevEntry?.osForegroundMs ?: 0L,
                        osLastUsedMs = prevEntry?.osLastUsedMs ?: 0L
                    )
                )
            }
        }
    }

    override suspend fun refreshSystemUsage() {
        withContext(ioDispatcher) {
            val granted = usageStatsGateway.hasUsageAccess()
            val freshPkgStats = if (granted) {
                usageStatsGateway.queryRecentPackageUsage(USAGE_WINDOW_MS)
            } else {
                emptyMap()
            }
            mutex.withLock {
                ensureLoadedLocked()
                val next = _usage.value.toMutableMap()
                var changed = next.keys.removeAll { it.startsWith("pkg:") }
                if (freshPkgStats.isNotEmpty()) {
                    next.putAll(freshPkgStats)
                    changed = true
                }
                if (changed) {
                    _usage.value = next
                }
            }
        }
    }

    private fun sanitizeUnitFloat(value: Float, default: Float, min: Float, max: Float): Float =
        if (value.isNaN()) default else value.coerceIn(min, max)

    private fun decodeDockFolders(raw: String?): List<DockFolder> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<DockFolder>(arr.length())
            val seenIds = HashSet<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim().take(24)
                if (id.isEmpty() || name.isEmpty() || !seenIds.add(id)) continue
                val appsArr = obj.optJSONArray("apps")
                val appKeys = if (appsArr != null) {
                    (0 until appsArr.length())
                        .asSequence()
                        .mapNotNull { appsArr.optString(it)?.trim()?.takeIf { k -> k.isNotEmpty() } }
                        .distinct()
                        .toList()
                } else {
                    emptyList()
                }
                out.add(DockFolder(id = id, name = name, appKeys = appKeys))
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodeDockFolders(folders: List<DockFolder>): String {
        val arr = JSONArray()
        for (folder in folders) {
            val id = folder.id.trim()
            val name = folder.name.trim().take(24)
            if (id.isEmpty() || name.isEmpty()) continue
            val appsArr = JSONArray()
            folder.appKeys.asSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .forEach { appsArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("id", id)
                    put("name", name)
                    put("apps", appsArr)
                }
            )
        }
        return arr.toString()
    }

    private fun decodePinnedShortcuts(raw: String?): List<PinnedShortcut> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<PinnedShortcut>(arr.length())
            val seen = HashSet<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val pkg = obj.optString("pkg").trim()
                val label = obj.optString("label").trim()
                val profile = obj.optInt("profile", 0)
                if (id.isEmpty() || pkg.isEmpty() || label.isEmpty()) continue
                val sc = PinnedShortcut(id = id, packageName = pkg, shortLabel = label, profileId = profile)
                if (seen.add(sc.key)) out.add(sc)
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodePinnedShortcuts(shortcuts: List<PinnedShortcut>): String {
        val arr = JSONArray()
        for (sc in shortcuts) {
            arr.put(
                JSONObject().apply {
                    put("id", sc.id)
                    put("pkg", sc.packageName)
                    put("label", sc.shortLabel)
                    put("profile", sc.profileId)
                }
            )
        }
        return arr.toString()
    }

    private companion object {
        const val PREFS_NAME = "kanso_prefs"
        const val USAGE_PREFS = "kanso_usage"
        const val KEY_PINNED = "pinned_keys"
        const val KEY_HIDDEN = "hidden_keys"
        const val KEY_SEEDED = "seeded_v1"
        const val KEY_AMOLED = "amoled_black"
        const val KEY_GLASS_THEME = "glass_theme"
        const val KEY_BLUR = "glass_blur"
        const val KEY_SCRIM = "scrim_strength"
        const val KEY_GLASS_TRANSPARENCY = "glass_transparency"
        const val KEY_ICON_PACK_PKG = "icon_pack_package"
        const val KEY_MONOCHROME_ICONS = "monochrome_icons"
        const val KEY_ICON_STYLE = "icon_style"
        const val KEY_SHOW_NOTIFICATION_BADGES = "show_notification_badges"
        const val KEY_PINNED_SHORTCUTS = "pinned_shortcuts_v1"
        const val KEY_DOCK_CURVE = "dock_curve_strength"
        const val KEY_DOCK_CENTER_ZOOM = "dock_center_zoom"
        const val KEY_DOCK_ICON_SCALE = "dock_icon_scale"
        const val KEY_DOCK_BOTTOM_MARGIN = "dock_bottom_margin"
        const val KEY_DOCK_VERTICAL_POS = "dock_vertical_pos"
        const val KEY_SHOW_DOCK_FINDER = "show_dock_finder"
        const val KEY_SHOW_DOCK_SPOTLIGHT = "show_dock_spotlight"
        const val KEY_SHOW_DOCK_CENTER_LABEL = "show_dock_center_label"
        const val KEY_SHOW_HOME_DATE_PILL = "show_home_date_pill"
        const val KEY_SHOW_HOME_MEDIA_PILL = "show_home_media_pill"
        const val KEY_HOME_DOUBLE_TAP = "home_double_tap_action"
        const val KEY_HOME_SWIPE_DOWN = "home_swipe_down_action"
        const val KEY_DOCK_SORT_MODE = "dock_sort_mode"
        const val KEY_DOCK_SMART_FRICTION = "dock_smart_friction"
        const val KEY_DOCK_FOLDERS = "dock_folders_v1"
        const val KEY_ANIMATION_SPEED = "animation_speed"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_SETUP_DONE = "setup_completed_v1"
        const val KEY_AUTO_LAUNCH = "auto_launch_single"
        const val KEY_AUTO_KB = "auto_open_kb"
        const val KEY_AIRBRIDGE = "show_airbridge"
        const val KEY_DISMISSED_DEFAULT_HOME = "dismissed_default_home_hint"
        const val KEY_SORT_MODE = "sort_mode"
        const val KEY_FINDER_SORT_MODE = "finder_sort_mode"
        const val KEY_FINDER_VIEW_MODE = "finder_view_mode"
        const val KEY_FINDER_SHOW_HIDDEN = "finder_show_hidden"
        const val MAX_SEED_COUNT = 5
        const val USAGE_WINDOW_MS = 14L * 86_400_000L
    }
}

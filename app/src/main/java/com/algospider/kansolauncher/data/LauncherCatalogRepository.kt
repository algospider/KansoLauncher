package com.algospider.kansolauncher.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.CatalogGateway
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import com.algospider.kansolauncher.domain.ProfileType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class LauncherCatalogRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) : CatalogGateway {

    private val appContext: Context = context.applicationContext ?: context
    private val launcherApps: LauncherApps? = appContext.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager? = appContext.getSystemService(UserManager::class.java)
    private val packageManager: PackageManager = appContext.packageManager

    private val profileMap = ConcurrentHashMap<Int, UserHandle>()
    private val refreshMutex = Mutex()
    private val observing = AtomicBoolean(false)
    private val debounceRefreshJob = AtomicReference<Job?>(null)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    override val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val _hasInitialLoad = MutableStateFlow(false)
    override val hasInitialLoad: StateFlow<Boolean> = _hasInitialLoad.asStateFlow()

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            scheduleRefresh()
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            scheduleRefresh()
        }

        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) {
            scheduleRefresh()
        }

        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) {
            scheduleRefresh()
        }
    }

    fun startObserving() {
        val la = launcherApps ?: return
        if (observing.compareAndSet(false, true)) {
            try {
                la.registerCallback(launcherCallback, Handler(Looper.getMainLooper()))
            } catch (_: SecurityException) {
                observing.set(false)
            } catch (_: IllegalStateException) {
                observing.set(false)
            }
        }
    }

    fun stopObserving() {
        val la = launcherApps ?: return
        if (observing.compareAndSet(true, false)) {
            debounceRefreshJob.getAndSet(null)?.cancel()
            try {
                la.unregisterCallback(launcherCallback)
            } catch (_: IllegalArgumentException) {
            } catch (_: IllegalStateException) {
            }
        }
    }

    private fun scheduleRefresh() {
        val nextJob = scope.launch {
            delay(80L)
            refreshCatalog()
        }
        debounceRefreshJob.getAndSet(nextJob)?.cancel()
    }

    override suspend fun refreshCatalog() {
        withContext(ioDispatcher) {
            refreshMutex.withLock {
                val myUser = Process.myUserHandle()
                profileMap.clear()
                profileMap[0] = myUser

                val seenKeys = HashSet<String>()
                val entries = ArrayList<AppEntry>()

                val la = launcherApps
                if (la != null) {
                    val profiles = try {
                        la.profiles.ifEmpty { listOf(myUser) }
                    } catch (_: SecurityException) {
                        listOf(myUser)
                    }

                    for (userHandle in profiles) {
                        val profileId = computeProfileId(userHandle, myUser)
                        profileMap[profileId] = userHandle
                        val profileType = resolveProfileType(userHandle, myUser)

                        val activities = try {
                            la.getActivityList(null, userHandle)
                        } catch (_: SecurityException) {
                            emptyList()
                        } catch (_: IllegalStateException) {
                            emptyList()
                        }

                        for (info in activities) {
                            val component = info.componentName
                            val pkg = component.packageName
                            if (pkg == appContext.packageName) continue
                            val label = info.label?.toString()?.trim()?.ifEmpty { pkg } ?: pkg
                            val entry = AppEntry(
                                label = label,
                                packageName = pkg,
                                activityName = component.className,
                                sectionChar = sectionCharFor(label),
                                profileId = profileId,
                                profileType = profileType
                            )
                            if (seenKeys.add(entry.key)) {
                                entries.add(entry)
                            }
                        }
                    }
                }

                if (entries.isEmpty()) {
                    loadViaPackageManager(seenKeys, entries)
                }

                entries.sortWith(
                    compareBy<AppEntry>(
                        { it.label.lowercase(Locale.US) },
                        { it.packageName },
                        { it.profileId }
                    )
                )
                _apps.value = entries
                _hasInitialLoad.value = true
            }
        }
    }

    override suspend fun resolveDefaultSeedKeys(availableApps: List<AppEntry>): List<String> {
        if (availableApps.isEmpty()) return emptyList()
        return withContext(ioDispatcher) {
            val picked = ArrayList<String>(5)
            val seen = HashSet<String>()

            fun addMatch(intent: Intent): Boolean {
                val key = resolveMatchingAppKey(intent, availableApps) ?: return false
                if (seen.add(key)) {
                    picked.add(key)
                    return true
                }
                return false
            }

            // 1. Dialer
            addMatch(Intent(Intent.ACTION_DIAL))
            // 2. Messaging
            addMatch(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING))
            // 3. Camera
            addMatch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
            // 4. Browser
            addMatch(
                Intent(Intent.ACTION_VIEW, "https://example.com".toUri())
                    .addCategory(Intent.CATEGORY_BROWSABLE)
            )
            // 5. Gallery, falling back to Settings
            val addedGallery = addMatch(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY)
            )
            if (!addedGallery) {
                addMatch(Intent(Settings.ACTION_SETTINGS))
            }

            picked.take(5)
        }
    }

    override suspend fun loadShortcutsForApp(entry: AppEntry): List<AppShortcutSummary> {
        val la = launcherApps ?: return emptyList()
        return withContext(ioDispatcher) {
            val hasPermission = try {
                la.hasShortcutHostPermission()
            } catch (_: SecurityException) {
                false
            }
            if (!hasPermission) return@withContext emptyList()

            val userHandle = profileMap[entry.profileId]
                ?: if (entry.profileId == 0) Process.myUserHandle() else return@withContext emptyList()

            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(entry.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }

            val shortcuts: List<ShortcutInfo> = try {
                la.getShortcuts(query, userHandle).orEmpty()
            } catch (_: SecurityException) {
                emptyList()
            } catch (_: IllegalStateException) {
                emptyList()
            }

            shortcuts.asSequence()
                .filter { it.isEnabled }
                .sortedWith(compareByDescending<ShortcutInfo> { it.isPinned }.thenBy { it.rank })
                .map { info ->
                    val shortLabel = info.shortLabel?.toString()?.trim()?.ifEmpty { info.id } ?: info.id
                    val longLabel = info.longLabel?.toString()?.trim()?.takeIf { it.isNotEmpty() }
                    AppShortcutSummary(
                        id = info.id,
                        packageName = info.`package`,
                        shortLabel = shortLabel,
                        longLabel = longLabel,
                        profileId = entry.profileId
                    )
                }
                .toList()
        }
    }

    override fun launchApp(entry: AppEntry, sourceBounds: LaunchBounds?): LaunchResult {
        val component = ComponentName(entry.packageName, entry.activityName)
        val rect = sourceBounds?.let { Rect(it.left, it.top, it.right, it.bottom) }
        val userHandle = profileMap[entry.profileId]
            ?: if (entry.profileId == 0) Process.myUserHandle() else null

        val la = launcherApps
        if (la != null && userHandle != null) {
            return try {
                la.startMainActivity(component, userHandle, rect, null)
                LaunchResult.Launched
            } catch (e: ActivityNotFoundException) {
                LaunchResult.Failed(e.localizedMessage ?: "Activity not found for ${entry.label}")
            } catch (e: SecurityException) {
                LaunchResult.Failed(e.localizedMessage ?: "Permission denied launching ${entry.label}")
            } catch (e: IllegalStateException) {
                LaunchResult.Failed(e.localizedMessage ?: "Profile locked for ${entry.label}")
            } catch (e: NullPointerException) {
                LaunchResult.Failed(e.localizedMessage ?: "Unable to launch ${entry.label}")
            }
        }

        if (entry.profileId != 0) {
            return LaunchResult.Failed("Profile unavailable for ${entry.label}")
        }

        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                this.component = component
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            appContext.startActivity(intent)
            LaunchResult.Launched
        } catch (e: ActivityNotFoundException) {
            LaunchResult.Failed(e.localizedMessage ?: "Activity not found for ${entry.label}")
        } catch (e: SecurityException) {
            LaunchResult.Failed(e.localizedMessage ?: "Permission denied launching ${entry.label}")
        }
    }

    override fun launchShortcut(summary: AppShortcutSummary, sourceBounds: LaunchBounds?): LaunchResult {
        val la = launcherApps ?: return LaunchResult.Failed("Shortcut launcher unavailable")
        val hasPermission = try {
            la.hasShortcutHostPermission()
        } catch (_: SecurityException) {
            false
        }
        if (!hasPermission) {
            return LaunchResult.Failed("Set Kanso as Home to launch app shortcuts")
        }

        val userHandle = profileMap[summary.profileId]
            ?: if (summary.profileId == 0) Process.myUserHandle()
            else return LaunchResult.Failed("Profile unavailable for shortcut")

        val rect = sourceBounds?.let { Rect(it.left, it.top, it.right, it.bottom) }
        return try {
            la.startShortcut(summary.packageName, summary.id, rect, null, userHandle)
            LaunchResult.Launched
        } catch (e: ActivityNotFoundException) {
            LaunchResult.Failed(e.localizedMessage ?: "Shortcut unavailable")
        } catch (e: SecurityException) {
            LaunchResult.Failed(e.localizedMessage ?: "Permission denied launching shortcut")
        } catch (e: IllegalStateException) {
            LaunchResult.Failed(e.localizedMessage ?: "Profile locked for shortcut")
        }
    }

    override fun openAppInfo(packageName: String, profileId: Int): Boolean {
        val la = launcherApps
        val userHandle = profileMap[profileId]
            ?: if (profileId == 0) Process.myUserHandle() else null

        if (la != null && userHandle != null) {
            val knownComponent = _apps.value
                .firstOrNull { it.packageName == packageName && it.profileId == profileId }
                ?.let { ComponentName(it.packageName, it.activityName) }
                ?: try {
                    la.getActivityList(packageName, userHandle).firstOrNull()?.componentName
                } catch (_: SecurityException) {
                    null
                }

            if (knownComponent != null) {
                try {
                    la.startAppDetailsActivity(knownComponent, userHandle, null, null)
                    return true
                } catch (_: ActivityNotFoundException) {
                } catch (_: SecurityException) {
                } catch (_: IllegalStateException) {
                }
            }
        }

        if (profileId != 0) return false

        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:$packageName".toUri()
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            appContext.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    override fun requestUninstall(packageName: String, profileId: Int): Boolean {
        val userHandle = if (profileId != 0) {
            profileMap[profileId] ?: return false
        } else {
            null
        }
        return try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = "package:$packageName".toUri()
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                if (userHandle != null) {
                    putExtra(Intent.EXTRA_USER, userHandle)
                }
            }
            appContext.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private fun loadViaPackageManager(seenKeys: HashSet<String>, out: ArrayList<AppEntry>) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        } catch (_: Throwable) {
            emptyList()
        }
        for (ri in resolved) {
            val ai = ri.activityInfo ?: continue
            if (ai.packageName == appContext.packageName) continue
            val label = ri.loadLabel(packageManager).toString().trim().ifEmpty { ai.packageName }
            val entry = AppEntry(
                label = label,
                packageName = ai.packageName,
                activityName = ai.name,
                sectionChar = sectionCharFor(label),
                profileId = 0,
                profileType = ProfileType.PERSONAL
            )
            if (seenKeys.add(entry.key)) {
                out.add(entry)
            }
        }
    }

    private fun resolveMatchingAppKey(intent: Intent, availableApps: List<AppEntry>): String? {
        val resolvedSingle = try {
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        } catch (_: Throwable) {
            null
        }
        val singleAi = resolvedSingle?.activityInfo
        if (singleAi != null &&
            singleAi.packageName != "android" &&
            singleAi.packageName != appContext.packageName
        ) {
            matchAppEntry(singleAi.packageName, singleAi.name, availableApps)?.let { return it.key }
        }

        val candidates = try {
            packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        } catch (_: Throwable) {
            emptyList()
        }
        for (ri in candidates) {
            val ai = ri.activityInfo ?: continue
            if (ai.packageName == "android" || ai.packageName == appContext.packageName) continue
            matchAppEntry(ai.packageName, ai.name, availableApps)?.let { return it.key }
        }
        return null
    }

    private fun matchAppEntry(
        packageName: String,
        activityName: String,
        availableApps: List<AppEntry>
    ): AppEntry? {
        return availableApps.firstOrNull {
            it.profileId == 0 && it.packageName == packageName && it.activityName == activityName
        } ?: availableApps.firstOrNull {
            it.profileId == 0 && it.packageName == packageName
        } ?: availableApps.firstOrNull {
            it.packageName == packageName
        }
    }

    private fun computeProfileId(userHandle: UserHandle, myUser: UserHandle): Int {
        if (userHandle == myUser) return 0
        val serial = userManager?.getSerialNumberForUser(userHandle)
        return if (serial != null && serial > 0L) {
            serial.toInt()
        } else {
            val h = userHandle.hashCode()
            if (h == 0) 1 else h
        }
    }

    private fun resolveProfileType(userHandle: UserHandle, myUser: UserHandle): ProfileType {
        if (userHandle == myUser) return ProfileType.PERSONAL
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val userType = try {
                Api35ProfileHelper.getUserType(launcherApps, userHandle)
            } catch (_: Throwable) {
                null
            }
            return when (userType) {
                UserManager.USER_TYPE_PROFILE_PRIVATE -> ProfileType.PRIVATE
                UserManager.USER_TYPE_PROFILE_MANAGED -> ProfileType.WORK
                UserManager.USER_TYPE_PROFILE_CLONE -> ProfileType.PERSONAL
                else -> ProfileType.WORK
            }
        }
        return ProfileType.WORK
    }

    private fun sectionCharFor(label: String): Char {
        val first = label.firstOrNull()?.uppercaseChar() ?: '#'
        return if (first in 'A'..'Z') first else '#'
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private object Api35ProfileHelper {
        fun getUserType(launcherApps: LauncherApps?, userHandle: UserHandle): String? =
            launcherApps?.getLauncherUserInfo(userHandle)?.userType
    }
}

package com.algospider.kansolauncher.data

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import android.view.View
import android.window.SplashScreen
import androidx.core.net.toUri
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.AppShortcutSummary
import com.algospider.kansolauncher.domain.LaunchBounds
import com.algospider.kansolauncher.domain.LaunchResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Handles launching apps/shortcuts, querying app shortcuts, App Info, and uninstall requests. */
internal class AppLaunchActions(
    private val appContext: Context,
    private val launcherApps: LauncherApps?,
    private val profileMap: Map<Int, UserHandle>,
    private val currentApps: () -> List<AppEntry>,
    private val ioDispatcher: CoroutineDispatcher
) {

    suspend fun loadShortcutsForApp(entry: AppEntry): List<AppShortcutSummary> {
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

    @Volatile
    var hostRootViewProvider: (() -> View?)? = null

    private fun buildLaunchOptions(rect: Rect?): Bundle? {
        val rootView = hostRootViewProvider?.invoke()?.takeIf { it.isAttachedToWindow }
        val options = when {
            rect != null && rootView != null && rect.width() > 0 && rect.height() > 0 ->
                ActivityOptions.makeClipRevealAnimation(rootView, rect.left, rect.top, rect.width(), rect.height())
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                ActivityOptions.makeBasic()
            else -> null
        } ?: return null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { options.setSplashScreenStyle(SplashScreen.SPLASH_SCREEN_STYLE_ICON) }
        }
        return runCatching { options.toBundle() }.getOrNull()
    }

    fun launchApp(entry: AppEntry, sourceBounds: LaunchBounds?): LaunchResult {
        val component = ComponentName(entry.packageName, entry.activityName)
        val rect = sourceBounds?.let { Rect(it.left, it.top, it.right, it.bottom) }
        val options = buildLaunchOptions(rect)
        val userHandle = profileMap[entry.profileId]
            ?: if (entry.profileId == 0) Process.myUserHandle() else null

        val la = launcherApps
        if (la != null && userHandle != null) {
            return try {
                la.startMainActivity(component, userHandle, rect, options)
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

    fun launchShortcut(summary: AppShortcutSummary, sourceBounds: LaunchBounds?): LaunchResult {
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
        val options = buildLaunchOptions(rect)
        return try {
            la.startShortcut(summary.packageName, summary.id, rect, options, userHandle)
            LaunchResult.Launched
        } catch (e: ActivityNotFoundException) {
            LaunchResult.Failed(e.localizedMessage ?: "Shortcut unavailable")
        } catch (e: SecurityException) {
            LaunchResult.Failed(e.localizedMessage ?: "Permission denied launching shortcut")
        } catch (e: IllegalStateException) {
            LaunchResult.Failed(e.localizedMessage ?: "Profile locked for shortcut")
        }
    }

    fun openAppInfo(packageName: String, profileId: Int): Boolean {
        val la = launcherApps
        val userHandle = profileMap[profileId]
            ?: if (profileId == 0) Process.myUserHandle() else null

        if (la != null && userHandle != null) {
            val knownComponent = currentApps()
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

    fun requestUninstall(packageName: String, profileId: Int): Boolean {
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
}

package com.algospider.kansolauncher.system

import android.content.pm.LauncherApps
import android.os.Build
import android.os.UserHandle
import android.os.UserManager

/** Handles Android 15+ Private Space detection and quiet-mode locking/unlocking. */
internal object PrivateProfileHelper {

    fun findPrivateHandle(launcherApps: LauncherApps?): UserHandle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return null
        val la = launcherApps ?: return null
        return runCatching {
            la.profiles.firstOrNull { profile ->
                la.getLauncherUserInfo(profile)?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
            }
        }.getOrNull()
    }

    fun readState(launcherApps: LauncherApps?, userManager: UserManager?): Pair<Boolean, Boolean> {
        val handle = findPrivateHandle(launcherApps) ?: return false to false
        return true to (userManager?.isQuietModeEnabled(handle) == true)
    }

    fun toggleQuietMode(launcherApps: LauncherApps?, userManager: UserManager?): Pair<Boolean, Boolean> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false to false
        val um = userManager ?: return false to false
        val handle = findPrivateHandle(launcherApps) ?: return false to false
        val targetLocked = !um.isQuietModeEnabled(handle)
        val ok = runCatching { um.requestQuietModeEnabled(targetLocked, handle) }.getOrDefault(false)
        return ok to um.isQuietModeEnabled(handle)
    }
}

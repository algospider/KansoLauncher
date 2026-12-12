package com.algospider.kansolauncher.data

import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserHandle
import android.os.UserManager

/** Deterministic profile ID mapping shared identically across app catalog, icon cache, and shortcut pinning. */
internal object ProfileIdResolver {

    fun computeProfileId(userHandle: UserHandle, myUser: UserHandle, userManager: UserManager?): Int {
        if (userHandle == myUser) return 0
        val serial = runCatching { userManager?.getSerialNumberForUser(userHandle) }.getOrNull()
        return if (serial != null && serial > 0L) {
            serial.toInt()
        } else {
            val h = userHandle.hashCode()
            if (h == 0) 1 else h
        }
    }

    fun resolveUserHandle(
        profileId: Int,
        launcherApps: LauncherApps?,
        userManager: UserManager?,
        cache: MutableMap<Int, UserHandle>? = null
    ): UserHandle? {
        val myUser = Process.myUserHandle()
        if (profileId == 0) return myUser
        cache?.get(profileId)?.let { return it }
        val la = launcherApps ?: return null
        val profiles = runCatching { la.profiles }.getOrNull() ?: return null
        val matched = profiles.firstOrNull { profile ->
            profile != myUser && computeProfileId(profile, myUser, userManager) == profileId
        }
        if (matched != null && cache != null) {
            cache[profileId] = matched
        }
        return matched
    }
}

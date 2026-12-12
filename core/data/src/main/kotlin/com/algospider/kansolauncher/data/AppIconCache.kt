package com.algospider.kansolauncher.data

import android.content.ComponentCallbacks2
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.IconStyleMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.withContext

class AppIconCache(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val pinnedKeysProvider: () -> Set<String> = { emptySet() }
) {

    private val appContext: Context = context.applicationContext ?: context
    private val launcherApps: LauncherApps? = appContext.getSystemService(LauncherApps::class.java)
    private val userManager: UserManager? = appContext.getSystemService(UserManager::class.java)
    private val packageManager: PackageManager = appContext.packageManager
    private val userHandleCache = ConcurrentHashMap<Int, UserHandle>()

    private val maxCacheBytes: Int = minOf(
        (Runtime.getRuntime().maxMemory() / 16L).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt(),
        16 * 1024 * 1024
    )

    private val cache = object : LruCache<String, ImageBitmap>(maxCacheBytes) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.asAndroidBitmap().allocationByteCount.coerceAtLeast(1)
    }

    private val inFlightMutex = Mutex()
    private val inFlight = HashMap<String, CompletableDeferred<ImageBitmap?>>()

    @Volatile
    private var lastIconSizePx: Int = 0

    @Volatile
    private var activeIconPackPkg: String? = null

    @Volatile
    private var activeIconPackLoader: IconPackLoader? = null

    @Volatile
    private var activeIconStyle: IconStyleMode = IconStyleMode.ORIGINAL

    @Volatile
    private var monochromeTintArgb: Int = 0xFFF6FAFF.toInt()

    val appearanceSignature: String
        get() = "${activeIconPackPkg.orEmpty()}|${activeIconStyle.id}|${if (activeIconStyle != IconStyleMode.ORIGINAL) monochromeTintArgb else 0}"

    fun configureAppearance(
        iconPackPackage: String?,
        monochromeIcons: Boolean,
        iconStyle: IconStyleMode = if (monochromeIcons) IconStyleMode.CLEAR else IconStyleMode.ORIGINAL,
        tintArgb: Int = 0xFFF6FAFF.toInt()
    ) {
        val cleanPkg = iconPackPackage?.trim()?.takeIf { it.isNotEmpty() }
        val resolvedStyle = if (iconStyle != IconStyleMode.ORIGINAL) {
            iconStyle
        } else if (monochromeIcons) {
            IconStyleMode.CLEAR
        } else {
            IconStyleMode.ORIGINAL
        }
        val changed = cleanPkg != activeIconPackPkg ||
            resolvedStyle != activeIconStyle ||
            (resolvedStyle != IconStyleMode.ORIGINAL && tintArgb != monochromeTintArgb)
        if (!changed) return

        activeIconPackPkg = cleanPkg
        activeIconPackLoader = cleanPkg?.let { IconPackLoader(appContext, it) }
        activeIconStyle = resolvedStyle
        monochromeTintArgb = tintArgb
        cache.evictAll()
    }

    fun getCached(entry: AppEntry, iconSizePx: Int): ImageBitmap? {
        if (iconSizePx <= 0) return null
        return cache.get(cacheKey(entry, iconSizePx))
    }

    fun getCached(entry: AppEntry): ImageBitmap? {
        val lastSize = lastIconSizePx
        if (lastSize > 0) {
            cache.get(cacheKey(entry, lastSize))?.let { return it }
        }
        val prefix = "${entry.key}@"
        val matchedKey = cache.snapshot().keys.firstOrNull { it.startsWith(prefix) } ?: return null
        return cache.get(matchedKey)
    }

    suspend fun getOrLoadIcon(entry: AppEntry, iconSizePx: Int): ImageBitmap? {
        val sizePx = iconSizePx.coerceAtLeast(1)
        lastIconSizePx = sizePx
        val key = cacheKey(entry, sizePx)
        cache.get(key)?.let { return it }

        var isOwner = false
        val deferred: CompletableDeferred<ImageBitmap?> = inFlightMutex.withLock {
            cache.get(key)?.let { return it }
            val existing = inFlight[key]
            if (existing != null) {
                existing
            } else {
                isOwner = true
                CompletableDeferred<ImageBitmap?>().also { inFlight[key] = it }
            }
        }

        if (!isOwner) {
            return deferred.await()
        }

        try {
            val loaded = withContext(ioDispatcher) {
                loadAndRasterize(entry, sizePx)
            }
            if (loaded != null) {
                cache.put(key, loaded)
            }
            deferred.complete(loaded)
            return loaded
        } catch (ce: CancellationException) {
            deferred.complete(null)
            throw ce
        } catch (t: Throwable) {
            deferred.complete(null)
            return null
        } finally {
            withContext(NonCancellable) {
                inFlightMutex.withLock {
                    if (inFlight[key] === deferred) {
                        inFlight.remove(key)
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int) {
        when {
            level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                val pinned = pinnedKeysProvider()
                if (pinned.isEmpty()) {
                    cache.evictAll()
                } else {
                    for (k in cache.snapshot().keys) {
                        val appKey = k.substringBeforeLast('@')
                        if (appKey !in pinned) {
                            cache.remove(k)
                        }
                    }
                }
            }

            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                cache.trimToSize((cache.maxSize() / 2).coerceAtLeast(1))
            }
        }
    }

    fun clear() {
        cache.evictAll()
        userHandleCache.clear()
    }

    private fun loadAndRasterize(entry: AppEntry, iconSizePx: Int): ImageBitmap? {
        val userHandle = resolveUserHandle(entry.profileId)
        val rawDrawable = loadIconDrawable(entry, userHandle)
        val loader = activeIconPackLoader
        val packBitmap = if (loader != null) {
            loader.resolveIconBitmap(entry.packageName, entry.activityName, rawDrawable, iconSizePx)
        } else {
            null
        }
        return try {
            val isMonochrome = activeIconStyle != IconStyleMode.ORIGINAL
            val bitmap = when {
                packBitmap != null && isMonochrome ->
                    IconPackLoader.rasterizeMonochrome(
                        appContext,
                        android.graphics.drawable.BitmapDrawable(appContext.resources, packBitmap),
                        iconSizePx,
                        monochromeTintArgb
                    )
                packBitmap != null -> packBitmap
                rawDrawable == null -> return null
                isMonochrome -> IconPackLoader.rasterizeMonochrome(appContext, rawDrawable, iconSizePx, monochromeTintArgb)
                else -> rawDrawable.toBitmap(
                    width = iconSizePx,
                    height = iconSizePx,
                    config = Bitmap.Config.ARGB_8888
                )
            }
            bitmap.prepareToDraw()
            bitmap.asImageBitmap()
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: OutOfMemoryError) {
            cache.trimToSize((cache.maxSize() / 2).coerceAtLeast(1))
            null
        }
    }

    private fun loadIconDrawable(entry: AppEntry, userHandle: UserHandle?): Drawable? {
        val densityDpi = appContext.resources.displayMetrics.densityDpi
        val la = launcherApps
        if (la != null && userHandle != null) {
            try {
                val activities = la.getActivityList(entry.packageName, userHandle)
                val match = activities.firstOrNull { it.componentName.className == entry.activityName }
                    ?: activities.firstOrNull()
                if (match != null) {
                    return match.getBadgedIcon(densityDpi)
                }
            } catch (_: SecurityException) {
            } catch (_: IllegalStateException) {
            }
        }

        val rawDrawable = try {
            packageManager.getActivityIcon(ComponentName(entry.packageName, entry.activityName))
        } catch (_: PackageManager.NameNotFoundException) {
            try {
                packageManager.getApplicationIcon(entry.packageName)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        } ?: return null

        return if (entry.profileId != 0 && userHandle != null) {
            try {
                packageManager.getUserBadgedIcon(rawDrawable, userHandle)
            } catch (_: Throwable) {
                rawDrawable
            }
        } else {
            rawDrawable
        }
    }

    private fun resolveUserHandle(profileId: Int): UserHandle? =
        ProfileIdResolver.resolveUserHandle(profileId, launcherApps, userManager, userHandleCache)

    private fun cacheKey(entry: AppEntry, iconSizePx: Int): String = "${entry.key}@$iconSizePx#$appearanceSignature"
}

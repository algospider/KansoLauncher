package com.algospider.kansolauncher.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.domain.IconStyleMode
import com.algospider.kansolauncher.domain.NotificationSummary

/** Decouples Compose UI modules from concrete data-layer icon caching/PackageManager implementations. */
@Immutable
interface AppIconResolver {
    fun getCached(app: AppEntry, targetSizePx: Int = 128): ImageBitmap?
    suspend fun getOrLoadIcon(app: AppEntry, targetSizePx: Int = 128): ImageBitmap?
}

object NoOpAppIconResolver : AppIconResolver {
    override fun getCached(app: AppEntry, targetSizePx: Int): ImageBitmap? = null
    override suspend fun getOrLoadIcon(app: AppEntry, targetSizePx: Int): ImageBitmap? = null
}

val LocalAppIconResolver = staticCompositionLocalOf<AppIconResolver> { NoOpAppIconResolver }

/** Triggers icon recomposition across Dock, Folder tiles, and Spotlight when icon theme changes. */
val LocalAppIconAppearanceKey = compositionLocalOf { "" }

/** Active Liquid Glass icon rendering mode (`Original`, `Clear`, `Tinted`). */
val LocalKansoIconStyle = compositionLocalOf { IconStyleMode.ORIGINAL }

/** Active notification counts/summaries keyed by package name for Dock & Spotlight icon badges. */
val LocalKansoNotifications = compositionLocalOf<Map<String, NotificationSummary>> { emptyMap() }

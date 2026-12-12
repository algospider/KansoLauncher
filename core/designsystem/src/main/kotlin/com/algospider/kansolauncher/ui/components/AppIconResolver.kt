package com.algospider.kansolauncher.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import com.algospider.kansolauncher.domain.AppEntry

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

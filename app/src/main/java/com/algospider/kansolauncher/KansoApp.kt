package com.algospider.kansolauncher

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.data.FileRepository
import com.algospider.kansolauncher.data.GitHubUpdateRepository
import com.algospider.kansolauncher.data.LauncherCatalogRepository
import com.algospider.kansolauncher.data.PrefsRepository
import com.algospider.kansolauncher.domain.AppEntry
import com.algospider.kansolauncher.system.SystemBridge
import com.algospider.kansolauncher.ui.components.AppIconResolver

class KansoApp : Application() {

    lateinit var prefsRepository: PrefsRepository
        private set

    lateinit var iconCache: AppIconCache
        private set

    val iconResolver: AppIconResolver by lazy {
        object : AppIconResolver {
            override fun getCached(app: AppEntry, targetSizePx: Int): ImageBitmap? =
                iconCache.getCached(app, targetSizePx)

            override suspend fun getOrLoadIcon(app: AppEntry, targetSizePx: Int): ImageBitmap? =
                iconCache.getOrLoadIcon(app, targetSizePx)
        }
    }

    lateinit var catalogRepository: LauncherCatalogRepository
        private set

    lateinit var fileRepository: FileRepository
        private set

    lateinit var systemBridge: SystemBridge
        private set

    lateinit var updateRepository: GitHubUpdateRepository
        private set

    override fun onCreate() {
        super.onCreate()
        systemBridge = SystemBridge(this)
        prefsRepository = PrefsRepository(
            context = this,
            usageStatsGateway = systemBridge
        )
        iconCache = AppIconCache(
            context = this,
            pinnedKeysProvider = { prefsRepository.prefs.value.pinnedKeys.toSet() }
        )
        catalogRepository = LauncherCatalogRepository(this).apply {
            attachHostViewProvider { systemBridge.currentDecorView }
        }
        fileRepository = FileRepository(this)
        updateRepository = GitHubUpdateRepository(this)
        catalogRepository.startObserving()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::iconCache.isInitialized) {
            iconCache.onTrimMemory(level)
        }
    }
}

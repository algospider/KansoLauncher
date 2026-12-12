package com.algospider.kansolauncher

import android.app.Application
import com.algospider.kansolauncher.data.AppIconCache
import com.algospider.kansolauncher.data.FileRepository
import com.algospider.kansolauncher.data.LauncherCatalogRepository
import com.algospider.kansolauncher.data.PrefsRepository
import com.algospider.kansolauncher.system.SystemBridge

class KansoApp : Application() {

    lateinit var prefsRepository: PrefsRepository
        private set

    lateinit var iconCache: AppIconCache
        private set

    lateinit var catalogRepository: LauncherCatalogRepository
        private set

    lateinit var fileRepository: FileRepository
        private set

    lateinit var systemBridge: SystemBridge
        private set

    override fun onCreate() {
        super.onCreate()
        prefsRepository = PrefsRepository(this)
        iconCache = AppIconCache(
            context = this,
            pinnedKeysProvider = { prefsRepository.prefs.value.pinnedKeys.toSet() }
        )
        catalogRepository = LauncherCatalogRepository(this)
        fileRepository = FileRepository(this)
        systemBridge = SystemBridge(this)
        catalogRepository.startObserving()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (::iconCache.isInitialized) {
            iconCache.onTrimMemory(level)
        }
    }
}

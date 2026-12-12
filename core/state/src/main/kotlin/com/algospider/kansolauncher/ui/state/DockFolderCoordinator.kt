package com.algospider.kansolauncher.ui.state

import com.algospider.kansolauncher.domain.DockFolder
import com.algospider.kansolauncher.domain.LauncherPrefs
import java.util.UUID

/** Pure immutable mutations for Dock pinned slots and Dock folders. */
internal object DockFolderCoordinator {

    fun createFolder(
        prefs: LauncherPrefs,
        name: String,
        initialAppKeys: List<String> = emptyList()
    ): LauncherPrefs {
        val cleanName = name.trim().take(24).ifEmpty { "Folder" }
        val newId = "f_${UUID.randomUUID().toString().take(8)}"
        val initialSet = initialAppKeys.toSet()
        val cleanedExisting = prefs.dockFolders.map { folder ->
            if (initialSet.isEmpty()) folder else folder.copy(appKeys = folder.appKeys - initialSet)
        }
        val newFolder = DockFolder(
            id = newId,
            name = cleanName,
            appKeys = initialAppKeys.distinct()
        )
        return prefs.copy(
            pinnedKeys = prefs.pinnedKeys - initialSet,
            dockFolders = cleanedExisting + newFolder
        )
    }

    fun renameFolder(prefs: LauncherPrefs, folderId: String, newName: String): LauncherPrefs {
        val cleanName = newName.trim().take(24)
        if (cleanName.isEmpty()) return prefs
        return prefs.copy(
            dockFolders = prefs.dockFolders.map { folder ->
                if (folder.id == folderId) folder.copy(name = cleanName) else folder
            }
        )
    }

    fun deleteFolder(prefs: LauncherPrefs, folderId: String): LauncherPrefs =
        prefs.copy(dockFolders = prefs.dockFolders.filterNot { it.id == folderId })

    fun moveFolder(prefs: LauncherPrefs, folderId: String, delta: Int): LauncherPrefs {
        val updated = moveItemInList(prefs.dockFolders, delta) { it.id == folderId } ?: return prefs
        return prefs.copy(dockFolders = updated)
    }

    fun toggleAppInFolder(prefs: LauncherPrefs, folderId: String, appKey: String): LauncherPrefs {
        val targetFolder = prefs.dockFolders.firstOrNull { it.id == folderId } ?: return prefs
        val isRemoving = appKey in targetFolder.appKeys
        val updatedFolders = prefs.dockFolders.map { folder ->
            when {
                folder.id == folderId && isRemoving -> folder.copy(appKeys = folder.appKeys - appKey)
                folder.id == folderId -> folder.copy(appKeys = (folder.appKeys - appKey) + appKey)
                !isRemoving -> folder.copy(appKeys = folder.appKeys - appKey)
                else -> folder
            }
        }
        return prefs.copy(
            pinnedKeys = if (isRemoving) prefs.pinnedKeys else prefs.pinnedKeys - appKey,
            dockFolders = updatedFolders
        )
    }

    fun togglePin(prefs: LauncherPrefs, appKey: String, maxPinned: Int): LauncherPrefs {
        return if (appKey in prefs.pinnedKeys) {
            prefs.copy(pinnedKeys = prefs.pinnedKeys - appKey)
        } else if (prefs.pinnedKeys.size < maxPinned) {
            prefs.copy(
                pinnedKeys = prefs.pinnedKeys + appKey,
                dockFolders = prefs.dockFolders.map { folder ->
                    folder.copy(appKeys = folder.appKeys - appKey)
                }
            )
        } else {
            prefs
        }
    }

    fun movePinned(prefs: LauncherPrefs, appKey: String, delta: Int): LauncherPrefs {
        val updated = moveItemInList(prefs.pinnedKeys, delta) { it == appKey } ?: return prefs
        return prefs.copy(pinnedKeys = updated)
    }

    private inline fun <T> moveItemInList(
        source: List<T>,
        delta: Int,
        predicate: (T) -> Boolean
    ): List<T>? {
        if (delta == 0) return null
        val list = source.toMutableList()
        val idx = list.indexOfFirst(predicate)
        if (idx < 0) return null
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return null
        val item = list.removeAt(idx)
        list.add(target, item)
        return list
    }
}

package com.algospider.kansolauncher.data

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.algospider.kansolauncher.domain.FileActionResult
import com.algospider.kansolauncher.domain.FileGateway
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileMutationResult
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderListing
import com.algospider.kansolauncher.domain.FinderLocation
import com.algospider.kansolauncher.domain.FinderPreview
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class FileRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : FileGateway {

    private val appContext: Context = context.applicationContext ?: context
    private val authority: String = "${appContext.packageName}.fileprovider"

    override fun defaultRootPath(): String =
        Environment.getExternalStorageDirectory()?.absolutePath ?: FALLBACK_ROOT

    override fun quickLocations(): List<FinderLocation> {
        val rootPath = defaultRootPath()
        val root = File(rootPath)
        val locations = mutableListOf(
            FinderLocation(id = "home", label = "Home", path = rootPath)
        )
        val candidates = listOf(
            "downloads" to ("Downloads" to Environment.DIRECTORY_DOWNLOADS),
            "documents" to ("Documents" to Environment.DIRECTORY_DOCUMENTS),
            "dcim" to ("DCIM" to Environment.DIRECTORY_DCIM),
            "pictures" to ("Pictures" to Environment.DIRECTORY_PICTURES),
            "music" to ("Music" to Environment.DIRECTORY_MUSIC),
            "movies" to ("Movies" to Environment.DIRECTORY_MOVIES)
        )
        candidates.forEach { (id, pair) ->
            val dir = File(root, pair.second)
            if (dir.exists() && dir.isDirectory) {
                locations.add(FinderLocation(id = id, label = pair.first, path = dir.absolutePath))
            }
        }
        return locations
    }

    override suspend fun listDirectory(
        path: String,
        showHidden: Boolean,
        sortMode: FileSortMode,
        query: String
    ): FinderListing = withContext(ioDispatcher) {
        val rootPath = defaultRootPath().trimEnd('/')
        val requested = File(path.ifBlank { rootPath })
        val resolved = try {
            requested.canonicalFile
        } catch (_: Throwable) {
            requested.absoluteFile
        }
        val currentPath = resolved.absolutePath.trimEnd('/').ifEmpty { "/" }
        val parentPath = if (currentPath == rootPath || !currentPath.startsWith(rootPath)) {
            null
        } else {
            resolved.parentFile?.absolutePath?.takeIf { it.startsWith(rootPath) } ?: rootPath
        }

        if (!resolved.exists() || !resolved.isDirectory) {
            return@withContext FinderListing(
                currentPath = currentPath,
                parentPath = parentPath,
                items = emptyList(),
                readable = false,
                errorMessage = "Folder not found"
            )
        }

        val children = try {
            resolved.listFiles()
        } catch (_: SecurityException) {
            null
        } catch (_: Throwable) {
            null
        }

        if (children == null) {
            return@withContext FinderListing(
                currentPath = currentPath,
                parentPath = parentPath,
                items = emptyList(),
                readable = false,
                errorMessage = "Access restricted by Android storage policy"
            )
        }

        val mapped = children.asSequence()
            .take(MAX_DIR_ENTRIES)
            .map { file ->
                val isDir = file.isDirectory
                val childCount = if (isDir) FinderPreviewLoader.countChildrenCapped(file) else null
                FileItem(
                    name = file.name,
                    path = file.absolutePath,
                    isDirectory = isDir,
                    sizeBytes = if (isDir) 0L else file.length().coerceAtLeast(0L),
                    lastModifiedMs = file.lastModified().coerceAtLeast(0L),
                    childCount = childCount,
                    kind = FinderEngine.classifyKind(file.name, isDir),
                    isHidden = file.isHidden || file.name.startsWith(".")
                )
            }
            .toList()

        FinderListing(
            currentPath = currentPath,
            parentPath = parentPath,
            items = FinderEngine.sortAndFilter(
                items = mapped,
                showHidden = showHidden,
                sortMode = sortMode,
                query = query
            ),
            readable = true,
            errorMessage = null
        )
    }

    override suspend fun createFolder(parentPath: String, name: String): FileMutationResult =
        withContext(ioDispatcher) {
            val safeName = FinderEngine.validateEntryName(name)
                ?: return@withContext FileMutationResult.Failed("Invalid folder name")
            val parent = File(parentPath)
            if (!parent.exists() || !parent.isDirectory) {
                return@withContext FileMutationResult.Failed("Parent folder unavailable")
            }
            val target = File(parent, safeName)
            if (target.exists()) {
                return@withContext FileMutationResult.Failed("'$safeName' already exists")
            }
            try {
                if (target.mkdir()) {
                    FileMutationResult.Success("Created $safeName")
                } else {
                    FileMutationResult.Failed("Unable to create folder")
                }
            } catch (t: Throwable) {
                FileMutationResult.Failed(t.message ?: "Unable to create folder")
            }
        }

    override suspend fun renameItem(path: String, newName: String): FileMutationResult =
        withContext(ioDispatcher) {
            val safeName = FinderEngine.validateEntryName(newName)
                ?: return@withContext FileMutationResult.Failed("Invalid name")
            val source = File(path)
            if (!source.exists()) {
                return@withContext FileMutationResult.Failed("Item no longer exists")
            }
            val parent = source.parentFile
                ?: return@withContext FileMutationResult.Failed("Cannot rename root directory")
            val target = File(parent, safeName)
            if (target.absolutePath == source.absolutePath) {
                return@withContext FileMutationResult.Success("Unchanged")
            }
            if (target.exists()) {
                return@withContext FileMutationResult.Failed("'$safeName' already exists")
            }
            try {
                if (source.renameTo(target)) {
                    FileMutationResult.Success("Renamed to $safeName")
                } else {
                    FileMutationResult.Failed("Unable to rename ${source.name}")
                }
            } catch (t: Throwable) {
                FileMutationResult.Failed(t.message ?: "Rename failed")
            }
        }

    override suspend fun deleteItem(path: String): FileMutationResult =
        withContext(ioDispatcher) {
            val rootPath = defaultRootPath().trimEnd('/')
            val target = File(path)
            if (!target.exists()) {
                return@withContext FileMutationResult.Failed("Item no longer exists")
            }
            if (target.absolutePath.trimEnd('/') == rootPath) {
                return@withContext FileMutationResult.Failed("Cannot delete storage root")
            }
            try {
                val deleted = if (target.isDirectory) target.deleteRecursively() else target.delete()
                if (deleted) {
                    FileMutationResult.Success("Deleted ${target.name}")
                } else {
                    FileMutationResult.Failed("Unable to delete ${target.name}")
                }
            } catch (t: Throwable) {
                FileMutationResult.Failed(t.message ?: "Delete failed")
            }
        }

    override fun openFile(path: String, chooser: Boolean): FileActionResult {
        val file = File(path)
        if (!file.exists() || file.isDirectory) {
            return FileActionResult.Failed("File unavailable")
        }
        return try {
            val uri = FileProvider.getUriForFile(appContext, authority, file)
            val mimeType = resolveMimeType(file.name)
            val viewIntent = Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, mimeType)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            val launchIntent = if (chooser) {
                Intent.createChooser(viewIntent, "Open ${file.name}")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            } else {
                viewIntent
            }
            appContext.startActivity(launchIntent)
            FileActionResult.Opened
        } catch (_: Throwable) {
            FileActionResult.Failed("No app available to open ${file.name}")
        }
    }

    override fun shareFile(path: String): FileActionResult {
        val file = File(path)
        if (!file.exists() || file.isDirectory) {
            return FileActionResult.Failed("Only files can be shared")
        }
        return try {
            val uri = FileProvider.getUriForFile(appContext, authority, file)
            val mimeType = resolveMimeType(file.name)
            val sendIntent = Intent(Intent.ACTION_SEND)
                .setType(mimeType)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .apply {
                    clipData = ClipData.newRawUri(file.name, uri)
                }
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val chooser = Intent.createChooser(sendIntent, "Share ${file.name}")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            appContext.startActivity(chooser)
            FileActionResult.Opened
        } catch (_: Throwable) {
            FileActionResult.Failed("Unable to share ${file.name}")
        }
    }

    override fun openSystemFiles(path: String?): Boolean {
        val pm = appContext.packageManager
        val candidates = listOfNotNull(
            pm.getLaunchIntentForPackage(DOCUMENTS_UI_GOOGLE),
            pm.getLaunchIntentForPackage(DOCUMENTS_UI_AOSP),
            Intent(Intent.ACTION_VIEW).setType("resource/folder")
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
                return true
            } catch (_: Throwable) {
            }
        }
        return false
    }

    override suspend fun loadFilePreview(item: FileItem): FinderPreview? =
        withContext(ioDispatcher) { FinderPreviewLoader.loadPreview(appContext, item) }

    private fun resolveMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        if (ext.isEmpty()) return "*/*"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: when (ext) {
                "md" -> "text/markdown"
                "json" -> "application/json"
                "apk" -> "application/vnd.android.package-archive"
                else -> "*/*"
            }
    }

    private companion object {
        const val FALLBACK_ROOT = "/storage/emulated/0"
        const val MAX_DIR_ENTRIES = 2_000
        const val DOCUMENTS_UI_GOOGLE = "com.google.android.documentsui"
        const val DOCUMENTS_UI_AOSP = "com.android.documentsui"
    }
}

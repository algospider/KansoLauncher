package com.algospider.kansolauncher.data

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.FinderEngine
import com.algospider.kansolauncher.domain.FinderPreview
import java.io.File
import java.io.FileInputStream
import java.nio.file.Files

/** Safe, bounded local file inspection for macOS-style Finder Quick Look and fast directory counting. */
internal object FinderPreviewLoader {

    private const val MAX_TEXT_PREVIEW_BYTES = 16 * 1024

    fun countChildrenCapped(dir: File, cap: Int = FinderEngine.MAX_CHILD_COUNT_SCAN): Int? {
        val target = cap + 1
        return runCatching {
            Files.newDirectoryStream(dir.toPath()).use { stream ->
                var count = 0
                val it = stream.iterator()
                while (it.hasNext()) {
                    it.next()
                    count++
                    if (count >= target) break
                }
                count
            }
        }.getOrNull()
    }

    fun loadPreview(context: Context, item: FileItem): FinderPreview? {
        if (item.isDirectory || !FinderEngine.supportsQuickLook(item)) return null
        val file = File(item.path)
        if (!file.exists() || !file.isFile) return null
        return when {
            item.kind == FileKind.IMAGE -> readImageBounds(file)
            item.kind == FileKind.APK -> readApkMetadata(context, file)
            item.kind == FileKind.CODE || FinderEngine.isTextPreviewableName(item.name) -> readTextSnippet(file)
            else -> null
        }
    }

    private fun readImageBounds(file: File): FinderPreview.Image? = runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            FinderPreview.Image(file.absolutePath, opts.outWidth, opts.outHeight)
        } else {
            null
        }
    }.getOrNull()

    private fun readTextSnippet(file: File): FinderPreview.Text? = runCatching {
        val totalLen = file.length()
        val buf = ByteArray(MAX_TEXT_PREVIEW_BYTES)
        val bytesRead = FileInputStream(file).use { input ->
            var offset = 0
            while (offset < buf.size) {
                val n = input.read(buf, offset, buf.size - offset)
                if (n <= 0) break
                offset += n
            }
            offset
        }
        val text = String(buf, 0, bytesRead, Charsets.UTF_8).replace("\u0000", "")
        val lines = if (text.isEmpty()) 0 else text.count { it == '\n' } + 1
        FinderPreview.Text(
            path = file.absolutePath,
            content = text,
            truncated = totalLen > MAX_TEXT_PREVIEW_BYTES,
            lineCount = lines
        )
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun readApkMetadata(context: Context, file: File): FinderPreview.Apk? = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            pm.getPackageArchiveInfo(file.absolutePath, 0)
        } ?: return null
        val appInfo = info.applicationInfo?.apply {
            sourceDir = file.absolutePath
            publicSourceDir = file.absolutePath
        }
        val label = appInfo?.loadLabel(pm)?.toString()?.trim()?.ifEmpty { info.packageName.orEmpty() }
            ?.takeIf { it.isNotEmpty() }
            ?: info.packageName.orEmpty().ifEmpty { file.name }
        FinderPreview.Apk(
            path = file.absolutePath,
            appLabel = label,
            packageName = info.packageName.orEmpty(),
            versionName = info.versionName ?: "—",
            versionCode = info.longVersionCode,
            minSdk = appInfo?.minSdkVersion?.takeIf { it > 0 },
            targetSdk = appInfo?.targetSdkVersion?.takeIf { it > 0 }
        )
    }.getOrNull()
}

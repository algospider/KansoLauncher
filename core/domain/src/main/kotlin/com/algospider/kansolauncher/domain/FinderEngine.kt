package com.algospider.kansolauncher.domain

import java.util.Locale

data class FinderBreadcrumb(
    val label: String,
    val path: String
)

object FinderEngine {

    private val imageExt = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif", "bmp", "svg")
    private val videoExt = setOf("mp4", "mkv", "mov", "webm", "avi", "m4v", "3gp")
    private val audioExt = setOf("mp3", "m4a", "flac", "wav", "ogg", "aac", "opus")
    private val docExt = setOf("pdf", "txt", "md", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "rtf", "epub")
    private val archiveExt = setOf("zip", "tar", "gz", "tgz", "bz2", "xz", "7z", "rar")
    private val codeExt = setOf(
        "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml",
        "yaml", "yml", "html", "css", "sh", "c", "cpp", "h", "rs", "go", "gradle"
    )

    private val textPreviewExt = setOf(
        "txt", "md", "csv", "log", "rtf", "ini", "conf", "properties",
        "kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml",
        "yaml", "yml", "html", "css", "sh", "c", "cpp", "h", "rs", "go", "gradle"
    )
    const val MAX_CHILD_COUNT_SCAN = 100

    fun isTextPreviewableName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase(Locale.US)
        return ext.isNotEmpty() && ext in textPreviewExt
    }

    fun supportsQuickLook(item: FileItem): Boolean {
        if (item.isDirectory) return false
        return item.kind == FileKind.IMAGE ||
            item.kind == FileKind.APK ||
            item.kind == FileKind.CODE ||
            isTextPreviewableName(item.name)
    }

    fun formatFolderCount(childCount: Int?): String? = when {
        childCount == null -> null
        childCount > MAX_CHILD_COUNT_SCAN -> "${MAX_CHILD_COUNT_SCAN}+ items"
        childCount == 1 -> "1 item"
        else -> "$childCount items"
    }

    fun classifyKind(name: String, isDirectory: Boolean): FileKind {
        if (isDirectory) return FileKind.FOLDER
        val dot = name.lastIndexOf('.')
        if (dot <= 0 || dot >= name.lastIndex) return FileKind.OTHER
        val ext = name.substring(dot + 1).lowercase(Locale.US)
        return when {
            ext == "apk" -> FileKind.APK
            ext in imageExt -> FileKind.IMAGE
            ext in videoExt -> FileKind.VIDEO
            ext in audioExt -> FileKind.AUDIO
            ext in docExt -> FileKind.DOCUMENT
            ext in archiveExt -> FileKind.ARCHIVE
            ext in codeExt -> FileKind.CODE
            else -> FileKind.OTHER
        }
    }

    fun sortAndFilter(
        items: List<FileItem>,
        showHidden: Boolean,
        sortMode: FileSortMode,
        query: String
    ): List<FileItem> {
        val q = query.trim().lowercase(Locale.US)
        val filtered = items.asSequence()
            .filter { showHidden || !it.isHidden }
            .filter { q.isEmpty() || it.name.lowercase(Locale.US).contains(q) }
            .toList()

        val comparator = Comparator<FileItem> { a, b ->
            if (a.isDirectory != b.isDirectory) {
                return@Comparator if (a.isDirectory) -1 else 1
            }
            val primary = when (sortMode) {
                FileSortMode.NAME -> a.name.compareTo(b.name, ignoreCase = true)
                FileSortMode.MODIFIED -> b.lastModifiedMs.compareTo(a.lastModifiedMs)
                FileSortMode.SIZE -> b.sizeBytes.compareTo(a.sizeBytes)
            }
            if (primary != 0) primary else a.name.compareTo(b.name, ignoreCase = true)
        }
        return filtered.sortedWith(comparator)
    }

    fun validateEntryName(rawName: String): String? {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty() || trimmed == "." || trimmed == "..") return null
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.indexOf('\u0000') >= 0) {
            return null
        }
        return trimmed
    }

    fun buildBreadcrumbs(currentPath: String, rootPath: String): List<FinderBreadcrumb> {
        val normRoot = rootPath.trimEnd('/')
        val normCurrent = currentPath.trimEnd('/')
        if (normRoot.isEmpty()) return emptyList()
        if (normCurrent == normRoot || !normCurrent.startsWith(normRoot)) {
            return listOf(FinderBreadcrumb(label = "Home", path = normRoot))
        }
        val crumbs = ArrayList<FinderBreadcrumb>(6)
        crumbs.add(FinderBreadcrumb(label = "Home", path = normRoot))
        val remainder = normCurrent.removePrefix(normRoot).trimStart('/')
        if (remainder.isNotEmpty()) {
            var running = normRoot
            remainder.split('/').filter { it.isNotEmpty() }.forEach { segment ->
                running = "$running/$segment"
                crumbs.add(FinderBreadcrumb(label = segment, path = running))
            }
        }
        return crumbs
    }

    fun formatFileSize(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1_000L -> "$safe B"
            safe < 1_000_000L -> {
                val kb = safe / 1_000.0
                if (kb >= 100.0) "%.0f KB".format(Locale.US, kb) else "%.1f KB".format(Locale.US, kb)
            }
            safe < 1_000_000_000L -> {
                val mb = safe / 1_000_000.0
                if (mb >= 100.0) "%.0f MB".format(Locale.US, mb) else "%.1f MB".format(Locale.US, mb)
            }
            else -> {
                val gb = safe / 1_000_000_000.0
                if (gb >= 10.0) "%.1f GB".format(Locale.US, gb) else "%.2f GB".format(Locale.US, gb)
            }
        }
    }
}

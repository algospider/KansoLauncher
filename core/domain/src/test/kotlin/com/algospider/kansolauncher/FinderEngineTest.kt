package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.FileItem
import com.algospider.kansolauncher.domain.FileKind
import com.algospider.kansolauncher.domain.FileSortMode
import com.algospider.kansolauncher.domain.FinderBreadcrumb
import com.algospider.kansolauncher.domain.FinderEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinderEngineTest {

    @Test
    fun classify_kind_maps_common_extensions_accurately() {
        assertEquals(FileKind.FOLDER, FinderEngine.classifyKind("Download", isDirectory = true))
        assertEquals(FileKind.IMAGE, FinderEngine.classifyKind("wallpaper.WEBP", isDirectory = false))
        assertEquals(FileKind.VIDEO, FinderEngine.classifyKind("clip.mp4", isDirectory = false))
        assertEquals(FileKind.AUDIO, FinderEngine.classifyKind("track.FLAC", isDirectory = false))
        assertEquals(FileKind.DOCUMENT, FinderEngine.classifyKind("spec.pdf", isDirectory = false))
        assertEquals(FileKind.ARCHIVE, FinderEngine.classifyKind("backup.zip", isDirectory = false))
        assertEquals(FileKind.APK, FinderEngine.classifyKind("KansoLauncher.apk", isDirectory = false))
        assertEquals(FileKind.CODE, FinderEngine.classifyKind("HomeScreen.kt", isDirectory = false))
        assertEquals(FileKind.OTHER, FinderEngine.classifyKind("Makefile", isDirectory = false))
        assertEquals(FileKind.OTHER, FinderEngine.classifyKind(".nomedia", isDirectory = false))
    }

    @Test
    fun sort_and_filter_keeps_directories_first_and_filters_hidden_and_query() {
        val items = listOf(
            FileItem("zebra.txt", "/r/zebra.txt", false, 100L, 10L),
            FileItem("alpha.pdf", "/r/alpha.pdf", false, 5_000L, 50L),
            FileItem(".hidden", "/r/.hidden", false, 1L, 99L),
            FileItem("Documents", "/r/Documents", true, 0L, 20L),
            FileItem(".Trash", "/r/.Trash", true, 0L, 30L)
        )

        val defaultList = FinderEngine.sortAndFilter(items, showHidden = false, sortMode = FileSortMode.NAME, query = "")
        assertEquals(listOf("Documents", "alpha.pdf", "zebra.txt"), defaultList.map { it.name })

        val hiddenVisibleBySize = FinderEngine.sortAndFilter(items, showHidden = true, sortMode = FileSortMode.SIZE, query = "")
        assertEquals(listOf(".Trash", "Documents", "alpha.pdf", "zebra.txt", ".hidden"), hiddenVisibleBySize.map { it.name })

        val filtered = FinderEngine.sortAndFilter(items, showHidden = false, sortMode = FileSortMode.NAME, query = "doc")
        assertEquals(listOf("Documents"), filtered.map { it.name })
    }

    @Test
    fun validate_entry_name_rejects_traversal_and_invalid_segments() {
        assertNull(FinderEngine.validateEntryName(""))
        assertNull(FinderEngine.validateEntryName("   "))
        assertNull(FinderEngine.validateEntryName("."))
        assertNull(FinderEngine.validateEntryName(".."))
        assertNull(FinderEngine.validateEntryName("foo/bar"))
        assertNull(FinderEngine.validateEntryName("foo\\bar"))
        assertNull(FinderEngine.validateEntryName("bad\u0000name"))
        assertEquals("Invoices 2026", FinderEngine.validateEntryName("  Invoices 2026  "))
    }

    @Test
    fun breadcrumbs_and_sizes_format_cleanly() {
        assertEquals(
            listOf(
                FinderBreadcrumb("Home", "/storage/emulated/0"),
                FinderBreadcrumb("Download", "/storage/emulated/0/Download"),
                FinderBreadcrumb("PDFs", "/storage/emulated/0/Download/PDFs")
            ),
            FinderEngine.buildBreadcrumbs("/storage/emulated/0/Download/PDFs", "/storage/emulated/0")
        )
        assertEquals(
            listOf(FinderBreadcrumb("Home", "/storage/emulated/0")),
            FinderEngine.buildBreadcrumbs("/storage/emulated/0", "/storage/emulated/0")
        )
        assertEquals("420 B", FinderEngine.formatFileSize(420L))
        assertEquals("14.2 KB", FinderEngine.formatFileSize(14_200L))
        assertEquals("4.5 MB", FinderEngine.formatFileSize(4_500_000L))
        assertEquals("1.50 GB", FinderEngine.formatFileSize(1_500_000_000L))
    }
}

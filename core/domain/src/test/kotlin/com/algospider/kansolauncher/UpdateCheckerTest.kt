package com.algospider.kansolauncher

import com.algospider.kansolauncher.domain.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateCheckerTest {

    @Test
    fun version_normalization_and_semver_comparison() {
        assertEquals("2.2.0", UpdateChecker.normalizeVersion("v2.2.0-beta1+4"))
        assertEquals("2.1.0", UpdateChecker.normalizeVersion(" V2.1.0 "))

        assertTrue(UpdateChecker.isNewerVersion("2.1.0", "2.2.0"))
        assertTrue(UpdateChecker.isNewerVersion("v2.1.0", "v2.1.1"))
        assertTrue(UpdateChecker.isNewerVersion("2.1", "v2.1.1"))
        assertTrue(UpdateChecker.isNewerVersion("2.9.0", "2.10.0"))

        assertFalse(UpdateChecker.isNewerVersion("2.1.0", "v2.1.0"))
        assertFalse(UpdateChecker.isNewerVersion("2.2.0", "2.1.9"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.0", "2.1"))
        assertFalse(UpdateChecker.isNewerVersion("2.1.0", ""))
    }

    @Test
    fun sha256_parsing_and_size_formatting() {
        val digest = "a1b2c3d4".repeat(8)
        assertEquals(digest, UpdateChecker.parseSha256Digest("${digest.uppercase()}  KansoLauncher-v2.2.0-release.apk\n"))
        assertNull(UpdateChecker.parseSha256Digest("shorthex  file.apk"))
        assertNull(UpdateChecker.parseSha256Digest("g".repeat(64)))
        assertNull(UpdateChecker.parseSha256Digest("   "))

        assertEquals("3.5 MB", UpdateChecker.formatApkSize((3.5 * 1024 * 1024).toLong()))
        assertEquals("", UpdateChecker.formatApkSize(0L))
    }
}

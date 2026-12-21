package com.example.tiketfuel.data.ocr

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanFilesTest {

    private val cache: File = Files.createTempDirectory("scan-test").toFile()
    private val scanFiles = ScanFiles(cache)

    @Test
    fun `leftovers of an earlier process are removed, files of this process are kept`() {
        val start = 1_700_000_000_500L
        val old = scanFiles.newPhotoFile().apply { setLastModified(start - 60_000) }
        val current = scanFiles.newPhotoFile().apply { setLastModified(start + 2_000) }
        // Same second as the start, stored rounded down: may belong to this process, kept.
        val sameSecond = scanFiles.newPhotoFile().apply { setLastModified(start - 500) }

        scanFiles.clearLeftovers(start)

        assertFalse(old.exists())
        assertTrue(current.exists())
        assertTrue(sameSecond.exists())
    }

    @Test
    fun `a photo created while the cleanup runs survives`() {
        val start = System.currentTimeMillis()
        val photo = scanFiles.newPhotoFile()

        scanFiles.clearLeftovers(start)

        assertTrue(photo.exists())
    }

    @Test
    fun `missing folder is not an error`() {
        ScanFiles(File(cache, "none")).clearLeftovers(System.currentTimeMillis())
    }
}

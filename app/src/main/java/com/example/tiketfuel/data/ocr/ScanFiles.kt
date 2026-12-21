package com.example.tiketfuel.data.ocr

import java.io.File

/**
 * Temporary files of a scan, all in `cacheDir/scan/` (the only folder shared through the
 * FileProvider). A photo is deleted after recognition; the folder is emptied at app start.
 */
class ScanFiles(cacheDir: File) {

    val dir: File = File(cacheDir, DIR_NAME)

    /** A new empty file for the system camera to write the photo into. */
    fun newPhotoFile(): File {
        dir.mkdirs()
        return File.createTempFile("photo", ".jpg", dir)
    }

    /** Removes every file of the folder (tests and explicit resets). */
    fun clear() {
        dir.listFiles()?.forEach { it.deleteRecursively() }
    }

    /**
     * Removes the leftovers of an earlier process (e.g. killed during a scan), keeping the
     * files of this one: only files last modified before [processStartMillis], rounded down
     * to the second because some file systems store modification times in whole seconds.
     * A leftover from the same second survives until the next start: harmless.
     */
    fun clearLeftovers(processStartMillis: Long) {
        val limit = processStartMillis - processStartMillis % 1000
        dir.listFiles()?.forEach { if (it.lastModified() < limit) it.deleteRecursively() }
    }

    companion object {
        const val DIR_NAME = "scan"
    }
}

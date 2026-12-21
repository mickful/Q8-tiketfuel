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

    /** Removes every leftover, e.g. from a process killed during a scan. */
    fun clear() {
        dir.listFiles()?.forEach { it.deleteRecursively() }
    }

    companion object {
        const val DIR_NAME = "scan"
    }
}

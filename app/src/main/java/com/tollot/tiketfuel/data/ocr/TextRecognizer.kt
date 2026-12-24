package com.tollot.tiketfuel.data.ocr

import android.graphics.Bitmap
import com.example.tiketfuel.domain.ocr.OcrLine

/**
 * What was recognized in one image: [rows] are the printed rows in reading order, [lines]
 * the recognizer's own lines with box and tilt, in the pixels of that image.
 */
class Recognized(val rows: List<String>, val lines: List<OcrLine> = emptyList()) {
    // The text may contain PINs: never print it.
    override fun toString(): String = "Recognized(rows=${rows.size}, lines=${lines.size})"
}

/**
 * Recognizes the text of an image on the device.
 * The bitmap stays owned by the caller, which recycles it.
 */
interface TextRecognizer {
    suspend fun recognize(bitmap: Bitmap): Recognized
}

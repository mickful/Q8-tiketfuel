package com.example.tiketfuel.data.ocr

import android.graphics.Bitmap

/**
 * Recognizes the text of an image on the device. Returns the lines in reading order.
 * The bitmap stays owned by the caller, which recycles it.
 */
interface TextRecognizer {
    suspend fun recognize(bitmap: Bitmap): List<String>
}

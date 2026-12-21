package com.example.tiketfuel.data.ocr

import android.graphics.Bitmap

/** Returns fixed lines for every image and counts the calls. */
class FakeTextRecognizer(private val lines: List<String> = emptyList()) : TextRecognizer {
    var calls = 0
        private set

    override suspend fun recognize(bitmap: Bitmap): List<String> {
        calls++
        return lines
    }
}

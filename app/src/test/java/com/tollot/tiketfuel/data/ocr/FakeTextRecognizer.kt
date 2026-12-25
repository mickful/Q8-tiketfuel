package com.tollot.tiketfuel.data.ocr

import android.graphics.Bitmap

/** Returns the given readings in turn (the last one repeats) and counts the calls. */
class FakeTextRecognizer(private vararg val readings: Recognized) : TextRecognizer {

    /** The same lines, without positions, for every image. */
    constructor(lines: List<String> = emptyList()) : this(Recognized(lines))

    var calls = 0
        private set

    override suspend fun recognize(bitmap: Bitmap): Recognized {
        val reading = readings[minOf(calls, readings.lastIndex)]
        calls++
        return reading
    }
}

package com.tollot.tiketfuel.data.ocr

import android.graphics.Bitmap
import com.tollot.tiketfuel.domain.ocr.OcrLayout
import com.tollot.tiketfuel.domain.ocr.OcrLine
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** [TextRecognizer] on ML Kit with the Latin model bundled in the APK: no network needed. */
class MlKitTextRecognizer : TextRecognizer {

    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun recognize(bitmap: Bitmap): Recognized =
        suspendCancellableCoroutine { cont ->
            client.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { text ->
                    val all = text.textBlocks.flatMap { it.lines }
                    val (boxed, unboxed) = all.partition { it.boundingBox != null }
                    val lines = boxed.map { it.toOcrLine() }
                    val rows = OcrLayout.toRows(lines) + unboxed.map { it.text }
                    cont.resume(Recognized(rows, lines))
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
}

private fun Text.Line.toOcrLine(): OcrLine {
    val box = boundingBox!!
    // Tilt from the top edge (top-left to top-right corner): positive when the right end is lower.
    val corners = cornerPoints
    val angle = if (corners != null && corners.size >= 2) {
        Math.toDegrees(
            atan2((corners[1].y - corners[0].y).toDouble(), (corners[1].x - corners[0].x).toDouble()),
        ).toFloat()
    } else {
        null
    }
    return OcrLine(text, box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat(), angle)
}

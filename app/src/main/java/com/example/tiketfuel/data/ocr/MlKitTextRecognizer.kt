package com.example.tiketfuel.data.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/** [TextRecognizer] on ML Kit with the Latin model bundled in the APK: no network needed. */
class MlKitTextRecognizer : TextRecognizer {

    private val client by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    override suspend fun recognize(bitmap: Bitmap): List<String> =
        suspendCancellableCoroutine { cont ->
            client.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { text ->
                    cont.resume(text.textBlocks.flatMap { block -> block.lines.map { it.text } })
                }
                .addOnFailureListener { cont.resumeWithException(it) }
        }
}

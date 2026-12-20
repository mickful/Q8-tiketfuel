package com.example.tiketfuel.ui.code

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.oned.Code128Writer

object Code128Barcode {

    /** Quiet zone on each side, in modules (Code 128 asks for at least 10). */
    const val QUIET_ZONE_MODULES = 10

    /**
     * Encodes [digits] as Code 128. zxing picks code set C for runs of digits, the most
     * compact one. [width] is a target in pixels: zxing uses a whole number of pixels per
     * module, so the bars stay sharp.
     */
    fun encode(digits: String, width: Int, height: Int): BitMatrix =
        Code128Writer().encode(
            digits,
            BarcodeFormat.CODE_128,
            width,
            height,
            mapOf(EncodeHintType.MARGIN to QUIET_ZONE_MODULES),
        )
}

/** Black bars on white. */
fun BitMatrix.toImageBitmap(): ImageBitmap {
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
        val offset = y * width
        for (x in 0 until width) {
            pixels[offset + x] = if (get(x, y)) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888).asImageBitmap()
}

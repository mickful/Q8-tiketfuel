package com.tollot.tiketfuel.data.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import com.tollot.tiketfuel.domain.ocr.CropBand
import com.tollot.tiketfuel.domain.ocr.ReceiptCrop
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Cuts a [CropBand] out of an image, straightened and enlarged, to be recognized again. */
object BitmapCropper {

    /** The recognizer reads best with characters well above 20-30 px. */
    private const val TEXT_HEIGHT = 64f
    private const val MAX_WIDTH = 4096f

    /** ML Kit refuses smaller images. */
    private const val MIN_SIDE = 32

    /** A new bitmap owned by the caller; [source] is not modified. Outside the image is white. */
    fun crop(source: Bitmap, band: CropBand): Bitmap {
        val textHeight = band.height / ReceiptCrop.HEIGHT_FACTOR
        val scale = min(max(1f, TEXT_HEIGHT / textHeight), MAX_WIDTH / band.width)
        val width = max(MIN_SIDE, (band.width * scale).roundToInt())
        val height = max(MIN_SIDE, (band.height * scale).roundToInt())
        val matrix = Matrix().apply {
            postTranslate(-band.centerX, -band.centerY)
            postRotate(-band.angleDegrees)
            postScale(scale, scale)
            postTranslate(width / 2f, height / 2f)
        }
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
            val canvas = Canvas(it)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
    }
}

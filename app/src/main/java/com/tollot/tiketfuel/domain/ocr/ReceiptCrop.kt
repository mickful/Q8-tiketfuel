package com.tollot.tiketfuel.domain.ocr

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.tan

/**
 * A tilted rectangle of an image, in pixels: [width] runs along the text row, [height] across
 * it. [angleDegrees] has the sign of [OcrLine.angleDegrees]: positive when the right end is
 * lower.
 */
data class CropBand(
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
    val angleDegrees: Float,
)

/** Where to look again for a remaining credit whose label was read without its amount. */
object ReceiptCrop {

    /** Band height over the text height of the label. */
    const val HEIGHT_FACTOR = 2.5f

    /** Beyond this tilt the line is not a row read from left to right. */
    private const val MAX_ANGLE_DEGREES = 45f

    /** "Il residuo è spendibile solo su..." mentions the remaining credit but is not its label. */
    private val DISCLAIMER = Regex("""spend[i1l]b""", RegexOption.IGNORE_CASE)

    /**
     * The band of the row of the remaining credit label, from the label's left edge to the
     * right edge of the image, kept inside the image. `null` when there is no label without
     * an amount. With more than one label the shortest line wins.
     */
    fun labelBand(lines: List<OcrLine>, imageWidth: Int, imageHeight: Int): CropBand? {
        val label = lines.filter(::isLabelWithoutAmount).minByOrNull { it.text.trim().length } ?: return null
        val angle = label.angleDegrees ?: 0f
        if (abs(angle) > MAX_ANGLE_DEGREES) return null
        val radians = Math.toRadians(angle.toDouble())
        val slope = tan(radians).toFloat()

        val left = label.left.coerceAtLeast(0f)
        val right = imageWidth.toFloat()
        if (right <= left) return null
        // A tilted line has a taller box: remove the drift across its width.
        val textHeight = (label.bottom - label.top - abs(slope) * (label.right - label.left)).coerceAtLeast(1f)
        val centerX = (left + right) / 2
        val rowCenterY = (label.top + label.bottom) / 2 + slope * (centerX - (label.left + label.right) / 2)

        val top = (rowCenterY - textHeight * HEIGHT_FACTOR / 2).coerceAtLeast(0f)
        val bottom = (rowCenterY + textHeight * HEIGHT_FACTOR / 2).coerceAtMost(imageHeight.toFloat())
        if (bottom <= top) return null
        return CropBand(centerX, (top + bottom) / 2, (right - left) / cos(radians).toFloat(), bottom - top, angle)
    }

    private fun isLabelWithoutAmount(line: OcrLine): Boolean {
        val text = OcrPatterns.normalize(line.text)
        return ReceiptTextParser.REMAINING.containsMatchIn(text) &&
            !DISCLAIMER.containsMatchIn(text) &&
            ReceiptTextParser.amountsIn(text).isEmpty()
    }
}

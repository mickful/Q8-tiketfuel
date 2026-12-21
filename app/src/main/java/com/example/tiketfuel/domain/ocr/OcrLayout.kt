package com.example.tiketfuel.domain.ocr

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tan

/**
 * A recognized text line with its bounding box in image pixels (y grows downward).
 * [angleDegrees] is the optional tilt of the line: positive when the right end is lower.
 */
data class OcrLine(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val angleDegrees: Float? = null,
)

/**
 * Rebuilds printed rows from recognized lines. The recognizer groups text in blocks, so labels
 * on the left and values on the right of the same printed row can come out far apart; here lines
 * are regrouped by vertical position and ordered left to right.
 */
object OcrLayout {

    private const val MAX_SKEW_DEGREES = 10f
    private const val SEPARATOR = "  "

    fun toRows(lines: List<OcrLine>): List<String> {
        val usable = lines.filter { it.text.isNotBlank() }
        if (usable.isEmpty()) return emptyList()

        val slope = medianAngle(usable)?.takeIf { abs(it) <= MAX_SKEW_DEGREES }
            ?.let { tan(Math.toRadians(it.toDouble())).toFloat() } ?: 0f

        val items = usable.map { Item(it, slope) }
        val medianHeight = median(items.map { it.height }).coerceAtLeast(1f)

        val rows = mutableListOf<MutableList<Item>>()
        for (item in items.sortedBy { it.centerY }) {
            val row = rows.lastOrNull()
            if (row != null && sameRow(row, item, medianHeight)) row += item else rows += mutableListOf(item)
        }
        return rows.map { row ->
            row.sortedBy { it.line.left }.joinToString(SEPARATOR) { it.line.text.trim() }
        }
    }

    private fun sameRow(row: List<Item>, item: Item, medianHeight: Float): Boolean {
        val rowCenter = row.map { it.centerY }.average().toFloat()
        if (abs(item.centerY - rowCenter) < medianHeight / 2) return true
        return row.any { other ->
            val overlap = minOf(other.bottom, item.bottom) - max(other.top, item.top)
            overlap > 0.5f * minOf(other.height, item.height)
        }
    }

    private fun medianAngle(lines: List<OcrLine>): Float? =
        lines.mapNotNull { it.angleDegrees }.takeIf { it.isNotEmpty() }?.let { median(it) }

    private fun median(values: List<Float>): Float {
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
    }

    /** Line geometry with the tilt removed: the vertical centre is brought back to x = 0. */
    private class Item(val line: OcrLine, slope: Float) {
        val height: Float
        val centerY: Float
        val top: Float
        val bottom: Float

        init {
            val width = line.right - line.left
            // A tilted wide line has a taller box: remove the drift across its width.
            height = (line.bottom - line.top - abs(slope) * width).coerceAtLeast(1f)
            val rawCenter = (line.top + line.bottom) / 2
            centerY = rawCenter - slope * (line.left + line.right) / 2
            top = centerY - height / 2
            bottom = centerY + height / 2
        }
    }
}

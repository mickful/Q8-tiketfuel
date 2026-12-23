package com.example.tiketfuel.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Lucide icons (https://lucide.dev, ISC license in assets/licenses/Lucide-LICENSE.txt) as vectors:
 * 24x24, stroke 2, round caps and joins, no fill. The stroke is black; tint it with `Icon(tint = ...)`
 * so it follows the surrounding text color.
 */
object Lucide {

    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = "Lucide.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            for (d in paths) {
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Camera: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Camera",
            "M13.997 4a2 2 0 0 1 1.76 1.05l.486.9A2 2 0 0 0 18.003 7H20a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2h1.997a2 2 0 0 0 1.759-1.048l.489-.904A2 2 0 0 1 10.004 4z",
            "M9 13a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        )
    }

    val Image: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Image",
            "M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1 -2 2h-14a2 2 0 0 1 -2 -2v-14a2 2 0 0 1 2 -2z",
            "M7 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
            "m21 15-3.086-3.086a2 2 0 0 0-2.828 0L6 21",
        )
    }

    val FileText: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "FileText",
            "M6 22a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h8a2.4 2.4 0 0 1 1.704.706l3.588 3.588A2.4 2.4 0 0 1 20 8v12a2 2 0 0 1-2 2z",
            "M14 2v5a1 1 0 0 0 1 1h5",
            "M10 9H8",
            "M16 13H8",
            "M16 17H8",
        )
    }

    val Pencil: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Pencil",
            "M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497z",
            "m15 5 4 4",
        )
    }

    val Plus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Plus",
            "M5 12h14",
            "M12 5v14",
        )
    }

    val X: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "X",
            "M18 6 6 18",
            "m6 6 12 12",
        )
    }

    val ChevronLeft: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "ChevronLeft",
            "m15 18-6-6 6-6",
        )
    }

    val ChevronRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "ChevronRight",
            "m9 18 6-6-6-6",
        )
    }

    val MoreHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "MoreHorizontal",
            "M11 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
            "M18 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
            "M4 12a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z",
        )
    }

    val Barcode: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Barcode",
            "M3 5v14",
            "M8 5v14",
            "M12 5v14",
            "M17 5v14",
            "M21 5v14",
        )
    }

    val Fuel: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Fuel",
            "M14 13h2a2 2 0 0 1 2 2v2a2 2 0 0 0 4 0v-6.998a2 2 0 0 0-.59-1.42L18 5",
            "M14 21V5a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v16",
            "M2 21h13",
            "M3 9h11",
        )
    }

    val Receipt: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Receipt",
            "M12 17V7",
            "M16 8h-6a2 2 0 0 0 0 4h4a2 2 0 0 1 0 4H8",
            "M4 3a1 1 0 0 1 1-1 1.3 1.3 0 0 1 .7.2l.933.6a1.3 1.3 0 0 0 1.4 0l.934-.6a1.3 1.3 0 0 1 1.4 0l.933.6a1.3 1.3 0 0 0 1.4 0l.933-.6a1.3 1.3 0 0 1 1.4 0l.934.6a1.3 1.3 0 0 0 1.4 0l.933-.6A1.3 1.3 0 0 1 19 2a1 1 0 0 1 1 1v18a1 1 0 0 1-1 1 1.3 1.3 0 0 1-.7-.2l-.933-.6a1.3 1.3 0 0 0-1.4 0l-.934.6a1.3 1.3 0 0 1-1.4 0l-.933-.6a1.3 1.3 0 0 0-1.4 0l-.933.6a1.3 1.3 0 0 1-1.4 0l-.934-.6a1.3 1.3 0 0 0-1.4 0l-.933.6a1.3 1.3 0 0 1-.7.2 1 1 0 0 1-1-1z",
        )
    }

    val Settings: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Settings",
            "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
            "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        )
    }

    val History: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "History",
            "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8",
            "M3 3v5h5",
            "M12 7v5l4 2",
        )
    }

    val Ticket: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Ticket",
            "M2 9a3 3 0 0 1 0 6v2a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-2a3 3 0 0 1 0-6V7a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2Z",
            "M13 5v2",
            "M13 17v2",
            "M13 11v2",
        )
    }

    val Chart: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Chart",
            "M3 3v16a2 2 0 0 0 2 2h16",
            "M18 17V9",
            "M13 17V5",
            "M8 17v-3",
        )
    }

    val Check: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Check",
            "M20 6 9 17l-5-5",
        )
    }

    val Trash: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "Trash",
            "M10 11v6",
            "M14 11v6",
            "M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6",
            "M3 6h18",
            "M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2",
        )
    }

    val TriangleAlert: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        icon(
            "TriangleAlert",
            "m21.73 18-8-14a2 2 0 0 0-3.48 0l-8 14A2 2 0 0 0 4 21h16a2 2 0 0 0 1.73-3",
            "M12 9v4",
            "M12 17h.01",
        )
    }
}

package com.example.tiketfuel.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val TiketfuelShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** White panel that slides up from the bottom of the page: only the top corners are round. */
val PanelTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** Suggested-voucher card and the rows of the choose screens. */
val BigCardShape = RoundedCornerShape(24.dp)

/** Icon tile of a row (history, voucher list, choices). */
val TileShape = RoundedCornerShape(12.dp)

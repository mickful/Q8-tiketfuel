package com.example.tiketfuel.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tiketfuel.R
import com.example.tiketfuel.ui.icons.Lucide
import com.example.tiketfuel.ui.theme.BigCardShape
import com.example.tiketfuel.ui.theme.TileShape
import com.example.tiketfuel.ui.theme.TiketfuelTheme

/** Round icon button: 44dp circle inside a 48dp touch target. [contentDescription] is mandatory. */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = contentDescription, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = content, modifier = Modifier.size(22.dp))
        }
    }
}

/** Back button on the page background: translucent circle. */
@Composable
fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val palette = TiketfuelTheme.palette
    RoundIconButton(
        icon = Lucide.ChevronLeft,
        contentDescription = stringResource(R.string.back),
        onClick = onBack,
        container = palette.onBackground.copy(alpha = TRANSLUCENT_ALPHA),
        content = palette.onBackground,
        modifier = modifier,
    )
}

/** Opacity of the translucent buttons drawn over the page. */
const val TRANSLUCENT_ALPHA = 0.12f

/** Wide rounded button, 52dp tall at least, with an optional leading icon. */
@Composable
fun ActionButton(
    text: String,
    onClick: () -> Unit,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = content,
) {
    Row(
        modifier
            .heightIn(min = 52.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = content)
    }
}

/** Filter or option pill: at least 48dp tall; the selected one is filled and announced as selected. */
@Composable
fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TiketfuelTheme.statusColors
    val background = if (selected) colors.pillSelected else colors.palette.line
    val content = if (selected) colors.onPillSelected else colors.palette.text
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = content,
        )
    }
}

/** Rounded square tile with an icon, used in lists and choices. */
@Composable
fun IconTile(icon: ImageVector, container: Color, content: Color, modifier: Modifier = Modifier, size: Int = 40) {
    Box(
        modifier.size(size.dp).clip(TileShape).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size((size / 2).dp))
    }
}

/** One choice of a choose screen: 52dp icon tile, title, subtitle, chevron. [dark] draws it on the card color. */
@Composable
fun ChoiceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = TiketfuelTheme.palette
    val container = if (dark) palette.card else palette.surface
    val onContainer = if (dark) palette.onCard else palette.text
    val onSecondary = if (dark) palette.onCardSecondary else palette.textSecondary
    val tile = if (dark) palette.cardButton else palette.background
    val onTile = if (dark) palette.onCardButton else palette.onBackground
    Row(
        modifier
            .fillMaxWidth()
            .clip(BigCardShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        IconTile(icon, tile, onTile, size = 52)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = onContainer)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = onSecondary)
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = onSecondary)
    }
}

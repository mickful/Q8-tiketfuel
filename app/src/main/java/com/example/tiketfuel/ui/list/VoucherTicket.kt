package com.example.tiketfuel.ui.list

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tiketfuel.R
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.formatDate
import com.example.tiketfuel.ui.common.formatDateShort
import com.example.tiketfuel.ui.common.perforation
import com.example.tiketfuel.ui.common.statusLabel
import com.example.tiketfuel.ui.theme.EXHAUSTED_ROW_ALPHA
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.amountStyle
import java.time.LocalDate

private val MatrixWidth = 96.dp

/**
 * A voucher as a ticket: coloured matrix with the face value on the left, perforation, data on the right.
 * Height is a minimum, not fixed, so larger system text makes the ticket taller instead of clipping.
 */
@Composable
fun VoucherTicket(item: VoucherListItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TiketfuelTheme.statusColors
    val style = colors.of(item.status)
    val exhausted = item.status == VoucherStatus.EXHAUSTED
    // Exhausted rows fade as a whole and use the primary text color everywhere (contrast checked in tests).
    val labelColor = if (exhausted) colors.palette.text else style.label
    val secondaryColor = if (exhausted) colors.palette.text else MaterialTheme.colorScheme.onSurfaceVariant
    val statusText = statusLabel(item.status)
    val description = stringResource(
        R.string.ticket_description,
        euro(item.valueCents),
        euro(item.remainingCents),
        formatDate(item.expiresOn),
        statusText,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (exhausted) EXHAUSTED_ROW_ALPHA else 1f)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            }
            .heightIn(min = 112.dp)
            .height(IntrinsicSize.Min)
            .perforation(MatrixWidth, colors.punch),
    ) {
        Box(
            modifier = Modifier.width(MatrixWidth).fillMaxHeight().background(style.matrix),
            contentAlignment = Alignment.Center,
        ) {
            FaceValue(item.valueCents, style.onMatrix)
        }
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                item.maskedPin,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                statusText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = labelColor,
            )
            Text(
                euro(item.remainingCents),
                style = amountStyle(MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, lineHeight = 30.sp)),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(R.string.list_expires_short, formatDateShort(item.expiresOn)),
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryColor,
            )
        }
    }
}

/** Face value of the voucher, capped so it still fits the matrix at large system text sizes. */
@Composable
private fun FaceValue(valueCents: Long, color: Color) {
    val whole = if (valueCents % 100 == 0L) (valueCents / 100).toString() else Money.format(valueCents)
    val fontScale = LocalDensity.current.fontScale
    val size = (28f * minOf(fontScale, 1.3f) / fontScale).sp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            whole,
            style = amountStyle(MaterialTheme.typography.headlineMedium.copy(fontSize = size, lineHeight = size * 1.15f)),
            color = color,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
        )
        Text("€", style = MaterialTheme.typography.titleMedium, color = color)
    }
}

/** Filter pill: at least 48dp tall; the selected one is filled and announced as selected. */
@Composable
fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TiketfuelTheme.statusColors
    val background = if (selected) colors.pillSelected else MaterialTheme.colorScheme.surface
    val content = if (selected) colors.onPillSelected else MaterialTheme.colorScheme.onSurface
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

// Invented data only.
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VoucherTicketLightPreview() = TicketPreview(dark = false)

@Preview(showBackground = true, widthDp = 360, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoucherTicketDarkPreview() = TicketPreview(dark = true)

@Composable
private fun TicketPreview(dark: Boolean) {
    val today = LocalDate.of(2027, 6, 1)
    TiketfuelTheme(darkTheme = dark) {
        Column(
            Modifier.background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            VoucherTicket(VoucherListItem(1, "•••• •••• 3333", 3240, 5000, today.plusDays(10), VoucherStatus.EXPIRING), {})
            VoucherTicket(VoucherListItem(2, "•••• •••• 6666", 5000, 5000, today.plusDays(400), VoucherStatus.ACTIVE), {})
            VoucherTicket(VoucherListItem(3, "•••• •••• 9999", 1500, 5000, today.minusDays(3), VoucherStatus.EXPIRED), {})
            VoucherTicket(VoucherListItem(4, "•••• •••• 0000", 0, 10000, today.plusDays(100), VoucherStatus.EXHAUSTED), {})
        }
    }
}

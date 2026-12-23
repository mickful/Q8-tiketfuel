package com.example.tiketfuel.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tiketfuel.R
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.common.IconTile
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.formatDate
import com.example.tiketfuel.ui.common.formatDateShort
import com.example.tiketfuel.ui.common.shortPin
import com.example.tiketfuel.ui.common.statusLabel
import com.example.tiketfuel.ui.icons.Lucide
import com.example.tiketfuel.ui.theme.EXHAUSTED_ROW_ALPHA
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.amountStyle

/**
 * A voucher in the "Tutti i buoni" panel: ticket icon tile colored by status, remaining credit,
 * masked PIN and expiry, face value on the right. Exhausted rows fade as a whole.
 */
@Composable
fun VoucherRow(item: VoucherListItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = TiketfuelTheme.statusColors
    val palette = colors.palette
    val style = colors.of(item.status)
    val exhausted = item.status == VoucherStatus.EXHAUSTED
    // Exhausted rows use the primary text color everywhere (contrast checked in tests).
    val labelColor = if (exhausted) palette.text else style.label
    val secondaryColor = if (exhausted) palette.text else palette.textSecondary
    val statusText = statusLabel(item.status)
    val description = stringResource(
        R.string.home_row_description,
        euro(item.valueCents),
        euro(item.remainingCents),
        formatDate(item.expiresOn),
        statusText,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (exhausted) EXHAUSTED_ROW_ALPHA else 1f)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
            }
            .heightIn(min = 64.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(Lucide.Ticket, container = style.matrix, content = style.onMatrix)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    euro(item.remainingCents),
                    style = amountStyle(MaterialTheme.typography.titleMedium),
                    color = palette.text,
                )
                if (item.status != VoucherStatus.ACTIVE) {
                    Text(
                        statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = labelColor,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            Text(
                stringResource(R.string.home_row_pin_expires, shortPin(item.maskedPin), formatDateShort(item.expiresOn)),
                style = MaterialTheme.typography.bodySmall,
                color = secondaryColor,
            )
        }
        Text(
            stringResource(R.string.home_row_value, euro(item.valueCents)),
            style = MaterialTheme.typography.bodyMedium,
            color = secondaryColor,
        )
    }
}

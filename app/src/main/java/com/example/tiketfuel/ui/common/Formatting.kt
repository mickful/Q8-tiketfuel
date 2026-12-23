package com.example.tiketfuel.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.example.tiketfuel.R
import com.example.tiketfuel.domain.AmountError
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherPin
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

private val shortDateFormatter = DateTimeFormatter.ofPattern("dd/MM/yy")

fun formatDate(date: LocalDate): String = date.format(dateFormatter)

fun formatDateShort(date: LocalDate): String = date.format(shortDateFormatter)

@Composable
fun euro(cents: Long): String = stringResource(R.string.amount_eur, Money.format(cents))

@Composable
fun statusLabel(status: VoucherStatus): String = stringResource(
    when (status) {
        VoucherStatus.ACTIVE -> R.string.status_active
        VoucherStatus.EXPIRING -> R.string.status_expiring
        VoucherStatus.EXPIRED -> R.string.status_expired
        VoucherStatus.EXHAUSTED -> R.string.status_exhausted
    }
)

/** Color of the status label on a card (surface) background. */
@Composable
fun statusColor(status: VoucherStatus): Color = TiketfuelTheme.statusColors.of(status).label

@Composable
fun pinErrorText(error: VoucherPin.PinError): String = stringResource(
    when (error) {
        VoucherPin.PinError.REQUIRED -> R.string.error_pin_required
        VoucherPin.PinError.NOT_DIGITS -> R.string.error_pin_digits
        VoucherPin.PinError.WRONG_LENGTH -> R.string.error_pin_length
    }
)

/** [maxCents] fills the "maximum allowed" message for [AmountError.ABOVE_VALUE]. */
@Composable
fun amountErrorText(error: AmountError, maxCents: Long? = null): String = when (error) {
    AmountError.REQUIRED -> stringResource(R.string.error_amount_required)
    AmountError.NOT_A_NUMBER -> stringResource(R.string.error_amount_not_a_number)
    AmountError.TOO_MANY_DECIMALS -> stringResource(R.string.error_amount_decimals)
    AmountError.TOO_LARGE -> stringResource(R.string.error_amount_too_large)
    AmountError.NOT_POSITIVE -> stringResource(R.string.error_value_not_positive)
    AmountError.NEGATIVE -> stringResource(R.string.error_remaining_negative)
    AmountError.ABOVE_VALUE -> stringResource(R.string.error_remaining_above_value, euro(maxCents ?: 0))
}

/** "•••• 1234" from a masked PIN: only the last four digits, never the whole PIN. */
fun shortPin(masked: String): String = "•••• " + masked.takeLast(4)

private val longDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ITALIAN)

/** "31 maggio 2027". */
fun formatDateLong(date: LocalDate): String = date.format(longDateFormatter)

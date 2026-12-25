package com.tollot.tiketfuel.ui.detail

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tollot.tiketfuel.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import com.tollot.tiketfuel.data.canDeleteRemaining
import com.tollot.tiketfuel.ui.common.amountErrorText
import com.tollot.tiketfuel.data.db.MovementField
import com.tollot.tiketfuel.data.db.MovementKind
import com.tollot.tiketfuel.data.db.VoucherMovement
import com.tollot.tiketfuel.domain.Money
import com.tollot.tiketfuel.domain.VoucherStatus
import com.tollot.tiketfuel.ui.common.ActionButton
import com.tollot.tiketfuel.ui.common.BackButton
import com.tollot.tiketfuel.ui.common.IconTile
import com.tollot.tiketfuel.ui.common.RoundIconButton
import com.tollot.tiketfuel.ui.common.TRANSLUCENT_ALPHA
import com.tollot.tiketfuel.ui.common.euro
import com.tollot.tiketfuel.ui.common.formatDate
import com.tollot.tiketfuel.ui.common.formatDateLong
import com.tollot.tiketfuel.ui.common.shortPin
import com.tollot.tiketfuel.ui.icons.Lucide
import com.tollot.tiketfuel.ui.theme.HugeAmountStyle
import com.tollot.tiketfuel.ui.theme.amountStyle
import com.tollot.tiketfuel.ui.theme.PanelTopShape
import com.tollot.tiketfuel.ui.theme.TiketfuelTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun VoucherDetailScreen(
    viewModel: VoucherDetailViewModel,
    onBack: () -> Unit,
    onShowCode: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onRemaining: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    VoucherDetailContent(
        state = state,
        onBack = onBack,
        onShowCode = onShowCode,
        onEdit = onEdit,
        onRemaining = onRemaining,
        onRequestDelete = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
        correctionActions = CorrectionActions(
            onOpen = viewModel::openCorrection,
            onEdit = viewModel::startEditMovement,
            onDelete = viewModel::startDeleteMovement,
            onInput = viewModel::onCorrectionInput,
            onSave = viewModel::saveCorrection,
            onCancel = viewModel::cancelCorrection,
        ),
    )
}

@Composable
fun VoucherDetailContent(
    state: VoucherDetailUiState,
    onBack: () -> Unit = {},
    onShowCode: (Long) -> Unit = {},
    onEdit: (Long) -> Unit = {},
    onRemaining: (Long) -> Unit = {},
    onRequestDelete: () -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onCancelDelete: () -> Unit = {},
    correctionActions: CorrectionActions = CorrectionActions(),
) {
    val palette = TiketfuelTheme.palette
    Scaffold(containerColor = palette.background) { padding ->
        val details = state.details
        BoxWithConstraints(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            val panelMinHeight = (maxHeight - 300.dp).coerceAtLeast(160.dp)
            Column(Modifier.fillMaxSize()) {
                when {
                    state.isLoading -> {
                        BackButton(onBack, Modifier.padding(start = 12.dp, top = 8.dp))
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    }

                    details == null -> {
                        BackButton(onBack, Modifier.padding(start = 12.dp, top = 8.dp))
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (state.notFound) Text(stringResource(R.string.voucher_not_found), color = palette.onBackground)
                        }
                    }

                    else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        TopRow(details.id, onBack, onEdit, onRequestDelete)
                        Hero(details, state.today, onShowCode, onRemaining)
                        Spacer(Modifier.height(24.dp))
                        UsagePanel(details, state.movements, state.today, panelMinHeight, correctionActions.onOpen)
                    }
                }
            }
        }

        if (state.confirmingDelete && details != null) {
            AlertDialog(
                onDismissRequest = onCancelDelete,
                title = { Text(stringResource(R.string.detail_delete_title)) },
                text = {
                    Text(stringResource(R.string.detail_delete_message, details.maskedPin, euro(details.remainingCents)))
                },
                confirmButton = {
                    TextButton(onClick = onConfirmDelete) {
                        Text(stringResource(R.string.detail_delete_confirm), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = onCancelDelete) { Text(stringResource(R.string.cancel)) } },
            )
        }

        val correction = state.correction
        if (correction != null && details != null) {
            CorrectionDialog(correction, details.remainingCents, details.valueCents, state.today, correctionActions)
        }
    }
}

/** Back on the left, "..." with Modifica / Elimina on the right. */
@Composable
private fun TopRow(id: Long, onBack: () -> Unit, onEdit: (Long) -> Unit, onDelete: () -> Unit) {
    val palette = TiketfuelTheme.palette
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackButton(onBack)
        Spacer(Modifier.weight(1f))
        Box {
            RoundIconButton(
                icon = Lucide.MoreHorizontal,
                contentDescription = stringResource(R.string.detail_more),
                onClick = { menuOpen = true },
                container = palette.onBackground.copy(alpha = TRANSLUCENT_ALPHA),
                content = palette.onBackground,
            )
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_edit)) },
                    onClick = { menuOpen = false; onEdit(id) },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.detail_delete), color = MaterialTheme.colorScheme.error) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

/** Title line, huge remaining credit, progress bar, expiry and the two main buttons. */
@Composable
private fun Hero(details: VoucherDetails, today: LocalDate, onShowCode: (Long) -> Unit, onRemaining: (Long) -> Unit) {
    val palette = TiketfuelTheme.palette
    val whole = if (details.valueCents % 100 == 0L) (details.valueCents / 100).toString() else Money.format(details.valueCents)
    val progressText = stringResource(R.string.detail_progress_description, euro(details.remainingCents), euro(details.valueCents))
    val fraction = if (details.valueCents > 0) (details.remainingCents.toFloat() / details.valueCents).coerceIn(0f, 1f) else 0f
    Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.detail_title_line, stringResource(R.string.amount_eur, whole), shortPin(details.maskedPin)),
            style = MaterialTheme.typography.labelLarge,
            color = palette.onBackground,
        )
        Text(
            euro(details.remainingCents),
            style = HugeAmountStyle,
            color = palette.onBackground,
            maxLines = 1,
            softWrap = false,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(palette.onBackground.copy(alpha = 0.18f))
                .semantics { contentDescription = progressText },
        ) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(CircleShape).background(palette.onBackground))
        }
        Text(
            expiryText(details, today),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onBackground,
        )
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton(
                text = stringResource(R.string.detail_code_button),
                icon = Lucide.Barcode,
                iconTint = palette.cardButton,
                onClick = { onShowCode(details.id) },
                container = palette.card,
                content = palette.onCard,
                modifier = Modifier.weight(1f),
            )
            ActionButton(
                text = stringResource(R.string.detail_remaining_button),
                icon = Lucide.Fuel,
                onClick = { onRemaining(details.id) },
                container = palette.onBackground.copy(alpha = TRANSLUCENT_ALPHA),
                content = palette.onBackground,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** "Scade il 31 maggio 2027 · tra N giorni", or the status in words once expired or used up. */
@Composable
private fun expiryText(details: VoucherDetails, today: LocalDate): String {
    val date = formatDateLong(details.expiresOn)
    val days = ChronoUnit.DAYS.between(today, details.expiresOn).toInt()
    return when {
        details.status == VoucherStatus.EXPIRED -> stringResource(R.string.detail_expired_on, date)
        details.status == VoucherStatus.EXHAUSTED -> stringResource(R.string.detail_exhausted_expires, date)
        days <= 0 -> stringResource(R.string.detail_expires_today, date)
        else -> pluralStringResource(R.plurals.detail_expires_in, days, date, days)
    }
}

/** White panel: the "Utilizzi" history, then the optional S/N and purchase date. */
@Composable
private fun UsagePanel(
    details: VoucherDetails,
    movements: List<VoucherMovement>,
    today: LocalDate,
    minHeight: Dp,
    onMovementClick: (VoucherMovement) -> Unit,
) {
    val palette = TiketfuelTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(PanelTopShape)
            .background(palette.surface)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
    ) {
        HistorySection(movements, today, onMovementClick)
        if (details.serialNumber != null || details.purchasedOn != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.detail_details_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                details.serialNumber?.let { GridCell(stringResource(R.string.detail_serial), it, Modifier.weight(1f)) }
                details.purchasedOn?.let {
                    GridCell(stringResource(R.string.detail_purchased_short), formatDate(it), Modifier.weight(1f))
                }
            }
        }
    }
}

/** At most this many movements are shown until "Mostra tutti". */
private const val HISTORY_LIMIT = 5

private val shortDayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)
private val shortDayYearFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ITALIAN)

/** "Utilizzi": the history of the voucher, most recent first, last 5 until "Mostra tutti". */
@Composable
private fun HistorySection(movements: List<VoucherMovement>, today: LocalDate, onMovementClick: (VoucherMovement) -> Unit) {
    var showAll by remember { mutableStateOf(false) }
    val shown = if (showAll) movements else movements.take(HISTORY_LIMIT)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.history_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Column(Modifier.fillMaxWidth()) {
            if (movements.isEmpty()) {
                Text(
                    stringResource(R.string.history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            shown.forEachIndexed { index, movement ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                MovementRow(movement, today, onMovementClick)
            }
            if (movements.size > HISTORY_LIMIT) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TextButton(
                    onClick = { showAll = !showAll },
                    modifier = Modifier.heightIn(min = 48.dp).fillMaxWidth(),
                ) {
                    Text(stringResource(if (showAll) R.string.history_show_less else R.string.history_show_all))
                }
            }
        }
    }
}

@Composable
private fun MovementRow(movement: VoucherMovement, today: LocalDate, onClick: (VoucherMovement) -> Unit) {
    val label = stringResource(
        when (movement.kind) {
            MovementKind.ADDED -> R.string.history_added
            MovementKind.RECEIPT -> R.string.history_receipt
            MovementKind.MANUAL -> R.string.history_manual
            MovementKind.EXHAUSTED -> R.string.history_exhausted
            MovementKind.EDITED -> R.string.history_edited
        }
    )
    val day = shortDay(movement.occurredOn, today)
    val change = if (movement.kind == MovementKind.EDITED) editedText(movement) else null
    val amount = movement.amountCents?.let { cents ->
        when {
            movement.kind == MovementKind.ADDED -> euro(cents)
            cents < 0 -> stringResource(R.string.history_amount_minus, euro(-cents))
            else -> stringResource(R.string.history_amount_plus, euro(cents))
        }
    }
    val clickable = if (movement.canDeleteRemaining()) {
        val description = stringResource(R.string.correction_row_description, day)
        Modifier.clickable(role = Role.Button, onClickLabel = description) { onClick(movement) }
    } else {
        Modifier
    }
    Row(
        Modifier.fillMaxWidth().then(clickable).heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(
            when (movement.kind) {
                MovementKind.RECEIPT -> Lucide.Receipt
                MovementKind.EXHAUSTED -> Lucide.Check
                MovementKind.MANUAL, MovementKind.EDITED -> Lucide.Pencil
                MovementKind.ADDED -> Lucide.Plus
            },
            container = TiketfuelTheme.palette.line,
            content = TiketfuelTheme.palette.text,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.history_row_label, day, label),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (change != null) {
                Text(change, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (amount != null) {
            Text(
                amount,
                style = amountStyle(MaterialTheme.typography.titleSmall),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun shortDay(date: LocalDate, today: LocalDate): String =
    date.format(if (date.year == today.year) shortDayFormatter else shortDayYearFormatter)

@Composable
private fun movementLabel(kind: MovementKind): String = stringResource(
    when (kind) {
        MovementKind.ADDED -> R.string.history_added
        MovementKind.RECEIPT -> R.string.history_receipt
        MovementKind.MANUAL -> R.string.history_manual
        MovementKind.EXHAUSTED -> R.string.history_exhausted
        MovementKind.EDITED -> R.string.history_edited
    }
)

@Composable
private fun signedAmount(cents: Long): String =
    if (cents < 0) stringResource(R.string.history_amount_minus, euro(-cents))
    else stringResource(R.string.history_amount_plus, euro(cents))

/** Callbacks of the correction of a history movement. */
data class CorrectionActions(
    val onOpen: (VoucherMovement) -> Unit = {},
    val onEdit: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onInput: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onCancel: () -> Unit = {},
)

/** Modifica / Elimina, then the edit field or the delete confirmation. Only dates and amounts, never the PIN. */
@Composable
private fun CorrectionDialog(
    correction: MovementCorrection,
    remainingCents: Long,
    valueCents: Long,
    today: LocalDate,
    actions: CorrectionActions,
) {
    val movement = correction.movement
    val day = shortDay(movement.occurredOn, today)
    val amount = signedAmount(movement.amountCents ?: 0L)
    val errorText = when (correction.error) {
        CorrectionError.BELOW_ZERO -> stringResource(R.string.correction_error_below_zero)
        CorrectionError.ABOVE_VALUE -> stringResource(R.string.correction_error_above_value)
        null -> null
    }
    val buttonModifier = Modifier.heightIn(min = 48.dp)
    when (correction.step) {
        MovementCorrection.Step.CHOOSE -> AlertDialog(
            onDismissRequest = actions.onCancel,
            title = { Text(stringResource(R.string.correction_choose_title, day)) },
            text = { Text(stringResource(R.string.correction_choose_text, movementLabel(movement.kind), amount)) },
            confirmButton = {
                Row {
                    if (correction.canEdit) {
                        TextButton(onClick = actions.onEdit, modifier = buttonModifier) {
                            Text(stringResource(R.string.correction_edit))
                        }
                    }
                    TextButton(onClick = actions.onDelete, modifier = buttonModifier) {
                        Text(stringResource(R.string.correction_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onCancel, modifier = buttonModifier) { Text(stringResource(R.string.cancel)) }
            },
        )

        MovementCorrection.Step.EDIT -> AlertDialog(
            onDismissRequest = actions.onCancel,
            title = { Text(stringResource(R.string.correction_edit_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = correction.input,
                        onValueChange = actions.onInput,
                        label = { Text(stringResource(R.string.correction_edit_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = correction.inputError != null || errorText != null,
                        supportingText = (correction.inputError?.let { amountErrorText(it, valueCents) } ?: errorText)
                            ?.let { { Text(it) } },
                        singleLine = true,
                    )
                    correction.newRemainingCents?.let {
                        Text(
                            stringResource(R.string.correction_preview, euro(remainingCents), euro(it)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = actions.onSave, enabled = correction.error == null, modifier = buttonModifier) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onCancel, modifier = buttonModifier) { Text(stringResource(R.string.cancel)) }
            },
        )

        MovementCorrection.Step.DELETE -> AlertDialog(
            onDismissRequest = actions.onCancel,
            title = { Text(stringResource(R.string.correction_delete_title)) },
            text = {
                Text(
                    errorText ?: stringResource(
                        R.string.correction_delete_text,
                        day,
                        amount,
                        euro(remainingCents),
                        euro(correction.newRemainingCents ?: remainingCents),
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = actions.onSave, enabled = correction.error == null, modifier = buttonModifier) {
                    Text(stringResource(R.string.correction_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onCancel, modifier = buttonModifier) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** "scadenza 16/12/2028 → 18/12/2028" or "valore 50,00 € → 100,00 €"; null if the data is incomplete. */
@Composable
private fun editedText(movement: VoucherMovement): String? {
    val old = movement.oldValue ?: return null
    val new = movement.newValue ?: return null
    return when (movement.field) {
        MovementField.EXPIRY -> stringResource(
            R.string.history_edited_expiry,
            formatDate(LocalDate.ofEpochDay(old)),
            formatDate(LocalDate.ofEpochDay(new)),
        )
        MovementField.VALUE -> stringResource(R.string.history_edited_value, euro(old), euro(new))
        null -> null
    }
}

@Composable
private fun GridCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    }
}

// Invented data only.
@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun VoucherDetailLightPreview() = DetailPreview(dark = false)

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun VoucherDetailEmptyHistoryPreview() = DetailPreview(dark = false, withMovements = false)

@Preview(showBackground = true, widthDp = 360, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoucherDetailDarkPreview() = DetailPreview(dark = true)

@Composable
private fun DetailPreview(dark: Boolean, withMovements: Boolean = true) {
    TiketfuelTheme(darkTheme = dark) {
        VoucherDetailContent(
            VoucherDetailUiState(
                isLoading = false,
                details = VoucherDetails(
                    id = 1,
                    maskedPin = "•••• •••• 3333",
                    valueCents = 5000,
                    remainingCents = 3240,
                    expiresOn = LocalDate.of(2027, 6, 11),
                    status = VoucherStatus.EXPIRING,
                    serialNumber = "SN-0001",
                    purchasedOn = null,
                ),
                movements = if (withMovements) previewMovements else emptyList(),
                today = LocalDate.of(2026, 12, 22),
            ),
        )
    }
}

private val previewMovements = listOf(
    VoucherMovement(5, 1, MovementKind.EDITED, LocalDate.of(2026, 12, 22), 5, field = MovementField.EXPIRY,
        oldValue = LocalDate.of(2027, 6, 10).toEpochDay(), newValue = LocalDate.of(2027, 6, 11).toEpochDay()),
    VoucherMovement(4, 1, MovementKind.MANUAL, LocalDate.of(2026, 12, 22), 4, amountCents = 760),
    VoucherMovement(3, 1, MovementKind.RECEIPT, LocalDate.of(2026, 12, 21), 3, amountCents = -3501),
    VoucherMovement(2, 1, MovementKind.EDITED, LocalDate.of(2026, 12, 20), 2, field = MovementField.VALUE,
        oldValue = 5000, newValue = 10000),
    VoucherMovement(1, 1, MovementKind.ADDED, LocalDate.of(2026, 12, 19), 1, amountCents = 5000),
    VoucherMovement(0, 1, MovementKind.ADDED, LocalDate.of(2025, 11, 2), 0, amountCents = 5000),
)

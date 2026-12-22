package com.example.tiketfuel.ui.detail

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.data.db.MovementField
import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.data.db.VoucherMovement
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.common.amountErrorText
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.formatDate
import com.example.tiketfuel.ui.common.perforation
import com.example.tiketfuel.ui.common.statusLabel
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.amountStyle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun VoucherDetailScreen(
    viewModel: VoucherDetailViewModel,
    onBack: () -> Unit,
    onShowCode: (Long) -> Unit,
    onEdit: (Long) -> Unit,
    onReceipt: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    VoucherDetailContent(
        state = state,
        onBack = onBack,
        onShowCode = onShowCode,
        onEdit = onEdit,
        onReceipt = onReceipt,
        onStartRemainingEdit = viewModel::startRemainingEdit,
        onRemainingInput = viewModel::onRemainingInput,
        onSaveRemaining = viewModel::saveRemaining,
        onCancelRemainingEdit = viewModel::cancelRemainingEdit,
        onRequestDelete = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
    )
}

@Composable
fun VoucherDetailContent(
    state: VoucherDetailUiState,
    onBack: () -> Unit = {},
    onShowCode: (Long) -> Unit = {},
    onEdit: (Long) -> Unit = {},
    onReceipt: (Long) -> Unit = {},
    onStartRemainingEdit: () -> Unit = {},
    onRemainingInput: (String) -> Unit = {},
    onSaveRemaining: () -> Unit = {},
    onCancelRemainingEdit: () -> Unit = {},
    onRequestDelete: () -> Unit = {},
    onConfirmDelete: () -> Unit = {},
    onCancelDelete: () -> Unit = {},
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        val details = state.details
        Column(Modifier.fillMaxSize().padding(padding)) {
            BackButton(onBack, Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp))
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                details == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.notFound) Text(stringResource(R.string.voucher_not_found))
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    VoucherCard(details)
                    HistorySection(state.movements, state.today)

                    PillButton(
                        text = stringResource(R.string.detail_show_code),
                        filled = true,
                        onClick = { onShowCode(details.id) },
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    // One button, two ways to update the remaining credit.
                    var updateMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        PillButton(
                            text = stringResource(R.string.detail_update_remaining),
                            filled = false,
                            onClick = { updateMenuOpen = true },
                        )
                        DropdownMenu(expanded = updateMenuOpen, onDismissRequest = { updateMenuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.detail_receipt)) },
                                onClick = { updateMenuOpen = false; onReceipt(details.id) },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.detail_remaining_manual)) },
                                onClick = { updateMenuOpen = false; onStartRemainingEdit() },
                            )
                        }
                    }
                    PillButton(
                        text = stringResource(R.string.detail_edit),
                        filled = false,
                        onClick = { onEdit(details.id) },
                    )
                    PillButton(
                        text = stringResource(R.string.detail_delete),
                        filled = false,
                        contentColor = MaterialTheme.colorScheme.error,
                        onClick = onRequestDelete,
                    )
                }
            }
        }

        val edit = state.remainingEdit
        if (edit != null && details != null) {
            AlertDialog(
                onDismissRequest = onCancelRemainingEdit,
                title = { Text(stringResource(R.string.detail_remaining_title)) },
                text = {
                    OutlinedTextField(
                        value = edit.input,
                        onValueChange = onRemainingInput,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = edit.error != null,
                        supportingText = edit.error?.let { { Text(amountErrorText(it, details.valueCents)) } },
                        singleLine = true,
                    )
                },
                confirmButton = { TextButton(onClick = onSaveRemaining) { Text(stringResource(R.string.save)) } },
                dismissButton = { TextButton(onClick = onCancelRemainingEdit) { Text(stringResource(R.string.cancel)) } },
            )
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
    }
}

/** Round back button, 48dp. */
@Composable
private fun BackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.back)
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onBack),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * One card: accent top (face value, status, remaining), horizontal perforation, 2-column grid.
 * The bottom part is a Column of sections after the grid, so more sections can be appended.
 */
@Composable
private fun VoucherCard(details: VoucherDetails) {
    val colors = TiketfuelTheme.statusColors
    val onAccent = MaterialTheme.colorScheme.onPrimary
    var topHeightPx by remember { mutableIntStateOf(0) }
    val whole = if (details.valueCents % 100 == 0L) (details.valueCents / 100).toString() else Money.format(details.valueCents)
    val statusText = statusLabel(details.status)
    val description = stringResource(
        R.string.detail_card_description,
        euro(details.valueCents),
        euro(details.remainingCents),
        formatDate(details.expiresOn),
        statusText,
    )
    // 56sp: Android scales large sizes less than small ones, so no extra cap is needed at 1.3x.
    val amountSize = 56.sp

    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surface)
            .perforation(with(LocalDensity.current) { topHeightPx.toDp() }, colors.punch, vertical = false),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .onSizeChanged { topHeightPx = it.height }
                .semantics(mergeDescendants = true) { contentDescription = description }
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.detail_card_title, stringResource(R.string.amount_eur, whole)),
                    style = MaterialTheme.typography.titleMedium,
                    color = onAccent,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    statusText.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = onAccent,
                )
            }
            Text(
                euro(details.remainingCents),
                style = amountStyle(MaterialTheme.typography.displayMedium.copy(fontSize = amountSize, lineHeight = amountSize * 1.1f)),
                color = onAccent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
            Text(
                stringResource(R.string.detail_remaining_expires, formatDate(details.expiresOn)),
                style = MaterialTheme.typography.bodyMedium,
                color = onAccent,
            )
        }
        // Bottom part: a Column of sections, grid first.
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            val empty = stringResource(R.string.detail_empty_value)
            Row(Modifier.fillMaxWidth()) {
                GridCell(stringResource(R.string.detail_pin), details.maskedPin, Modifier.weight(1f))
                GridCell(stringResource(R.string.detail_value), euro(details.valueCents), Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth()) {
                GridCell(stringResource(R.string.detail_serial), details.serialNumber ?: empty, Modifier.weight(1f))
                GridCell(
                    stringResource(R.string.detail_purchased_short),
                    details.purchasedOn?.let { formatDate(it) } ?: empty,
                    Modifier.weight(1f),
                )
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
private fun HistorySection(movements: List<VoucherMovement>, today: LocalDate) {
    var showAll by remember { mutableStateOf(false) }
    val shown = if (showAll) movements else movements.take(HISTORY_LIMIT)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.history_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 4.dp),
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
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
                MovementRow(movement, today)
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
private fun MovementRow(movement: VoucherMovement, today: LocalDate) {
    val label = stringResource(
        when (movement.kind) {
            MovementKind.ADDED -> R.string.history_added
            MovementKind.RECEIPT -> R.string.history_receipt
            MovementKind.MANUAL -> R.string.history_manual
            MovementKind.EDITED -> R.string.history_edited
        }
    )
    val day = movement.occurredOn.format(if (movement.occurredOn.year == today.year) shortDayFormatter else shortDayYearFormatter)
    val change = if (movement.kind == MovementKind.EDITED) editedText(movement) else null
    val amount = movement.amountCents?.let { cents ->
        when {
            movement.kind == MovementKind.ADDED -> euro(cents)
            cents < 0 -> stringResource(R.string.history_amount_minus, euro(-cents))
            else -> stringResource(R.string.history_amount_plus, euro(cents))
        }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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

/** Pill button at least 56dp tall: filled uses the high-contrast pill colors, otherwise surface with a border. */
@Composable
private fun PillButton(
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.Unspecified,
) {
    val colors = TiketfuelTheme.statusColors
    val background = if (filled) colors.pillSelected else MaterialTheme.colorScheme.surface
    val content = when {
        filled -> colors.onPillSelected
        contentColor != Color.Unspecified -> contentColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (filled) Modifier else Modifier.border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = content,
        )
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

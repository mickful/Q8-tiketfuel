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
                    // Extension point: the "Utilizzi" section (add-voucher-history) goes right here,
                    // below the card, without changing the structure.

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

@Preview(showBackground = true, widthDp = 360, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoucherDetailDarkPreview() = DetailPreview(dark = true)

@Composable
private fun DetailPreview(dark: Boolean) {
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
            ),
        )
    }
}

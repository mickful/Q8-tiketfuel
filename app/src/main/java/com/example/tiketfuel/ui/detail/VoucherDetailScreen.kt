package com.example.tiketfuel.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.ui.common.amountErrorText
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.formatDate
import com.example.tiketfuel.ui.common.statusColor
import com.example.tiketfuel.ui.common.statusLabel

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val details = state.details
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            details == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (state.notFound) Text(stringResource(R.string.voucher_not_found))
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                InfoRow(stringResource(R.string.detail_pin), details.maskedPin, monospace = true)
                InfoRow(stringResource(R.string.detail_remaining), euro(details.remainingCents))
                InfoRow(stringResource(R.string.detail_value), euro(details.valueCents))
                InfoRow(stringResource(R.string.detail_expires), formatDate(details.expiresOn))
                InfoRow(stringResource(R.string.detail_status), statusLabel(details.status), color = statusColor(details.status))
                details.serialNumber?.let { InfoRow(stringResource(R.string.detail_serial), it) }
                details.purchasedOn?.let { InfoRow(stringResource(R.string.detail_purchased), formatDate(it)) }

                HorizontalDivider()

                Button(onClick = { onShowCode(details.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_show_code))
                }
                OutlinedButton(onClick = viewModel::startRemainingEdit, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_update_remaining))
                }
                OutlinedButton(onClick = { onReceipt(details.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_receipt))
                }
                OutlinedButton(onClick = { onEdit(details.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.detail_edit))
                }
                OutlinedButton(
                    onClick = viewModel::requestDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.detail_delete)) }
            }
        }

        val edit = state.remainingEdit
        if (edit != null && details != null) {
            AlertDialog(
                onDismissRequest = viewModel::cancelRemainingEdit,
                title = { Text(stringResource(R.string.detail_remaining_title)) },
                text = {
                    OutlinedTextField(
                        value = edit.input,
                        onValueChange = viewModel::onRemainingInput,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = edit.error != null,
                        supportingText = edit.error?.let { { Text(amountErrorText(it, details.valueCents)) } },
                        singleLine = true,
                    )
                },
                confirmButton = { TextButton(onClick = viewModel::saveRemaining) { Text(stringResource(R.string.save)) } },
                dismissButton = { TextButton(onClick = viewModel::cancelRemainingEdit) { Text(stringResource(R.string.cancel)) } },
            )
        }

        if (state.confirmingDelete && details != null) {
            AlertDialog(
                onDismissRequest = viewModel::cancelDelete,
                title = { Text(stringResource(R.string.detail_delete_title)) },
                text = {
                    Text(stringResource(R.string.detail_delete_message, details.maskedPin, euro(details.remainingCents)))
                },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmDelete) {
                        Text(stringResource(R.string.detail_delete_confirm), color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = { TextButton(onClick = viewModel::cancelDelete) { Text(stringResource(R.string.cancel)) } },
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, monospace: Boolean = false, color: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = if (monospace) FontFamily.Monospace else null,
            color = color,
        )
    }
}

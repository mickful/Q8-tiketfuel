package com.example.tiketfuel.ui.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.formatDate
import com.example.tiketfuel.ui.common.statusColor
import com.example.tiketfuel.ui.common.statusLabel
import com.example.tiketfuel.ui.scan.ScanSourceKind
import java.time.LocalDate

@Composable
fun VoucherListScreen(
    viewModel: VoucherListViewModel,
    onAdd: () -> Unit,
    onScan: (ScanSourceKind) -> Unit,
    onOpen: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshToday() }
    VoucherListContent(state = state, onAdd = onAdd, onScan = onScan, onOpen = onOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherListContent(
    state: VoucherListUiState,
    onAdd: () -> Unit,
    onScan: (ScanSourceKind) -> Unit,
    onOpen: (Long) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.list_title)) }) },
        floatingActionButton = {
            Box {
                FloatingActionButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.list_add))
                }
                // Manual entry or reading from a document (camera, image, PDF).
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_manual)) },
                        onClick = { menuOpen = false; onAdd() },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_photo)) },
                        onClick = { menuOpen = false; onScan(ScanSourceKind.PHOTO) },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_image)) },
                        onClick = { menuOpen = false; onScan(ScanSourceKind.IMAGE) },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.add_pdf)) },
                        onClick = { menuOpen = false; onScan(ScanSourceKind.PDF) },
                    )
                }
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            state.isEmpty -> Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.list_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { TotalCard(state.usableTotalCents) }
                items(state.items, key = { it.id }) { item -> VoucherRow(item, onClick = { onOpen(item.id) }) }
            }
        }
    }
}

@Composable
private fun TotalCard(totalCents: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.list_total), style = MaterialTheme.typography.labelLarge)
            Text(euro(totalCents), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun VoucherRow(item: VoucherListItem, onClick: () -> Unit) {
    val usable = item.status.isUsable
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.maskedPin,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    statusLabel(item.status),
                    color = statusColor(item.status),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (item.status == VoucherStatus.EXPIRING) FontWeight.Bold else FontWeight.Normal,
                )
            }
            Text(
                stringResource(R.string.list_remaining_of_value, euro(item.remainingCents), euro(item.valueCents)),
                style = MaterialTheme.typography.bodyLarge,
                color = if (usable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
            )
            Text(
                stringResource(R.string.list_expires, formatDate(item.expiresOn)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (item.status == VoucherStatus.EXPIRING) statusColor(item.status) else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Invented data only.
@Preview(showBackground = true)
@Composable
private fun VoucherListPreview() {
    val today = LocalDate.of(2027, 6, 1)
    MaterialTheme {
        VoucherListContent(
            state = VoucherListUiState(
                isLoading = false,
                usableTotalCents = 8240,
                items = listOf(
                    VoucherListItem(1, "•••• •••• 3333", 3240, 5000, today.plusDays(10), VoucherStatus.EXPIRING),
                    VoucherListItem(2, "•••• •••• 6666", 5000, 5000, today.plusDays(400), VoucherStatus.ACTIVE),
                    VoucherListItem(3, "•••• •••• 9999", 1500, 5000, today.minusDays(3), VoucherStatus.EXPIRED),
                    VoucherListItem(4, "•••• •••• 0000", 0, 10000, today.plusDays(100), VoucherStatus.EXHAUSTED),
                ),
            ),
            onAdd = {},
            onScan = {},
            onOpen = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VoucherListEmptyPreview() {
    MaterialTheme {
        VoucherListContent(state = VoucherListUiState(isLoading = false), onAdd = {}, onScan = {}, onOpen = {})
    }
}

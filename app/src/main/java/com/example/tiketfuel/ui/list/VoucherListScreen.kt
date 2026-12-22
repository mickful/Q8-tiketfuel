package com.example.tiketfuel.ui.list

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.scan.ScanSourceKind
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.amountStyle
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
    VoucherListContent(
        state = state,
        onAdd = onAdd,
        onScan = onScan,
        onOpen = onOpen,
        onFilter = viewModel::selectFilter,
    )
}

@Composable
fun VoucherListContent(
    state: VoucherListUiState,
    onAdd: () -> Unit,
    onScan: (ScanSourceKind) -> Unit,
    onOpen: (Long) -> Unit,
    onFilter: (VoucherFilter) -> Unit = {},
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Header(state.usableTotalCents, onAdd, onScan)
            when {
                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.isEmpty -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.list_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }

                else -> {
                    FilterRow(state.filter, onFilter)
                    if (state.isFilteredEmpty) {
                        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text(
                                stringResource(
                                    if (state.filter == VoucherFilter.EXHAUSTED) R.string.list_empty_exhausted
                                    else R.string.list_empty_expiring
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.items, key = { it.id }) { item ->
                                VoucherTicket(item, onClick = { onOpen(item.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Header(totalCents: Long, onAdd: () -> Unit, onScan: (ScanSourceKind) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.list_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                stringResource(R.string.list_total),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                euro(totalCents),
                style = amountStyle(MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, lineHeight = 46.sp)),
            )
        }
        Box {
            val addLabel = stringResource(R.string.list_add)
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClickLabel = addLabel, role = Role.Button) { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Add, contentDescription = addLabel, tint = MaterialTheme.colorScheme.onPrimary)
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
    }
}

@Composable
private fun FilterRow(selected: VoucherFilter, onFilter: (VoucherFilter) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VoucherFilter.entries.forEach { filter ->
            FilterPill(
                label = stringResource(
                    when (filter) {
                        VoucherFilter.ALL -> R.string.filter_all
                        VoucherFilter.EXPIRING -> R.string.filter_expiring
                        VoucherFilter.EXHAUSTED -> R.string.filter_exhausted
                    }
                ),
                selected = filter == selected,
                onClick = { onFilter(filter) },
            )
        }
    }
}

// Invented data only.
private fun previewState(filter: VoucherFilter = VoucherFilter.ALL): VoucherListUiState {
    val today = LocalDate.of(2027, 6, 1)
    return VoucherListUiState(
        isLoading = false,
        usableTotalCents = 8240,
        filter = filter,
        totalCount = 4,
        items = listOf(
            VoucherListItem(1, "•••• •••• 3333", 3240, 5000, today.plusDays(10), VoucherStatus.EXPIRING),
            VoucherListItem(2, "•••• •••• 6666", 5000, 5000, today.plusDays(400), VoucherStatus.ACTIVE),
            VoucherListItem(3, "•••• •••• 9999", 1500, 5000, today.minusDays(3), VoucherStatus.EXPIRED),
            VoucherListItem(4, "•••• •••• 0000", 0, 10000, today.plusDays(100), VoucherStatus.EXHAUSTED),
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun VoucherListLightPreview() = TiketfuelTheme(darkTheme = false) {
    VoucherListContent(previewState(), onAdd = {}, onScan = {}, onOpen = {})
}

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun VoucherListDarkPreview() = TiketfuelTheme(darkTheme = true) {
    VoucherListContent(previewState(), onAdd = {}, onScan = {}, onOpen = {})
}

@Preview(showBackground = true)
@Composable
private fun VoucherListEmptyPreview() = TiketfuelTheme(darkTheme = false) {
    VoucherListContent(VoucherListUiState(isLoading = false), onAdd = {}, onScan = {}, onOpen = {})
}

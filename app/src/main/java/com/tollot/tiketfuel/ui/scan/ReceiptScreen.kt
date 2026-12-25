package com.tollot.tiketfuel.ui.scan

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.tollot.tiketfuel.ui.theme.Sora
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tollot.tiketfuel.R
import com.tollot.tiketfuel.ui.common.IncreaseConfirmDialog
import com.tollot.tiketfuel.ui.icons.Lucide
import com.tollot.tiketfuel.ui.theme.tiketfuelTopBarColors
import com.tollot.tiketfuel.domain.ocr.RemainingProposal
import com.tollot.tiketfuel.ui.common.amountErrorText
import com.tollot.tiketfuel.ui.common.euro

/**
 * Remaining credit from the pump receipt: opens the system camera or image picker at once,
 * according to [source] (closing it without a receipt goes back), then shows the proposal to
 * confirm or correct. Cancel and back save nothing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    viewModel: ReceiptViewModel,
    source: ReceiptSource,
    /** The image picker was closed without choosing: back to the choice screen. */
    onPickerDismissed: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var cameraMissing by rememberSaveable { mutableStateOf(false) }

    // Closing the camera or the picker goes back, unless an earlier attempt is still on screen.
    val nothingToShow = { viewModel.uiState.value.let { it.result == null && !it.unreadable } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        viewModel.onPhotoResult(taken)
        if (!taken && nothingToShow()) onDone()
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onImagePicked(uri)
        if (uri == null && nothingToShow()) onPickerDismissed()
    }
    val takePhoto = {
        cameraMissing = false
        val file = viewModel.preparePhoto()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        try {
            camera.launch(uri)
        } catch (e: ActivityNotFoundException) {
            viewModel.onPhotoResult(false)
            cameraMissing = true
        }
    }
    val acquire = {
        when (source) {
            ReceiptSource.CAMERA -> takePhoto()
            ReceiptSource.IMAGE ->
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    val fromImage = source == ReceiptSource.IMAGE

    var launched by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.isLoading, state.voucher != null) {
        if (!launched && !state.isLoading && state.voucher != null) {
            launched = true
            acquire()
        }
    }
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    state.increaseCents?.let {
        IncreaseConfirmDialog(it, onConfirm = viewModel::confirmIncrease, onCancel = viewModel::cancelIncrease)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                colors = tiketfuelTopBarColors(),
                title = { Text(stringResource(R.string.receipt_title)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val voucher = state.voucher
        if (state.isLoading || voucher == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (state.notFound) Text(stringResource(R.string.voucher_not_found)) else CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.detail_pin), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(voucher.maskedPin, fontFamily = Sora)
            }
            ValueRow(stringResource(R.string.receipt_current), euro(state.result?.currentCents ?: voucher.remainingCents))

            if (state.reading) {
                Text(stringResource(R.string.scan_reading), style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(Modifier.fillMaxWidth())
                OutlinedButton(onClick = viewModel::cancelReading, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.cancel))
                }
                return@Column
            }

            val result = state.result
            when {
                cameraMissing -> Notice(stringResource(R.string.scan_camera_unavailable), error = true)
                state.unreadable -> Notice(
                    stringResource(if (fromImage) R.string.receipt_image_unreadable else R.string.receipt_unreadable),
                    error = true,
                )
                result != null -> Proposal(result, onChoose = viewModel::choose)
                else -> Text(stringResource(if (fromImage) R.string.receipt_image_intro else R.string.receipt_intro))
            }

            result?.crop?.let { RemainingArea(it) }

            if (result != null) {
                OutlinedTextField(
                    value = state.input,
                    onValueChange = viewModel::onInput,
                    label = { Text(stringResource(R.string.receipt_new_remaining)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.inputError != null,
                    supportingText = state.inputError?.let { { Text(amountErrorText(it, voucher.valueCents)) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = viewModel::confirm, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.receipt_confirm))
                }
            }
            OutlinedButton(onClick = acquire, modifier = Modifier.fillMaxWidth()) {
                val again = result != null || state.unreadable
                val label = when {
                    fromImage -> if (again) R.string.receipt_image_again else R.string.receipt_image_choose
                    else -> if (again) R.string.receipt_retake else R.string.receipt_take
                }
                Text(stringResource(label))
            }
            TextButton(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.cancel))
            }
        }
    }
}

/** The row of the receipt with the remaining credit that could not be read, to type it in. */
@Composable
private fun RemainingArea(crop: ImageBitmap) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.receipt_crop_caption),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Image(
            bitmap = crop,
            contentDescription = stringResource(R.string.receipt_crop_description),
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline),
        )
    }
}

@Composable
private fun Proposal(result: ReceiptResult, onChoose: (Long) -> Unit) {
    when (val p = result.proposal) {
        is RemainingProposal.Read -> {
            ValueRow(stringResource(R.string.receipt_read), euro(p.cents))
            Text(stringResource(R.string.receipt_how_read), style = MaterialTheme.typography.bodySmall)
        }
        is RemainingProposal.Computed -> {
            ValueRow(stringResource(R.string.receipt_computed), euro(p.cents))
            Text(
                stringResource(R.string.receipt_how_computed, euro(result.currentCents), euro(result.dispensedCents ?: 0)),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        is RemainingProposal.Inconsistent -> {
            val computed = p.computedCents
            val message = if (computed != null) {
                stringResource(R.string.receipt_inconsistent, euro(p.readCents), euro(computed), euro(result.currentCents), euro(result.dispensedCents ?: 0))
            } else {
                stringResource(R.string.receipt_inconsistent_above, euro(p.readCents), euro(result.dispensedCents ?: 0), euro(result.currentCents))
            }
            Notice(message, error = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onChoose(p.readCents) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.receipt_use_read, euro(p.readCents)))
                }
                if (computed != null) {
                    OutlinedButton(onClick = { onChoose(computed) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.receipt_use_computed, euro(computed)))
                    }
                }
            }
        }
        RemainingProposal.Unavailable -> {
            val dispensed = result.dispensedCents
            Notice(
                if (dispensed != null) {
                    stringResource(R.string.receipt_above_remaining, euro(dispensed), euro(result.currentCents))
                } else {
                    stringResource(R.string.receipt_nothing)
                },
                error = false,
            )
        }
    }
}

@Composable
private fun ValueRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = Color.Unspecified)
    }
}

@Composable
private fun Notice(text: String, error: Boolean) {
    val container = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    Card(
        colors = CardDefaults.cardColors(containerColor = container),
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(text, modifier = Modifier.padding(16.dp), color = content)
    }
}

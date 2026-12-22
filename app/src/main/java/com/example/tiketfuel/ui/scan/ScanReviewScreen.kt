package com.example.tiketfuel.ui.scan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import com.example.tiketfuel.ui.theme.PlusJakartaSans
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.ui.theme.tiketfuelTopBarColors
import com.example.tiketfuel.domain.VoucherPin
import com.example.tiketfuel.domain.ocr.VoucherField
import com.example.tiketfuel.ui.common.DateField
import com.example.tiketfuel.ui.common.SecureWindow
import com.example.tiketfuel.ui.common.amountErrorText
import com.example.tiketfuel.ui.common.pinErrorText
import com.example.tiketfuel.ui.form.PinGroupingTransformation

/**
 * Review of the recognized vouchers, one card each: correct, confirm or discard. The PIN is
 * shown in clear for correction, so FLAG_SECURE is on for the whole screen. Leaving the
 * screen discards whatever was not confirmed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanReviewScreen(
    viewModel: ScanViewModel,
    onDone: () -> Unit,
) {
    SecureWindow()
    val items by viewModel.review.collectAsStateWithLifecycle()

    val leave = {
        viewModel.leaveReview()
        onDone()
    }
    BackHandler(onBack = leave)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = tiketfuelTopBarColors(),
                title = { Text(stringResource(R.string.review_title)) },
                navigationIcon = {
                    IconButton(onClick = leave) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(pluralStringResource(R.plurals.review_intro, items.size, items.size))
            }
            items(items, key = { it.key }) { item ->
                when (item.status) {
                    ReviewStatus.PENDING -> ReviewCard(item, viewModel)
                    ReviewStatus.SAVED -> Card(Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.review_saved, VoucherPin.maskPin(item.pin)),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    ReviewStatus.DISCARDED -> Card(Modifier.fillMaxWidth()) {
                        Text(
                            stringResource(R.string.review_voucher, item.key + 1) + " · " +
                                stringResource(R.string.review_discarded),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            if (items.none { it.status == ReviewStatus.PENDING }) {
                item {
                    Button(onClick = leave, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.review_done))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewCard(item: ReviewItem, viewModel: ScanViewModel) {
    val key = item.key
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.review_voucher, key + 1), style = MaterialTheme.typography.titleMedium)

            val pinError = when {
                item.duplicatePin -> stringResource(R.string.error_pin_duplicate)
                item.pinError != null -> pinErrorText(item.pinError)
                else -> null
            }
            OutlinedTextField(
                value = item.pin,
                onValueChange = { viewModel.onPinChange(key, it) },
                label = { Text(stringResource(R.string.form_pin)) },
                visualTransformation = PinGroupingTransformation,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next,
                ),
                textStyle = TextStyle(fontFamily = PlusJakartaSans),
                isError = pinError != null,
                supportingText = supporting(pinError, VoucherField.PIN in item.corrected),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = item.value,
                onValueChange = { viewModel.onValueChange(key, it) },
                label = { Text(stringResource(R.string.form_value)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                isError = item.valueError != null,
                supportingText = supporting(
                    item.valueError?.let { amountErrorText(it) },
                    VoucherField.VALUE in item.corrected,
                ),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            DateField(
                label = stringResource(R.string.form_expires),
                date = item.expiresOn,
                onDateChange = { viewModel.onExpiresOnChange(key, it) },
                errorText = when {
                    item.expiresMissing -> stringResource(R.string.error_expires_required)
                    item.expiresOn == null -> stringResource(R.string.review_missing)
                    else -> null
                },
            )
            if (VoucherField.EXPIRES_ON in item.corrected) CorrectedNote()

            OutlinedTextField(
                value = item.serialNumber,
                onValueChange = { viewModel.onSerialNumberChange(key, it) },
                label = { Text(stringResource(R.string.form_serial)) },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                supportingText = supporting(null, VoucherField.SERIAL_NUMBER in item.corrected),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            DateField(
                label = stringResource(R.string.form_purchased),
                date = item.purchasedOn,
                onDateChange = { viewModel.onPurchasedOnChange(key, it) },
                clearable = true,
            )
            if (VoucherField.PURCHASED_ON in item.corrected) CorrectedNote()

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = { viewModel.discard(key) }, enabled = !item.isSaving) {
                    Text(stringResource(R.string.review_discard))
                }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { viewModel.confirm(key) }, enabled = !item.isSaving) {
                    Text(stringResource(R.string.review_confirm))
                }
            }
        }
    }
}

/** Supporting text of a field: the error if any, otherwise the OCR correction note. */
private fun supporting(error: String?, corrected: Boolean): (@Composable () -> Unit)? = when {
    error != null -> { { Text(error) } }
    corrected -> { { CorrectedNote() } }
    else -> null
}

/** Warning icon plus text, read by screen readers as one sentence. */
@Composable
private fun CorrectedNote() {
    val text = stringResource(R.string.review_corrected)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clearAndSetSemantics { contentDescription = text },
    ) {
        Icon(
            Icons.Filled.Warning,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
    }
}

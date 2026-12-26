package com.tollot.tiketfuel.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.tollot.tiketfuel.ui.theme.Sora
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tollot.tiketfuel.R
import com.tollot.tiketfuel.ui.common.IncreaseConfirmDialog
import com.tollot.tiketfuel.ui.common.SecureWindow
import com.tollot.tiketfuel.ui.icons.Lucide
import com.tollot.tiketfuel.ui.theme.tiketfuelTopBarColors
import com.tollot.tiketfuel.domain.AmountCheck
import com.tollot.tiketfuel.domain.checkValue
import com.tollot.tiketfuel.ui.common.DateField
import com.tollot.tiketfuel.ui.common.amountErrorText
import com.tollot.tiketfuel.ui.common.pinErrorText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherFormScreen(
    viewModel: VoucherFormViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // The PIN can be in clear here (typed when adding, shown on request when modifying).
    SecureWindow()

    LaunchedEffect(state.savedId) { if (state.savedId != null) onDone() }
    state.increaseCents?.let {
        IncreaseConfirmDialog(it, onConfirm = viewModel::confirmIncrease, onCancel = viewModel::cancelIncrease)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                colors = tiketfuelTopBarColors(),
                title = { Text(stringResource(if (state.isEdit) R.string.form_title_edit else R.string.form_title_add)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            state.notFound -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.voucher_not_found))
            }

            else -> Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val pinError = when {
                    state.duplicatePin -> stringResource(R.string.error_pin_duplicate)
                    state.pinError != null -> pinErrorText(state.pinError!!)
                    else -> null
                }
                OutlinedTextField(
                    value = state.pinFieldText,
                    onValueChange = viewModel::onPinChange,
                    readOnly = state.pinHidden,
                    label = { Text(stringResource(R.string.form_pin)) },
                    // The masked text is already grouped.
                    visualTransformation = if (state.pinHidden) VisualTransformation.None else PinGroupingTransformation,
                    trailingIcon = if (state.isEdit) {
                        {
                            TextButton(onClick = viewModel::togglePinVisibility) {
                                Text(stringResource(if (state.pinHidden) R.string.form_pin_show else R.string.form_pin_hide))
                            }
                        }
                    } else {
                        null
                    },
                    // NumberPassword: numeric keypad and no learning of the typed digits by the keyboard.
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    textStyle = TextStyle(fontFamily = Sora),
                    isError = pinError != null,
                    supportingText = pinError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = state.value,
                    onValueChange = viewModel::onValueChange,
                    label = { Text(stringResource(R.string.form_value)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    isError = state.valueError != null,
                    supportingText = state.valueError?.let { { Text(amountErrorText(it)) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (state.isEdit) {
                    val maxCents = (checkValue(state.value) as? AmountCheck.Ok)?.cents
                    OutlinedTextField(
                        value = state.remaining,
                        onValueChange = viewModel::onRemainingChange,
                        label = { Text(stringResource(R.string.form_remaining)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                        isError = state.remainingError != null,
                        supportingText = state.remainingError?.let { { Text(amountErrorText(it, maxCents)) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                DateField(
                    label = stringResource(R.string.form_expires),
                    date = state.expiresOn,
                    onDateChange = viewModel::onExpiresOnChange,
                    errorText = if (state.expiresMissing) stringResource(R.string.error_expires_required) else null,
                )

                OutlinedTextField(
                    value = state.serialNumber,
                    onValueChange = viewModel::onSerialNumberChange,
                    label = { Text(stringResource(R.string.form_serial)) },
                    keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Done),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                DateField(
                    label = stringResource(R.string.form_purchased),
                    date = state.purchasedOn,
                    onDateChange = viewModel::onPurchasedOnChange,
                    clearable = true,
                )

                Button(
                    onClick = viewModel::save,
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

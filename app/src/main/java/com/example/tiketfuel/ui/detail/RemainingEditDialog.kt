package com.example.tiketfuel.ui.detail

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.example.tiketfuel.R
import com.example.tiketfuel.ui.common.amountErrorText

/** Dialog to write the new remaining credit by hand; [maxCents] is the face value of the voucher. */
@Composable
fun RemainingEditDialog(
    edit: RemainingEdit,
    maxCents: Long,
    onInput: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.detail_remaining_title)) },
        text = {
            OutlinedTextField(
                value = edit.input,
                onValueChange = onInput,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = edit.error != null,
                supportingText = edit.error?.let { { Text(amountErrorText(it, maxCents)) } },
                singleLine = true,
            )
        },
        confirmButton = { TextButton(onClick = onSave) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) } },
    )
}

package com.tollot.tiketfuel.ui.choose

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tollot.tiketfuel.R
import com.tollot.tiketfuel.ui.common.IncreaseConfirmDialog
import com.tollot.tiketfuel.ui.common.ChoiceRow
import com.tollot.tiketfuel.ui.common.RoundIconButton
import com.tollot.tiketfuel.ui.common.TRANSLUCENT_ALPHA
import com.tollot.tiketfuel.ui.common.euro
import com.tollot.tiketfuel.ui.common.shortPin
import com.tollot.tiketfuel.ui.detail.RemainingEditDialog
import com.tollot.tiketfuel.ui.detail.VoucherDetailViewModel
import com.tollot.tiketfuel.ui.icons.Lucide
import com.tollot.tiketfuel.ui.scan.ReceiptSource
import com.tollot.tiketfuel.ui.scan.ScanSourceKind
import com.tollot.tiketfuel.ui.theme.HeroStyle
import com.tollot.tiketfuel.ui.theme.TiketfuelTheme

/** One way to do something; the first one of a list is drawn black. */
private class Choice(val icon: ImageVector, val title: Int, val subtitle: Int, val onClick: () -> Unit)

/** Page with a big title and stacked choices at the bottom; [onClose] is the X at the top left. */
@Composable
private fun ChooseLayout(title: String, subtitle: String, onClose: () -> Unit, choices: List<Choice>) {
    val palette = TiketfuelTheme.palette
    Scaffold(containerColor = palette.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            // Title on top (scrolls on small screens), choices stuck to the bottom.
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                RoundIconButton(
                    icon = Lucide.X,
                    contentDescription = stringResource(R.string.close),
                    onClick = onClose,
                    container = palette.onBackground.copy(alpha = TRANSLUCENT_ALPHA),
                    content = palette.onBackground,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Text(
                    title,
                    style = HeroStyle,
                    color = palette.onBackground,
                    modifier = Modifier.padding(top = 24.dp).semantics { heading() },
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.onBackground,
                    modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
                )
            }
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                choices.forEachIndexed { index, choice ->
                    ChoiceRow(
                        icon = choice.icon,
                        title = stringResource(choice.title),
                        subtitle = stringResource(choice.subtitle),
                        onClick = choice.onClick,
                        dark = index == 0,
                    )
                }
            }
        }
    }
}

/** "Nuovo buono. Da dove lo prendo?": photo, image, PDF or by hand. */
@Composable
fun AddChooseScreen(onClose: () -> Unit, onScan: (ScanSourceKind) -> Unit, onManual: () -> Unit) {
    AddChooseContent(onClose, onScan, onManual)
}

@Composable
private fun AddChooseContent(onClose: () -> Unit, onScan: (ScanSourceKind) -> Unit, onManual: () -> Unit) {
    ChooseLayout(
        title = stringResource(R.string.add_choose_title),
        subtitle = stringResource(R.string.add_choose_subtitle),
        onClose = onClose,
        choices = listOf(
            Choice(Lucide.Camera, R.string.choose_photo, R.string.choose_photo_sub) { onScan(ScanSourceKind.PHOTO) },
            Choice(Lucide.Image, R.string.choose_image, R.string.choose_image_sub) { onScan(ScanSourceKind.IMAGE) },
            Choice(Lucide.FileText, R.string.choose_pdf, R.string.choose_pdf_sub) { onScan(ScanSourceKind.PDF) },
            Choice(Lucide.Pencil, R.string.choose_manual, R.string.choose_manual_sub) { onManual() },
        ),
    )
}

/**
 * "Quanto è rimasto sul buono?": from a photo or image of the receipt, or by writing the amount.
 * Backs onto the detail ViewModel, which already knows the voucher and the manual edit.
 */
@Composable
fun RemainingChooseScreen(
    viewModel: VoucherDetailViewModel,
    onClose: () -> Unit,
    onReceipt: (Long, ReceiptSource) -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val details = state.details
    // True once "Salva" was tapped: when the dialog closes after that, the amount was saved.
    var saving by remember { mutableStateOf(false) }
    var confirmingExhausted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.remainingEdit) { if (saving && state.remainingEdit == null) onDone() }
    LaunchedEffect(state.remainingEdit?.error) { if (state.remainingEdit?.error != null) saving = false }

    ChooseLayout(
        title = stringResource(R.string.remaining_choose_title),
        subtitle = if (details == null) "" else stringResource(
            R.string.remaining_choose_subtitle,
            shortPin(details.maskedPin),
            euro(details.remainingCents),
        ),
        onClose = onClose,
        choices = buildList {
            add(Choice(Lucide.Camera, R.string.remaining_receipt, R.string.remaining_receipt_sub) {
                details?.let { onReceipt(it.id, ReceiptSource.CAMERA) }
            })
            add(Choice(Lucide.Image, R.string.remaining_image, R.string.remaining_image_sub) {
                details?.let { onReceipt(it.id, ReceiptSource.IMAGE) }
            })
            add(Choice(Lucide.Pencil, R.string.remaining_manual, R.string.remaining_manual_sub) {
                viewModel.startRemainingEdit()
            })
            // Nothing to use up when the remaining credit is already zero.
            if (details != null && details.remainingCents > 0) {
                add(Choice(Lucide.Check, R.string.remaining_exhausted, R.string.remaining_exhausted_sub) {
                    confirmingExhausted = true
                })
            }
        },
    )

    if (confirmingExhausted && details != null) {
        AlertDialog(
            onDismissRequest = { confirmingExhausted = false },
            title = { Text(stringResource(R.string.exhausted_confirm_title)) },
            text = {
                Text(stringResource(R.string.exhausted_confirm_text, euro(details.remainingCents), euro(0)))
            },
            confirmButton = {
                TextButton(
                    onClick = { confirmingExhausted = false; viewModel.markExhausted(onDone) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.exhausted_confirm)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmingExhausted = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.exhausted_cancel)) }
            },
        )
    }

    val edit = state.remainingEdit
    if (edit != null && details != null) {
        RemainingEditDialog(
            edit = edit,
            maxCents = details.valueCents,
            onInput = viewModel::onRemainingInput,
            onSave = { saving = true; viewModel.saveRemaining() },
            onCancel = { saving = false; viewModel.cancelRemainingEdit() },
        )
        edit.increaseCents?.let { increase ->
            IncreaseConfirmDialog(
                increaseCents = increase,
                onConfirm = viewModel::confirmIncrease,
                onCancel = { saving = false; viewModel.cancelIncrease() },
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun AddChooseLightPreview() = TiketfuelTheme(darkTheme = false) { AddChooseContent({}, {}, {}) }

@Preview(showBackground = true, widthDp = 360, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AddChooseDarkPreview() = TiketfuelTheme(darkTheme = true) { AddChooseContent({}, {}, {}) }

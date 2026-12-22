package com.example.tiketfuel.ui.scan

import android.content.ActivityNotFoundException
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.ui.theme.tiketfuelTopBarColors

/**
 * Chooses the source (system camera, photo picker, document picker for PDFs), shows the
 * reading progress page by page with cancel, and the errors. [initialSource] is launched
 * once when the screen opens from the list; closing that picker without a choice goes back.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    initialSource: ScanSourceKind?,
    onBack: () -> Unit,
    onOpenReview: () -> Unit,
    onManualEntry: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var cameraMissing by rememberSaveable { mutableStateOf(false) }

    val idle = state.reading == null && state.error == null
    val onPickerCancelled = { if (idle) onBack() }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        viewModel.onPhotoResult(taken)
        if (!taken) onPickerCancelled()
    }
    val image = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onImagePicked(uri) else onPickerCancelled()
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.onPdfPicked(uri) else onPickerCancelled()
    }

    val launch: (ScanSourceKind) -> Unit = { kind ->
        viewModel.dismissError()
        cameraMissing = false
        when (kind) {
            ScanSourceKind.PHOTO -> {
                val file = viewModel.preparePhoto()
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                try {
                    camera.launch(uri)
                } catch (e: ActivityNotFoundException) {
                    viewModel.onPhotoResult(false)
                    cameraMissing = true
                }
            }
            ScanSourceKind.IMAGE ->
                image.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            ScanSourceKind.PDF -> pdf.launch(arrayOf("application/pdf"))
        }
    }

    var launched by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!launched && initialSource != null) {
            launched = true
            launch(initialSource)
        }
    }

    LaunchedEffect(state.openReview) {
        if (state.openReview) {
            viewModel.onReviewOpened()
            onOpenReview()
        }
    }

    val back = {
        viewModel.cancel()
        onBack()
    }
    BackHandler(onBack = back)

    Scaffold(
        topBar = {
            TopAppBar(
                colors = tiketfuelTopBarColors(),
                title = { Text(stringResource(R.string.scan_title)) },
                navigationIcon = {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val reading = state.reading
            if (reading != null) {
                Text(stringResource(R.string.scan_reading), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.scan_page, reading.page, reading.total),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                LinearProgressIndicator(
                    progress = { reading.page.toFloat() / reading.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = viewModel::cancel, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.cancel))
                }
                return@Column
            }

            val error = when {
                cameraMissing -> stringResource(R.string.scan_camera_unavailable)
                state.error == ScanError.PROTECTED -> stringResource(R.string.scan_error_protected)
                state.error == ScanError.UNREADABLE -> stringResource(R.string.scan_error_unreadable)
                state.error == ScanError.NO_VOUCHERS -> stringResource(R.string.scan_error_no_vouchers)
                else -> null
            }
            if (error != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                ) {
                    Text(error, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            } else {
                Text(stringResource(R.string.scan_intro))
            }

            Button(onClick = { launch(ScanSourceKind.PHOTO) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.add_photo))
            }
            OutlinedButton(onClick = { launch(ScanSourceKind.IMAGE) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.add_image))
            }
            OutlinedButton(onClick = { launch(ScanSourceKind.PDF) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.add_pdf))
            }
            TextButton(onClick = onManualEntry, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.add_manual))
            }
        }
    }
}

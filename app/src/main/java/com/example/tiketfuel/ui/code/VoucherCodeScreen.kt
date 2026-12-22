package com.example.tiketfuel.ui.code

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import com.example.tiketfuel.ui.theme.CodePinStyle
import com.example.tiketfuel.ui.theme.CodeScreenBackground
import com.example.tiketfuel.ui.theme.CodeScreenText
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.ui.common.ActionButton
import com.example.tiketfuel.ui.common.SecureWindow
import com.example.tiketfuel.ui.icons.Lucide

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherCodeScreen(
    viewModel: VoucherCodeViewModel,
    onBack: () -> Unit,
    onUpdateRemaining: (Long) -> Unit,
) {
    SecureWindow(keepScreenOn = true)
    LightSystemBars()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Always the light palette, whatever the system theme: a scanner reads black on white best.
    TiketfuelTheme(darkTheme = false) {
    Scaffold(
        containerColor = CodeScreenBackground,
        contentColor = CodeScreenText,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CodeScreenBackground,
                    titleContentColor = CodeScreenText,
                    navigationIconContentColor = CodeScreenText,
                ),
                title = { Text(stringResource(R.string.code_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Lucide.ChevronLeft, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when (val s = state) {
            VoucherCodeUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            VoucherCodeUiState.NotFound -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.voucher_not_found))
            }

            is VoucherCodeUiState.Ready -> Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
            ) {
                Text(
                    s.pin.formatted,
                    style = CodePinStyle,
                    color = CodeScreenText,
                    textAlign = TextAlign.Center,
                )
                Barcode(digits = s.pin.digits)
                Text(
                    stringResource(R.string.code_experimental),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CodeScreenText,
                    textAlign = TextAlign.Center,
                )
                Text(
                    stringResource(R.string.code_after),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CodeScreenText,
                    textAlign = TextAlign.Center,
                )
                // Black on white like the rest of the screen, whatever the accent color.
                ActionButton(
                    text = stringResource(R.string.code_update_remaining),
                    icon = Lucide.Fuel,
                    onClick = { onUpdateRemaining(s.voucherId) },
                    container = CodeScreenText,
                    content = CodeScreenBackground,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
    }
}

/** Dark status and navigation bar icons while this screen is shown; restored on leave. */
@Composable
private fun LightSystemBars() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val statusLight = controller?.isAppearanceLightStatusBars
        val navLight = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = true
        controller?.isAppearanceLightNavigationBars = true
        onDispose {
            if (statusLight != null) controller.isAppearanceLightStatusBars = statusLight
            if (navLight != null) controller.isAppearanceLightNavigationBars = navLight
        }
    }
}

/** Code 128 drawn at whole pixels per module, black on a white band, as wide as the screen. */
@Composable
private fun Barcode(digits: String) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().background(CodeScreenBackground),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth
        val heightPx = with(density) { 120.dp.roundToPx() }
        val image = remember(digits, widthPx, heightPx) {
            Code128Barcode.encode(digits, widthPx, heightPx).toImageBitmap()
        }
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.code_barcode_description),
            contentScale = ContentScale.None,
            filterQuality = FilterQuality.None,
            modifier = Modifier.size(with(density) { image.width.toDp() }, with(density) { image.height.toDp() }),
        )
    }
}

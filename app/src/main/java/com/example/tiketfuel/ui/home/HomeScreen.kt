package com.example.tiketfuel.ui.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.domain.HomeMessage
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.domain.VoucherStatus
import com.example.tiketfuel.ui.common.ActionButton
import com.example.tiketfuel.ui.common.FilterPill
import com.example.tiketfuel.ui.common.RoundIconButton
import com.example.tiketfuel.ui.common.TRANSLUCENT_ALPHA
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.shortPin
import com.example.tiketfuel.ui.icons.Lucide
import com.example.tiketfuel.ui.theme.BigCardShape
import com.example.tiketfuel.ui.theme.HeroStyle
import com.example.tiketfuel.ui.theme.PanelTopShape
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.amountStyle
import java.time.LocalDate

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSettings: () -> Unit,
    onConsumption: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onShowCode: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Every time the home comes to the foreground: new message, statuses follow the calendar.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onEnter() }
    HomeContent(
        state = state,
        onSettings = onSettings,
        onConsumption = onConsumption,
        onAdd = onAdd,
        onOpen = onOpen,
        onShowCode = onShowCode,
        onFilter = viewModel::selectFilter,
    )
}

@Composable
fun HomeContent(
    state: VoucherListUiState,
    onSettings: () -> Unit,
    onConsumption: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onShowCode: (Long) -> Unit,
    onFilter: (VoucherFilter) -> Unit = {},
) {
    val palette = TiketfuelTheme.palette
    Scaffold(containerColor = palette.background) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            // The panel is tall enough to reach the bottom of the screen even with few vouchers.
            val panelMinHeight = (maxHeight - 200.dp).coerceAtLeast(200.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                TopRow(state, onSettings, onConsumption, onAdd)
                Message(state.message)
                Spacer(Modifier.height(20.dp))
                Box(Modifier.padding(horizontal = 20.dp)) {
                    val suggested = state.suggested
                    if (suggested != null) SuggestedCard(suggested, onShowCode) else if (!state.isLoading) EmptyCard(onAdd)
                }
                Spacer(Modifier.height(24.dp))
                Panel(state, panelMinHeight, onOpen, onFilter)
            }
        }
    }
}

@Composable
private fun TopRow(state: VoucherListUiState, onSettings: () -> Unit, onConsumption: () -> Unit, onAdd: () -> Unit) {
    val palette = TiketfuelTheme.palette
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val total = if (state.usableCount > 0) {
            pluralStringResource(R.plurals.home_total, state.usableCount, Money.format(state.usableTotalCents), state.usableCount)
        } else {
            stringResource(R.string.home_total_none)
        }
        Text(
            if (state.isLoading) "" else total,
            style = MaterialTheme.typography.labelLarge,
            color = palette.onBackground,
            modifier = Modifier.weight(1f),
        )
        RoundIconButton(
            icon = Lucide.Chart,
            contentDescription = stringResource(R.string.home_consumption),
            onClick = onConsumption,
            container = palette.onBackground.copy(alpha = TRANSLUCENT_ALPHA),
            content = palette.onBackground,
        )
        RoundIconButton(
            icon = Lucide.Settings,
            contentDescription = stringResource(R.string.home_settings),
            onClick = onSettings,
            container = palette.onBackground.copy(alpha = TRANSLUCENT_ALPHA),
            content = palette.onBackground,
        )
        RoundIconButton(
            icon = Lucide.Plus,
            contentDescription = stringResource(R.string.list_add),
            onClick = onAdd,
            container = palette.button,
            content = palette.onButton,
        )
    }
}

/** The rotating message: a short cross-fade when it changes. */
@Composable
private fun Message(message: HomeMessage?) {
    val palette = TiketfuelTheme.palette
    AnimatedContent(
        targetState = message,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp).heightIn(min = 80.dp),
        label = "homeMessage",
    ) { shown ->
        Text(
            if (shown == null) "" else homeMessageText(shown),
            style = HeroStyle,
            color = palette.onBackground,
            modifier = Modifier.fillMaxWidth().semantics { heading() },
        )
    }
}

@Composable
private fun homeMessageText(message: HomeMessage): String = when (message) {
    is HomeMessage.ExpiringSoon ->
        if (message.days == 0) stringResource(R.string.home_msg_expiring_today)
        else pluralStringResource(R.plurals.home_msg_expiring, message.days, message.days)
    HomeMessage.NoUsable -> stringResource(R.string.home_msg_none)
    is HomeMessage.Phrase -> stringResource(
        when (message.index) {
            0 -> R.string.home_phrase_1
            1 -> R.string.home_phrase_2
            2 -> R.string.home_phrase_3
            3 -> R.string.home_phrase_4
            else -> R.string.home_phrase_5
        }
    )
}

/** Black card (accent in dark mode) with the voucher to use first and the way to its code. */
@Composable
private fun SuggestedCard(item: VoucherListItem, onShowCode: (Long) -> Unit) {
    val palette = TiketfuelTheme.palette
    Column(
        Modifier.fillMaxWidth().clip(BigCardShape).background(palette.card).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val days = item.daysLeft.toInt().coerceAtLeast(0)
        Text(
            if (days == 0) stringResource(R.string.home_card_today)
            else pluralStringResource(R.plurals.home_card_expires, days, days),
            style = MaterialTheme.typography.labelLarge,
            color = palette.onCardSecondary,
        )
        Text(
            euro(item.remainingCents),
            style = amountStyle(MaterialTheme.typography.displayMedium.copy(fontSize = 48.sp, lineHeight = 54.sp)),
            color = palette.onCard,
            maxLines = 1,
        )
        Text(
            stringResource(R.string.home_card_pin_value, shortPin(item.maskedPin), euro(item.valueCents)),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.onCardSecondary,
        )
        Spacer(Modifier.height(12.dp))
        ActionButton(
            text = stringResource(R.string.detail_show_code),
            icon = Lucide.Barcode,
            onClick = { onShowCode(item.id) },
            container = palette.cardButton,
            content = palette.onCardButton,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Shown instead of the card when no voucher is usable. */
@Composable
private fun EmptyCard(onAdd: () -> Unit) {
    val palette = TiketfuelTheme.palette
    Column(
        Modifier.fillMaxWidth().clip(BigCardShape).background(palette.card).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.home_card_empty_title), style = MaterialTheme.typography.titleLarge, color = palette.onCard)
        Text(stringResource(R.string.home_card_empty_body), style = MaterialTheme.typography.bodyMedium, color = palette.onCardSecondary)
        Spacer(Modifier.height(12.dp))
        ActionButton(
            text = stringResource(R.string.list_add),
            icon = Lucide.Plus,
            onClick = onAdd,
            container = palette.cardButton,
            content = palette.onCardButton,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Panel(
    state: VoucherListUiState,
    minHeight: Dp,
    onOpen: (Long) -> Unit,
    onFilter: (VoucherFilter) -> Unit,
) {
    val palette = TiketfuelTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(PanelTopShape)
            .background(palette.surface)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
    ) {
        Text(
            stringResource(R.string.home_all_vouchers),
            style = MaterialTheme.typography.titleLarge,
            color = palette.text,
            modifier = Modifier.semantics { heading() },
        )
        when {
            state.isLoading -> Unit
            state.isEmpty -> Text(
                stringResource(R.string.list_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
            )
            else -> {
                FilterRow(state.filter, onFilter)
                if (state.isFilteredEmpty) {
                    Text(
                        stringResource(
                            if (state.filter == VoucherFilter.EXHAUSTED) R.string.list_empty_exhausted
                            else R.string.list_empty_expiring
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    )
                } else {
                    state.items.forEach { item ->
                        key(item.id) { VoucherRow(item, onClick = { onOpen(item.id) }) }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(selected: VoucherFilter, onFilter: (VoucherFilter) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 12.dp),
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
private fun previewState(): VoucherListUiState {
    val today = LocalDate.of(2027, 6, 1)
    val items = listOf(
        VoucherListItem(1, "•••• •••• 3333", 3240, 5000, today.plusDays(10), VoucherStatus.EXPIRING, 10),
        VoucherListItem(2, "•••• •••• 6666", 5000, 5000, today.plusDays(400), VoucherStatus.ACTIVE, 400),
        VoucherListItem(3, "•••• •••• 9999", 1500, 5000, today.minusDays(3), VoucherStatus.EXPIRED, -3),
        VoucherListItem(4, "•••• •••• 0000", 0, 10000, today.plusDays(100), VoucherStatus.EXHAUSTED, 100),
    )
    return VoucherListUiState(
        isLoading = false,
        usableTotalCents = 8240,
        totalCount = 4,
        usableCount = 2,
        items = items,
        suggested = items.first(),
        message = HomeMessage.ExpiringSoon(10),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HomeLightPreview() = TiketfuelTheme(darkTheme = false) {
    HomeContent(previewState(), onSettings = {}, onConsumption = {}, onAdd = {}, onOpen = {}, onShowCode = {})
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeDarkPreview() = TiketfuelTheme(darkTheme = true) {
    HomeContent(previewState(), onSettings = {}, onConsumption = {}, onAdd = {}, onOpen = {}, onShowCode = {})
}

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun HomeEmptyPreview() = TiketfuelTheme(darkTheme = false) {
    HomeContent(
        VoucherListUiState(isLoading = false, message = HomeMessage.Phrase(0)),
        onSettings = {}, onConsumption = {}, onAdd = {}, onOpen = {}, onShowCode = {},
    )
}

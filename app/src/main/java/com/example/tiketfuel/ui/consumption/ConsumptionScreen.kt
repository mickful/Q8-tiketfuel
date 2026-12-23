package com.example.tiketfuel.ui.consumption

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tiketfuel.R
import com.example.tiketfuel.data.db.MovementKind
import com.example.tiketfuel.domain.MonthConsumption
import com.example.tiketfuel.domain.Money
import com.example.tiketfuel.ui.common.BackButton
import com.example.tiketfuel.ui.common.IconTile
import com.example.tiketfuel.ui.common.euro
import com.example.tiketfuel.ui.common.shortPin
import com.example.tiketfuel.ui.icons.Lucide
import com.example.tiketfuel.ui.theme.HugeAmountStyle
import com.example.tiketfuel.ui.theme.PanelTopShape
import com.example.tiketfuel.ui.theme.TiketfuelTheme
import com.example.tiketfuel.ui.theme.amountStyle
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ChartHeight = 160.dp
private val MinBarHeight = 6.dp
/** Opacity of the bars of the months that are not selected. */
private const val BAR_ALPHA = 0.2f

private val dayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ITALIAN)

@Composable
fun ConsumptionScreen(viewModel: ConsumptionViewModel, onBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refreshToday() }
    ConsumptionContent(state, onBack, viewModel::select)
}

@Composable
fun ConsumptionContent(state: ConsumptionUiState, onBack: () -> Unit, onSelect: (YearMonth) -> Unit) {
    val palette = TiketfuelTheme.palette
    Scaffold(containerColor = palette.background) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            val panelMinHeight = (maxHeight - 470.dp).coerceAtLeast(220.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 20.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BackButton(onBack)
                    Text(
                        stringResource(R.string.consumption_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onBackground,
                        modifier = Modifier.padding(start = 8.dp).semantics { heading() },
                    )
                }
                val selected = state.selected
                if (selected != null) {
                    Summary(state, selected)
                    Chart(state.months, selected, onSelect)
                    Spacer(Modifier.height(24.dp))
                    UsagePanel(state, selected, panelMinHeight)
                }
            }
        }
    }
}

private fun monthName(month: Month): String = month.getDisplayName(TextStyle.FULL, Locale.ITALIAN)

@Composable
private fun Summary(state: ConsumptionUiState, selected: YearMonth) {
    val palette = TiketfuelTheme.palette
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
        Text(
            stringResource(
                R.string.consumption_month_label,
                monthName(selected.month).replaceFirstChar { it.uppercase() },
                selected.year.toString(),
            ),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.onBackgroundSecondary,
        )
        Text(
            euro(state.selectedCents),
            style = HugeAmountStyle,
            color = palette.onBackground,
            maxLines = 1,
        )
        val percent = state.percent
        val comparison = when {
            percent != null -> stringResource(
                R.string.consumption_vs_previous,
                stringResource(
                    R.string.consumption_percent,
                    (if (percent > 0) "+" else if (percent < 0) "−" else "") + kotlin.math.abs(percent),
                ),
                monthName(selected.minusMonths(1).month),
            )
            state.selectedCents > 0 -> stringResource(R.string.consumption_first_month)
            else -> null
        }
        val average = state.averageCents?.let { stringResource(R.string.consumption_average, euro(it)) }
        val line = listOfNotNull(comparison, average).joinToString(" · ")
        if (line.isNotEmpty()) {
            Text(line, style = MaterialTheme.typography.bodyMedium, color = palette.onBackground)
        }
        Text(
            stringResource(R.string.consumption_note),
            style = MaterialTheme.typography.bodySmall,
            color = palette.onBackgroundSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Six rounded bars, height proportional to the largest month; each one selects its month. */
@Composable
private fun Chart(months: List<MonthConsumption>, selected: YearMonth, onSelect: (YearMonth) -> Unit) {
    val palette = TiketfuelTheme.palette
    val max = months.maxOfOrNull { it.cents }?.coerceAtLeast(1L) ?: 1L
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        months.forEach { item ->
            val isSelected = item.month == selected
            val description = stringResource(
                R.string.consumption_chart_bar,
                monthName(item.month.month),
                item.month.year.toString(),
                Money.format(item.cents),
            )
            Column(
                Modifier
                    .weight(1f)
                    .widthIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.Tab) { onSelect(item.month) }
                    .clearAndSetSemantics {
                        contentDescription = description
                        this.selected = isSelected
                        role = Role.Tab
                    }
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    Money.format(item.cents),
                    style = amountStyle(MaterialTheme.typography.labelSmall),
                    color = palette.onBackground,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.Center,
                )
                Box(Modifier.fillMaxWidth().height(ChartHeight), contentAlignment = Alignment.BottomCenter) {
                    val barHeight = (ChartHeight * (item.cents.toFloat() / max)).coerceAtLeast(MinBarHeight)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) palette.onBackground else palette.onBackground.copy(alpha = BAR_ALPHA),
                            ),
                    )
                }
                Text(
                    item.month.month.getDisplayName(TextStyle.SHORT, Locale.ITALIAN).trimEnd('.'),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) palette.onBackground else palette.onBackgroundSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** White panel with the decreases of the selected month. */
@Composable
private fun UsagePanel(state: ConsumptionUiState, selected: YearMonth, minHeight: androidx.compose.ui.unit.Dp) {
    val palette = TiketfuelTheme.palette
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(PanelTopShape)
            .background(palette.surface)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(R.string.consumption_usages_title, monthName(selected.month)),
            style = MaterialTheme.typography.titleLarge,
            color = palette.text,
            modifier = Modifier.semantics { heading() },
        )
        if (state.items.isEmpty()) {
            Text(
                stringResource(R.string.consumption_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        state.items.forEach { UsageRow(it) }
    }
}

@Composable
private fun UsageRow(item: UsageItem) {
    val palette = TiketfuelTheme.palette
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(
            when (item.kind) {
                MovementKind.RECEIPT -> Lucide.Receipt
                MovementKind.EXHAUSTED -> Lucide.Check
                else -> Lucide.Pencil
            },
            container = palette.line,
            content = palette.text,
        )
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(
                    when (item.kind) {
                        MovementKind.RECEIPT -> R.string.history_receipt
                        MovementKind.EXHAUSTED -> R.string.history_exhausted
                        else -> R.string.history_manual
                    }
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.text,
            )
            Text(
                stringResource(
                    R.string.consumption_item_subtitle,
                    item.day.format(dayFormatter),
                    shortPin(item.maskedPin),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
            )
        }
        Text(
            stringResource(R.string.history_amount_minus, euro(item.cents)),
            style = amountStyle(MaterialTheme.typography.titleSmall),
            color = palette.text,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private val previewState = ConsumptionUiState(
    isLoading = false,
    months = listOf(4200L, 6100L, 3000L, 8800L, 6100L, 7340L).mapIndexed { i, c ->
        MonthConsumption(YearMonth.of(2026, 7 + i), c)
    },
    selected = YearMonth.of(2026, 12),
    percent = 20,
    averageCents = 5800,
    items = listOf(
        UsageItem(1, MovementKind.RECEIPT, LocalDate.of(2026, 12, 18), "•••• •••• 0731", 3501),
        UsageItem(2, MovementKind.EXHAUSTED, LocalDate.of(2026, 12, 12), "•••• •••• 1234", 1240),
        UsageItem(3, MovementKind.MANUAL, LocalDate.of(2026, 12, 3), "•••• •••• 0731", 2599),
    ),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 780)
@Composable
private fun ConsumptionLightPreview() = TiketfuelTheme(darkTheme = false) { ConsumptionContent(previewState, {}, {}) }

@Preview(showBackground = true, widthDp = 360, heightDp = 780, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ConsumptionDarkPreview() = TiketfuelTheme(darkTheme = true) { ConsumptionContent(previewState, {}, {}) }

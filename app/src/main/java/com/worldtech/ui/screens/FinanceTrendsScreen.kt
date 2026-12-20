package com.worldtech.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.worldtech.R
import com.worldtech.data.model.CalculationRecord
import com.worldtech.domain.finance.CategoryBreakdownItem
import com.worldtech.domain.finance.FinanceEngine
import com.worldtech.domain.finance.FinanceToolCategory
import com.worldtech.domain.finance.FinanceTrendsAggregator
import com.worldtech.domain.finance.FinanceTrendsReport
import com.worldtech.domain.finance.ParsedFinanceEntry
import com.worldtech.domain.finance.TrendBucketPoint
import com.worldtech.domain.finance.TrendRange
import com.worldtech.ui.state.UiState
import com.worldtech.ui.theme.DmMonoFontFamily
import com.worldtech.ui.theme.LocalWorldtechColors
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun FinanceTrendsScreen(
    historyState: UiState<List<CalculationRecord>>,
    currencyCode: String,
    monthlyBudgetTarget: Double,
    onSaveBudgetTarget: (Double) -> Unit,
    onOpenFinanceTools: () -> Unit,
    onCopyResult: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val locale = remember(context) {
        ConfigurationCompat.getLocales(context.resources.configuration).get(0) ?: Locale.getDefault()
    }
    val worldtechColors = LocalWorldtechColors.current

    var selectedRange by rememberSaveable { mutableStateOf(TrendRange.MONTH) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showAllEntries by remember { mutableStateOf(false) }

    val records = (historyState as? UiState.Success)?.data.orEmpty()
    val report = remember(records, selectedRange, monthlyBudgetTarget, locale) {
        FinanceTrendsAggregator.aggregate(
            records = records,
            range = selectedRange,
            monthlyBudgetTarget = monthlyBudgetTarget,
            locale = locale
        )
    }

    if (showBudgetDialog) {
        BudgetTargetDialog(
            currencyCode = currencyCode,
            currentTarget = monthlyBudgetTarget,
            onSave = { newValue ->
                showBudgetDialog = false
                onSaveBudgetTarget(newValue)
            },
            onDismiss = { showBudgetDialog = false }
        )
    }

    val categoryColors = rememberCategoryColors()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1100.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.trends_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (report.allEntriesCount > 0) {
                                stringResource(R.string.trends_subtitle_count, report.allEntriesCount)
                            } else {
                                stringResource(R.string.trends_subtitle_empty)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = worldtechColors.mutedText
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    OutlinedButton(
                        onClick = { showBudgetDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("trends_edit_budget_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (monthlyBudgetTarget > 0.0) {
                                stringResource(R.string.trends_edit_budget)
                            } else {
                                stringResource(R.string.trends_set_budget)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Range selector chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrendRange.entries.forEach { range ->
                        val labelRes = when (range) {
                            TrendRange.WEEK -> R.string.trends_range_7d
                            TrendRange.MONTH -> R.string.trends_range_30d
                            TrendRange.QUARTER -> R.string.trends_range_90d
                            TrendRange.ALL -> R.string.trends_range_all
                        }
                        FilterChip(
                            selected = selectedRange == range,
                            onClick = {
                                selectedRange = range
                                showAllEntries = false
                            },
                            label = {
                                Text(
                                    text = stringResource(labelRes),
                                    fontWeight = if (selectedRange == range) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.testTag("trends_range_${range.name.lowercase(Locale.ROOT)}")
                        )
                    }
                }
            }

            when (historyState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = historyState.message,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    if (report.allEntriesCount == 0) {
                        item {
                            TrendsEmptyStateCard(
                                title = stringResource(R.string.trends_empty_title),
                                body = stringResource(R.string.trends_empty_body),
                                primaryActionLabel = stringResource(R.string.trends_empty_cta_tools),
                                secondaryActionLabel = stringResource(R.string.trends_set_budget),
                                onPrimaryAction = onOpenFinanceTools,
                                onSecondaryAction = { showBudgetDialog = true }
                            )
                        }
                    } else if (report.entries.isEmpty()) {
                        item {
                            TrendsEmptyStateCard(
                                title = stringResource(R.string.trends_empty_range_title),
                                body = stringResource(R.string.trends_empty_range_body, report.allEntriesCount),
                                primaryActionLabel = stringResource(R.string.trends_empty_cta_all),
                                secondaryActionLabel = stringResource(R.string.trends_empty_cta_tools),
                                onPrimaryAction = { selectedRange = TrendRange.ALL },
                                onSecondaryAction = onOpenFinanceTools
                            )
                        }
                    } else {
                        // KPI cards
                        item {
                            TrendsKpiSection(
                                report = report,
                                currencyCode = currencyCode,
                                isWide = isWide,
                                onEditBudget = { showBudgetDialog = true }
                            )
                        }

                        // Main charts (side-by-side on wide screens)
                        item {
                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    SpendingTrendChartCard(
                                        report = report,
                                        currencyCode = currencyCode,
                                        modifier = Modifier.weight(1.45f)
                                    )
                                    CategoryBreakdownCard(
                                        report = report,
                                        currencyCode = currencyCode,
                                        categoryColors = categoryColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    SpendingTrendChartCard(
                                        report = report,
                                        currencyCode = currencyCode,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    CategoryBreakdownCard(
                                        report = report,
                                        currencyCode = currencyCode,
                                        categoryColors = categoryColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Included entries header
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.trends_recent_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (report.entries.size > 6) {
                                    TextButton(
                                        onClick = { showAllEntries = !showAllEntries },
                                        modifier = Modifier.testTag("trends_toggle_entries")
                                    ) {
                                        Text(
                                            text = if (showAllEntries) {
                                                stringResource(R.string.trends_show_less)
                                            } else {
                                                stringResource(R.string.trends_show_all, report.entries.size)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        val displayedEntries = if (showAllEntries) report.entries else report.entries.take(6)
                        items(
                            items = displayedEntries,
                            key = { "${it.record.id}_${it.timestampMillis}" }
                        ) { entry ->
                            FinanceEntryRow(
                                entry = entry,
                                categoryColor = categoryColors[entry.category] ?: MaterialTheme.colorScheme.primary,
                                locale = locale,
                                onCopy = { onCopyResult(entry.record.result) }
                            )
                        }

                        item {
                            Text(
                                text = stringResource(R.string.trends_note_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                                color = worldtechColors.mutedText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberCategoryColors(): Map<FinanceToolCategory, Color> {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val error = MaterialTheme.colorScheme.error
    val muted = LocalWorldtechColors.current.mutedText
    return remember(primary, secondary, tertiary, error, muted) {
        mapOf(
            FinanceToolCategory.LOAN to primary,
            FinanceToolCategory.TAX to secondary,
            FinanceToolCategory.TIP to tertiary,
            FinanceToolCategory.DISCOUNT to error,
            FinanceToolCategory.OTHER to muted
        )
    }
}

@Composable
private fun TrendsKpiSection(
    report: FinanceTrendsReport,
    currencyCode: String,
    isWide: Boolean,
    onEditBudget: () -> Unit
) {
    val avgLabel = when (report.range) {
        TrendRange.WEEK, TrendRange.MONTH -> stringResource(R.string.trends_kpi_avg_day)
        TrendRange.QUARTER -> stringResource(R.string.trends_kpi_avg_week)
        TrendRange.ALL -> stringResource(R.string.trends_kpi_avg_month)
    }
    val budgetValue = if (report.hasBudget) {
        "${(report.budgetRatio * 100.0).roundToInt()}%"
    } else {
        stringResource(R.string.trends_kpi_budget_unset)
    }
    val budgetCaption = if (report.hasBudget) {
        if (report.isOverBudget) {
            stringResource(R.string.trends_kpi_budget_over, FinanceEngine.formatMoney(abs(report.budgetDelta), currencyCode))
        } else {
            stringResource(R.string.trends_kpi_budget_left, FinanceEngine.formatMoney(abs(report.budgetDelta), currencyCode))
        }
    } else {
        stringResource(R.string.trends_kpi_budget_tap)
    }

    val cards = listOf(
        Triple(
            stringResource(R.string.trends_kpi_total),
            FinanceEngine.formatMoney(report.totalSpent, currencyCode),
            "${report.entries.size} • ${
                when (report.range) {
                    TrendRange.WEEK -> stringResource(R.string.trends_range_7d)
                    TrendRange.MONTH -> stringResource(R.string.trends_range_30d)
                    TrendRange.QUARTER -> stringResource(R.string.trends_range_90d)
                    TrendRange.ALL -> stringResource(R.string.trends_range_all)
                }
            }"
        ),
        Triple(
            avgLabel,
            FinanceEngine.formatMoney(report.averagePerBucket, currencyCode),
            report.peakBucket?.let {
                stringResource(R.string.trends_peak_label, FinanceEngine.formatMoney(it.amount, currencyCode), it.label)
            } ?: ""
        )
    )

    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatCard(
                icon = Icons.Rounded.AccountBalanceWallet,
                label = cards[0].first,
                value = cards[0].second,
                caption = cards[0].third,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                icon = Icons.AutoMirrored.Rounded.ShowChart,
                label = cards[1].first,
                value = cards[1].second,
                caption = cards[1].third,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                icon = Icons.Rounded.Insights,
                label = stringResource(R.string.trends_kpi_budget),
                value = budgetValue,
                caption = budgetCaption,
                accentColor = if (report.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                onClick = onEditBudget,
                modifier = Modifier
                    .weight(1f)
                    .testTag("trends_kpi_budget_card")
            )
            KpiStatCard(
                icon = Icons.Rounded.Savings,
                label = stringResource(R.string.trends_kpi_savings),
                value = FinanceEngine.formatMoney(report.totalSavings, currencyCode),
                caption = stringResource(R.string.trends_cat_discount),
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiStatCard(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    label = cards[0].first,
                    value = cards[0].second,
                    caption = cards[0].third,
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                KpiStatCard(
                    icon = Icons.AutoMirrored.Rounded.ShowChart,
                    label = cards[1].first,
                    value = cards[1].second,
                    caption = cards[1].third,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiStatCard(
                    icon = Icons.Rounded.Insights,
                    label = stringResource(R.string.trends_kpi_budget),
                    value = budgetValue,
                    caption = budgetCaption,
                    accentColor = if (report.isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    onClick = onEditBudget,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("trends_kpi_budget_card")
                )
                KpiStatCard(
                    icon = Icons.Rounded.Savings,
                    label = stringResource(R.string.trends_kpi_savings),
                    value = FinanceEngine.formatMoney(report.totalSavings, currencyCode),
                    caption = stringResource(R.string.trends_cat_discount),
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    caption: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val worldtechColors = LocalWorldtechColors.current
    val clickableMod = if (onClick != null) {
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .then(clickableMod)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = worldtechColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = DmMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (caption.isNotEmpty()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (accentColor == MaterialTheme.colorScheme.error) accentColor else worldtechColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SpendingTrendChartCard(
    report: FinanceTrendsReport,
    currencyCode: String,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val errorColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val labelColor = worldtechColors.mutedText
    val surfaceColor = MaterialTheme.colorScheme.surface
    val textMeasurer = rememberTextMeasurer()

    val buckets = report.buckets
    var selectedIndex by remember(report.range, buckets.size) {
        mutableStateOf(
            buckets.indexOfLast { it.amount > 0.0 }.takeIf { it >= 0 }
                ?: (buckets.size - 1).coerceAtLeast(0)
        )
    }

    val reveal = remember { Animatable(0f) }
    LaunchedEffect(report.range, report.totalSpent, report.monthlyBudgetTarget) {
        reveal.snapTo(0f)
        reveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
        )
    }

    val selectedBucket = buckets.getOrNull(selectedIndex)
    val axisTextStyle = remember(labelColor) {
        TextStyle(
            color = labelColor,
            fontSize = 10.sp,
            fontFamily = DmMonoFontFamily
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("trends_line_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.trends_chart_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (report.hasBudget) {
                        stringResource(R.string.trends_chart_subtitle_budget)
                    } else {
                        stringResource(R.string.trends_chart_subtitle_no_budget)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = worldtechColors.mutedText
                )
            }

            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = primaryColor, label = stringResource(R.string.trends_legend_spent), dashed = false)
                if (report.hasBudget) {
                    LegendChip(color = errorColor, label = stringResource(R.string.trends_legend_budget), dashed = true)
                }
            }

            // Selected bucket tooltip banner
            if (selectedBucket != null) {
                SelectedBucketBanner(
                    bucket = selectedBucket,
                    currencyCode = currencyCode,
                    hasBudget = report.hasBudget
                )
            }

            // Interactive Canvas chart
            val maxAmount = remember(buckets, report.hasBudget) {
                val maxData = buckets.maxOfOrNull { it.amount } ?: 0.0
                val maxBudget = if (report.hasBudget) buckets.maxOfOrNull { it.budgetTarget } ?: 0.0 else 0.0
                val rawMax = max(maxData, maxBudget)
                niceUpperBound(if (rawMax <= 0.0) 100.0 else rawMax * 1.15)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .pointerInput(buckets) {
                        val lPad = 56.dp.toPx()
                        val rPad = 14.dp.toPx()
                        detectTapGestures { offset ->
                            selectedIndex = nearestBucketIndex(offset.x, size.width.toFloat(), lPad, rPad, buckets.size)
                        }
                    }
                    .pointerInput(buckets) {
                        val lPad = 56.dp.toPx()
                        val rPad = 14.dp.toPx()
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            selectedIndex = nearestBucketIndex(change.position.x, size.width.toFloat(), lPad, rPad, buckets.size)
                        }
                    }
                    .testTag("trends_line_chart_canvas")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val leftPad = 56.dp.toPx()
                    val rightPad = 14.dp.toPx()
                    val topPad = 14.dp.toPx()
                    val bottomPad = 28.dp.toPx()

                    val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val plotHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val plotBottom = topPad + plotHeight

                    // Horizontal gridlines & Y-axis labels
                    val steps = 4
                    for (i in 0..steps) {
                        val fraction = i.toFloat() / steps
                        val y = plotBottom - fraction * plotHeight
                        val tickVal = maxAmount * fraction

                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotWidth, y),
                            strokeWidth = if (i == 0) 1.5f else 1f,
                            pathEffect = if (i == 0) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                        )

                        val tickText = formatCompactMoney(tickVal)
                        val measured = textMeasurer.measure(tickText, style = axisTextStyle)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(
                                x = (leftPad - measured.size.width - 8.dp.toPx()).coerceAtLeast(0f),
                                y = y - measured.size.height / 2f
                            )
                        )
                    }

                    if (buckets.isEmpty()) return@Canvas

                    fun xFor(index: Int): Float {
                        return if (buckets.size <= 1) {
                            leftPad + plotWidth / 2f
                        } else {
                            leftPad + (index.toFloat() / (buckets.size - 1)) * plotWidth
                        }
                    }

                    fun yFor(value: Double): Float {
                        val ratio = (value / maxAmount).coerceIn(0.0, 1.0).toFloat()
                        return plotBottom - ratio * plotHeight
                    }

                    // Dashed budget target line
                    if (report.hasBudget) {
                        val budgetY = yFor(buckets.first().budgetTarget)
                        drawLine(
                            color = errorColor.copy(alpha = 0.85f),
                            start = Offset(leftPad, budgetY),
                            end = Offset(leftPad + plotWidth, budgetY),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                    }

                    // Build smooth path clipped by reveal animation
                    val points = buckets.mapIndexed { idx, bucket ->
                        Offset(xFor(idx), yFor(bucket.amount))
                    }

                    val linePath = Path().apply {
                        if (points.isNotEmpty()) {
                            moveTo(points.first().x, points.first().y)
                            for (i in 0 until points.size - 1) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }
                        }
                    }

                    val areaPath = Path().apply {
                        addPath(linePath)
                        if (points.isNotEmpty()) {
                            lineTo(points.last().x, plotBottom)
                            lineTo(points.first().x, plotBottom)
                            close()
                        }
                    }

                    val clipRight = leftPad + plotWidth * reveal.value
                    clipRect(left = leftPad, top = 0f, right = clipRight + 6.dp.toPx(), bottom = size.height) {
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.30f),
                                    secondaryColor.copy(alpha = 0.08f),
                                    Color.Transparent
                                ),
                                startY = topPad,
                                endY = plotBottom
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = primaryColor,
                            style = Stroke(
                                width = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Data point markers (only draw dots when <= 14 buckets or non-zero)
                        points.forEachIndexed { idx, pt ->
                            if (buckets.size <= 14 || buckets[idx].amount > 0.0) {
                                drawCircle(
                                    color = surfaceColor,
                                    radius = 4.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = primaryColor,
                                    radius = 2.6.dp.toPx(),
                                    center = pt
                                )
                            }
                        }
                    }

                    // Active selection crosshair & highlighted halo
                    if (selectedIndex in points.indices && reveal.value > 0.15f) {
                        val activePt = points[selectedIndex]
                        drawLine(
                            color = primaryColor.copy(alpha = 0.45f),
                            start = Offset(activePt.x, topPad),
                            end = Offset(activePt.x, plotBottom),
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.25f),
                            radius = 10.dp.toPx(),
                            center = activePt
                        )
                        drawCircle(
                            color = surfaceColor,
                            radius = 6.dp.toPx(),
                            center = activePt
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 4.dp.toPx(),
                            center = activePt
                        )
                    }

                    // X-axis labels cleanly spaced
                    val maxLabels = ((plotWidth / 54.dp.toPx()).toInt()).coerceIn(2, 7)
                    val labelIndices = buildSet {
                        if (buckets.size <= maxLabels) {
                            addAll(buckets.indices)
                        } else {
                            val step = (buckets.size - 1).toFloat() / (maxLabels - 1)
                            for (i in 0 until maxLabels) {
                                add((i * step).roundToInt().coerceIn(0, buckets.lastIndex))
                            }
                        }
                    }
                    labelIndices.forEach { idx ->
                        val text = buckets[idx].label
                        val measured = textMeasurer.measure(text, style = axisTextStyle)
                        val x = (xFor(idx) - measured.size.width / 2f)
                            .coerceIn(leftPad - 8f, size.width - measured.size.width)
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(x, plotBottom + 8.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String, dashed: Boolean) {
    val worldtechColors = LocalWorldtechColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 18.dp, height = 8.dp)) {
            val y = size.height / 2f
            drawLine(
                color = color,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) else null
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = worldtechColors.mutedText
        )
    }
}

@Composable
private fun SelectedBucketBanner(
    bucket: TrendBucketPoint,
    currencyCode: String,
    hasBudget: Boolean
) {
    val worldtechColors = LocalWorldtechColors.current
    val delta = bucket.amount - bucket.budgetTarget
    val entriesText = if (bucket.entryCount == 1) {
        stringResource(R.string.trends_tooltip_entries, bucket.entryCount)
    } else {
        stringResource(R.string.trends_tooltip_entries_plural, bucket.entryCount)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = worldtechColors.panelInner,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bucket.fullDateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasBudget) {
                        val targetText = stringResource(
                            R.string.trends_tooltip_target,
                            FinanceEngine.formatMoney(bucket.budgetTarget, currencyCode)
                        )
                        "$entriesText • $targetText"
                    } else {
                        entriesText
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = worldtechColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FinanceEngine.formatMoney(bucket.amount, currencyCode),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = DmMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                if (hasBudget) {
                    Text(
                        text = if (delta > 0.0) {
                            stringResource(R.string.trends_tooltip_over, FinanceEngine.formatMoney(abs(delta), currencyCode))
                        } else {
                            stringResource(R.string.trends_tooltip_under, FinanceEngine.formatMoney(abs(delta), currencyCode))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (delta > 0.0) MaterialTheme.colorScheme.error else worldtechColors.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    report: FinanceTrendsReport,
    currencyCode: String,
    categoryColors: Map<FinanceToolCategory, Color>,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    val items = report.categoryTotals

    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(report.range, report.totalSpent) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
        )
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("trends_category_breakdown_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.trends_breakdown_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.trends_breakdown_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = worldtechColors.mutedText
                )
            }

            // Donut chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                Canvas(modifier = Modifier.size(164.dp)) {
                    val strokeWidth = 22.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth)
                    )

                    var startAngle = -90f
                    val gapAngle = if (items.size > 1) 2.5f else 0f
                    items.forEach { item ->
                        val fullSweep = (item.share.toFloat() * 360f) * sweepProgress.value
                        val drawSweep = (fullSweep - gapAngle).coerceAtLeast(1f)
                        drawArc(
                            color = categoryColors[item.category] ?: Color.Unspecified,
                            startAngle = startAngle,
                            sweepAngle = drawSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                        startAngle += fullSweep
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.trends_breakdown_center),
                        style = MaterialTheme.typography.labelSmall,
                        color = worldtechColors.mutedText
                    )
                    Text(
                        text = formatCompactMoney(report.totalSpent),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DmMonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Legend rows
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    CategoryLegendRow(
                        item = item,
                        color = categoryColors[item.category] ?: MaterialTheme.colorScheme.primary,
                        currencyCode = currencyCode
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryLegendRow(
    item: CategoryBreakdownItem,
    color: Color,
    currencyCode: String
) {
    val worldtechColors = LocalWorldtechColors.current
    val catLabel = categoryLabel(item.category)
    val percent = (item.share * 100.0).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = "$catLabel (${item.count})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${FinanceEngine.formatMoney(item.total, currencyCode)} • $percent%",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = DmMonoFontFamily),
                color = worldtechColors.mutedText
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = item.share.toFloat().coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun FinanceEntryRow(
    entry: ParsedFinanceEntry,
    categoryColor: Color,
    locale: Locale,
    onCopy: () -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    val dateFmt = remember(locale) { SimpleDateFormat("d MMM yyyy, HH:mm", locale) }
    val dateText = remember(entry.timestampMillis, dateFmt) { dateFmt.format(Date(entry.timestampMillis)) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = categoryColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.record.toolName.ifBlank { categoryLabel(entry.category) },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.record.expression,
                    style = MaterialTheme.typography.bodySmall,
                    color = worldtechColors.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = worldtechColors.mutedText.copy(alpha = 0.8f)
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = entry.record.result,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = DmMonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.testTag("trends_copy_${entry.record.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.trends_copy_amount_cd),
                        tint = worldtechColors.mutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendsEmptyStateCard(
    title: String,
    body: String,
    primaryActionLabel: String,
    secondaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(worldtechColors.accentTintBg)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = worldtechColors.mutedText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onPrimaryAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trends_empty_primary_button")
            ) {
                Text(primaryActionLabel)
            }
            OutlinedButton(
                onClick = onSecondaryAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("trends_empty_secondary_button")
            ) {
                Text(secondaryActionLabel)
            }
        }
    }
}

@Composable
private fun BudgetTargetDialog(
    currencyCode: String,
    currentTarget: Double,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember(currentTarget) {
        mutableStateOf(if (currentTarget > 0.0) DecimalFormat("0.##").format(currentTarget) else "")
    }
    var errorMessage by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.trends_budget_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.trends_budget_dialog_body, currencyCode),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalWorldtechColors.current.mutedText
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        errorMessage = false
                    },
                    label = { Text(stringResource(R.string.trends_budget_input_label, currencyCode)) },
                    singleLine = true,
                    isError = errorMessage,
                    supportingText = if (errorMessage) {
                        { Text(stringResource(R.string.trends_budget_input_error)) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("trends_budget_input")
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (currentTarget > 0.0) {
                    TextButton(
                        onClick = { onSave(0.0) },
                        modifier = Modifier.testTag("trends_budget_clear_button")
                    ) {
                        Text(
                            text = stringResource(R.string.trends_budget_clear),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.history_cancel))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = inputText.trim()
                    if (trimmed.isEmpty()) {
                        onSave(0.0)
                        return@Button
                    }
                    val parsed = trimmed.replace(',', '.').toDoubleOrNull()
                    if (parsed == null || !parsed.isFinite() || parsed < 0.0) {
                        errorMessage = true
                    } else {
                        onSave(parsed)
                    }
                },
                modifier = Modifier.testTag("trends_budget_save_button")
            ) {
                Text(stringResource(R.string.trends_budget_save))
            }
        }
    )
}

@Composable
private fun categoryLabel(category: FinanceToolCategory): String = when (category) {
    FinanceToolCategory.LOAN -> stringResource(R.string.trends_cat_loan)
    FinanceToolCategory.TAX -> stringResource(R.string.trends_cat_tax)
    FinanceToolCategory.TIP -> stringResource(R.string.trends_cat_tip)
    FinanceToolCategory.DISCOUNT -> stringResource(R.string.trends_cat_discount)
    FinanceToolCategory.OTHER -> stringResource(R.string.trends_cat_other)
}

private fun nearestBucketIndex(
    touchX: Float,
    canvasWidth: Float,
    leftPad: Float,
    rightPad: Float,
    count: Int
): Int {
    if (count <= 1) return 0
    val plotWidth = (canvasWidth - leftPad - rightPad).coerceAtLeast(1f)
    val ratio = ((touchX - leftPad) / plotWidth).coerceIn(0f, 1f)
    return (ratio * (count - 1)).roundToInt().coerceIn(0, count - 1)
}

private fun niceUpperBound(raw: Double): Double {
    if (!raw.isFinite() || raw <= 0.0) return 100.0
    val exponent = kotlin.math.floor(kotlin.math.log10(raw))
    val base = Math.pow(10.0, exponent)
    val fraction = raw / base
    val niceFraction = when {
        fraction <= 1.0 -> 1.0
        fraction <= 2.0 -> 2.0
        fraction <= 2.5 -> 2.5
        fraction <= 5.0 -> 5.0
        else -> 10.0
    }
    return niceFraction * base
}

private fun formatCompactMoney(amount: Double): String {
    val safe = if (amount.isFinite()) amount else 0.0
    return when {
        safe >= 1_000_000.0 -> "${DecimalFormat("0.#").format(safe / 1_000_000.0)}M"
        safe >= 1_000.0 -> "${DecimalFormat("0.#").format(safe / 1_000.0)}k"
        safe == 0.0 -> "0"
        safe < 10.0 -> DecimalFormat("0.##").format(safe)
        else -> DecimalFormat("0").format(safe)
    }
}

package com.worldtech.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worldtech.R
import com.worldtech.data.model.ToolDescriptor
import com.worldtech.data.model.ToolKind
import com.worldtech.domain.conversions.TemperatureScale
import com.worldtech.domain.conversions.UnitCategory
import com.worldtech.domain.finance.FinanceEngine
import com.worldtech.domain.finance.TaxMode
import com.worldtech.domain.utilities.UtilityEngine
import com.worldtech.ui.theme.DmMonoFontFamily
import com.worldtech.ui.theme.LocalWorldtechColors

@Composable
fun ToolDialogScreen(
    tool: ToolDescriptor,
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onCopyResult: (String) -> Unit,
    onSaveCalculation: (summary: String, primary: String, note: String?) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    val worldtechColors = LocalWorldtechColors.current
    var form by remember(tool.id) { mutableStateOf(ToolFormState.initialFor(tool, defaultCurrency)) }
    var output by remember(tool.id) { mutableStateOf<ToolOutput?>(null) }
    var errorMessage by remember(tool.id) { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .padding(14.dp)
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Surface(
                            color = worldtechColors.accentTintBg,
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = stringResource(tool.section.labelRes).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = stringResource(tool.nameRes),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_tool_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.tool_close_cd),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Tool-specific form fields
                ToolFormBody(
                    tool = tool,
                    form = form,
                    onFormChange = { form = it },
                    onCopyResult = onCopyResult
                )

                // Actions
                if (tool.kind !is ToolKind.FormulasKind) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                    Button(
                        onClick = {
                            try {
                                val res = executeToolComputation(tool, form, context.resources)
                                output = res
                                errorMessage = null
                                onSaveCalculation(res.summary, res.primary, res.note)
                            } catch (e: Exception) {
                                output = null
                                errorMessage = e.message ?: context.getString(R.string.err_invalid_input)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                )
                            )
                            .testTag("calculate_tool_button")
                    ) {
                        Text(
                            text = stringResource(R.string.tool_calculate),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }

                        OutlinedButton(
                            onClick = {
                                form = ToolFormState.initialFor(tool, defaultCurrency)
                                output = null
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("reset_tool_button")
                        ) {
                            Text(text = stringResource(R.string.tool_reset), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                output?.let { res ->
                    ToolResultsSection(
                        output = res,
                        onCopyResult = onCopyResult
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolFormBody(
    tool: ToolDescriptor,
    form: ToolFormState,
    onFormChange: (ToolFormState) -> Unit,
    onCopyResult: (String) -> Unit
) {
    when (val kind = tool.kind) {
        is ToolKind.UnitKind -> {
            val options = kind.category.units.map { unit ->
                val label = if (unit.labelRes != 0) stringResource(unit.labelRes) else unit.label
                unit.key to "$label (${unit.symbol})"
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericField(stringResource(R.string.tool_field_amount), form.amount, { onFormChange(form.copy(amount = it)) }, "tool_amount")
                UnitPairRow(
                    fromLabel = stringResource(R.string.tool_field_from_unit),
                    toLabel = stringResource(R.string.tool_field_to_unit),
                    fromValue = form.fromUnit,
                    toValue = form.toUnit,
                    options = options,
                    onFromChange = { onFormChange(form.copy(fromUnit = it)) },
                    onToChange = { onFormChange(form.copy(toUnit = it)) },
                    onSwap = { onFormChange(form.copy(fromUnit = form.toUnit, toUnit = form.fromUnit)) }
                )
            }
        }
        ToolKind.DataKind -> {
            val cat = if (form.dataSystem == "dataBinary") UnitCategory.DATA_BINARY else UnitCategory.DATA_DECIMAL
            val options = cat.units.map { unit ->
                val label = if (unit.labelRes != 0) stringResource(unit.labelRes) else unit.label
                unit.key to "$label (${unit.symbol})"
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField(
                    label = stringResource(R.string.tool_field_unit_system),
                    selectedKey = form.dataSystem,
                    options = listOf(
                        "dataDecimal" to stringResource(R.string.tool_data_si),
                        "dataBinary" to stringResource(R.string.tool_data_iec)
                    ),
                    onSelect = { sys ->
                        val nextCat = if (sys == "dataBinary") UnitCategory.DATA_BINARY else UnitCategory.DATA_DECIMAL
                        val nextFrom = nextCat.units.first().key
                        val nextTo = nextCat.units[1].key
                        onFormChange(form.copy(dataSystem = sys, fromUnit = nextFrom, toUnit = nextTo))
                    }
                )
                NumericField(stringResource(R.string.tool_field_amount), form.amount, { onFormChange(form.copy(amount = it)) }, "tool_amount")
                UnitPairRow(
                    fromLabel = stringResource(R.string.tool_field_from_unit),
                    toLabel = stringResource(R.string.tool_field_to_unit),
                    fromValue = form.fromUnit,
                    toValue = form.toUnit,
                    options = options,
                    onFromChange = { onFormChange(form.copy(fromUnit = it)) },
                    onToChange = { onFormChange(form.copy(toUnit = it)) },
                    onSwap = { onFormChange(form.copy(fromUnit = form.toUnit, toUnit = form.fromUnit)) }
                )
            }
        }
        ToolKind.TemperatureKind -> {
            val options = TemperatureScale.entries.map { it.code to stringResource(it.labelRes) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericField(stringResource(R.string.tool_field_temperature), form.amount, { onFormChange(form.copy(amount = it)) }, "tool_temp")
                UnitPairRow(
                    fromLabel = stringResource(R.string.tool_field_from_scale),
                    toLabel = stringResource(R.string.tool_field_to_scale),
                    fromValue = form.fromUnit,
                    toValue = form.toUnit,
                    options = options,
                    onFromChange = { onFormChange(form.copy(fromUnit = it)) },
                    onToChange = { onFormChange(form.copy(toUnit = it)) },
                    onSwap = { onFormChange(form.copy(fromUnit = form.toUnit, toUnit = form.fromUnit)) }
                )
            }
        }
        ToolKind.CurrencyKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericField(stringResource(R.string.tool_field_amount), form.amount, { onFormChange(form.copy(amount = it)) }, "tool_currency_amount")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextFieldBox(stringResource(R.string.tool_field_from_code), form.fromCurrency, { onFormChange(form.copy(fromCurrency = it.uppercase())) }, Modifier.weight(1f))
                    TextFieldBox(stringResource(R.string.tool_field_to_code), form.toCurrency, { onFormChange(form.copy(toCurrency = it.uppercase())) }, Modifier.weight(1f))
                }
                NumericField(stringResource(R.string.tool_field_exchange_rate), form.rate, { onFormChange(form.copy(rate = it)) }, "tool_currency_rate")
            }
        }
        ToolKind.LoanKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_loan_amount), form.principal, { onFormChange(form.copy(principal = it)) }, "loan_principal", Modifier.weight(1f))
                    NumericField(stringResource(R.string.tool_field_rate), form.annualRate, { onFormChange(form.copy(annualRate = it)) }, "loan_rate", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_duration_years), form.years, { onFormChange(form.copy(years = it)) }, "loan_years", Modifier.weight(1f))
                    NumericField(stringResource(R.string.tool_field_extra_month), form.extraPayment, { onFormChange(form.copy(extraPayment = it)) }, "loan_extra", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_upfront_fees), form.upfrontFee, { onFormChange(form.copy(upfrontFee = it)) }, "loan_fee", Modifier.weight(1f))
                    TextFieldBox(stringResource(R.string.tool_field_currency), form.currencyCode, { onFormChange(form.copy(currencyCode = it.uppercase())) }, Modifier.weight(1f))
                }
            }
        }
        ToolKind.TaxKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_amount), form.amount, { onFormChange(form.copy(amount = it)) }, "tax_amount", Modifier.weight(1f))
                    NumericField(stringResource(R.string.tool_field_tax_rate), form.annualRate, { onFormChange(form.copy(annualRate = it)) }, "tax_rate", Modifier.weight(1f))
                }
                DropdownField(
                    label = stringResource(R.string.tool_field_mode),
                    selectedKey = form.taxMode.name,
                    options = listOf(
                        TaxMode.ADD.name to stringResource(R.string.tool_tax_add),
                        TaxMode.INCLUDED.name to stringResource(R.string.tool_tax_included)
                    ),
                    onSelect = { onFormChange(form.copy(taxMode = TaxMode.valueOf(it))) }
                )
                TextFieldBox(stringResource(R.string.tool_field_currency_code), form.currencyCode, { onFormChange(form.copy(currencyCode = it.uppercase())) })
            }
        }
        ToolKind.TipKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_bill_amount), form.bill, { onFormChange(form.copy(bill = it)) }, "tip_bill", Modifier.weight(1f))
                    NumericField(stringResource(R.string.tool_field_tip_pct), form.tipPercent, { onFormChange(form.copy(tipPercent = it)) }, "tip_percent", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_people), form.people, { onFormChange(form.copy(people = it)) }, "tip_people", Modifier.weight(1f))
                    TextFieldBox(stringResource(R.string.tool_field_currency), form.currencyCode, { onFormChange(form.copy(currencyCode = it.uppercase())) }, Modifier.weight(1f))
                }
            }
        }
        ToolKind.DiscountKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_original_price), form.originalPrice, { onFormChange(form.copy(originalPrice = it)) }, "disc_price", Modifier.weight(1f))
                    NumericField(stringResource(R.string.tool_field_discount_pct), form.discountPercent, { onFormChange(form.copy(discountPercent = it)) }, "disc_percent", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField(stringResource(R.string.tool_field_add_tax_pct), form.additionalTaxPercent, { onFormChange(form.copy(additionalTaxPercent = it)) }, "disc_tax", Modifier.weight(1f))
                    TextFieldBox(stringResource(R.string.tool_field_currency), form.currencyCode, { onFormChange(form.copy(currencyCode = it.uppercase())) }, Modifier.weight(1f))
                }
            }
        }
        ToolKind.PercentageKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownField(
                    label = stringResource(R.string.tool_field_calculation),
                    selectedKey = form.percentageMode,
                    options = listOf(
                        "of" to stringResource(R.string.tool_pct_of),
                        "change" to stringResource(R.string.tool_pct_change)
                    ),
                    onSelect = { onFormChange(form.copy(percentageMode = it)) }
                )
                NumericField(
                    label = stringResource(
                        if (form.percentageMode == "change") R.string.tool_field_starting_value
                        else R.string.tool_field_value
                    ),
                    value = form.baseValue,
                    onValueChange = { onFormChange(form.copy(baseValue = it)) },
                    tag = "pct_base"
                )
                NumericField(
                    label = stringResource(
                        if (form.percentageMode == "change") R.string.tool_field_new_value
                        else R.string.tool_field_percentage
                    ),
                    value = form.percentOrNewValue,
                    onValueChange = { onFormChange(form.copy(percentOrNewValue = it)) },
                    tag = "pct_second"
                )
            }
        }
        ToolKind.DateKind -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextFieldBox(stringResource(R.string.tool_field_start_date), form.startDate, { onFormChange(form.copy(startDate = it)) }, Modifier.weight(1f))
                    TextButton(onClick = { onFormChange(form.copy(startDate = UtilityEngine.todayIsoUtc())) }) {
                        Text(stringResource(R.string.tool_today_btn))
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextFieldBox(stringResource(R.string.tool_field_end_date), form.endDate, { onFormChange(form.copy(endDate = it)) }, Modifier.weight(1f))
                    TextButton(onClick = { onFormChange(form.copy(endDate = UtilityEngine.todayIsoUtc())) }) {
                        Text(stringResource(R.string.tool_today_btn))
                    }
                }
                NumericField(stringResource(R.string.tool_field_days_add), form.daysToAdd, { onFormChange(form.copy(daysToAdd = it)) }, "date_days")
            }
        }
        ToolKind.BaseKind -> {
            val bases = listOf(
                "2" to stringResource(R.string.tool_base_bin),
                "8" to stringResource(R.string.tool_base_oct),
                "10" to stringResource(R.string.tool_base_dec),
                "16" to stringResource(R.string.tool_base_hex)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextFieldBox(stringResource(R.string.tool_field_integer_value), form.baseInput, { onFormChange(form.copy(baseInput = it)) })
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DropdownField(
                        label = stringResource(R.string.tool_field_from_base),
                        selectedKey = form.fromBase.toString(),
                        options = bases,
                        onSelect = { onFormChange(form.copy(fromBase = it.toInt())) },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownField(
                        label = stringResource(R.string.tool_field_to_base),
                        selectedKey = form.toBase.toString(),
                        options = bases,
                        onSelect = { onFormChange(form.copy(toBase = it.toInt())) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        ToolKind.BmiKind -> {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericField(stringResource(R.string.tool_field_weight_kg), form.weightKg, { onFormChange(form.copy(weightKg = it)) }, "bmi_weight", Modifier.weight(1f))
                NumericField(stringResource(R.string.tool_field_height_cm), form.heightCm, { onFormChange(form.copy(heightCm = it)) }, "bmi_height", Modifier.weight(1f))
            }
        }
        ToolKind.FormulasKind -> {
            val worldtechColors = LocalWorldtechColors.current
            val query = form.formulaFilter.trim()
            val formulaItems = com.worldtech.domain.offline.OfflineCatalog.formulas.map { entry ->
                val locTopic = if (entry.topicRes != 0) stringResource(entry.topicRes) else entry.topic
                val locTitle = if (entry.titleRes != 0) stringResource(entry.titleRes) else entry.title
                val locExpl = if (entry.explanationRes != 0) stringResource(entry.explanationRes) else entry.explanation
                Triple(entry, locTopic, locTitle to locExpl)
            }
            val formulas = formulaItems.filter { (entry, locTopic, titleExpl) ->
                val (locTitle, _) = titleExpl
                query.isBlank() ||
                    entry.topic.contains(query, ignoreCase = true) ||
                    entry.title.contains(query, ignoreCase = true) ||
                    locTopic.contains(query, ignoreCase = true) ||
                    locTitle.contains(query, ignoreCase = true) ||
                    entry.formula.contains(query, ignoreCase = true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextFieldBox(
                    label = stringResource(R.string.tool_field_filter_formulas),
                    value = form.formulaFilter,
                    onValueChange = { onFormChange(form.copy(formulaFilter = it)) }
                )
                formulas.forEach { (entry, locTopic, titleExpl) ->
                    val (locTitle, locExpl) = titleExpl
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = worldtechColors.panelInner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${locTopic.uppercase()} • $locTitle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(
                                    onClick = { onCopyResult(entry.formula) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = stringResource(R.string.tool_copy_result),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = entry.formula,
                                fontFamily = DmMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = locExpl,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.sp,
                                color = worldtechColors.mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitPairRow(
    fromLabel: String,
    toLabel: String,
    fromValue: String,
    toValue: String,
    options: List<Pair<String, String>>,
    onFromChange: (String) -> Unit,
    onToChange: (String) -> Unit,
    onSwap: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DropdownField(label = fromLabel, selectedKey = fromValue, options = options, onSelect = onFromChange)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                DropdownField(label = toLabel, selectedKey = toValue, options = options, onSelect = onToChange)
            }
            IconButton(
                onClick = onSwap,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("swap_units_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = stringResource(R.string.tool_swap_units_cd),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ToolResultsSection(
    output: ToolOutput,
    onCopyResult: (String) -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        output.items.chunked(2).forEachIndexed { rowIndex, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEachIndexed { colIndex, item ->
                    val isLast = rowIndex == output.items.chunked(2).lastIndex && colIndex == pair.lastIndex
                    Surface(
                        color = worldtechColors.panelInner,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(
                                width = 1.dp,
                                color = if (isLast) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = item.first,
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.sp,
                                color = worldtechColors.mutedText
                            )
                            Text(
                                text = item.second,
                                fontFamily = DmMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (output.schedule.isNotEmpty()) {
            Text(
                text = stringResource(R.string.tool_amort_title, output.schedule.size),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(worldtechColors.panelInner)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                ScheduleRowHeader()
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 6.dp))
                output.schedule.take(60).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ScheduleCell("#${row.month}", 46.dp, TextAlign.Start)
                        ScheduleCell(FinanceEngine.formatMoney(row.payment, output.currency), 92.dp)
                        ScheduleCell(FinanceEngine.formatMoney(row.principal, output.currency), 92.dp)
                        ScheduleCell(FinanceEngine.formatMoney(row.interest, output.currency), 92.dp)
                        ScheduleCell(FinanceEngine.formatMoney(row.balance, output.currency), 104.dp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (output.schedule.size > 60) {
                    Text(
                        text = stringResource(R.string.tool_amort_showing_limit, output.schedule.size),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = worldtechColors.mutedText,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        if (!output.note.isNullOrBlank()) {
            Text(
                text = output.note,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = worldtechColors.mutedText
            )
        }

        OutlinedButton(
            onClick = { onCopyResult(output.primary) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("copy_tool_result")
        ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.tool_copy_result))
        }
    }
}

@Composable
private fun ScheduleRowHeader() {
    val worldtechColors = LocalWorldtechColors.current
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.tool_col_mo), style = MaterialTheme.typography.labelSmall, color = worldtechColors.mutedText, modifier = Modifier.width(46.dp))
        Text(stringResource(R.string.tool_col_payment), style = MaterialTheme.typography.labelSmall, color = worldtechColors.mutedText, textAlign = TextAlign.End, modifier = Modifier.width(92.dp))
        Text(stringResource(R.string.tool_col_principal), style = MaterialTheme.typography.labelSmall, color = worldtechColors.mutedText, textAlign = TextAlign.End, modifier = Modifier.width(92.dp))
        Text(stringResource(R.string.tool_col_interest), style = MaterialTheme.typography.labelSmall, color = worldtechColors.mutedText, textAlign = TextAlign.End, modifier = Modifier.width(92.dp))
        Text(stringResource(R.string.tool_col_balance), style = MaterialTheme.typography.labelSmall, color = worldtechColors.mutedText, textAlign = TextAlign.End, modifier = Modifier.width(104.dp))
    }
}

@Composable
private fun ScheduleCell(text: String, width: androidx.compose.ui.unit.Dp, align: TextAlign = TextAlign.End) {
    Text(
        text = text,
        fontFamily = DmMonoFontFamily,
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = align,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
    )
}

@Composable
private fun TextFieldBox(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(
    label: String,
    selectedKey: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedKey }?.second ?: selectedKey

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (key, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        onSelect(key)
                        expanded = false
                    }
                )
            }
        }
    }
}

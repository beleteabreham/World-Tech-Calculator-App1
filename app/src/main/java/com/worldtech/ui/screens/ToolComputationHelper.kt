package com.worldtech.ui.screens

import android.content.res.Resources
import androidx.annotation.StringRes
import com.worldtech.R
import com.worldtech.data.model.ToolDescriptor
import com.worldtech.data.model.ToolKind
import com.worldtech.domain.conversions.ConversionEngine
import com.worldtech.domain.conversions.TemperatureScale
import com.worldtech.domain.conversions.UnitCategory
import com.worldtech.domain.finance.AmortizationRow
import com.worldtech.domain.finance.FinanceEngine
import com.worldtech.domain.finance.TaxMode
import com.worldtech.domain.utilities.UtilityEngine

data class ToolOutput(
    val summary: String,
    val primary: String,
    val items: List<Pair<String, String>>,
    val schedule: List<AmortizationRow> = emptyList(),
    val currency: String = "USD",
    val note: String? = null
)

data class ToolFormState(
    val amount: String = "1",
    val fromUnit: String = "",
    val toUnit: String = "",
    val dataSystem: String = "dataDecimal",
    val fromCurrency: String = "USD",
    val toCurrency: String = "EUR",
    val rate: String = "0.92",
    val principal: String = "100000",
    val annualRate: String = "6",
    val years: String = "3",
    val extraPayment: String = "0",
    val upfrontFee: String = "0",
    val currencyCode: String = "USD",
    val taxMode: TaxMode = TaxMode.ADD,
    val bill: String = "80",
    val tipPercent: String = "15",
    val people: String = "2",
    val originalPrice: String = "100",
    val discountPercent: String = "20",
    val additionalTaxPercent: String = "0",
    val percentageMode: String = "of",
    val baseValue: String = "200",
    val percentOrNewValue: String = "15",
    val startDate: String = UtilityEngine.todayIsoUtc(),
    val endDate: String = UtilityEngine.todayIsoUtc(),
    val daysToAdd: String = "0",
    val baseInput: String = "101101",
    val fromBase: Int = 2,
    val toBase: Int = 10,
    val weightKg: String = "70",
    val heightCm: String = "175",
    val formulaFilter: String = ""
) {
    companion object {
        fun initialFor(tool: ToolDescriptor, defaultCurrency: String): ToolFormState {
            return when (val kind = tool.kind) {
                is ToolKind.UnitKind -> ToolFormState(
                    amount = "1",
                    fromUnit = kind.category.units.first().key,
                    toUnit = kind.category.units.getOrElse(1) { kind.category.units.first() }.key,
                    currencyCode = defaultCurrency
                )
                ToolKind.DataKind -> ToolFormState(
                    amount = "1",
                    dataSystem = "dataDecimal",
                    fromUnit = UnitCategory.DATA_DECIMAL.units.first().key,
                    toUnit = UnitCategory.DATA_DECIMAL.units[1].key,
                    currencyCode = defaultCurrency
                )
                ToolKind.TemperatureKind -> ToolFormState(
                    amount = "25",
                    fromUnit = "C",
                    toUnit = "F",
                    currencyCode = defaultCurrency
                )
                ToolKind.CurrencyKind -> ToolFormState(
                    amount = "100",
                    fromCurrency = defaultCurrency,
                    toCurrency = if (defaultCurrency == "EUR") "USD" else "EUR",
                    rate = "0.92",
                    currencyCode = defaultCurrency
                )
                else -> ToolFormState(
                    currencyCode = defaultCurrency
                )
            }
        }
    }
}

private fun s(res: Resources?, @StringRes id: Int, fallback: String): String =
    if (res != null && id != 0) res.getString(id) else fallback

private fun sf(res: Resources?, @StringRes id: Int, fallback: String, vararg args: Any): String =
    if (res != null && id != 0) res.getString(id, *args) else fallback

private fun parseDouble(raw: String, label: String, res: Resources?): Double {
    val v = raw.trim().toDoubleOrNull()
    if (v == null || !v.isFinite()) {
        throw IllegalArgumentException(sf(res, R.string.err_invalid_field, "Enter a valid value for $label.", label))
    }
    return v
}

private fun parseInt(raw: String, label: String, res: Resources?): Int {
    val v = raw.trim().toIntOrNull()
        ?: throw IllegalArgumentException(sf(res, R.string.err_whole_number, "$label must be a whole number.", label))
    return v
}

fun executeToolComputation(
    tool: ToolDescriptor,
    form: ToolFormState,
    res: Resources? = null
): ToolOutput {
    return when (val kind = tool.kind) {
        is ToolKind.UnitKind -> {
            val amount = parseDouble(form.amount, s(res, R.string.tool_field_amount, "amount"), res)
            val converted = ConversionEngine.convert(amount, form.fromUnit, form.toUnit, kind.category)
            val fromDef = kind.category.findUnit(form.fromUnit)
            val toDef = kind.category.findUnit(form.toUnit)
            val primary = "${ConversionEngine.formatNumber(converted)} ${toDef.symbol}"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol} → ${toDef.symbol}",
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_input, "Input") to "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol}",
                    s(res, R.string.tool_res_converted, "Converted") to primary
                )
            )
        }
        ToolKind.DataKind -> {
            val cat = if (form.dataSystem == "dataBinary") UnitCategory.DATA_BINARY else UnitCategory.DATA_DECIMAL
            val amount = parseDouble(form.amount, s(res, R.string.tool_field_amount, "amount"), res)
            val converted = ConversionEngine.convert(amount, form.fromUnit, form.toUnit, cat)
            val fromDef = cat.findUnit(form.fromUnit)
            val toDef = cat.findUnit(form.toUnit)
            val primary = "${ConversionEngine.formatNumber(converted)} ${toDef.symbol}"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol} → ${toDef.symbol}",
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_input, "Input") to "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol}",
                    s(res, R.string.tool_res_converted, "Converted") to primary
                )
            )
        }
        ToolKind.TemperatureKind -> {
            val amount = parseDouble(form.amount, s(res, R.string.tool_field_temperature, "temperature"), res)
            val fromScale = TemperatureScale.valueOf(form.fromUnit)
            val toScale = TemperatureScale.valueOf(form.toUnit)
            val converted = ConversionEngine.convertTemperature(amount, fromScale, toScale)
            val primary = "${ConversionEngine.formatNumber(converted)} °${toScale.code}"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount)} °${fromScale.code} → °${toScale.code}",
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_original, "Original") to "${ConversionEngine.formatNumber(amount)} °${fromScale.code}",
                    s(res, R.string.tool_res_converted, "Converted") to primary
                )
            )
        }
        ToolKind.CurrencyKind -> {
            val amount = parseDouble(form.amount, s(res, R.string.tool_field_amount, "amount"), res)
            val rate = parseDouble(form.rate, s(res, R.string.tool_field_exchange_rate, "exchange rate"), res)
            val (converted, pair) = ConversionEngine.convertCurrency(
                amount = amount,
                fromCode = form.fromCurrency,
                toCode = form.toCurrency,
                rate = rate
            )
            val (from, to) = pair
            val primary = "${ConversionEngine.formatNumber(converted, 2)} $to"
            val formattedAmount = ConversionEngine.formatNumber(amount, 2)
            ToolOutput(
                summary = sf(res, R.string.tool_res_rate_summary, "$formattedAmount $from at rate $rate", formattedAmount, from, rate.toString()),
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_original, "Original") to "$formattedAmount $from",
                    s(res, R.string.tool_res_exchange_rate, "Exchange rate") to "1 $from = $rate $to",
                    s(res, R.string.tool_res_converted, "Converted") to primary
                ),
                note = s(res, R.string.tool_res_currency_note, "Exchange rate is entered manually. Live rates are not fetched.")
            )
        }
        ToolKind.LoanKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val principal = parseDouble(form.principal, s(res, R.string.tool_field_loan_amount, "loan amount"), res)
            val annualRate = parseDouble(form.annualRate, s(res, R.string.tool_field_rate, "annual interest rate"), res)
            val years = parseDouble(form.years, s(res, R.string.tool_field_duration_years, "duration"), res)
            val extra = parseDouble(form.extraPayment.ifBlank { "0" }, s(res, R.string.tool_field_extra_month, "extra payment"), res)
            val fee = parseDouble(form.upfrontFee.ifBlank { "0" }, s(res, R.string.tool_field_upfront_fees, "upfront fees"), res)
            val loanRes = FinanceEngine.calculateLoan(principal, annualRate, years, extra, fee)
            val perMo = s(res, R.string.tool_res_per_mo_suffix, "/mo")
            val primary = "${FinanceEngine.formatMoney(loanRes.payment, cur)}$perMo"
            val formattedPrincipal = FinanceEngine.formatMoney(principal, cur)
            ToolOutput(
                summary = sf(res, R.string.tool_res_loan_summary, "Loan $formattedPrincipal at $annualRate% for $years yrs", formattedPrincipal, annualRate.toString(), years.toString()),
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_scheduled_payment, "Scheduled payment") to FinanceEngine.formatMoney(loanRes.payment, cur),
                    s(res, R.string.tool_res_total_interest, "Total interest") to FinanceEngine.formatMoney(loanRes.totalInterest, cur),
                    s(res, R.string.tool_res_total_payments, "Total payments") to FinanceEngine.formatMoney(loanRes.totalPaid, cur),
                    s(res, R.string.tool_res_fees, "Fees") to FinanceEngine.formatMoney(loanRes.fee, cur),
                    s(res, R.string.tool_res_total_cost_fees, "Total cost incl. fees") to FinanceEngine.formatMoney(loanRes.totalCost, cur),
                    s(res, R.string.tool_res_estimated_payoff, "Estimated payoff") to sf(res, R.string.tool_res_months, "${loanRes.months} months", loanRes.months)
                ),
                schedule = loanRes.schedule,
                currency = cur,
                note = s(res, R.string.tool_res_loan_note, "Estimate assumes fixed-rate monthly amortization. Lender terms may differ.")
            )
        }
        ToolKind.TaxKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val amount = parseDouble(form.amount, s(res, R.string.tool_field_amount, "amount"), res)
            val rate = parseDouble(form.annualRate, s(res, R.string.tool_field_tax_rate, "tax rate"), res)
            val taxRes = FinanceEngine.calculateTax(amount, rate, form.taxMode)
            val primary = FinanceEngine.formatMoney(taxRes.total, cur)
            val summary = if (form.taxMode == TaxMode.ADD) {
                sf(res, R.string.tool_res_tax_added_summary, "Tax added at $rate%", rate.toString())
            } else {
                sf(res, R.string.tool_res_tax_extracted_summary, "Tax extracted at $rate%", rate.toString())
            }
            ToolOutput(
                summary = summary,
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_pre_tax, "Pre-tax amount") to FinanceEngine.formatMoney(taxRes.subtotal, cur),
                    s(res, R.string.tool_res_tax, "Tax") to FinanceEngine.formatMoney(taxRes.tax, cur),
                    s(res, R.string.tool_res_total, "Total") to primary
                ),
                currency = cur,
                note = s(res, R.string.tool_res_tax_note, "General arithmetic estimate only. Actual tax rounding depends on jurisdiction.")
            )
        }
        ToolKind.TipKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val bill = parseDouble(form.bill, s(res, R.string.tool_field_bill_amount, "bill amount"), res)
            val percent = parseDouble(form.tipPercent, s(res, R.string.tool_field_tip_pct, "tip percentage"), res)
            val people = parseInt(form.people, s(res, R.string.tool_field_people, "number of people"), res)
            val tipRes = FinanceEngine.calculateTip(bill, percent, people)
            val formattedPerPerson = FinanceEngine.formatMoney(tipRes.totalPerPerson, cur)
            val primary = sf(res, R.string.tool_res_per_person_value, "$formattedPerPerson / person", formattedPerPerson)
            ToolOutput(
                summary = sf(res, R.string.tool_res_tip_summary, "$percent% tip split between $people", percent.toString(), people),
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_tip_amount, "Tip amount") to FinanceEngine.formatMoney(tipRes.tip, cur),
                    s(res, R.string.tool_res_total_bill, "Total bill") to FinanceEngine.formatMoney(tipRes.total, cur),
                    s(res, R.string.tool_res_tip_per_person, "Tip per person") to FinanceEngine.formatMoney(tipRes.tipPerPerson, cur),
                    s(res, R.string.tool_res_total_per_person, "Total per person") to primary
                ),
                currency = cur
            )
        }
        ToolKind.DiscountKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val price = parseDouble(form.originalPrice, s(res, R.string.tool_field_original_price, "original price"), res)
            val percent = parseDouble(form.discountPercent, s(res, R.string.tool_field_discount_pct, "discount"), res)
            val taxPercent = parseDouble(form.additionalTaxPercent.ifBlank { "0" }, s(res, R.string.tool_field_add_tax_pct, "additional tax"), res)
            val discRes = FinanceEngine.calculateDiscount(price, percent, taxPercent)
            val primary = FinanceEngine.formatMoney(discRes.total, cur)
            val formattedPrice = FinanceEngine.formatMoney(price, cur)
            ToolOutput(
                summary = sf(res, R.string.tool_res_discount_summary, "$percent% discount on $formattedPrice", percent.toString(), formattedPrice),
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_original, "Original") to FinanceEngine.formatMoney(discRes.price, cur),
                    s(res, R.string.tool_res_savings, "Savings") to FinanceEngine.formatMoney(discRes.savings, cur),
                    s(res, R.string.tool_res_after_discount, "After discount") to FinanceEngine.formatMoney(discRes.subtotal, cur),
                    s(res, R.string.tool_res_tax, "Tax") to FinanceEngine.formatMoney(discRes.tax, cur),
                    s(res, R.string.tool_res_final_total, "Final total") to primary
                ),
                currency = cur
            )
        }
        ToolKind.PercentageKind -> {
            val vLabel = if (form.percentageMode == "change") {
                s(res, R.string.tool_field_starting_value, "starting value")
            } else {
                s(res, R.string.tool_field_value, "value")
            }
            val pLabel = if (form.percentageMode == "change") {
                s(res, R.string.tool_field_new_value, "new value")
            } else {
                s(res, R.string.tool_field_percentage, "percentage")
            }
            val v = parseDouble(form.baseValue, vLabel, res)
            val p = parseDouble(form.percentOrNewValue, pLabel, res)
            if (form.percentageMode == "change") {
                val pctRes = UtilityEngine.percentageChange(v, p)
                val primary = "${ConversionEngine.formatNumber(pctRes)}%"
                ToolOutput(
                    summary = sf(res, R.string.tool_res_pct_change_summary, "Change from $v to $p", v.toString(), p.toString()),
                    primary = primary,
                    items = listOf(
                        s(res, R.string.tool_field_starting_value, "Starting value") to ConversionEngine.formatNumber(v),
                        s(res, R.string.tool_field_new_value, "New value") to ConversionEngine.formatNumber(p),
                        s(res, R.string.tool_res_pct_change_label, "Percentage change") to primary
                    )
                )
            } else {
                val pctRes = UtilityEngine.percentageOf(v, p)
                val primary = ConversionEngine.formatNumber(pctRes)
                ToolOutput(
                    summary = sf(res, R.string.tool_res_pct_of_summary, "$p% of $v", p.toString(), v.toString()),
                    primary = primary,
                    items = listOf(
                        s(res, R.string.tool_field_value, "Value") to ConversionEngine.formatNumber(v),
                        s(res, R.string.tool_field_percentage, "Percentage") to "$p%",
                        s(res, R.string.tool_res_result, "Result") to primary
                    )
                )
            }
        }
        ToolKind.DateKind -> {
            val days = parseInt(form.daysToAdd.ifBlank { "0" }, s(res, R.string.tool_field_days_add, "days to add"), res)
            val diff = UtilityEngine.dateDiffDays(form.startDate, form.endDate)
            val added = UtilityEngine.addDaysToIsoDate(form.startDate, days)
            val primary = sf(res, R.string.tool_res_days, "$diff days", diff)
            ToolOutput(
                summary = sf(res, R.string.tool_res_date_diff_summary, "Date difference ${form.startDate} to ${form.endDate}", form.startDate, form.endDate),
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_field_start_date, "Start date") to form.startDate,
                    s(res, R.string.tool_field_end_date, "End date") to form.endDate,
                    s(res, R.string.tool_res_difference, "Difference") to primary,
                    sf(res, R.string.tool_res_date_plus_days, "Start date + $days days", days) to added
                )
            )
        }
        ToolKind.BaseKind -> {
            val converted = UtilityEngine.convertBase(form.baseInput, form.fromBase, form.toBase)
            val inputTrim = form.baseInput.trim()
            ToolOutput(
                summary = sf(res, R.string.tool_res_base_summary, "$inputTrim (base ${form.fromBase}) → base ${form.toBase}", inputTrim, form.fromBase, form.toBase),
                primary = converted,
                items = listOf(
                    s(res, R.string.tool_res_input, "Input") to sf(res, R.string.tool_res_base_value, "$inputTrim (base ${form.fromBase})", inputTrim, form.fromBase),
                    s(res, R.string.tool_res_converted, "Converted") to sf(res, R.string.tool_res_base_value, "$converted (base ${form.toBase})", converted, form.toBase)
                )
            )
        }
        ToolKind.BmiKind -> {
            val weight = parseDouble(form.weightKg, s(res, R.string.tool_field_weight_kg, "weight"), res)
            val height = parseDouble(form.heightCm, s(res, R.string.tool_field_height_cm, "height"), res)
            val bmiRes = UtilityEngine.calculateBmi(weight, height)
            val primary = ConversionEngine.formatNumber(bmiRes.value, 1)
            val localizedCategory = when (bmiRes.category) {
                "Underweight" -> s(res, R.string.bmi_underweight, bmiRes.category)
                "Healthy range" -> s(res, R.string.bmi_healthy, bmiRes.category)
                "Overweight" -> s(res, R.string.bmi_overweight, bmiRes.category)
                "Obesity range" -> s(res, R.string.bmi_obese, bmiRes.category)
                else -> bmiRes.category
            }
            ToolOutput(
                summary = sf(res, R.string.tool_res_bmi_summary, "BMI (${weight}kg, ${height}cm)", weight.toString(), height.toString()),
                primary = primary,
                items = listOf(
                    s(res, R.string.tool_res_bmi, "BMI") to primary,
                    s(res, R.string.tool_res_screening_cat, "Screening category") to localizedCategory
                ),
                note = s(res, R.string.bmi_note, bmiRes.note)
            )
        }
        ToolKind.FormulasKind -> {
            val query = form.formulaFilter.trim()
            val matches = com.worldtech.domain.offline.OfflineCatalog.formulas.filter { entry ->
                val locTopic = s(res, entry.topicRes, entry.topic)
                val locTitle = s(res, entry.titleRes, entry.title)
                query.isBlank() ||
                    entry.topic.contains(query, ignoreCase = true) ||
                    entry.title.contains(query, ignoreCase = true) ||
                    locTopic.contains(query, ignoreCase = true) ||
                    locTitle.contains(query, ignoreCase = true) ||
                    entry.formula.contains(query, ignoreCase = true)
            }
            val first = matches.firstOrNull()
            val firstNote = first?.let { s(res, it.explanationRes, it.explanation) }
                ?: s(res, R.string.tool_res_formulas_note, "Available completely offline.")
            ToolOutput(
                summary = sf(res, R.string.tool_res_formulas_summary, "Offline formulas (${matches.size} entries)", matches.size),
                primary = first?.formula ?: s(res, R.string.tool_res_no_formula_matched, "No formula matched"),
                items = matches.map { entry ->
                    "${s(res, entry.topicRes, entry.topic)} • ${s(res, entry.titleRes, entry.title)}" to entry.formula
                },
                note = firstNote
            )
        }
    }
}

package com.example.ui.screens

import com.example.data.model.ToolDescriptor
import com.example.data.model.ToolKind
import com.example.domain.conversions.ConversionEngine
import com.example.domain.conversions.TemperatureScale
import com.example.domain.conversions.UnitCategory
import com.example.domain.finance.AmortizationRow
import com.example.domain.finance.FinanceEngine
import com.example.domain.finance.TaxMode
import com.example.domain.utilities.UtilityEngine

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
    val heightCm: String = "175"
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

private fun parseDouble(raw: String, label: String): Double {
    val v = raw.trim().toDoubleOrNull()
    if (v == null || !v.isFinite()) {
        throw IllegalArgumentException("Enter a valid value for $label.")
    }
    return v
}

private fun parseInt(raw: String, label: String): Int {
    val v = raw.trim().toIntOrNull()
        ?: throw IllegalArgumentException("$label must be a whole number.")
    return v
}

fun executeToolComputation(tool: ToolDescriptor, form: ToolFormState): ToolOutput {
    return when (val kind = tool.kind) {
        is ToolKind.UnitKind -> {
            val amount = parseDouble(form.amount, "amount")
            val converted = ConversionEngine.convert(amount, form.fromUnit, form.toUnit, kind.category)
            val fromDef = kind.category.findUnit(form.fromUnit)
            val toDef = kind.category.findUnit(form.toUnit)
            val primary = "${ConversionEngine.formatNumber(converted)} ${toDef.symbol}"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol} → ${toDef.symbol}",
                primary = primary,
                items = listOf(
                    "Input" to "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol}",
                    "Converted" to primary
                )
            )
        }
        ToolKind.DataKind -> {
            val cat = if (form.dataSystem == "dataBinary") UnitCategory.DATA_BINARY else UnitCategory.DATA_DECIMAL
            val amount = parseDouble(form.amount, "amount")
            val converted = ConversionEngine.convert(amount, form.fromUnit, form.toUnit, cat)
            val fromDef = cat.findUnit(form.fromUnit)
            val toDef = cat.findUnit(form.toUnit)
            val primary = "${ConversionEngine.formatNumber(converted)} ${toDef.symbol}"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol} → ${toDef.symbol}",
                primary = primary,
                items = listOf(
                    "Input" to "${ConversionEngine.formatNumber(amount)} ${fromDef.symbol}",
                    "Converted" to primary
                )
            )
        }
        ToolKind.TemperatureKind -> {
            val amount = parseDouble(form.amount, "temperature")
            val fromScale = TemperatureScale.valueOf(form.fromUnit)
            val toScale = TemperatureScale.valueOf(form.toUnit)
            val converted = ConversionEngine.convertTemperature(amount, fromScale, toScale)
            val primary = "${ConversionEngine.formatNumber(converted)} °${toScale.code}"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount)} °${fromScale.code} → °${toScale.code}",
                primary = primary,
                items = listOf(
                    "Original" to "${ConversionEngine.formatNumber(amount)} °${fromScale.code}",
                    "Converted" to primary
                )
            )
        }
        ToolKind.CurrencyKind -> {
            val amount = parseDouble(form.amount, "amount")
            val rate = parseDouble(form.rate, "exchange rate")
            val (converted, pair) = ConversionEngine.convertCurrency(
                amount = amount,
                fromCode = form.fromCurrency,
                toCode = form.toCurrency,
                rate = rate
            )
            val (from, to) = pair
            val primary = "${ConversionEngine.formatNumber(converted, 2)} $to"
            ToolOutput(
                summary = "${ConversionEngine.formatNumber(amount, 2)} $from at rate $rate",
                primary = primary,
                items = listOf(
                    "Original" to "${ConversionEngine.formatNumber(amount, 2)} $from",
                    "Exchange rate" to "1 $from = $rate $to",
                    "Converted" to primary
                ),
                note = "Exchange rate is entered manually. Live rates are not fetched."
            )
        }
        ToolKind.LoanKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val principal = parseDouble(form.principal, "loan amount")
            val annualRate = parseDouble(form.annualRate, "annual interest rate")
            val years = parseDouble(form.years, "duration")
            val extra = parseDouble(form.extraPayment.ifBlank { "0" }, "extra payment")
            val fee = parseDouble(form.upfrontFee.ifBlank { "0" }, "upfront fees")
            val res = FinanceEngine.calculateLoan(principal, annualRate, years, extra, fee)
            val primary = "${FinanceEngine.formatMoney(res.payment, cur)}/mo"
            ToolOutput(
                summary = "Loan ${FinanceEngine.formatMoney(principal, cur)} at $annualRate% for $years yrs",
                primary = primary,
                items = listOf(
                    "Scheduled payment" to FinanceEngine.formatMoney(res.payment, cur),
                    "Total interest" to FinanceEngine.formatMoney(res.totalInterest, cur),
                    "Total payments" to FinanceEngine.formatMoney(res.totalPaid, cur),
                    "Fees" to FinanceEngine.formatMoney(res.fee, cur),
                    "Total cost incl. fees" to FinanceEngine.formatMoney(res.totalCost, cur),
                    "Estimated payoff" to "${res.months} months"
                ),
                schedule = res.schedule,
                currency = cur,
                note = "Estimate assumes fixed-rate monthly amortization. Lender terms may differ."
            )
        }
        ToolKind.TaxKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val amount = parseDouble(form.amount, "amount")
            val rate = parseDouble(form.annualRate, "tax rate")
            val res = FinanceEngine.calculateTax(amount, rate, form.taxMode)
            val primary = FinanceEngine.formatMoney(res.total, cur)
            ToolOutput(
                summary = "Tax ${if (form.taxMode == TaxMode.ADD) "added" else "extracted"} at $rate%",
                primary = primary,
                items = listOf(
                    "Pre-tax amount" to FinanceEngine.formatMoney(res.subtotal, cur),
                    "Tax" to FinanceEngine.formatMoney(res.tax, cur),
                    "Total" to primary
                ),
                currency = cur,
                note = "General arithmetic estimate only. Actual tax rounding depends on jurisdiction."
            )
        }
        ToolKind.TipKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val bill = parseDouble(form.bill, "bill amount")
            val percent = parseDouble(form.tipPercent, "tip percentage")
            val people = parseInt(form.people, "number of people")
            val res = FinanceEngine.calculateTip(bill, percent, people)
            val primary = "${FinanceEngine.formatMoney(res.totalPerPerson, cur)} / person"
            ToolOutput(
                summary = "$percent% tip split between $people",
                primary = primary,
                items = listOf(
                    "Tip amount" to FinanceEngine.formatMoney(res.tip, cur),
                    "Total bill" to FinanceEngine.formatMoney(res.total, cur),
                    "Tip per person" to FinanceEngine.formatMoney(res.tipPerPerson, cur),
                    "Total per person" to primary
                ),
                currency = cur
            )
        }
        ToolKind.DiscountKind -> {
            val cur = ConversionEngine.validateCurrencyCode(form.currencyCode)
            val price = parseDouble(form.originalPrice, "original price")
            val percent = parseDouble(form.discountPercent, "discount")
            val taxPercent = parseDouble(form.additionalTaxPercent.ifBlank { "0" }, "additional tax")
            val res = FinanceEngine.calculateDiscount(price, percent, taxPercent)
            val primary = FinanceEngine.formatMoney(res.total, cur)
            ToolOutput(
                summary = "$percent% discount on ${FinanceEngine.formatMoney(price, cur)}",
                primary = primary,
                items = listOf(
                    "Original" to FinanceEngine.formatMoney(res.price, cur),
                    "Savings" to FinanceEngine.formatMoney(res.savings, cur),
                    "After discount" to FinanceEngine.formatMoney(res.subtotal, cur),
                    "Tax" to FinanceEngine.formatMoney(res.tax, cur),
                    "Final total" to primary
                ),
                currency = cur
            )
        }
        ToolKind.PercentageKind -> {
            val v = parseDouble(form.baseValue, "value")
            val p = parseDouble(form.percentOrNewValue, "percentage / new value")
            if (form.percentageMode == "change") {
                val res = UtilityEngine.percentageChange(v, p)
                val primary = "${ConversionEngine.formatNumber(res)}%"
                ToolOutput(
                    summary = "Change from $v to $p",
                    primary = primary,
                    items = listOf(
                        "Starting value" to ConversionEngine.formatNumber(v),
                        "New value" to ConversionEngine.formatNumber(p),
                        "Percentage change" to primary
                    )
                )
            } else {
                val res = UtilityEngine.percentageOf(v, p)
                val primary = ConversionEngine.formatNumber(res)
                ToolOutput(
                    summary = "$p% of $v",
                    primary = primary,
                    items = listOf(
                        "Value" to ConversionEngine.formatNumber(v),
                        "Percentage" to "$p%",
                        "Result" to primary
                    )
                )
            }
        }
        ToolKind.DateKind -> {
            val days = parseInt(form.daysToAdd.ifBlank { "0" }, "days to add")
            val diff = UtilityEngine.dateDiffDays(form.startDate, form.endDate)
            val added = UtilityEngine.addDaysToIsoDate(form.startDate, days)
            val primary = "$diff days"
            ToolOutput(
                summary = "Date difference ${form.startDate} to ${form.endDate}",
                primary = primary,
                items = listOf(
                    "Start date" to form.startDate,
                    "End date" to form.endDate,
                    "Difference" to primary,
                    "Start date + $days days" to added
                )
            )
        }
        ToolKind.BaseKind -> {
            val converted = UtilityEngine.convertBase(form.baseInput, form.fromBase, form.toBase)
            ToolOutput(
                summary = "${form.baseInput.trim()} (base ${form.fromBase}) → base ${form.toBase}",
                primary = converted,
                items = listOf(
                    "Input" to "${form.baseInput.trim()} (base ${form.fromBase})",
                    "Converted" to "$converted (base ${form.toBase})"
                )
            )
        }
        ToolKind.BmiKind -> {
            val weight = parseDouble(form.weightKg, "weight")
            val height = parseDouble(form.heightCm, "height")
            val res = UtilityEngine.calculateBmi(weight, height)
            val primary = ConversionEngine.formatNumber(res.value, 1)
            ToolOutput(
                summary = "BMI (${weight}kg, ${height}cm)",
                primary = primary,
                items = listOf(
                    "BMI" to primary,
                    "Screening category" to res.category
                ),
                note = res.note
            )
        }
    }
}

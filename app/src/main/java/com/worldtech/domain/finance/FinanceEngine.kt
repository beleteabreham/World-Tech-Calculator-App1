package com.worldtech.domain.finance

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class AmortizationRow(
    val month: Int,
    val payment: Double,
    val principal: Double,
    val interest: Double,
    val balance: Double
)

data class LoanResult(
    val payment: Double,
    val totalInterest: Double,
    val totalPaid: Double,
    val totalCost: Double,
    val fee: Double,
    val months: Int,
    val schedule: List<AmortizationRow>
)

enum class TaxMode {
    ADD,
    INCLUDED
}

data class TaxResult(
    val subtotal: Double,
    val tax: Double,
    val total: Double
)

data class TipResult(
    val tip: Double,
    val total: Double,
    val tipPerPerson: Double,
    val totalPerPerson: Double
)

data class DiscountResult(
    val price: Double,
    val savings: Double,
    val subtotal: Double,
    val tax: Double,
    val total: Double
)

object FinanceEngine {

    fun formatMoney(amount: Double, currencyCode: String = "USD"): String {
        val cleanCode = currencyCode.trim().uppercase()
        val nf = NumberFormat.getCurrencyInstance(Locale.getDefault())
        return try {
            nf.currency = Currency.getInstance(cleanCode)
            nf.maximumFractionDigits = 2
            nf.format(if (amount == 0.0) 0.0 else amount)
        } catch (_: Exception) {
            val num = NumberFormat.getNumberInstance(Locale.getDefault()).apply {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            }.format(if (amount == 0.0) 0.0 else amount)
            "$cleanCode $num"
        }
    }

    fun calculateLoan(
        principal: Double,
        annualRate: Double,
        years: Double,
        extra: Double = 0.0,
        fee: Double = 0.0
    ): LoanResult {
        if (!principal.isFinite() || !annualRate.isFinite() || !years.isFinite() ||
            !extra.isFinite() || !fee.isFinite() ||
            principal <= 0.0 || annualRate < 0.0 || years <= 0.0 || extra < 0.0 || fee < 0.0
        ) {
            throw IllegalArgumentException("Enter a valid amount, rate, duration, fee, and extra payment.")
        }

        val monthlyRate = annualRate / 1200.0
        val n = ceil(years * 12.0).toInt().coerceAtLeast(1)
        val scheduledPayment = if (monthlyRate > 0.0) {
            principal * monthlyRate / (1.0 - (1.0 + monthlyRate).pow(-n))
        } else {
            principal / n
        }

        var balance = principal
        var totalInterest = 0.0
        var totalPaid = 0.0
        var month = 0
        val schedule = mutableListOf<AmortizationRow>()

        while (balance > 1e-7 && month < 1200) {
            month++
            val interest = balance * monthlyRate
            val paidPrincipal = if (monthlyRate > 0.0) {
                min(balance, max(0.0, scheduledPayment - interest) + extra)
            } else {
                min(balance, scheduledPayment + extra)
            }
            val amount = paidPrincipal + interest
            balance = max(0.0, balance - paidPrincipal)
            totalInterest += interest
            totalPaid += amount
            schedule.add(
                AmortizationRow(
                    month = month,
                    payment = amount,
                    principal = paidPrincipal,
                    interest = interest,
                    balance = balance
                )
            )
        }

        return LoanResult(
            payment = scheduledPayment,
            totalInterest = totalInterest,
            totalPaid = totalPaid,
            totalCost = totalPaid + fee,
            fee = fee,
            months = month,
            schedule = schedule
        )
    }

    fun calculateTax(amount: Double, rate: Double, mode: TaxMode): TaxResult {
        if (!amount.isFinite() || amount < 0.0 || !rate.isFinite() || rate < 0.0 || rate > 1000.0) {
            throw IllegalArgumentException("Enter a valid amount and tax rate.")
        }
        val subtotal = if (mode == TaxMode.INCLUDED) amount / (1.0 + rate / 100.0) else amount
        val total = if (mode == TaxMode.INCLUDED) amount else amount * (1.0 + rate / 100.0)
        return TaxResult(
            subtotal = subtotal,
            tax = total - subtotal,
            total = total
        )
    }

    fun calculateTip(bill: Double, percent: Double, people: Int): TipResult {
        if (!bill.isFinite() || bill < 0.0 || !percent.isFinite() || percent < 0.0 || people < 1) {
            throw IllegalArgumentException("Enter a valid bill, tip percentage, and people count.")
        }
        val tip = bill * percent / 100.0
        val total = bill + tip
        return TipResult(
            tip = tip,
            total = total,
            tipPerPerson = tip / people,
            totalPerPerson = total / people
        )
    }

    fun calculateDiscount(price: Double, percent: Double, taxPercent: Double): DiscountResult {
        if (!price.isFinite() || price < 0.0 || !percent.isFinite() || percent < 0.0 || percent > 100.0 ||
            !taxPercent.isFinite() || taxPercent < 0.0
        ) {
            throw IllegalArgumentException("Enter valid price, discount, and tax.")
        }
        val savings = price * percent / 100.0
        val subtotal = price - savings
        val tax = subtotal * taxPercent / 100.0
        return DiscountResult(
            price = price,
            savings = savings,
            subtotal = subtotal,
            tax = tax,
            total = subtotal + tax
        )
    }
}

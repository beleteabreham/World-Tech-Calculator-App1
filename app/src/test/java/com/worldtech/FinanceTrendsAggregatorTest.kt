package com.worldtech

import com.google.firebase.Timestamp
import com.worldtech.data.model.CalculationRecord
import com.worldtech.domain.finance.FinanceToolCategory
import com.worldtech.domain.finance.FinanceTrendsAggregator
import com.worldtech.domain.finance.TrendRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class FinanceTrendsAggregatorTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val dayMs = 86_400_000L
    // Fixed timestamp: 2026-12-19T12:00:00Z
    private val nowMs = 1_797_681_600_000L

    private fun financeRecord(
        id: String,
        toolId: String,
        expression: String,
        result: String,
        daysAgo: Long
    ) = CalculationRecord(
        id = id,
        userId = "u1",
        category = "FINANCE",
        toolId = toolId,
        toolName = toolId.replaceFirstChar { it.uppercase() },
        expression = expression,
        result = result,
        createdAt = Timestamp(Date(nowMs - daysAgo * dayMs))
    )

    @Test
    fun parseMoneyAmount_handlesCurrencyFormatsAndRejectsInvalid() {
        assertEquals(3042.19, FinanceTrendsAggregator.parseMoneyAmount("$3,042.19/mo")!!, 0.001)
        assertEquals(108.0, FinanceTrendsAggregator.parseMoneyAmount("USD 108.00")!!, 0.001)
        assertEquals(3042.19, FinanceTrendsAggregator.parseMoneyAmount("3.042,19 €/mo")!!, 0.001)
        assertEquals(1234.56, FinanceTrendsAggregator.parseMoneyAmount("€1\u00A0234,56")!!, 0.001)
        assertEquals(46.0, FinanceTrendsAggregator.parseMoneyAmount("$46.00 / person")!!, 0.001)
        assertEquals(12500.0, FinanceTrendsAggregator.parseMoneyAmount("¥12,500")!!, 0.001)
        assertNull(FinanceTrendsAggregator.parseMoneyAmount("No value"))
        assertNull(FinanceTrendsAggregator.parseMoneyAmount(""))
    }

    @Test
    fun estimateDiscountSavings_parsesPercentageAndOriginalPrice() {
        assertEquals(20.0, FinanceTrendsAggregator.estimateDiscountSavings("20.0% discount on $100.00"), 0.001)
        assertEquals(37.5, FinanceTrendsAggregator.estimateDiscountSavings("15% off €250,00"), 0.001)
        assertEquals(0.0, FinanceTrendsAggregator.estimateDiscountSavings("invalid expression"), 0.001)
        assertEquals(0.0, FinanceTrendsAggregator.estimateDiscountSavings("120% discount on $100"), 0.001)
    }

    @Test
    fun aggregate_emptyRecords_returnsEmptyReportWithoutFakeData() {
        val report = FinanceTrendsAggregator.aggregate(
            records = emptyList(),
            range = TrendRange.MONTH,
            monthlyBudgetTarget = 1000.0,
            nowMillis = nowMs,
            locale = Locale.US,
            timeZone = utc
        )
        assertEquals(0, report.allEntriesCount)
        assertTrue(report.entries.isEmpty())
        assertTrue(report.categoryTotals.isEmpty())
        assertEquals(0.0, report.totalSpent, 0.001)
        assertEquals(30, report.buckets.size)
        assertEquals(1000.0, report.periodBudget, 0.001)
        assertFalse(report.isOverBudget)
    }

    @Test
    fun aggregate_filtersOnlyFinanceAndComputesBreakdownAndBudgetVariance() {
        val records = listOf(
            financeRecord("1", "loan", "Loan $10,000 at 5%", "$500.00/mo", daysAgo = 1),
            financeRecord("2", "tax", "Tax added at 10%", "$220.00", daysAgo = 2),
            financeRecord("3", "tip", "15% tip split between 2", "$80.00 / person", daysAgo = 4),
            financeRecord("4", "discount", "25% discount on $400.00", "$300.00", daysAgo = 5),
            financeRecord("5", "loan", "Old loan", "$900.00/mo", daysAgo = 45),
            CalculationRecord(
                id = "6",
                category = "CALCULATOR",
                toolId = "calc",
                expression = "2+2",
                result = "4",
                createdAt = Timestamp(Date(nowMs))
            )
        )

        val monthReport = FinanceTrendsAggregator.aggregate(
            records = records,
            range = TrendRange.MONTH,
            monthlyBudgetTarget = 1000.0,
            nowMillis = nowMs,
            locale = Locale.US,
            timeZone = utc
        )

        assertEquals(5, monthReport.allEntriesCount)
        assertEquals(4, monthReport.entries.size)
        assertEquals(1100.0, monthReport.totalSpent, 0.001)
        assertEquals(100.0, monthReport.totalSavings, 0.001)
        assertTrue(monthReport.isOverBudget)
        assertEquals(100.0, monthReport.budgetDelta, 0.001)
        assertEquals(1.1, monthReport.budgetRatio, 0.001)

        // Category breakdown sorted descending by total: Loan (500), Discount (300), Tax (220), Tip (80)
        assertEquals(FinanceToolCategory.LOAN, monthReport.categoryTotals[0].category)
        assertEquals(500.0, monthReport.categoryTotals[0].total, 0.001)
        assertEquals(FinanceToolCategory.DISCOUNT, monthReport.categoryTotals[1].category)
        assertEquals(FinanceToolCategory.TAX, monthReport.categoryTotals[2].category)
        assertEquals(FinanceToolCategory.TIP, monthReport.categoryTotals[3].category)

        val allReport = FinanceTrendsAggregator.aggregate(
            records = records,
            range = TrendRange.ALL,
            monthlyBudgetTarget = 1000.0,
            nowMillis = nowMs,
            locale = Locale.US,
            timeZone = utc
        )
        assertEquals(5, allReport.entries.size)
        assertEquals(2000.0, allReport.totalSpent, 0.001)
        assertTrue(allReport.buckets.size >= 6)
    }

    @Test
    fun aggregate_weekAndQuarterRanges_bucketCountsMatch() {
        val records = listOf(
            financeRecord("1", "tax", "Tax added at 5%", "$105.00", daysAgo = 0)
        )
        val weekReport = FinanceTrendsAggregator.aggregate(records, TrendRange.WEEK, 300.0, nowMs, Locale.US, utc)
        val quarterReport = FinanceTrendsAggregator.aggregate(records, TrendRange.QUARTER, 300.0, nowMs, Locale.US, utc)

        assertEquals(7, weekReport.buckets.size)
        assertEquals(10.0, weekReport.buckets.first().budgetTarget, 0.001)
        assertEquals(12, quarterReport.buckets.size)
        assertEquals(70.0, quarterReport.buckets.first().budgetTarget, 0.001)
    }
}

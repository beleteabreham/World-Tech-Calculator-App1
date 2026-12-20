package com.worldtech.domain.finance

import com.worldtech.data.model.CalculationRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

enum class TrendRange(val days: Int?) {
    WEEK(7),
    MONTH(30),
    QUARTER(90),
    ALL(null)
}

enum class FinanceToolCategory(val toolId: String) {
    LOAN("loan"),
    TAX("tax"),
    TIP("tip"),
    DISCOUNT("discount"),
    OTHER("other");

    companion object {
        fun fromToolId(toolId: String): FinanceToolCategory {
            return when (toolId.trim().lowercase(Locale.ROOT)) {
                "loan" -> LOAN
                "tax" -> TAX
                "tip" -> TIP
                "discount" -> DISCOUNT
                else -> OTHER
            }
        }
    }
}

data class ParsedFinanceEntry(
    val record: CalculationRecord,
    val category: FinanceToolCategory,
    val amount: Double,
    val estimatedSavings: Double,
    val timestampMillis: Long
)

data class TrendBucketPoint(
    val key: String,
    val label: String,
    val fullDateLabel: String,
    val amount: Double,
    val budgetTarget: Double,
    val entryCount: Int,
    val categoryBreakdown: Map<FinanceToolCategory, Double>
)

data class CategoryBreakdownItem(
    val category: FinanceToolCategory,
    val total: Double,
    val share: Double,
    val count: Int
)

data class FinanceTrendsReport(
    val range: TrendRange,
    val entries: List<ParsedFinanceEntry>,
    val allEntriesCount: Int,
    val buckets: List<TrendBucketPoint>,
    val categoryTotals: List<CategoryBreakdownItem>,
    val totalSpent: Double,
    val averagePerBucket: Double,
    val peakBucket: TrendBucketPoint?,
    val totalSavings: Double,
    val periodBudget: Double,
    val monthlyBudgetTarget: Double
) {
    val hasBudget: Boolean get() = monthlyBudgetTarget > 0.0
    val budgetRatio: Double
        get() = if (periodBudget > 0.0) (totalSpent / periodBudget).coerceAtLeast(0.0) else 0.0
    val budgetDelta: Double
        get() = if (periodBudget > 0.0) totalSpent - periodBudget else 0.0
    val isOverBudget: Boolean
        get() = periodBudget > 0.0 && totalSpent > periodBudget
}

object FinanceTrendsAggregator {

    private val NUMBER_TOKEN_REGEX = Regex("""\d[\d.,\s\u00A0\u202F]*\d|\d+""")
    private val PERCENT_REGEX = Regex("""(\d+(?:[.,]\d+)?)\s*%""")
    private const val DAY_MS = 86_400_000L
    private const val FINANCE_CATEGORY = "FINANCE"

    fun parseMoneyAmount(raw: String): Double? {
        val cleaned = raw
            .substringBefore("/")
            .trim()
        if (cleaned.isEmpty()) return null

        val match = NUMBER_TOKEN_REGEX.find(cleaned) ?: return null
        val token = match.value
            .replace("\u00A0", "")
            .replace("\u202F", "")
            .replace(" ", "")
            .trim()
        if (token.isEmpty()) return null

        val lastDot = token.lastIndexOf('.')
        val lastComma = token.lastIndexOf(',')
        val normalized = when {
            lastDot >= 0 && lastComma >= 0 -> {
                if (lastDot > lastComma) {
                    token.replace(",", "")
                } else {
                    token.replace(".", "").replace(',', '.')
                }
            }
            lastComma >= 0 -> {
                val commaCount = token.count { it == ',' }
                val digitsAfter = token.length - lastComma - 1
                if (commaCount == 1 && digitsAfter in 1..2) {
                    token.replace(',', '.')
                } else {
                    token.replace(",", "")
                }
            }
            lastDot >= 0 -> {
                val dotCount = token.count { it == '.' }
                if (dotCount > 1) {
                    token.replace(".", "")
                } else {
                    token
                }
            }
            else -> token
        }

        val value = normalized.toDoubleOrNull() ?: return null
        return if (value.isFinite() && value >= 0.0) value else null
    }

    fun estimateDiscountSavings(expression: String): Double {
        val pctMatch = PERCENT_REGEX.find(expression) ?: return 0.0
        val pctRaw = pctMatch.groupValues.getOrNull(1)?.replace(',', '.') ?: return 0.0
        val pct = pctRaw.toDoubleOrNull() ?: return 0.0
        if (!pct.isFinite() || pct <= 0.0 || pct > 100.0) return 0.0

        val remainder = expression.substring(pctMatch.range.last + 1)
        val price = parseMoneyAmount(remainder) ?: return 0.0
        val savings = price * (pct / 100.0)
        return if (savings.isFinite() && savings > 0.0) savings else 0.0
    }

    fun aggregate(
        records: List<CalculationRecord>,
        range: TrendRange,
        monthlyBudgetTarget: Double,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): FinanceTrendsReport {
        val cleanBudget = if (monthlyBudgetTarget.isFinite() && monthlyBudgetTarget > 0.0) {
            monthlyBudgetTarget
        } else {
            0.0
        }

        val allParsed = records
            .asSequence()
            .filter { it.category.equals(FINANCE_CATEGORY, ignoreCase = true) }
            .mapNotNull { record ->
                val amount = parseMoneyAmount(record.result) ?: return@mapNotNull null
                val category = FinanceToolCategory.fromToolId(record.toolId)
                val ts = record.createdAt?.toDate()?.time
                    ?: record.updatedAt?.toDate()?.time
                    ?: nowMillis
                val savings = if (category == FinanceToolCategory.DISCOUNT) {
                    estimateDiscountSavings(record.expression)
                } else {
                    0.0
                }
                ParsedFinanceEntry(
                    record = record,
                    category = category,
                    amount = amount,
                    estimatedSavings = savings,
                    timestampMillis = ts
                )
            }
            .sortedByDescending { it.timestampMillis }
            .toList()

        val startOfToday = startOfDay(nowMillis, timeZone)
        val rangeCutoff = when (range) {
            TrendRange.WEEK -> startOfToday - 6L * DAY_MS
            TrendRange.MONTH -> startOfToday - 29L * DAY_MS
            TrendRange.QUARTER -> startOfToday - 84L * DAY_MS
            TrendRange.ALL -> Long.MIN_VALUE
        }

        val filteredEntries = allParsed.filter { it.timestampMillis >= rangeCutoff }

        val (buckets, periodBudget) = buildBuckets(
            entries = filteredEntries,
            range = range,
            monthlyBudget = cleanBudget,
            nowMillis = nowMillis,
            locale = locale,
            timeZone = timeZone
        )

        val totalSpent = filteredEntries.sumOf { it.amount }
        val totalSavings = filteredEntries.sumOf { it.estimatedSavings }
        val averagePerBucket = if (buckets.isNotEmpty()) totalSpent / buckets.size else 0.0
        val peakBucket = buckets.maxByOrNull { it.amount }?.takeIf { it.amount > 0.0 }

        val grouped = filteredEntries.groupBy { it.category }
        val categoryTotals = FinanceToolCategory.entries
            .mapNotNull { cat ->
                val list = grouped[cat].orEmpty()
                if (list.isEmpty()) return@mapNotNull null
                val sum = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    category = cat,
                    total = sum,
                    share = if (totalSpent > 0.0) (sum / totalSpent).coerceIn(0.0, 1.0) else 0.0,
                    count = list.size
                )
            }
            .sortedByDescending { it.total }

        return FinanceTrendsReport(
            range = range,
            entries = filteredEntries,
            allEntriesCount = allParsed.size,
            buckets = buckets,
            categoryTotals = categoryTotals,
            totalSpent = totalSpent,
            averagePerBucket = averagePerBucket,
            peakBucket = peakBucket,
            totalSavings = totalSavings,
            periodBudget = periodBudget,
            monthlyBudgetTarget = cleanBudget
        )
    }

    private fun buildBuckets(
        entries: List<ParsedFinanceEntry>,
        range: TrendRange,
        monthlyBudget: Double,
        nowMillis: Long,
        locale: Locale,
        timeZone: TimeZone
    ): Pair<List<TrendBucketPoint>, Double> {
        val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val shortDayFmt = SimpleDateFormat("d MMM", locale).apply { this.timeZone = timeZone }
        val weekdayFmt = SimpleDateFormat("EEE", locale).apply { this.timeZone = timeZone }
        val fullDayFmt = SimpleDateFormat("EEE, d MMM yyyy", locale).apply { this.timeZone = timeZone }
        val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US).apply { this.timeZone = timeZone }
        val shortMonthFmt = SimpleDateFormat("MMM", locale).apply { this.timeZone = timeZone }
        val fullMonthFmt = SimpleDateFormat("MMMM yyyy", locale).apply { this.timeZone = timeZone }

        return when (range) {
            TrendRange.WEEK -> {
                val dailyBudget = monthlyBudget / 30.0
                val buckets = buildDailyBuckets(
                    entries = entries,
                    days = 7,
                    dailyBudget = dailyBudget,
                    nowMillis = nowMillis,
                    timeZone = timeZone,
                    dayKeyFmt = dayKeyFmt,
                    labelFmt = weekdayFmt,
                    fullFmt = fullDayFmt
                )
                buckets to (monthlyBudget * 7.0 / 30.0)
            }
            TrendRange.MONTH -> {
                val dailyBudget = monthlyBudget / 30.0
                val buckets = buildDailyBuckets(
                    entries = entries,
                    days = 30,
                    dailyBudget = dailyBudget,
                    nowMillis = nowMillis,
                    timeZone = timeZone,
                    dayKeyFmt = dayKeyFmt,
                    labelFmt = shortDayFmt,
                    fullFmt = fullDayFmt
                )
                buckets to monthlyBudget
            }
            TrendRange.QUARTER -> {
                val weeklyBudget = monthlyBudget * (7.0 / 30.0)
                val endDay = startOfDay(nowMillis, timeZone)
                val buckets = mutableListOf<TrendBucketPoint>()
                for (weekOffset in 11 downTo 0) {
                    val bucketEnd = endDay - weekOffset * 7L * DAY_MS + DAY_MS - 1L
                    val bucketStart = endDay - (weekOffset + 1) * 7L * DAY_MS + DAY_MS
                    val weekEntries = entries.filter { it.timestampMillis in bucketStart..bucketEnd }
                    val startLabel = shortDayFmt.format(Date(bucketStart))
                    val endLabel = shortDayFmt.format(Date(bucketEnd))
                    val key = dayKeyFmt.format(Date(bucketStart))
                    buckets.add(
                        toBucket(
                            key = key,
                            label = startLabel,
                            fullDateLabel = "$startLabel – $endLabel",
                            entries = weekEntries,
                            budgetTarget = weeklyBudget
                        )
                    )
                }
                buckets to (monthlyBudget * (84.0 / 30.0))
            }
            TrendRange.ALL -> {
                val endCal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val earliestTs = entries.minOfOrNull { it.timestampMillis } ?: nowMillis
                val startCal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = earliestTs
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                // Show at least 6 months so trend context feels balanced.
                val minStartCal = (endCal.clone() as Calendar).apply { add(Calendar.MONTH, -5) }
                if (startCal.after(minStartCal)) {
                    startCal.timeInMillis = minStartCal.timeInMillis
                }
                // Cap maximum buckets to 24 most recent months to stay legible on mobile.
                val maxSpanCal = (endCal.clone() as Calendar).apply { add(Calendar.MONTH, -23) }
                if (startCal.before(maxSpanCal)) {
                    startCal.timeInMillis = maxSpanCal.timeInMillis
                }

                val entriesByMonth = entries.groupBy { monthKeyFmt.format(Date(it.timestampMillis)) }
                val buckets = mutableListOf<TrendBucketPoint>()
                val cursor = startCal.clone() as Calendar
                while (!cursor.after(endCal)) {
                    val key = monthKeyFmt.format(cursor.time)
                    val monthEntries = entriesByMonth[key].orEmpty()
                    buckets.add(
                        toBucket(
                            key = key,
                            label = shortMonthFmt.format(cursor.time),
                            fullDateLabel = fullMonthFmt.format(cursor.time),
                            entries = monthEntries,
                            budgetTarget = monthlyBudget
                        )
                    )
                    cursor.add(Calendar.MONTH, 1)
                }
                val activeMonths = max(1, buckets.size)
                buckets to (monthlyBudget * activeMonths)
            }
        }
    }

    private fun buildDailyBuckets(
        entries: List<ParsedFinanceEntry>,
        days: Int,
        dailyBudget: Double,
        nowMillis: Long,
        timeZone: TimeZone,
        dayKeyFmt: SimpleDateFormat,
        labelFmt: SimpleDateFormat,
        fullFmt: SimpleDateFormat
    ): List<TrendBucketPoint> {
        val grouped = entries.groupBy { dayKeyFmt.format(Date(it.timestampMillis)) }
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = startOfDay(nowMillis, timeZone)
            add(Calendar.DAY_OF_YEAR, -(days - 1))
        }
        val list = ArrayList<TrendBucketPoint>(days)
        repeat(days) {
            val key = dayKeyFmt.format(cal.time)
            list.add(
                toBucket(
                    key = key,
                    label = labelFmt.format(cal.time),
                    fullDateLabel = fullFmt.format(cal.time),
                    entries = grouped[key].orEmpty(),
                    budgetTarget = dailyBudget
                )
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return list
    }

    private fun toBucket(
        key: String,
        label: String,
        fullDateLabel: String,
        entries: List<ParsedFinanceEntry>,
        budgetTarget: Double
    ): TrendBucketPoint {
        val breakdown = entries
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        return TrendBucketPoint(
            key = key,
            label = label,
            fullDateLabel = fullDateLabel,
            amount = entries.sumOf { it.amount },
            budgetTarget = budgetTarget,
            entryCount = entries.size,
            categoryBreakdown = breakdown
        )
    }

    private fun startOfDay(millis: Long, timeZone: TimeZone): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

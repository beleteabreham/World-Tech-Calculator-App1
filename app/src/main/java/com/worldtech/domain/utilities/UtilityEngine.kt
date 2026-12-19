package com.worldtech.domain.utilities

import androidx.annotation.StringRes
import com.worldtech.R
import java.math.BigInteger
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

data class BmiResult(
    val value: Double,
    val category: String,
    val note: String,
    @StringRes val categoryRes: Int = R.string.bmi_healthy,
    @StringRes val noteRes: Int = R.string.bmi_note
)

object UtilityEngine {

    fun percentageOf(value: Double, percent: Double): Double {
        if (!value.isFinite() || !percent.isFinite()) {
            throw IllegalArgumentException("Enter valid numbers.")
        }
        return value * percent / 100.0
    }

    fun percentageChange(oldValue: Double, newValue: Double): Double {
        if (!oldValue.isFinite() || !newValue.isFinite() || oldValue == 0.0) {
            throw IllegalArgumentException("Starting value must be non-zero.")
        }
        return (newValue - oldValue) / abs(oldValue) * 100.0
    }

    fun todayIsoUtc(): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        return formatIsoDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dateDiffDays(startIso: String, endIso: String): Long {
        val startEpoch = parseIsoDateToEpochDays(startIso)
        val endEpoch = parseIsoDateToEpochDays(endIso)
        return endEpoch - startEpoch
    }

    fun addDaysToIsoDate(startIso: String, days: Int): String {
        val startEpoch = parseIsoDateToEpochDays(startIso)
        val targetEpoch = startEpoch + days
        return epochDaysToIsoDate(targetEpoch)
    }

    fun convertBase(value: String, fromBase: Int, toBase: Int): String {
        if (fromBase !in listOf(2, 8, 10, 16) || toBase !in listOf(2, 8, 10, 16)) {
            throw IllegalArgumentException("Choose a supported base (2, 8, 10, 16).")
        }
        val trimmed = value.trim().removePrefix("+")
        if (trimmed.isEmpty() || !Regex("^-?[0-9a-fA-F]+$").matches(trimmed)) {
            throw IllegalArgumentException("Enter an integer using digits 0-9 and A-F.")
        }
        val parsed = try {
            BigInteger(trimmed, fromBase)
        } catch (_: NumberFormatException) {
            throw IllegalArgumentException("Invalid digits for base $fromBase.")
        }
        return parsed.toString(toBase).uppercase()
    }

    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult {
        if (!weightKg.isFinite() || weightKg <= 0.0 || !heightCm.isFinite() || heightCm <= 0.0) {
            throw IllegalArgumentException("Enter valid height and weight.")
        }
        val heightMeters = heightCm / 100.0
        val bmi = weightKg / (heightMeters * heightMeters)
        val (category, categoryRes) = when {
            bmi < 18.5 -> "Underweight" to R.string.bmi_underweight
            bmi < 25.0 -> "Healthy range" to R.string.bmi_healthy
            bmi < 30.0 -> "Overweight" to R.string.bmi_overweight
            else -> "Obesity range" to R.string.bmi_obese
        }
        return BmiResult(
            value = bmi,
            category = category,
            note = "BMI is a screening measure, not a diagnosis.",
            categoryRes = categoryRes,
            noteRes = R.string.bmi_note
        )
    }

    // Pure civil-calendar epoch-day conversion (Howard Hinnant algorithm) — exact on API 24+
    private fun parseIsoDateToEpochDays(iso: String): Long {
        val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(iso.trim())
            ?: throw IllegalArgumentException("Use YYYY-MM-DD date format.")
        val year = match.groupValues[1].toInt()
        val month = match.groupValues[2].toInt()
        val day = match.groupValues[3].toInt()
        if (month !in 1..12 || day !in 1..daysInMonth(year, month)) {
            throw IllegalArgumentException("Enter a valid calendar date.")
        }
        return daysFromCivil(year.toLong(), month.toLong(), day.toLong())
    }

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        else -> 0
    }

    private fun daysFromCivil(yIn: Long, m: Long, d: Long): Long {
        val y = yIn - if (m <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    private fun epochDaysToIsoDate(zIn: Long): String {
        val z = zIn + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + (if (mp < 10) 3 else -9)
        val finalYear = y + (if (m <= 2) 1 else 0)
        return formatIsoDate(finalYear.toInt(), m.toInt(), d.toInt())
    }

    private fun formatIsoDate(year: Int, month: Int, day: Int): String =
        "%04d-%02d-%02d".format(year, month, day)
}

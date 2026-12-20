package com.worldtech.util

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import com.worldtech.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

enum class MeasurementSystem(val label: String, @StringRes val labelRes: Int) {
    METRIC("Metric (km, kg, °C)", R.string.measurement_metric),
    IMPERIAL("Imperial (mi, lb, °F)", R.string.measurement_imperial);

    companion object {
        fun fromWireName(raw: String?): MeasurementSystem =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: METRIC
    }
}

enum class NumberFormattingStyle(
    val label: String,
    val example: String,
    @StringRes val labelRes: Int
) {
    GROUPED("Grouped", "1,234.56", R.string.number_format_grouped),
    PLAIN("Plain", "1234.56", R.string.number_format_plain);

    companion object {
        fun fromWireName(raw: String?): NumberFormattingStyle =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: PLAIN
    }
}

data class AppSettingsState(
    val appearanceMode: String = "DARK",
    val languageCode: String = "SYSTEM",
    val defaultStartupTab: String = "CALCULATOR",
    val defaultCurrency: String = "USD",
    val angleUnit: String = "DEG",
    val decimalPrecision: Int = 12,
    val numberFormatting: NumberFormattingStyle = NumberFormattingStyle.PLAIN,
    val defaultScientificCalc: Boolean = false,
    val measurementSystem: MeasurementSystem = MeasurementSystem.METRIC,
    val autoSaveHistory: Boolean = true,
    val appUpdatesNotifications: Boolean = true,
    val announcementsNotifications: Boolean = true,
    val monthlyBudgetTarget: Double = 0.0
)

data class StorageStats(
    val databaseBytes: Long = 0L,
    val cacheBytes: Long = 0L
) {
    val totalBytes: Long get() = databaseBytes + cacheBytes

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
}

class AppPreferencesManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readState())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private fun readState(): AppSettingsState {
        return AppSettingsState(
            appearanceMode = prefs.getString(KEY_APPEARANCE, "DARK")
                ?.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") } ?: "DARK",
            languageCode = LanguageManager.sanitizeCode(prefs.getString(KEY_LANGUAGE, "SYSTEM")),
            defaultStartupTab = prefs.getString(KEY_STARTUP_TAB, "CALCULATOR")
                ?.takeIf { it in VALID_STARTUP_TABS } ?: "CALCULATOR",
            defaultCurrency = prefs.getString(KEY_CURRENCY, "USD")
                ?.uppercase()
                ?.takeIf { it.matches(Regex("^[A-Z]{3}$")) } ?: "USD",
            angleUnit = prefs.getString(KEY_ANGLE_UNIT, "DEG")
                ?.takeIf { it in setOf("DEG", "RAD") } ?: "DEG",
            decimalPrecision = prefs.getInt(KEY_DECIMAL_PRECISION, 12).coerceIn(2, 12),
            numberFormatting = NumberFormattingStyle.fromWireName(prefs.getString(KEY_NUMBER_FORMAT, null)),
            defaultScientificCalc = prefs.getBoolean(KEY_DEFAULT_SCIENTIFIC, false),
            measurementSystem = MeasurementSystem.fromWireName(prefs.getString(KEY_MEASUREMENT_SYSTEM, null)),
            autoSaveHistory = prefs.getBoolean(KEY_AUTO_SAVE_HISTORY, true),
            appUpdatesNotifications = prefs.getBoolean(KEY_NOTIF_UPDATES, true),
            announcementsNotifications = prefs.getBoolean(KEY_NOTIF_ANNOUNCEMENTS, true),
            monthlyBudgetTarget = prefs.getString(KEY_MONTHLY_BUDGET, "0")
                ?.toDoubleOrNull()
                ?.takeIf { it.isFinite() && it >= 0.0 } ?: 0.0
        )
    }

    fun update(transform: (AppSettingsState) -> AppSettingsState) {
        val next = transform(_state.value)
        val cleanLang = LanguageManager.sanitizeCode(next.languageCode)
        val cleanCurrency = next.defaultCurrency.trim().uppercase().takeIf {
            it.matches(Regex("^[A-Z]{3}$"))
        } ?: _state.value.defaultCurrency
        val cleanAppearance = next.appearanceMode.takeIf { it in setOf("DARK", "LIGHT", "SYSTEM") } ?: "DARK"
        val cleanAngle = next.angleUnit.takeIf { it in setOf("DEG", "RAD") } ?: "DEG"
        val cleanTab = next.defaultStartupTab.takeIf { it in VALID_STARTUP_TABS } ?: "CALCULATOR"
        val cleanPrecision = next.decimalPrecision.coerceIn(2, 12)
        val cleanBudget = if (next.monthlyBudgetTarget.isFinite() && next.monthlyBudgetTarget >= 0.0) {
            next.monthlyBudgetTarget
        } else {
            0.0
        }

        val sanitized = next.copy(
            appearanceMode = cleanAppearance,
            languageCode = cleanLang,
            defaultStartupTab = cleanTab,
            defaultCurrency = cleanCurrency,
            angleUnit = cleanAngle,
            decimalPrecision = cleanPrecision,
            monthlyBudgetTarget = cleanBudget
        )

        prefs.edit()
            .putString(KEY_APPEARANCE, sanitized.appearanceMode)
            .putString(KEY_LANGUAGE, sanitized.languageCode)
            .putString(KEY_STARTUP_TAB, sanitized.defaultStartupTab)
            .putString(KEY_CURRENCY, sanitized.defaultCurrency)
            .putString(KEY_ANGLE_UNIT, sanitized.angleUnit)
            .putInt(KEY_DECIMAL_PRECISION, sanitized.decimalPrecision)
            .putString(KEY_NUMBER_FORMAT, sanitized.numberFormatting.name)
            .putBoolean(KEY_DEFAULT_SCIENTIFIC, sanitized.defaultScientificCalc)
            .putString(KEY_MEASUREMENT_SYSTEM, sanitized.measurementSystem.name)
            .putBoolean(KEY_AUTO_SAVE_HISTORY, sanitized.autoSaveHistory)
            .putBoolean(KEY_NOTIF_UPDATES, sanitized.appUpdatesNotifications)
            .putBoolean(KEY_NOTIF_ANNOUNCEMENTS, sanitized.announcementsNotifications)
            .putString(KEY_MONTHLY_BUDGET, sanitized.monthlyBudgetTarget.toString())
            .apply()

        _state.value = sanitized
    }

    fun inspectStorage(): StorageStats {
        val dbFile = appContext.getDatabasePath(DB_NAME)
        val dbWal = File(dbFile.path + "-wal")
        val dbShm = File(dbFile.path + "-shm")
        val dbBytes = listOf(dbFile, dbWal, dbShm).sumOf { if (it.exists()) it.length() else 0L }
        val cacheBytes = directorySize(appContext.cacheDir)
        return StorageStats(databaseBytes = dbBytes, cacheBytes = cacheBytes)
    }

    fun clearAppCache(): Long {
        val before = directorySize(appContext.cacheDir)
        appContext.cacheDir?.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        val after = directorySize(appContext.cacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }

    companion object {
        private const val PREFS_NAME = "world_tech_calc_prefs"
        private const val DB_NAME = "world_tech_calc_offline.db"

        private const val KEY_APPEARANCE = "appearance_mode"
        private const val KEY_LANGUAGE = "language_code"
        private const val KEY_STARTUP_TAB = "default_startup_tab"
        private const val KEY_CURRENCY = "default_currency"
        private const val KEY_ANGLE_UNIT = "angle_unit"
        private const val KEY_DECIMAL_PRECISION = "decimal_precision"
        private const val KEY_NUMBER_FORMAT = "number_formatting"
        private const val KEY_DEFAULT_SCIENTIFIC = "default_scientific_calc"
        private const val KEY_MEASUREMENT_SYSTEM = "measurement_system"
        private const val KEY_AUTO_SAVE_HISTORY = "auto_save_history"
        private const val KEY_NOTIF_UPDATES = "notif_app_updates"
        private const val KEY_NOTIF_ANNOUNCEMENTS = "notif_announcements"
        private const val KEY_MONTHLY_BUDGET = "monthly_budget_target"

        val VALID_STARTUP_TABS = setOf("CALCULATOR", "TOOLS", "AI", "HISTORY", "SUPPORT")
    }
}

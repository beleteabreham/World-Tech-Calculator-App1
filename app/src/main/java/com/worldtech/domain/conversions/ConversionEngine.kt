package com.worldtech.domain.conversions

import androidx.annotation.StringRes
import com.worldtech.R
import java.text.NumberFormat
import kotlin.math.abs

data class UnitDef(
    val key: String,
    val label: String,
    val symbol: String,
    val factor: Double?,
    @StringRes val labelRes: Int = 0
)

enum class UnitCategory(val id: String, val units: List<UnitDef>) {
    LENGTH(
        "length",
        listOf(
            UnitDef("mm", "Millimeter", "mm", 0.001, R.string.unit_mm),
            UnitDef("cm", "Centimeter", "cm", 0.01, R.string.unit_cm),
            UnitDef("m", "Meter", "m", 1.0, R.string.unit_m),
            UnitDef("km", "Kilometer", "km", 1000.0, R.string.unit_km),
            UnitDef("um", "Micrometer", "µm", 1e-6, R.string.unit_um),
            UnitDef("nm", "Nanometer", "nm", 1e-9, R.string.unit_nm),
            UnitDef("in", "Inch", "in", 0.0254, R.string.unit_in),
            UnitDef("ft", "Foot", "ft", 0.3048, R.string.unit_ft),
            UnitDef("yd", "Yard", "yd", 0.9144, R.string.unit_yd),
            UnitDef("mi", "Mile", "mi", 1609.344, R.string.unit_mi),
            UnitDef("nmi", "Nautical mile", "nmi", 1852.0, R.string.unit_nmi)
        )
    ),
    AREA(
        "area",
        listOf(
            UnitDef("mm2", "Square millimeter", "mm²", 1e-6, R.string.unit_mm2),
            UnitDef("cm2", "Square centimeter", "cm²", 1e-4, R.string.unit_cm2),
            UnitDef("m2", "Square meter", "m²", 1.0, R.string.unit_m2),
            UnitDef("km2", "Square kilometer", "km²", 1e6, R.string.unit_km2),
            UnitDef("ha", "Hectare", "ha", 1e4, R.string.unit_ha),
            UnitDef("acre", "Acre", "ac", 4046.8564224, R.string.unit_acre),
            UnitDef("in2", "Square inch", "in²", 0.00064516, R.string.unit_in2),
            UnitDef("ft2", "Square foot", "ft²", 0.09290304, R.string.unit_ft2),
            UnitDef("yd2", "Square yard", "yd²", 0.83612736, R.string.unit_yd2)
        )
    ),
    VOLUME(
        "volume",
        listOf(
            UnitDef("ml", "Milliliter", "mL", 0.001, R.string.unit_ml),
            UnitDef("l", "Liter", "L", 1.0, R.string.unit_l),
            UnitDef("cm3", "Cubic centimeter", "cm³", 0.001, R.string.unit_cm3),
            UnitDef("m3", "Cubic meter", "m³", 1000.0, R.string.unit_m3),
            UnitDef("in3", "Cubic inch", "in³", 0.016387064, R.string.unit_in3),
            UnitDef("ft3", "Cubic foot", "ft³", 28.316846592, R.string.unit_ft3),
            UnitDef("usgal", "US gallon", "US gal", 3.785411784, R.string.unit_usgal),
            UnitDef("usqt", "US quart", "US qt", 0.946352946, R.string.unit_usqt),
            UnitDef("usc", "US cup", "US cup", 0.2365882365, R.string.unit_usc),
            UnitDef("tbsp", "US tablespoon", "tbsp", 0.0147867648, R.string.unit_tbsp),
            UnitDef("tsp", "US teaspoon", "tsp", 0.00492892159, R.string.unit_tsp),
            UnitDef("impgal", "Imperial gallon", "Imp gal", 4.54609, R.string.unit_impgal)
        )
    ),
    MASS(
        "mass",
        listOf(
            UnitDef("mg", "Milligram", "mg", 1e-6, R.string.unit_mg),
            UnitDef("g", "Gram", "g", 0.001, R.string.unit_g),
            UnitDef("kg", "Kilogram", "kg", 1.0, R.string.unit_kg),
            UnitDef("tonne", "Metric tonne", "t", 1000.0, R.string.unit_tonne),
            UnitDef("oz", "Ounce", "oz", 0.028349523125, R.string.unit_oz),
            UnitDef("lb", "Pound", "lb", 0.45359237, R.string.unit_lb),
            UnitDef("st", "Stone", "st", 6.35029318, R.string.unit_st),
            UnitDef("shortton", "US short ton", "US ton", 907.18474, R.string.unit_shortton),
            UnitDef("longton", "Imperial long ton", "long ton", 1016.0469088, R.string.unit_longton)
        )
    ),
    TIME(
        "time",
        listOf(
            UnitDef("ms", "Millisecond", "ms", 0.001, R.string.unit_ms),
            UnitDef("s", "Second", "s", 1.0, R.string.unit_s),
            UnitDef("min", "Minute", "min", 60.0, R.string.unit_min),
            UnitDef("h", "Hour", "h", 3600.0, R.string.unit_h),
            UnitDef("day", "Day", "d", 86400.0, R.string.unit_day),
            UnitDef("week", "Week", "wk", 604800.0, R.string.unit_week)
        )
    ),
    DATA_DECIMAL(
        "dataDecimal",
        listOf(
            UnitDef("bit", "Bit", "bit", 0.125, R.string.unit_bit),
            UnitDef("byte", "Byte", "B", 1.0, R.string.unit_byte),
            UnitDef("kB", "Kilobyte", "kB", 1000.0, R.string.unit_kb),
            UnitDef("MB", "Megabyte", "MB", 1e6, R.string.unit_mb),
            UnitDef("GB", "Gigabyte", "GB", 1e9, R.string.unit_gb),
            UnitDef("TB", "Terabyte", "TB", 1e12, R.string.unit_tb),
            UnitDef("PB", "Petabyte", "PB", 1e15, R.string.unit_pb)
        )
    ),
    DATA_BINARY(
        "dataBinary",
        listOf(
            UnitDef("bit", "Bit", "bit", 0.125, R.string.unit_bit),
            UnitDef("byte", "Byte", "B", 1.0, R.string.unit_byte),
            UnitDef("KiB", "Kibibyte", "KiB", 1024.0, R.string.unit_kib),
            UnitDef("MiB", "Mebibyte", "MiB", 1048576.0, R.string.unit_mib),
            UnitDef("GiB", "Gibibyte", "GiB", 1073741824.0, R.string.unit_gib),
            UnitDef("TiB", "Tebibyte", "TiB", 1099511627776.0, R.string.unit_tib),
            UnitDef("PiB", "Pebibyte", "PiB", 1125899906842624.0, R.string.unit_pib)
        )
    ),
    SPEED(
        "speed",
        listOf(
            UnitDef("ms", "Meters per second", "m/s", 1.0, R.string.unit_mps),
            UnitDef("kmh", "Kilometers per hour", "km/h", 1.0 / 3.6, R.string.unit_kmh),
            UnitDef("mph", "Miles per hour", "mph", 0.44704, R.string.unit_mph),
            UnitDef("knot", "Knot", "kn", 0.5144444444, R.string.unit_knot)
        )
    ),
    PRESSURE(
        "pressure",
        listOf(
            UnitDef("pa", "Pascal", "Pa", 1.0, R.string.unit_pa),
            UnitDef("kpa", "Kilopascal", "kPa", 1000.0, R.string.unit_kpa),
            UnitDef("bar", "Bar", "bar", 1e5, R.string.unit_bar),
            UnitDef("atm", "Atmosphere", "atm", 101325.0, R.string.unit_atm),
            UnitDef("psi", "Pounds per square inch", "psi", 6894.757293, R.string.unit_psi),
            UnitDef("mmhg", "Millimeters of mercury", "mmHg", 133.3223874, R.string.unit_mmhg)
        )
    ),
    ENERGY(
        "energy",
        listOf(
            UnitDef("j", "Joule", "J", 1.0, R.string.unit_j),
            UnitDef("kj", "Kilojoule", "kJ", 1000.0, R.string.unit_kj),
            UnitDef("cal", "Calorie", "cal", 4.184, R.string.unit_cal),
            UnitDef("kcal", "Kilocalorie", "kcal", 4184.0, R.string.unit_kcal),
            UnitDef("wh", "Watt-hour", "Wh", 3600.0, R.string.unit_wh),
            UnitDef("kwh", "Kilowatt-hour", "kWh", 3600000.0, R.string.unit_kwh),
            UnitDef("btu", "British thermal unit", "BTU", 1055.055852, R.string.unit_btu)
        )
    ),
    POWER(
        "power",
        listOf(
            UnitDef("w", "Watt", "W", 1.0, R.string.unit_w),
            UnitDef("kw", "Kilowatt", "kW", 1000.0, R.string.unit_kw),
            UnitDef("mw", "Megawatt", "MW", 1e6, R.string.unit_mw),
            UnitDef("hp", "Mechanical horsepower", "hp", 745.699872, R.string.unit_hp)
        )
    ),
    FUEL(
        "fuel",
        listOf(
            UnitDef("kmL", "Kilometers per liter", "km/L", 1.0, R.string.unit_kml),
            UnitDef("L100", "Liters per 100 km", "L/100 km", null, R.string.unit_l100),
            UnitDef("mpgUS", "Miles per US gallon", "mpg US", 0.4251437075, R.string.unit_mpg_us),
            UnitDef("mpgImp", "Miles per Imperial gallon", "mpg Imp", 0.35400619, R.string.unit_mpg_imp)
        )
    );

    fun findUnit(key: String): UnitDef =
        units.firstOrNull { it.key == key }
            ?: throw IllegalArgumentException("Unsupported unit: $key")
}

enum class TemperatureScale(
    val code: String,
    val label: String,
    @StringRes val labelRes: Int
) {
    C("C", "Celsius °C", R.string.temp_celsius),
    F("F", "Fahrenheit °F", R.string.temp_fahrenheit),
    K("K", "Kelvin K", R.string.temp_kelvin)
}

object ConversionEngine {

    fun convert(value: Double, fromKey: String, toKey: String, category: UnitCategory): Double {
        if (!value.isFinite()) throw IllegalArgumentException("Enter a valid number.")
        val from = category.findUnit(fromKey)
        val to = category.findUnit(toKey)

        if (category == UnitCategory.FUEL) {
            val kmPerLiter = if (from.key == "L100") {
                if (value <= 0.0) throw IllegalArgumentException("Fuel consumption must be greater than zero.")
                100.0 / value
            } else {
                value * (from.factor ?: 1.0)
            }
            return if (to.key == "L100") {
                if (kmPerLiter <= 0.0) throw IllegalArgumentException("Fuel economy must be greater than zero.")
                100.0 / kmPerLiter
            } else {
                kmPerLiter / (to.factor ?: 1.0)
            }
        }

        val fromFactor = from.factor ?: throw IllegalArgumentException("Missing unit factor.")
        val toFactor = to.factor ?: throw IllegalArgumentException("Missing unit factor.")
        return value * fromFactor / toFactor
    }

    fun convertTemperature(value: Double, from: TemperatureScale, to: TemperatureScale): Double {
        if (!value.isFinite()) throw IllegalArgumentException("Enter a valid temperature.")
        val celsius = when (from) {
            TemperatureScale.C -> value
            TemperatureScale.F -> (value - 32.0) * 5.0 / 9.0
            TemperatureScale.K -> value - 273.15
        }
        if (celsius < -273.15 - 1e-10) {
            throw IllegalArgumentException("Temperature cannot be below absolute zero.")
        }
        return when (to) {
            TemperatureScale.C -> celsius
            TemperatureScale.F -> celsius * 9.0 / 5.0 + 32.0
            TemperatureScale.K -> celsius + 273.15
        }
    }

    fun convertCurrency(
        amount: Double,
        fromCode: String,
        toCode: String,
        rate: Double
    ): Pair<Double, Pair<String, String>> {
        if (!amount.isFinite() || amount < 0.0) {
            throw IllegalArgumentException("Amount must be non-negative.")
        }
        if (!rate.isFinite() || rate <= 0.0) {
            throw IllegalArgumentException("Exchange rate must be greater than zero.")
        }
        val cleanFrom = validateCurrencyCode(fromCode)
        val cleanTo = validateCurrencyCode(toCode)
        return (amount * rate) to (cleanFrom to cleanTo)
    }

    fun validateCurrencyCode(code: String): String {
        val trimmed = code.trim().uppercase()
        if (!Regex("^[A-Z]{3}$").matches(trimmed)) {
            throw IllegalArgumentException("Use a three-letter currency code such as USD.")
        }
        return trimmed
    }

    fun formatNumber(value: Double, maxDecimals: Int = 8): String {
        val clean = if (abs(value) < 1e-15) 0.0 else value
        val nf = NumberFormat.getNumberInstance().apply {
            maximumFractionDigits = maxDecimals
            isGroupingUsed = true
        }
        return nf.format(clean)
    }
}

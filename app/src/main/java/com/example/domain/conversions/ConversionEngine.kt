package com.example.domain.conversions

import java.text.NumberFormat
import kotlin.math.abs

data class UnitDef(
    val key: String,
    val label: String,
    val symbol: String,
    val factor: Double?
)

enum class UnitCategory(val id: String, val units: List<UnitDef>) {
    LENGTH(
        "length",
        listOf(
            UnitDef("mm", "Millimeter", "mm", 0.001),
            UnitDef("cm", "Centimeter", "cm", 0.01),
            UnitDef("m", "Meter", "m", 1.0),
            UnitDef("km", "Kilometer", "km", 1000.0),
            UnitDef("um", "Micrometer", "µm", 1e-6),
            UnitDef("nm", "Nanometer", "nm", 1e-9),
            UnitDef("in", "Inch", "in", 0.0254),
            UnitDef("ft", "Foot", "ft", 0.3048),
            UnitDef("yd", "Yard", "yd", 0.9144),
            UnitDef("mi", "Mile", "mi", 1609.344),
            UnitDef("nmi", "Nautical mile", "nmi", 1852.0)
        )
    ),
    AREA(
        "area",
        listOf(
            UnitDef("mm2", "Square millimeter", "mm²", 1e-6),
            UnitDef("cm2", "Square centimeter", "cm²", 1e-4),
            UnitDef("m2", "Square meter", "m²", 1.0),
            UnitDef("km2", "Square kilometer", "km²", 1e6),
            UnitDef("ha", "Hectare", "ha", 1e4),
            UnitDef("acre", "Acre", "ac", 4046.8564224),
            UnitDef("in2", "Square inch", "in²", 0.00064516),
            UnitDef("ft2", "Square foot", "ft²", 0.09290304),
            UnitDef("yd2", "Square yard", "yd²", 0.83612736)
        )
    ),
    VOLUME(
        "volume",
        listOf(
            UnitDef("ml", "Milliliter", "mL", 0.001),
            UnitDef("l", "Liter", "L", 1.0),
            UnitDef("cm3", "Cubic centimeter", "cm³", 0.001),
            UnitDef("m3", "Cubic meter", "m³", 1000.0),
            UnitDef("in3", "Cubic inch", "in³", 0.016387064),
            UnitDef("ft3", "Cubic foot", "ft³", 28.316846592),
            UnitDef("usgal", "US gallon", "US gal", 3.785411784),
            UnitDef("usqt", "US quart", "US qt", 0.946352946),
            UnitDef("usc", "US cup", "US cup", 0.2365882365),
            UnitDef("tbsp", "US tablespoon", "tbsp", 0.0147867648),
            UnitDef("tsp", "US teaspoon", "tsp", 0.00492892159),
            UnitDef("impgal", "Imperial gallon", "Imp gal", 4.54609)
        )
    ),
    MASS(
        "mass",
        listOf(
            UnitDef("mg", "Milligram", "mg", 1e-6),
            UnitDef("g", "Gram", "g", 0.001),
            UnitDef("kg", "Kilogram", "kg", 1.0),
            UnitDef("tonne", "Metric tonne", "t", 1000.0),
            UnitDef("oz", "Ounce", "oz", 0.028349523125),
            UnitDef("lb", "Pound", "lb", 0.45359237),
            UnitDef("st", "Stone", "st", 6.35029318),
            UnitDef("shortton", "US short ton", "US ton", 907.18474),
            UnitDef("longton", "Imperial long ton", "long ton", 1016.0469088)
        )
    ),
    TIME(
        "time",
        listOf(
            UnitDef("ms", "Millisecond", "ms", 0.001),
            UnitDef("s", "Second", "s", 1.0),
            UnitDef("min", "Minute", "min", 60.0),
            UnitDef("h", "Hour", "h", 3600.0),
            UnitDef("day", "Day", "d", 86400.0),
            UnitDef("week", "Week", "wk", 604800.0)
        )
    ),
    DATA_DECIMAL(
        "dataDecimal",
        listOf(
            UnitDef("bit", "Bit", "bit", 0.125),
            UnitDef("byte", "Byte", "B", 1.0),
            UnitDef("kB", "Kilobyte", "kB", 1000.0),
            UnitDef("MB", "Megabyte", "MB", 1e6),
            UnitDef("GB", "Gigabyte", "GB", 1e9),
            UnitDef("TB", "Terabyte", "TB", 1e12),
            UnitDef("PB", "Petabyte", "PB", 1e15)
        )
    ),
    DATA_BINARY(
        "dataBinary",
        listOf(
            UnitDef("bit", "Bit", "bit", 0.125),
            UnitDef("byte", "Byte", "B", 1.0),
            UnitDef("KiB", "Kibibyte", "KiB", 1024.0),
            UnitDef("MiB", "Mebibyte", "MiB", 1048576.0),
            UnitDef("GiB", "Gibibyte", "GiB", 1073741824.0),
            UnitDef("TiB", "Tebibyte", "TiB", 1099511627776.0),
            UnitDef("PiB", "Pebibyte", "PiB", 1125899906842624.0)
        )
    ),
    SPEED(
        "speed",
        listOf(
            UnitDef("ms", "Meters per second", "m/s", 1.0),
            UnitDef("kmh", "Kilometers per hour", "km/h", 1.0 / 3.6),
            UnitDef("mph", "Miles per hour", "mph", 0.44704),
            UnitDef("knot", "Knot", "kn", 0.5144444444)
        )
    ),
    PRESSURE(
        "pressure",
        listOf(
            UnitDef("pa", "Pascal", "Pa", 1.0),
            UnitDef("kpa", "Kilopascal", "kPa", 1000.0),
            UnitDef("bar", "Bar", "bar", 1e5),
            UnitDef("atm", "Atmosphere", "atm", 101325.0),
            UnitDef("psi", "Pounds per square inch", "psi", 6894.757293),
            UnitDef("mmhg", "Millimeters of mercury", "mmHg", 133.3223874)
        )
    ),
    ENERGY(
        "energy",
        listOf(
            UnitDef("j", "Joule", "J", 1.0),
            UnitDef("kj", "Kilojoule", "kJ", 1000.0),
            UnitDef("cal", "Calorie", "cal", 4.184),
            UnitDef("kcal", "Kilocalorie", "kcal", 4184.0),
            UnitDef("wh", "Watt-hour", "Wh", 3600.0),
            UnitDef("kwh", "Kilowatt-hour", "kWh", 3600000.0),
            UnitDef("btu", "British thermal unit", "BTU", 1055.055852)
        )
    ),
    POWER(
        "power",
        listOf(
            UnitDef("w", "Watt", "W", 1.0),
            UnitDef("kw", "Kilowatt", "kW", 1000.0),
            UnitDef("mw", "Megawatt", "MW", 1e6),
            UnitDef("hp", "Mechanical horsepower", "hp", 745.699872)
        )
    ),
    FUEL(
        "fuel",
        listOf(
            UnitDef("kmL", "Kilometers per liter", "km/L", 1.0),
            UnitDef("L100", "Liters per 100 km", "L/100 km", null),
            UnitDef("mpgUS", "Miles per US gallon", "mpg US", 0.4251437075),
            UnitDef("mpgImp", "Miles per Imperial gallon", "mpg Imp", 0.35400619)
        )
    );

    fun findUnit(key: String): UnitDef =
        units.firstOrNull { it.key == key }
            ?: throw IllegalArgumentException("Unsupported unit: $key")
}

enum class TemperatureScale(val code: String, val label: String) {
    C("C", "Celsius °C"),
    F("F", "Fahrenheit °F"),
    K("K", "Kelvin K")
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

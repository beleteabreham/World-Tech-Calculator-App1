package com.example.data.model

import com.example.domain.conversions.UnitCategory

enum class ToolSection(val label: String) {
    CONVERTERS("Converters"),
    FINANCE("Finance"),
    MORE_TOOLS("More tools")
}

sealed interface ToolKind {
    data class UnitKind(val category: UnitCategory) : ToolKind
    data object DataKind : ToolKind
    data object TemperatureKind : ToolKind
    data object CurrencyKind : ToolKind
    data object LoanKind : ToolKind
    data object TaxKind : ToolKind
    data object TipKind : ToolKind
    data object DiscountKind : ToolKind
    data object PercentageKind : ToolKind
    data object DateKind : ToolKind
    data object BaseKind : ToolKind
    data object BmiKind : ToolKind
}

data class ToolDescriptor(
    val id: String,
    val name: String,
    val section: ToolSection,
    val badge: String,
    val description: String,
    val kind: ToolKind,
    val firestoreCategory: String
)

object ToolCatalog {
    val allTools: List<ToolDescriptor> = listOf(
        // Converters (13)
        ToolDescriptor(
            id = "length",
            name = "Length converter",
            section = ToolSection.CONVERTERS,
            badge = "↔",
            description = "Metric, imperial, nautical, micro and nano length units.",
            kind = ToolKind.UnitKind(UnitCategory.LENGTH),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "area",
            name = "Area converter",
            section = ToolSection.CONVERTERS,
            badge = "▦",
            description = "Square units, hectares, acres and land measurements.",
            kind = ToolKind.UnitKind(UnitCategory.AREA),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "volume",
            name = "Volume converter",
            section = ToolSection.CONVERTERS,
            badge = "◒",
            description = "Liters, cubic units, US and Imperial volumes.",
            kind = ToolKind.UnitKind(UnitCategory.VOLUME),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "mass",
            name = "Mass converter",
            section = ToolSection.CONVERTERS,
            badge = "⚖",
            description = "Metric mass, ounces, pounds, stones and tons.",
            kind = ToolKind.UnitKind(UnitCategory.MASS),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "time",
            name = "Time converter",
            section = ToolSection.CONVERTERS,
            badge = "◷",
            description = "Milliseconds through weeks.",
            kind = ToolKind.UnitKind(UnitCategory.TIME),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "data",
            name = "Data converter",
            section = ToolSection.CONVERTERS,
            badge = "▤",
            description = "Bits, bytes, decimal SI and binary IEC storage units.",
            kind = ToolKind.DataKind,
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "temperature",
            name = "Temperature converter",
            section = ToolSection.CONVERTERS,
            badge = "°C",
            description = "Celsius, Fahrenheit and Kelvin.",
            kind = ToolKind.TemperatureKind,
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "currency",
            name = "Currency converter",
            section = ToolSection.CONVERTERS,
            badge = "¤",
            description = "Convert currencies using a manually entered exchange rate.",
            kind = ToolKind.CurrencyKind,
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "speed",
            name = "Speed converter",
            section = ToolSection.CONVERTERS,
            badge = "➤",
            description = "Meters per second, km/h, mph and knots.",
            kind = ToolKind.UnitKind(UnitCategory.SPEED),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "pressure",
            name = "Pressure converter",
            section = ToolSection.CONVERTERS,
            badge = "◉",
            description = "Pascal, bar, atmospheres, psi and mmHg.",
            kind = ToolKind.UnitKind(UnitCategory.PRESSURE),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "energy",
            name = "Energy converter",
            section = ToolSection.CONVERTERS,
            badge = "⚡",
            description = "Joules, calories, watt-hours, kWh and BTU.",
            kind = ToolKind.UnitKind(UnitCategory.ENERGY),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "power",
            name = "Power converter",
            section = ToolSection.CONVERTERS,
            badge = "kW",
            description = "Watts, kilowatts, megawatts and horsepower.",
            kind = ToolKind.UnitKind(UnitCategory.POWER),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "fuel",
            name = "Fuel economy converter",
            section = ToolSection.CONVERTERS,
            badge = "⛽",
            description = "km/L, L/100 km, US MPG and Imperial MPG.",
            kind = ToolKind.UnitKind(UnitCategory.FUEL),
            firestoreCategory = "CONVERTER"
        ),

        // Finance (4)
        ToolDescriptor(
            id = "loan",
            name = "Loan calculator",
            section = ToolSection.FINANCE,
            badge = "▣",
            description = "Monthly payments, interest, fees and amortization schedule.",
            kind = ToolKind.LoanKind,
            firestoreCategory = "FINANCE"
        ),
        ToolDescriptor(
            id = "tax",
            name = "Tax calculator",
            section = ToolSection.FINANCE,
            badge = "%",
            description = "Add tax or extract tax from a tax-inclusive total.",
            kind = ToolKind.TaxKind,
            firestoreCategory = "FINANCE"
        ),
        ToolDescriptor(
            id = "tip",
            name = "Tip calculator",
            section = ToolSection.FINANCE,
            badge = "☕",
            description = "Tip amount, bill total and per-person split.",
            kind = ToolKind.TipKind,
            firestoreCategory = "FINANCE"
        ),
        ToolDescriptor(
            id = "discount",
            name = "Discount calculator",
            section = ToolSection.FINANCE,
            badge = "％",
            description = "Savings, sale price and optional tax.",
            kind = ToolKind.DiscountKind,
            firestoreCategory = "FINANCE"
        ),

        // More tools (4)
        ToolDescriptor(
            id = "percentage",
            name = "Percentage calculator",
            section = ToolSection.MORE_TOOLS,
            badge = "％",
            description = "Percentage of a value or percentage change.",
            kind = ToolKind.PercentageKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "date",
            name = "Date calculator",
            section = ToolSection.MORE_TOOLS,
            badge = "▦",
            description = "Date difference and add or subtract days.",
            kind = ToolKind.DateKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "base",
            name = "Number base converter",
            section = ToolSection.MORE_TOOLS,
            badge = "01",
            description = "Binary, octal, decimal and hexadecimal integers.",
            kind = ToolKind.BaseKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "bmi",
            name = "BMI calculator",
            section = ToolSection.MORE_TOOLS,
            badge = "＋",
            description = "BMI estimate and screening category.",
            kind = ToolKind.BmiKind,
            firestoreCategory = "UTILITY"
        )
    )

    val popularToolIds = listOf("loan", "temperature", "length", "tax", "tip")

    fun byId(id: String): ToolDescriptor? = allTools.firstOrNull { it.id == id }
}

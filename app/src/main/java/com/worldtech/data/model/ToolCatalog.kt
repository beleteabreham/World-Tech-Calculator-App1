package com.worldtech.data.model

import androidx.annotation.StringRes
import com.worldtech.R
import com.worldtech.domain.conversions.UnitCategory

enum class ToolSection(val label: String, @StringRes val labelRes: Int) {
    CONVERTERS("Converters", R.string.tools_converters),
    FINANCE("Finance", R.string.tools_finance),
    MORE_TOOLS("More tools", R.string.tools_more)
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
    data object FormulasKind : ToolKind
}

data class ToolDescriptor(
    val id: String,
    val name: String,
    @StringRes val nameRes: Int,
    val section: ToolSection,
    val badge: String,
    val description: String,
    @StringRes val descriptionRes: Int,
    val kind: ToolKind,
    val firestoreCategory: String
)

object ToolCatalog {
    val allTools: List<ToolDescriptor> = listOf(
        // Converters (13)
        ToolDescriptor(
            id = "length",
            name = "Length converter",
            nameRes = R.string.tool_length_name,
            section = ToolSection.CONVERTERS,
            badge = "↔",
            description = "Metric, imperial, nautical, micro and nano length units.",
            descriptionRes = R.string.tool_length_desc,
            kind = ToolKind.UnitKind(UnitCategory.LENGTH),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "area",
            name = "Area converter",
            nameRes = R.string.tool_area_name,
            section = ToolSection.CONVERTERS,
            badge = "▦",
            description = "Square units, hectares, acres and land measurements.",
            descriptionRes = R.string.tool_area_desc,
            kind = ToolKind.UnitKind(UnitCategory.AREA),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "volume",
            name = "Volume converter",
            nameRes = R.string.tool_volume_name,
            section = ToolSection.CONVERTERS,
            badge = "◒",
            description = "Liters, cubic units, US and Imperial volumes.",
            descriptionRes = R.string.tool_volume_desc,
            kind = ToolKind.UnitKind(UnitCategory.VOLUME),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "mass",
            name = "Mass converter",
            nameRes = R.string.tool_mass_name,
            section = ToolSection.CONVERTERS,
            badge = "⚖",
            description = "Metric mass, ounces, pounds, stones and tons.",
            descriptionRes = R.string.tool_mass_desc,
            kind = ToolKind.UnitKind(UnitCategory.MASS),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "time",
            name = "Time converter",
            nameRes = R.string.tool_time_name,
            section = ToolSection.CONVERTERS,
            badge = "◷",
            description = "Milliseconds through weeks.",
            descriptionRes = R.string.tool_time_desc,
            kind = ToolKind.UnitKind(UnitCategory.TIME),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "data",
            name = "Data converter",
            nameRes = R.string.tool_data_name,
            section = ToolSection.CONVERTERS,
            badge = "▤",
            description = "Bits, bytes, decimal SI and binary IEC storage units.",
            descriptionRes = R.string.tool_data_desc,
            kind = ToolKind.DataKind,
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "temperature",
            name = "Temperature converter",
            nameRes = R.string.tool_temperature_name,
            section = ToolSection.CONVERTERS,
            badge = "°C",
            description = "Celsius, Fahrenheit and Kelvin.",
            descriptionRes = R.string.tool_temperature_desc,
            kind = ToolKind.TemperatureKind,
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "currency",
            name = "Currency converter",
            nameRes = R.string.tool_currency_name,
            section = ToolSection.CONVERTERS,
            badge = "¤",
            description = "Convert currencies using a manually entered exchange rate.",
            descriptionRes = R.string.tool_currency_desc,
            kind = ToolKind.CurrencyKind,
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "speed",
            name = "Speed converter",
            nameRes = R.string.tool_speed_name,
            section = ToolSection.CONVERTERS,
            badge = "➤",
            description = "Meters per second, km/h, mph and knots.",
            descriptionRes = R.string.tool_speed_desc,
            kind = ToolKind.UnitKind(UnitCategory.SPEED),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "pressure",
            name = "Pressure converter",
            nameRes = R.string.tool_pressure_name,
            section = ToolSection.CONVERTERS,
            badge = "◉",
            description = "Pascal, bar, atmospheres, psi and mmHg.",
            descriptionRes = R.string.tool_pressure_desc,
            kind = ToolKind.UnitKind(UnitCategory.PRESSURE),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "energy",
            name = "Energy converter",
            nameRes = R.string.tool_energy_name,
            section = ToolSection.CONVERTERS,
            badge = "⚡",
            description = "Joules, calories, watt-hours, kWh and BTU.",
            descriptionRes = R.string.tool_energy_desc,
            kind = ToolKind.UnitKind(UnitCategory.ENERGY),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "power",
            name = "Power converter",
            nameRes = R.string.tool_power_name,
            section = ToolSection.CONVERTERS,
            badge = "kW",
            description = "Watts, kilowatts, megawatts and horsepower.",
            descriptionRes = R.string.tool_power_desc,
            kind = ToolKind.UnitKind(UnitCategory.POWER),
            firestoreCategory = "CONVERTER"
        ),
        ToolDescriptor(
            id = "fuel",
            name = "Fuel economy converter",
            nameRes = R.string.tool_fuel_name,
            section = ToolSection.CONVERTERS,
            badge = "⛽",
            description = "km/L, L/100 km, US MPG and Imperial MPG.",
            descriptionRes = R.string.tool_fuel_desc,
            kind = ToolKind.UnitKind(UnitCategory.FUEL),
            firestoreCategory = "CONVERTER"
        ),

        // Finance (4)
        ToolDescriptor(
            id = "loan",
            name = "Loan calculator",
            nameRes = R.string.tool_loan_name,
            section = ToolSection.FINANCE,
            badge = "▣",
            description = "Monthly payments, interest, fees and amortization schedule.",
            descriptionRes = R.string.tool_loan_desc,
            kind = ToolKind.LoanKind,
            firestoreCategory = "FINANCE"
        ),
        ToolDescriptor(
            id = "tax",
            name = "Tax calculator",
            nameRes = R.string.tool_tax_name,
            section = ToolSection.FINANCE,
            badge = "%",
            description = "Add tax or extract tax from a tax-inclusive total.",
            descriptionRes = R.string.tool_tax_desc,
            kind = ToolKind.TaxKind,
            firestoreCategory = "FINANCE"
        ),
        ToolDescriptor(
            id = "tip",
            name = "Tip calculator",
            nameRes = R.string.tool_tip_name,
            section = ToolSection.FINANCE,
            badge = "☕",
            description = "Tip amount, bill total and per-person split.",
            descriptionRes = R.string.tool_tip_desc,
            kind = ToolKind.TipKind,
            firestoreCategory = "FINANCE"
        ),
        ToolDescriptor(
            id = "discount",
            name = "Discount calculator",
            nameRes = R.string.tool_discount_name,
            section = ToolSection.FINANCE,
            badge = "％",
            description = "Savings, sale price and optional tax.",
            descriptionRes = R.string.tool_discount_desc,
            kind = ToolKind.DiscountKind,
            firestoreCategory = "FINANCE"
        ),

        // More tools (5)
        ToolDescriptor(
            id = "percentage",
            name = "Percentage calculator",
            nameRes = R.string.tool_percentage_name,
            section = ToolSection.MORE_TOOLS,
            badge = "％",
            description = "Percentage of a value or percentage change.",
            descriptionRes = R.string.tool_percentage_desc,
            kind = ToolKind.PercentageKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "date",
            name = "Date calculator",
            nameRes = R.string.tool_date_name,
            section = ToolSection.MORE_TOOLS,
            badge = "▦",
            description = "Date difference and add or subtract days.",
            descriptionRes = R.string.tool_date_desc,
            kind = ToolKind.DateKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "base",
            name = "Number base converter",
            nameRes = R.string.tool_base_name,
            section = ToolSection.MORE_TOOLS,
            badge = "01",
            description = "Binary, octal, decimal and hexadecimal integers.",
            descriptionRes = R.string.tool_base_desc,
            kind = ToolKind.BaseKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "bmi",
            name = "BMI calculator",
            nameRes = R.string.tool_bmi_name,
            section = ToolSection.MORE_TOOLS,
            badge = "＋",
            description = "BMI estimate and screening category.",
            descriptionRes = R.string.tool_bmi_desc,
            kind = ToolKind.BmiKind,
            firestoreCategory = "UTILITY"
        ),
        ToolDescriptor(
            id = "formulas",
            name = "Offline math & science formulas",
            nameRes = R.string.tool_formulas_name,
            section = ToolSection.MORE_TOOLS,
            badge = "∑",
            description = "Offline algebra, geometry, trig, finance & physics reference.",
            descriptionRes = R.string.tool_formulas_desc,
            kind = ToolKind.FormulasKind,
            firestoreCategory = "UTILITY"
        )
    )

    val popularToolIds = listOf("loan", "temperature", "length", "tax", "formulas")

    fun byId(id: String): ToolDescriptor? = allTools.firstOrNull { it.id == id }
}

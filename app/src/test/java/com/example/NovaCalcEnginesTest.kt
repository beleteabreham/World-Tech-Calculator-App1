package com.example

import com.example.domain.conversions.ConversionEngine
import com.example.domain.conversions.TemperatureScale
import com.example.domain.conversions.UnitCategory
import com.example.domain.finance.FinanceEngine
import com.example.domain.finance.TaxMode
import com.example.domain.math.AngleUnit
import com.example.domain.math.MathEvaluator
import com.example.domain.utilities.UtilityEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.math.PI

class NovaCalcEnginesTest {

    @Test
    fun mathEvaluator_handlesScientificAndImplicitMultiplication() {
        assertEquals(0.5, MathEvaluator.evaluate("sin(30)", angleUnit = AngleUnit.DEG), 1e-9)
        assertEquals(1.0, MathEvaluator.evaluate("cos(0)", angleUnit = AngleUnit.RAD), 1e-9)
        assertEquals(2.0 * PI, MathEvaluator.evaluate("2π"), 1e-9)
        assertEquals(120.0, MathEvaluator.evaluate("5!"), 1e-9)
        assertEquals(14.0, MathEvaluator.evaluate("2(3+4)"), 1e-9)
        assertEquals(2.0, MathEvaluator.evaluate("log(100)"), 1e-9)
        assertEquals(1.0, MathEvaluator.evaluate("ln(e)"), 1e-9)
        assertEquals(5.0, MathEvaluator.evaluate("Ans+2", answer = 3.0), 1e-9)
        assertThrows(IllegalArgumentException::class.java) {
            MathEvaluator.evaluate("10÷0")
        }
    }

    @Test
    fun conversionEngine_handlesUnitsDataFuelAndTemperature() {
        assertEquals(3.280839895, ConversionEngine.convert(1.0, "m", "ft", UnitCategory.LENGTH), 1e-6)
        assertEquals(1024.0, ConversionEngine.convert(1.0, "KiB", "byte", UnitCategory.DATA_BINARY), 1e-9)
        assertEquals(1000.0, ConversionEngine.convert(1.0, "kB", "byte", UnitCategory.DATA_DECIMAL), 1e-9)
        assertEquals(10.0, ConversionEngine.convert(10.0, "kmL", "L100", UnitCategory.FUEL), 1e-9)
        assertEquals(212.0, ConversionEngine.convertTemperature(100.0, TemperatureScale.C, TemperatureScale.F), 1e-9)
        assertThrows(IllegalArgumentException::class.java) {
            ConversionEngine.convertTemperature(-300.0, TemperatureScale.C, TemperatureScale.K)
        }
    }

    @Test
    fun financeEngine_handlesLoanTaxTipAndDiscount() {
        val loan = FinanceEngine.calculateLoan(100000.0, 6.0, 3.0)
        assertEquals(36, loan.months)
        assertEquals(3042.19, loan.payment, 0.01)
        assertEquals(0.0, loan.schedule.last().balance, 1e-4)

        val taxAdd = FinanceEngine.calculateTax(100.0, 15.0, TaxMode.ADD)
        assertEquals(115.0, taxAdd.total, 1e-9)
        val taxExt = FinanceEngine.calculateTax(115.0, 15.0, TaxMode.INCLUDED)
        assertEquals(100.0, taxExt.subtotal, 1e-9)

        val tip = FinanceEngine.calculateTip(80.0, 15.0, 2)
        assertEquals(46.0, tip.totalPerPerson, 1e-9)

        val disc = FinanceEngine.calculateDiscount(100.0, 20.0, 10.0)
        assertEquals(88.0, disc.total, 1e-9)
    }

    @Test
    fun utilityEngine_handlesPercentageDatesBasesAndBmi() {
        assertEquals(30.0, UtilityEngine.percentageOf(200.0, 15.0), 1e-9)
        assertEquals(25.0, UtilityEngine.percentageChange(80.0, 100.0), 1e-9)
        assertEquals(366L, UtilityEngine.dateDiffDays("2024-01-01", "2025-01-01"))
        assertEquals("2024-03-01", UtilityEngine.addDaysToIsoDate("2024-02-28", 2))
        assertEquals("2D", UtilityEngine.convertBase("101101", 2, 16))
        val bmi = UtilityEngine.calculateBmi(70.0, 175.0)
        assertEquals("Healthy range", bmi.category)
    }
}

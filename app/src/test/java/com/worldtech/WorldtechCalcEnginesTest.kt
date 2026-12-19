package com.worldtech

import com.worldtech.data.ai.AiModelChoice
import com.worldtech.data.ai.AiModelRouter
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.AiResponseLength
import com.worldtech.data.ai.AiResponseParser
import com.worldtech.data.ai.AiResponseStyle
import com.worldtech.data.ai.AiTaskIntent
import com.worldtech.data.ai.OpenAiService
import com.worldtech.domain.conversions.ConversionEngine
import com.worldtech.domain.conversions.TemperatureScale
import com.worldtech.domain.conversions.UnitCategory
import com.worldtech.domain.finance.FinanceEngine
import com.worldtech.domain.finance.TaxMode
import com.worldtech.domain.math.AngleUnit
import com.worldtech.domain.math.MathEvaluator
import com.worldtech.domain.utilities.UtilityEngine
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class WorldtechCalcEnginesTest {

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

    @Test
    fun aiRouter_optimizesQuickLatencyAndPreservesCapabilities() {
        val quickGeneral = AiModelRouter.buildRoutePlan(
            prompt = "Explain photosynthesis briefly",
            mode = AiReasoningMode.QUICK_ANSWER,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals("gemini-3.5-flash-lite", quickGeneral.primary.modelId)
        assertEquals(ThinkingLevel.MINIMAL, quickGeneral.primary.thinkingLevel)

        val quickMath = AiModelRouter.buildRoutePlan(
            prompt = "Solve electric current I = V / R for 12V and unit price 45",
            mode = AiReasoningMode.QUICK_ANSWER,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals(AiTaskIntent.MATH_FINANCE, quickMath.intent)
        assertEquals("gemini-3.5-flash-lite", quickMath.primary.modelId)
        assertEquals(ThinkingLevel.MINIMAL, quickMath.primary.thinkingLevel)

        val quickTranslate = AiModelRouter.buildRoutePlan(
            prompt = "Translate good morning to Amharic",
            mode = AiReasoningMode.QUICK_ANSWER,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals(AiTaskIntent.MULTILINGUAL, quickTranslate.intent)
        assertEquals("gemini-3.5-flash-lite", quickTranslate.primary.modelId)
        assertEquals(ThinkingLevel.MINIMAL, quickTranslate.primary.thinkingLevel)

        val deepThinking = AiModelRouter.buildRoutePlan(
            prompt = "Solve integral of x^2",
            mode = AiReasoningMode.DEEP_THINKING,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals("gemini-4-hydrogen", deepThinking.primary.modelId)
        assertEquals(ThinkingLevel.LOW, deepThinking.primary.thinkingLevel)

        val expertCode = AiModelRouter.buildRoutePlan(
            prompt = "Write a Kotlin binary search function",
            mode = AiReasoningMode.EXPERT_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertFalse(expertCode.primary.enableCodeExecution)

        val expertMath = AiModelRouter.buildRoutePlan(
            prompt = "Compute eigenvalues of matrix",
            mode = AiReasoningMode.EXPERT_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.GEMINI_4_HYDROGEN),
            hasAttachments = false
        )
        assertTrue(expertMath.primary.enableCodeExecution)

        val sysPrompt = AiModelRouter.buildSystemInstruction(
            mode = AiReasoningMode.QUICK_ANSWER,
            personalization = AiPersonalizationConfig(
                responseLength = AiResponseLength.CONCISE,
                responseStyle = AiResponseStyle.TUTOR,
                memoryEnabled = true,
                memoryNotes = listOf("Use Ethiopian Birr examples")
            ),
            intent = AiTaskIntent.GENERAL_QA
        )
        val sysText = sysPrompt.parts.filterIsInstance<TextPart>().joinToString { it.text }
        assertTrue(sysText.contains("ANTI-HALLUCINATION"))
        assertTrue(sysText.contains("Use Ethiopian Birr examples"))
        assertEquals("Gemini 3.5 Flash-Lite", AiResponseParser.formatProviderDisplayName("gemini-3.5-flash-lite"))
    }

    @Test
    fun upgradeFeatures_autoModeRouting_formattingPrecisionAndGrouping_openAiGuards() {
        // Default mode is AUTO_MODE
        assertEquals(AiReasoningMode.AUTO_MODE, AiPersonalizationConfig().defaultMode)

        // AUTO_MODE routes research synthesis vs quick QA vs deep STEM intelligently
        val autoResearch = AiModelRouter.buildRoutePlan(
            prompt = "What is the latest USD to ETB exchange rate today?",
            mode = AiReasoningMode.AUTO_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals(AiTaskIntent.WEB_RESEARCH, autoResearch.intent)
        assertEquals("gemini-4-hydrogen", autoResearch.primary.modelId)

        val autoQuick = AiModelRouter.buildRoutePlan(
            prompt = "Convert 25 km to miles",
            mode = AiReasoningMode.AUTO_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals("gemini-3.5-flash-lite", autoQuick.primary.modelId)

        val autoShortMath = AiModelRouter.buildRoutePlan(
            prompt = "Solve differential equation y'' + 4y = 0",
            mode = AiReasoningMode.AUTO_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals("gemini-3.5-flash-lite", autoShortMath.primary.modelId)

        val autoCoding = AiModelRouter.buildRoutePlan(
            prompt = "Write a Kotlin algorithm function with Big-O complexity analysis",
            mode = AiReasoningMode.AUTO_MODE,
            personalization = AiPersonalizationConfig(modelChoice = AiModelChoice.AUTO),
            hasAttachments = false
        )
        assertEquals("gemini-4-hydrogen", autoCoding.primary.modelId)

        // Precision and digit grouping formatting
        assertEquals("1234.57", MathEvaluator.formatResult(1234.5678, maxDecimals = 2, useGrouping = false))
        assertEquals("1,234.57", MathEvaluator.formatResult(1234.5678, maxDecimals = 2, useGrouping = true))
        assertEquals("1,000,000", MathEvaluator.formatResult(1_000_000.0, maxDecimals = 6, useGrouping = true))

        // OpenAI configuration checks reject blanks and placeholders
        assertFalse(OpenAiService.isConfigured(""))
        assertFalse(OpenAiService.isConfigured("YOUR_OPENAI_KEY"))
        assertTrue(OpenAiService.isConfigured("sk-proj-test-key"))
    }
}

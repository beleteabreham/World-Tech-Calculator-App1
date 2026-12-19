package com.worldtech.data.ai

import com.worldtech.domain.math.AngleUnit
import com.worldtech.domain.math.MathEvaluator
import com.worldtech.domain.offline.OfflineAiSolver
import com.google.firebase.ai.type.CodeExecutionResultPart
import com.google.firebase.ai.type.ExecutableCodePart
import com.google.firebase.ai.type.GenerateContentResponse
import java.util.Locale
import kotlin.math.abs

data class ExtractedResponseMetadata(
    val citations: List<AiGroundingCitation>,
    val searchSuggestionsHtml: String?,
    val executedCodeBlocks: List<AiExecutedCodeBlock>
)

object AiResponseParser {

    fun extractMetadata(responses: List<GenerateContentResponse>): ExtractedResponseMetadata {
        val pendingCode = mutableListOf<ExecutableCodePart>()
        val codeBlocks = mutableListOf<AiExecutedCodeBlock>()

        for (resp in responses) {
            val candidate = resp.candidates.firstOrNull() ?: continue
            candidate.content.parts.forEach { part ->
                when (part) {
                    is ExecutableCodePart -> pendingCode.add(part)
                    is CodeExecutionResultPart -> {
                        val matchedCode = pendingCode.removeFirstOrNull()
                        codeBlocks.add(
                            AiExecutedCodeBlock(
                                language = matchedCode?.language?.toString().orEmpty().ifBlank { "PYTHON" },
                                code = matchedCode?.code.orEmpty().trim(),
                                output = part.output.orEmpty().trim(),
                                outcome = part.outcome.toString()
                            )
                        )
                    }
                }
            }
        }

        // Include any standalone executed code parts without paired result part
        pendingCode.forEach { leftover ->
            if (leftover.code.isNotBlank()) {
                codeBlocks.add(
                    AiExecutedCodeBlock(
                        language = leftover.language.toString().ifBlank { "PYTHON" },
                        code = leftover.code.trim(),
                        output = "",
                        outcome = "EXECUTED"
                    )
                )
            }
        }

        return ExtractedResponseMetadata(
            citations = emptyList(),
            searchSuggestionsHtml = null,
            executedCodeBlocks = codeBlocks
        )
    }

    /**
     * Performs deterministic on-device verification of standalone equations/expressions
     * when the user asks a math query, guarding against arithmetic/algebra hallucination.
     */
    fun buildLocalVerificationNote(
        userPrompt: String,
        aiResponseText: String,
        angleUnit: AngleUnit = AngleUnit.DEG
    ): String? {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank()) return null

        // Check if prompt itself is an equation or pure numeric expression
        val localSolve = OfflineAiSolver.solve(cleanPrompt, angleUnit = angleUnit)
        if (localSolve.solvedDirectly) {
            val summary = extractKeyValueFromLocalSolve(localSolve.answer)
            if (summary != null) {
                return "Local math cross-check: $summary"
            }
        }

        // Otherwise inspect simple "a op b = c" claims inside the AI text
        val eqRegex = Regex("""(-?\d+(?:\.\d+)?\s*[+\-*/×÷^]\s*-?\d+(?:\.\d+)?)\s*=\s*(-?\d+(?:\.\d+)?)""")
        val mismatches = mutableListOf<String>()
        var checked = 0
        eqRegex.findAll(aiResponseText).take(6).forEach { match ->
            val lhs = match.groupValues[1]
            val claimed = match.groupValues[2].toDoubleOrNull() ?: return@forEach
            val actual = runCatching { MathEvaluator.evaluate(lhs, 0.0, angleUnit) }.getOrNull() ?: return@forEach
            checked++
            val tol = maxOf(1e-4, abs(actual) * 1e-4)
            if (abs(actual - claimed) > tol) {
                mismatches.add("$lhs = ${MathEvaluator.formatResult(actual)} (reply wrote ${MathEvaluator.formatResult(claimed)})")
            }
        }

        return when {
            mismatches.isNotEmpty() ->
                "Verification warning — arithmetic mismatch detected: ${mismatches.first()}"
            checked > 0 ->
                "Local check passed ($checked arithmetic step${if (checked > 1) "s" else ""} verified)"
            else -> null
        }
    }

    private fun extractKeyValueFromLocalSolve(localAnswer: String): String? {
        val lines = localAnswer.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val finalLine = lines.firstOrNull {
            it.startsWith("Final Answer:", ignoreCase = true) ||
                it.startsWith("Evaluated value =", ignoreCase = true) ||
                it.contains("Monthly Payment:") ||
                it.startsWith("• x")
        }
        return finalLine?.take(140) ?: lines.take(2).joinToString(" | ").take(140)
    }

    fun formatProviderDisplayName(modelId: String): String = when (modelId.lowercase(Locale.US)) {
        "gemini-4-hydrogen" -> "Gemini 4 Hydrogen"
        "gemini-3.8-flash" -> "Gemini 3.8 Flash"
        "gemini-3.5-flash-lite" -> "Gemini 3.5 Flash-Lite"
        "gemini-4-argon" -> "Gemini 4 Argon"
        "gpt-4o" -> "OpenAI GPT-4o"
        "gpt-4o-mini" -> "OpenAI GPT-4o Mini"
        else -> modelId
    }
}

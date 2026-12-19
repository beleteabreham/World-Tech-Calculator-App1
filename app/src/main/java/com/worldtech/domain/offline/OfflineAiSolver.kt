package com.worldtech.domain.offline

import com.worldtech.data.ai.AiMediaAttachment
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.domain.math.AngleUnit
import com.worldtech.domain.math.MathEvaluator
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

data class OfflineSolveResult(
    val answer: String,
    val solvedDirectly: Boolean
)

/**
 * Genuine on-device symbolic, scientific, equation, conversion, finance, and formula engine
 * used strictly when the device is offline during the 1-day free trial (or when signed in offline).
 */
object OfflineAiSolver {

    private val percentageOfRegex = Regex(
        """(-?\d+(?:\.\d+)?)\s*%\s*(?:of|\*)\s*(-?\d+(?:\.\d+)?)""",
        RegexOption.IGNORE_CASE
    )
    private val percentageChangeRegex = Regex(
        """(-?\d+(?:\.\d+)?)\s*([+\-])\s*(\d+(?:\.\d+)?)\s*%"""
    )
    private val conversionRegex = Regex(
        """(?:convert\s+)?(-?\d+(?:\.\d+)?)\s*([a-zA-Z°/]+)\s+(?:to|in|into|->)\s+([a-zA-Z°/]+)""",
        RegexOption.IGNORE_CASE
    )
    private val numberRegex = Regex("""\d+(?:,\d{3})*(?:\.\d+)?""")

    fun solve(
        prompt: String,
        attachments: List<AiMediaAttachment> = emptyList(),
        mode: AiReasoningMode = AiReasoningMode.QUICK_ANSWER,
        angleUnit: AngleUnit = AngleUnit.DEG
    ): OfflineSolveResult {
        val raw = prompt.trim()

        if (attachments.isNotEmpty() && raw.isEmpty()) {
            val extractedPreviews = attachments.mapNotNull { att ->
                att.extractedText?.takeIf { it.isNotBlank() }?.let { txt ->
                    "${att.displayName}:\n${txt.take(600)}"
                }
            }
            return OfflineSolveResult(
                answer = buildString {
                    appendLine("Offline AI Notice (Attachments)")
                    appendLine("Attached files: ${attachments.joinToString { it.displayName }}")
                    if (extractedPreviews.isNotEmpty()) {
                        appendLine()
                        appendLine("Extracted local document preview:")
                        extractedPreviews.forEach { appendLine(it) }
                    }
                    appendLine()
                    appendLine(
                        "Full AI analysis of camera photos, PDFs, and long documents requires internet for Cloud Gemini."
                    )
                    appendLine()
                    append(
                        "Offline tip: Type any math expression, equation (e.g. 3x^2 - 12x + 9 = 0), unit conversion (e.g. 100 km to miles), or loan prompt below and I will solve it locally right away."
                    )
                },
                solvedDirectly = false
            )
        }

        val cleanedQuery = stripNaturalLanguageLead(raw)

        // 1. Equation solver (linear or quadratic in one variable, e.g., 3x^2 - 12x + 9 = 0)
        if ('=' in cleanedQuery) {
            trySolveEquation(cleanedQuery)?.let { solved ->
                return OfflineSolveResult(
                    answer = withAttachmentNote(solved, attachments, mode),
                    solvedDirectly = true
                )
            }
        }

        // 2. Unit conversion solver
        trySolveUnitConversion(raw)?.let { solved ->
            return OfflineSolveResult(
                answer = withAttachmentNote(solved, attachments, mode),
                solvedDirectly = true
            )
        }

        // 3. Percentage queries (e.g., "15% of 240", "1200 - 20%")
        trySolvePercentage(raw)?.let { solved ->
            return OfflineSolveResult(
                answer = withAttachmentNote(solved, attachments, mode),
                solvedDirectly = true
            )
        }

        // 4. Finance word problems (loan/mortgage or compound interest with numbers)
        trySolveFinancePrompt(raw)?.let { solved ->
            return OfflineSolveResult(
                answer = withAttachmentNote(solved, attachments, mode),
                solvedDirectly = true
            )
        }

        // 5. Direct scientific arithmetic expression via MathEvaluator
        tryEvaluateExpression(cleanedQuery, angleUnit, mode)?.let { solved ->
            return OfflineSolveResult(
                answer = withAttachmentNote(solved, attachments, mode),
                solvedDirectly = true
            )
        }

        // 6. Formula / knowledge lookup from OfflineCatalog
        tryLookupFormulaOrPhrase(raw)?.let { solved ->
            return OfflineSolveResult(
                answer = withAttachmentNote(solved, attachments, mode),
                solvedDirectly = true
            )
        }

        // 7. Helpful offline guidance when query requires cloud LLM prose
        val guidance = buildString {
            appendLine("Offline AI Assistant (${mode.shortLabel})")
            if (mode == AiReasoningMode.DEEP_RESEARCH) {
                appendLine("Note: Deep research synthesis requires an internet connection.")
                appendLine()
            }
            if (attachments.isNotEmpty()) {
                appendLine("Attachments (${attachments.joinToString { it.displayName }}) require internet for full Cloud Gemini analysis.")
                appendLine()
            }
            appendLine("Your device is currently offline. Here is what I can solve locally right now:")
            appendLine("• Algebra equations: e.g. \"Solve 3x^2 - 12x + 9 = 0\" or \"2x + 7 = 19\"")
            appendLine("• Scientific math: e.g. \"(25 * 4) + sqrt(144) - sin(30)\"")
            appendLine("• Percentages: e.g. \"15% of 480\" or \"2500 - 20%\"")
            appendLine("• Unit conversions: e.g. \"100 km to miles\", \"37 c to f\", \"10 gb to mib\"")
            appendLine("• Finance math: e.g. \"loan 250000 at 6% for 30 years\" or \"compound interest 10000 at 8% for 5 years\"")
            appendLine("• STEM formulas: ask about \"quadratic formula\", \"pythagorean\", \"ohm's law\", \"kinematics\", \"circle\", or \"trig\".")
            appendLine()
            append("Connect to the internet anytime for full Cloud Gemini explanations, code generation, and photo/PDF/DOCX solving.")
        }
        return OfflineSolveResult(answer = guidance, solvedDirectly = false)
    }

    private fun withAttachmentNote(body: String, attachments: List<AiMediaAttachment>, mode: AiReasoningMode): String {
        if (attachments.isEmpty()) {
            return if (mode == AiReasoningMode.DEEP_THINKING || mode == AiReasoningMode.EXPERT_MODE) {
                "$body\n\nVerification Tip: Plug the computed value back into the original equation or constraints to confirm exactness."
            } else {
                body
            }
        }
        return "$body\n\n(Note: Attached file/photo \"${attachments.joinToString { it.displayName }}\" could not be analyzed with cloud AI while offline; solved from your text prompt.)"
    }

    private fun stripNaturalLanguageLead(input: String): String {
        var s = input.trim()
        val prefixes = listOf(
            "solve for x:",
            "solve for x",
            "solve equation",
            "solve",
            "calculate",
            "compute",
            "evaluate",
            "simplify",
            "explain step by step and verify:",
            "explain step by step:",
            "explain step by step",
            "what is",
            "find"
        )
        var changed = true
        while (changed) {
            changed = false
            val lower = s.lowercase(Locale.US)
            for (prefix in prefixes) {
                if (lower.startsWith(prefix)) {
                    s = s.substring(prefix.length).trim().trimStart(':', '-', ' ')
                    changed = true
                    break
                }
            }
        }
        // Strip trailing descriptive phrases like "step by step"
        s = s.replace(Regex("""\bstep\s+by\s+step\b""", RegexOption.IGNORE_CASE), "")
            .trim()
            .trimEnd('?', '.', ' ')
        return s
    }

    private fun tryEvaluateExpression(
        candidate: String,
        angleUnit: AngleUnit,
        mode: AiReasoningMode
    ): String? {
        if (candidate.isBlank() || '=' in candidate) return null
        if (!candidate.any { it.isDigit() }) return null
        return try {
            val value = MathEvaluator.evaluate(candidate, 0.0, angleUnit)
            val formatted = MathEvaluator.formatResult(value)
            buildString {
                appendLine("Offline Step-by-Step Result")
                appendLine("Expression: $candidate")
                appendLine("Angle mode: ${angleUnit.name}")
                appendLine("Evaluated value = $formatted")
                if (mode == AiReasoningMode.DEEP_THINKING || mode == AiReasoningMode.EXPERT_MODE) {
                    appendLine()
                    appendLine("Verification:")
                    append("• Exact decimal/scientific representation: $formatted")
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun trySolvePercentage(raw: String): String? {
        percentageOfRegex.find(raw)?.let { m ->
            val pct = m.groupValues[1].toDoubleOrNull() ?: return null
            val base = m.groupValues[2].toDoubleOrNull() ?: return null
            val result = (pct / 100.0) * base
            return buildString {
                appendLine("Percentage Calculation (Offline)")
                appendLine("1. Convert ${MathEvaluator.formatResult(pct)}% to decimal: ${MathEvaluator.formatResult(pct)} / 100 = ${MathEvaluator.formatResult(pct / 100.0)}")
                appendLine("2. Multiply by ${MathEvaluator.formatResult(base)}: ${MathEvaluator.formatResult(pct / 100.0)} × ${MathEvaluator.formatResult(base)} = ${MathEvaluator.formatResult(result)}")
                append("Final Answer: ${MathEvaluator.formatResult(result)}")
            }
        }

        percentageChangeRegex.find(raw)?.let { m ->
            val base = m.groupValues[1].toDoubleOrNull() ?: return null
            val op = m.groupValues[2]
            val pct = m.groupValues[3].toDoubleOrNull() ?: return null
            val delta = base * (pct / 100.0)
            val result = if (op == "+") base + delta else base - delta
            val label = if (op == "+") "Increase" else "Discount"
            return buildString {
                appendLine("Percentage $label (Offline)")
                appendLine("1. $label amount = ${MathEvaluator.formatResult(base)} × ${MathEvaluator.formatResult(pct)}% = ${MathEvaluator.formatResult(delta)}")
                appendLine("2. Final value = ${MathEvaluator.formatResult(base)} $op ${MathEvaluator.formatResult(delta)} = ${MathEvaluator.formatResult(result)}")
                append("Final Answer: ${MathEvaluator.formatResult(result)}")
            }
        }
        return null
    }

    /**
     * Solves single-variable linear (bx + c = 0) and quadratic (ax^2 + bx + c = 0) equations.
     */
    internal fun trySolveEquation(rawEquation: String): String? {
        val parts = rawEquation.split('=')
        if (parts.size != 2) return null

        val cleanedLeft = parts[0].trim()
        val cleanedRight = parts[1].trim()
        if (cleanedLeft.isEmpty() || cleanedRight.isEmpty()) return null

        // Detect variable letter (skipping math function names like sin/cos/tan/sqrt/log/ln)
        val strippedFuncs = rawEquation.lowercase(Locale.US)
            .replace(Regex("""\b(sin|cos|tan|sqrt|log|ln|abs|pi)\b"""), "")
        val variableChar = strippedFuncs.firstOrNull { it in 'a'..'z' && it != 'e' } ?: run {
            // Pure numeric equality check: "2 + 3 = 5"
            return try {
                val lv = MathEvaluator.evaluate(cleanedLeft)
                val rv = MathEvaluator.evaluate(cleanedRight)
                val equal = abs(lv - rv) < 1e-9
                "Expression Check (Offline)\nLeft side: ${MathEvaluator.formatResult(lv)}\nRight side: ${MathEvaluator.formatResult(rv)}\nResult: ${if (equal) "True (both sides equal)" else "False (difference = ${MathEvaluator.formatResult(lv - rv)})"}"
            } catch (_: Exception) {
                null
            }
        }

        // Only allow single-letter variable + digits/operators/^
        val lhsPoly = parseQuadraticPolynomial(cleanedLeft, variableChar) ?: return null
        val rhsPoly = parseQuadraticPolynomial(cleanedRight, variableChar) ?: return null

        val a = lhsPoly.a - rhsPoly.a
        val b = lhsPoly.b - rhsPoly.b
        val c = lhsPoly.c - rhsPoly.c

        return when {
            abs(a) < 1e-11 && abs(b) < 1e-11 -> {
                if (abs(c) < 1e-11) {
                    "Equation Identity (Offline)\nAll real values of $variableChar satisfy $rawEquation (0 = 0)."
                } else {
                    "No Solution (Offline)\nSimplifies to ${MathEvaluator.formatResult(c)} = 0, which has no solution."
                }
            }
            abs(a) < 1e-11 -> {
                val root = -c / b
                val rf = MathEvaluator.formatResult(root)
                buildString {
                    appendLine("Linear Equation Solution (Offline)")
                    appendLine("Equation: $rawEquation")
                    appendLine("1. Standard form: ${formatTerm(b, "$variableChar", first = true)}${formatConst(c)} = 0")
                    appendLine("2. Isolate $variableChar: ${MathEvaluator.formatResult(b)}$variableChar = ${MathEvaluator.formatResult(-c)}")
                    appendLine("3. Divide by ${MathEvaluator.formatResult(b)}: $variableChar = ${MathEvaluator.formatResult(-c)} / ${MathEvaluator.formatResult(b)} = $rf")
                    append("Verification: ${MathEvaluator.formatResult(b)}($rf) + (${MathEvaluator.formatResult(c)}) = ${MathEvaluator.formatResult(b * root + c)}")
                }
            }
            else -> {
                val discriminant = b * b - 4.0 * a * c
                val h = -b / (2.0 * a)
                val k = a * h * h + b * h + c
                buildString {
                    appendLine("Quadratic Equation Solution (Offline)")
                    appendLine("Equation: $rawEquation")
                    appendLine("1. Standard form: a = ${MathEvaluator.formatResult(a)}, b = ${MathEvaluator.formatResult(b)}, c = ${MathEvaluator.formatResult(c)}")
                    appendLine("2. Discriminant: Δ = b² - 4ac = (${MathEvaluator.formatResult(b)})² - 4(${MathEvaluator.formatResult(a)})(${MathEvaluator.formatResult(c)}) = ${MathEvaluator.formatResult(discriminant)}")
                    when {
                        discriminant > 1e-11 -> {
                            val sqrtD = sqrt(discriminant)
                            val x1 = (-b + sqrtD) / (2.0 * a)
                            val x2 = (-b - sqrtD) / (2.0 * a)
                            appendLine("3. Two real roots using $variableChar = (-b ± √Δ) / (2a):")
                            appendLine("   • ${variableChar}₁ = ${MathEvaluator.formatResult(x1)}")
                            appendLine("   • ${variableChar}₂ = ${MathEvaluator.formatResult(x2)}")
                            appendLine("4. Vertex: (${MathEvaluator.formatResult(h)}, ${MathEvaluator.formatResult(k)})")
                            val check1 = a * x1 * x1 + b * x1 + c
                            append("Verification: f(${MathEvaluator.formatResult(x1)}) = ${MathEvaluator.formatResult(check1)}")
                        }
                        abs(discriminant) <= 1e-11 -> {
                            val x0 = -b / (2.0 * a)
                            appendLine("3. One repeated real root (Δ = 0):")
                            appendLine("   • $variableChar = ${MathEvaluator.formatResult(x0)}")
                            append("Vertex: (${MathEvaluator.formatResult(h)}, ${MathEvaluator.formatResult(k)})")
                        }
                        else -> {
                            val realPart = -b / (2.0 * a)
                            val imagPart = abs(sqrt(-discriminant) / (2.0 * a))
                            val realStr = MathEvaluator.formatResult(realPart)
                            val imagStr = MathEvaluator.formatResult(imagPart)
                            appendLine("3. Two complex roots (Δ < 0):")
                            appendLine("   • ${variableChar}₁ = $realStr + ${imagStr}i")
                            appendLine("   • ${variableChar}₂ = $realStr - ${imagStr}i")
                            append("Vertex: (${MathEvaluator.formatResult(h)}, ${MathEvaluator.formatResult(k)})")
                        }
                    }
                }
            }
        }
    }

    private data class Poly2(val a: Double, val b: Double, val c: Double)

    private fun parseQuadraticPolynomial(side: String, variable: Char): Poly2? {
        val normalized = side
            .replace(" ", "")
            .replace("−", "-")
            .replace("*", "")
            .replace("${variable}²", "${variable}^2")
        if (normalized.isEmpty()) return null

        // Only basic polynomial terms like 3x^2-12x+9
        val terms = mutableListOf<String>()
        var current = StringBuilder()
        for (i in normalized.indices) {
            val ch = normalized[i]
            if ((ch == '+' || ch == '-') && i > 0 && normalized[i - 1] != '^') {
                terms.add(current.toString())
                current = StringBuilder()
            }
            current.append(ch)
        }
        if (current.isNotEmpty()) terms.add(current.toString())

        var a = 0.0
        var b = 0.0
        var c = 0.0
        for (term in terms) {
            val t = term.lowercase(Locale.US)
            when {
                t.endsWith("$variable^2") -> {
                    val coefStr = t.removeSuffix("$variable^2")
                    val coef = parseCoef(coefStr) ?: return null
                    a += coef
                }
                t.endsWith("$variable") -> {
                    val coefStr = t.removeSuffix("$variable")
                    val coef = parseCoef(coefStr) ?: return null
                    b += coef
                }
                else -> {
                    val valNum = t.toDoubleOrNull() ?: return null
                    c += valNum
                }
            }
        }
        return Poly2(a, b, c)
    }

    private fun parseCoef(s: String): Double? = when (s) {
        "", "+" -> 1.0
        "-" -> -1.0
        else -> s.toDoubleOrNull()
    }

    private fun formatTerm(coef: Double, symbol: String, first: Boolean): String {
        val mag = MathEvaluator.formatResult(abs(coef))
        val sign = if (coef < 0) (if (first) "-" else " - ") else (if (first) "" else " + ")
        return "$sign$mag$symbol"
    }

    private fun formatConst(c: Double): String {
        if (abs(c) < 1e-11) return ""
        val mag = MathEvaluator.formatResult(abs(c))
        return if (c < 0) " - $mag" else " + $mag"
    }

    internal fun trySolveUnitConversion(raw: String): String? {
        val m = conversionRegex.find(raw) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val fromRaw = m.groupValues[2].lowercase(Locale.US)
        val toRaw = m.groupValues[3].lowercase(Locale.US)

        // Temperature first
        val fromTemp = normalizeTemp(fromRaw)
        val toTemp = normalizeTemp(toRaw)
        if (fromTemp != null && toTemp != null) {
            val celsius = when (fromTemp) {
                "c" -> value
                "f" -> (value - 32.0) * 5.0 / 9.0
                else -> value - 273.15
            }
            val target = when (toTemp) {
                "c" -> celsius
                "f" -> celsius * 9.0 / 5.0 + 32.0
                else -> celsius + 273.15
            }
            return buildString {
                appendLine("Temperature Conversion (Offline)")
                appendLine("${MathEvaluator.formatResult(value)} °${fromTemp.uppercase(Locale.US)} = ${MathEvaluator.formatResult(target)} °${toTemp.uppercase(Locale.US)}")
                append("Intermediate Celsius: ${MathEvaluator.formatResult(celsius)} °C")
            }
        }

        // Linear factor conversions
        val factorTables = listOf(
            // Length (base: meter)
            mapOf(
                "m" to 1.0, "meter" to 1.0, "meters" to 1.0,
                "km" to 1000.0, "kilometer" to 1000.0, "kilometers" to 1000.0,
                "cm" to 0.01, "mm" to 0.001,
                "mi" to 1609.344, "mile" to 1609.344, "miles" to 1609.344,
                "yd" to 0.9144, "yard" to 0.9144, "yards" to 0.9144,
                "ft" to 0.3048, "foot" to 0.3048, "feet" to 0.3048,
                "in" to 0.0254, "inch" to 0.0254, "inches" to 0.0254
            ),
            // Mass (base: kg)
            mapOf(
                "kg" to 1.0, "kilogram" to 1.0, "kilograms" to 1.0,
                "g" to 0.001, "gram" to 0.001, "grams" to 0.001,
                "mg" to 1e-6,
                "lb" to 0.45359237, "lbs" to 0.45359237, "pound" to 0.45359237, "pounds" to 0.45359237,
                "oz" to 0.028349523125, "ounce" to 0.028349523125, "ounces" to 0.028349523125,
                "ton" to 1000.0, "tonne" to 1000.0
            ),
            // Volume (base: liter)
            mapOf(
                "l" to 1.0, "liter" to 1.0, "liters" to 1.0,
                "ml" to 0.001, "milliliter" to 0.001,
                "gal" to 3.785411784, "gallon" to 3.785411784, "gallons" to 3.785411784
            ),
            // Speed (base: m/s)
            mapOf(
                "m/s" to 1.0, "mps" to 1.0,
                "km/h" to (1000.0 / 3600.0), "kph" to (1000.0 / 3600.0), "kmh" to (1000.0 / 3600.0),
                "mph" to (1609.344 / 3600.0)
            ),
            // Digital storage SI & IEC (base: byte)
            mapOf(
                "b" to 1.0, "byte" to 1.0, "bytes" to 1.0,
                "kb" to 1000.0, "mb" to 1_000_000.0, "gb" to 1_000_000_000.0, "tb" to 1_000_000_000_000.0,
                "kib" to 1024.0, "mib" to 1048576.0, "gib" to 1073741824.0, "tib" to 1099511627776.0
            )
        )

        for (table in factorTables) {
            val fromFactor = table[fromRaw]
            val toFactor = table[toRaw]
            if (fromFactor != null && toFactor != null) {
                val baseVal = value * fromFactor
                val converted = baseVal / toFactor
                val ratio = fromFactor / toFactor
                return buildString {
                    appendLine("Unit Conversion (Offline)")
                    appendLine("${MathEvaluator.formatResult(value)} $fromRaw = ${MathEvaluator.formatResult(converted)} $toRaw")
                    append("Factor: 1 $fromRaw = ${MathEvaluator.formatResult(ratio)} $toRaw")
                }
            }
        }
        return null
    }

    private fun normalizeTemp(u: String): String? = when (u.removePrefix("°")) {
        "c", "celsius" -> "c"
        "f", "fahrenheit" -> "f"
        "k", "kelvin" -> "k"
        else -> null
    }

    private fun trySolveFinancePrompt(raw: String): String? {
        val lower = raw.lowercase(Locale.US)
        val isLoan = listOf("loan", "mortgage", "emi", "monthly payment").any { it in lower }
        val isCompound = listOf("compound", "interest", "invest", "roi").any { it in lower }
        if (!isLoan && !isCompound) return null

        val nums = numberRegex.findAll(raw).mapNotNull {
            it.value.replace(",", "").toDoubleOrNull()
        }.toList()
        if (nums.size < 3) return null

        val principal = nums.maxOrNull() ?: return null
        val remaining = nums.filterNot { it == principal }
        val ratePct = remaining.firstOrNull { it in 0.1..50.0 } ?: remaining.first()
        val years = remaining.lastOrNull { it != ratePct } ?: remaining.last()

        if (principal <= 0.0 || years <= 0.0) return null

        return if (isLoan) {
            val monthlyRate = (ratePct / 100.0) / 12.0
            val months = (years * 12.0).toInt().coerceAtLeast(1)
            val monthly = if (monthlyRate == 0.0) {
                principal / months
            } else {
                val pow = (1.0 + monthlyRate).pow(months)
                principal * (monthlyRate * pow) / (pow - 1.0)
            }
            val totalPaid = monthly * months
            val totalInterest = totalPaid - principal
            buildString {
                appendLine("Loan & Mortgage Breakdown (Offline)")
                appendLine("• Principal: ${MathEvaluator.formatResult(principal)}")
                appendLine("• Annual Rate: ${MathEvaluator.formatResult(ratePct)}% ($months monthly payments)")
                appendLine("• Monthly Payment: ${MathEvaluator.formatResult(monthly)}")
                appendLine("• Total Interest: ${MathEvaluator.formatResult(totalInterest)}")
                append("• Total Repayment: ${MathEvaluator.formatResult(totalPaid)}")
            }
        } else {
            val r = ratePct / 100.0
            val amountAnnual = principal * (1.0 + r).pow(years)
            val amountMonthly = principal * (1.0 + r / 12.0).pow(years * 12.0)
            buildString {
                appendLine("Compound Interest Projection (Offline)")
                appendLine("• Principal: ${MathEvaluator.formatResult(principal)} at ${MathEvaluator.formatResult(ratePct)}% for ${MathEvaluator.formatResult(years)} years")
                appendLine("• Compounded Annually: ${MathEvaluator.formatResult(amountAnnual)} (Gain: ${MathEvaluator.formatResult(amountAnnual - principal)})")
                append("• Compounded Monthly: ${MathEvaluator.formatResult(amountMonthly)} (Gain: ${MathEvaluator.formatResult(amountMonthly - principal)})")
            }
        }
    }

    private fun tryLookupFormulaOrPhrase(raw: String): String? {
        val lower = raw.lowercase(Locale.US)
        val formulaMatch = OfflineCatalog.formulas.firstOrNull { entry ->
            lower.contains(entry.title.lowercase(Locale.US)) ||
                lower.contains(entry.topic.lowercase(Locale.US)) ||
                entry.title.lowercase(Locale.US).split(" ").any { word -> word.length > 3 && word in lower }
        }
        if (formulaMatch != null) {
            return buildString {
                appendLine("${formulaMatch.topic}: ${formulaMatch.title} (Offline Reference)")
                appendLine("Formula: ${formulaMatch.formula}")
                append("Explanation: ${formulaMatch.explanation}")
            }
        }

        val phraseMatch = OfflineCatalog.offlinePhrases.firstOrNull { entry ->
            lower.contains(entry.english.lowercase(Locale.US)) ||
                lower.contains(entry.concept.lowercase(Locale.US))
        }
        if (phraseMatch != null) {
            return buildString {
                appendLine("Offline Phrasebook: ${phraseMatch.concept}")
                appendLine("• English: ${phraseMatch.english}")
                appendLine("• Amharic: ${phraseMatch.amharic}")
                appendLine("• Afaan Oromo: ${phraseMatch.oromo}")
                appendLine("• Tigrinya: ${phraseMatch.tigrinya}")
                appendLine("• Somali: ${phraseMatch.somali}")
                append("• Afar: ${phraseMatch.afar}")
            }
        }
        return null
    }
}

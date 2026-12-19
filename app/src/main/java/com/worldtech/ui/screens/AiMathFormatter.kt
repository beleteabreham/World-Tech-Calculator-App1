package com.worldtech.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

internal object AiMathFormatter {

    private val latexSymbolMap = linkedMapOf(
        "\\implies" to " ⇒ ",
        "\\impliedby" to " ⇐ ",
        "\\iff" to " ⇔ ",
        "\\Leftrightarrow" to " ⇔ ",
        "\\Rightarrow" to " ⇒ ",
        "\\Leftarrow" to " ⇐ ",
        "\\leftrightarrow" to " ↔ ",
        "\\rightarrow" to " → ",
        "\\leftarrow" to " ← ",
        "\\mapsto" to " ↦ ",
        "\\to" to " → ",
        "\\times" to " × ",
        "\\cdot" to " · ",
        "\\div" to " ÷ ",
        "\\pm" to " ± ",
        "\\mp" to " ∓ ",
        "\\leq" to " ≤ ",
        "\\le" to " ≤ ",
        "\\geq" to " ≥ ",
        "\\ge" to " ≥ ",
        "\\neq" to " ≠ ",
        "\\ne" to " ≠ ",
        "\\approx" to " ≈ ",
        "\\equiv" to " ≡ ",
        "\\propto" to " ∝ ",
        "\\sim" to " ~ ",
        "\\infty" to "∞",
        "\\partial" to "∂",
        "\\nabla" to "∇",
        "\\forall" to "∀",
        "\\exists" to "∃",
        "\\notin" to " ∉ ",
        "\\in" to " ∈ ",
        "\\subseteq" to " ⊆ ",
        "\\subset" to " ⊂ ",
        "\\cup" to " ∪ ",
        "\\cap" to " ∩ ",
        "\\emptyset" to "∅",
        "\\therefore" to "∴ ",
        "\\because" to "∵ ",
        "\\sum" to "∑",
        "\\prod" to "∏",
        "\\int" to "∫",
        "\\degree" to "°",
        "\\circ" to "°",
        "\\alpha" to "α",
        "\\beta" to "β",
        "\\gamma" to "γ",
        "\\Gamma" to "Γ",
        "\\delta" to "δ",
        "\\Delta" to "Δ",
        "\\epsilon" to "ε",
        "\\varepsilon" to "ε",
        "\\theta" to "θ",
        "\\Theta" to "Θ",
        "\\lambda" to "λ",
        "\\Lambda" to "Λ",
        "\\mu" to "μ",
        "\\pi" to "π",
        "\\Pi" to "Π",
        "\\rho" to "ρ",
        "\\sigma" to "σ",
        "\\Sigma" to "Σ",
        "\\tau" to "τ",
        "\\phi" to "φ",
        "\\Phi" to "Φ",
        "\\omega" to "ω",
        "\\Omega" to "Ω",
        "\\sin" to "sin",
        "\\cos" to "cos",
        "\\tan" to "tan",
        "\\csc" to "csc",
        "\\sec" to "sec",
        "\\cot" to "cot",
        "\\arcsin" to "arcsin",
        "\\arccos" to "arccos",
        "\\arctan" to "arctan",
        "\\sinh" to "sinh",
        "\\cosh" to "cosh",
        "\\tanh" to "tanh",
        "\\ln" to "ln",
        "\\log" to "log",
        "\\exp" to "exp",
        "\\lim" to "lim",
        "\\max" to "max",
        "\\min" to "min",
        "\\mod" to " mod ",
        "\\pmod" to " mod ",
        "\\qquad" to "  ",
        "\\quad" to " ",
        "\\;" to " ",
        "\\:" to " ",
        "\\," to " ",
        "\\!" to "",
        "\\{" to "{",
        "\\}" to "}",
        "\\%" to "%",
        "\\$" to "$",
        "\\&" to "&",
        "\\_" to "_"
    )

    private val sortedLatexKeys = latexSymbolMap.keys.sortedByDescending { it.length }

    private val superscriptMap = mapOf(
        '0' to '⁰',
        '1' to '¹',
        '2' to '²',
        '3' to '³',
        '4' to '⁴',
        '5' to '⁵',
        '6' to '⁶',
        '7' to '⁷',
        '8' to '⁸',
        '9' to '⁹',
        '+' to '⁺',
        '-' to '⁻',
        '=' to '⁼',
        '(' to '⁽',
        ')' to '⁾',
        'n' to 'ⁿ',
        'i' to 'ⁱ'
    )

    private val subscriptMap = mapOf(
        '0' to '₀',
        '1' to '₁',
        '2' to '₂',
        '3' to '₃',
        '4' to '₄',
        '5' to '₅',
        '6' to '₆',
        '7' to '₇',
        '8' to '₈',
        '9' to '₉',
        '+' to '₊',
        '-' to '₋',
        '=' to '₌',
        '(' to '₍',
        ')' to '₎'
    )

    private val textWrapperCommands = listOf(
        "\\text{",
        "\\textrm{",
        "\\textbf{",
        "\\textit{",
        "\\mathrm{",
        "\\mathbf{",
        "\\mathit{",
        "\\operatorname{"
    )

    private val currencyProseWords = setOf(
        "and", "or", "to", "from", "at", "for", "per", "of", "vs", "versus",
        "with", "plus", "minus", "month", "year", "years", "mortgage", "loan", "price", "cost"
    )

    fun formatInlineMarkdownAndMath(
        line: String,
        accentColor: Color,
        inlineCodeBg: Color,
        mathColor: Color
    ): AnnotatedString {
        return buildAnnotatedString {
            appendFormattedInline(
                text = line,
                accentColor = accentColor,
                inlineCodeBg = inlineCodeBg,
                mathColor = mathColor
            )
        }
    }

    fun formatEquationBlock(
        rawLatex: String,
        mathColor: Color
    ): AnnotatedString {
        val clean = latexToUnicodeMath(rawLatex)
        return buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Medium,
                    color = mathColor
                )
            ) {
                appendMathWithScripts(clean)
            }
        }
    }

    fun stripMathDelimitersToPlainText(raw: String): String {
        val sb = StringBuilder()
        var idx = 0
        while (idx < raw.length) {
            if (raw.startsWith("$$", idx)) {
                val end = raw.indexOf("$$", idx + 2)
                if (end > idx + 2) {
                    sb.append(latexToUnicodeMath(raw.substring(idx + 2, end), resolveScriptsToUnicode = true))
                    idx = end + 2
                    continue
                }
            }
            if (raw.startsWith("\\[", idx)) {
                val end = raw.indexOf("\\]", idx + 2)
                if (end > idx + 2) {
                    sb.append(latexToUnicodeMath(raw.substring(idx + 2, end), resolveScriptsToUnicode = true))
                    idx = end + 2
                    continue
                }
            }
            if (raw.startsWith("\\(", idx)) {
                val end = raw.indexOf("\\)", idx + 2)
                if (end > idx + 2) {
                    sb.append(latexToUnicodeMath(raw.substring(idx + 2, end), resolveScriptsToUnicode = true))
                    idx = end + 2
                    continue
                }
            }
            if (raw[idx] == '$' && (idx == 0 || raw[idx - 1] != '\\')) {
                val closingIdx = findClosingSingleDollar(raw, idx)
                if (closingIdx > idx + 1) {
                    sb.append(latexToUnicodeMath(raw.substring(idx + 1, closingIdx), resolveScriptsToUnicode = true))
                    idx = closingIdx + 1
                    continue
                }
            }
            sb.append(raw[idx])
            idx++
        }
        return sb.toString()
    }

    private fun AnnotatedString.Builder.appendFormattedInline(
        text: String,
        accentColor: Color,
        inlineCodeBg: Color,
        mathColor: Color
    ) {
        var idx = 0
        while (idx < text.length) {
            // Double-dollar inline math $$...$$
            if (text.startsWith("$$", idx)) {
                val end = text.indexOf("$$", idx + 2)
                if (end > idx + 2) {
                    val pretty = latexToUnicodeMath(text.substring(idx + 2, end))
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = mathColor)) {
                        appendMathWithScripts(pretty)
                    }
                    idx = end + 2
                    continue
                }
            }
            // \( ... \) inline math
            if (text.startsWith("\\(", idx)) {
                val end = text.indexOf("\\)", idx + 2)
                if (end > idx + 2) {
                    val pretty = latexToUnicodeMath(text.substring(idx + 2, end))
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = mathColor)) {
                        appendMathWithScripts(pretty)
                    }
                    idx = end + 2
                    continue
                }
            }
            // \[ ... \] math
            if (text.startsWith("\\[", idx)) {
                val end = text.indexOf("\\]", idx + 2)
                if (end > idx + 2) {
                    val pretty = latexToUnicodeMath(text.substring(idx + 2, end))
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = mathColor)) {
                        appendMathWithScripts(pretty)
                    }
                    idx = end + 2
                    continue
                }
            }
            // Single-dollar inline math $...$
            if (text[idx] == '$' && (idx == 0 || text[idx - 1] != '\\')) {
                val closingIdx = findClosingSingleDollar(text, idx)
                if (closingIdx > idx + 1) {
                    val pretty = latexToUnicodeMath(text.substring(idx + 1, closingIdx))
                    withStyle(SpanStyle(fontWeight = FontWeight.Medium, color = mathColor)) {
                        appendMathWithScripts(pretty)
                    }
                    idx = closingIdx + 1
                    continue
                }
            }
            // Bold **...**
            if (text.startsWith("**", idx)) {
                val end = text.indexOf("**", idx + 2)
                if (end > idx + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        appendFormattedInline(
                            text = text.substring(idx + 2, end),
                            accentColor = accentColor,
                            inlineCodeBg = inlineCodeBg,
                            mathColor = mathColor
                        )
                    }
                    idx = end + 2
                    continue
                }
            }
            // Inline code `...`
            if (text[idx] == '`') {
                val end = text.indexOf('`', idx + 1)
                if (end > idx + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = inlineCodeBg,
                            color = accentColor
                        )
                    ) {
                        append(text.substring(idx + 1, end))
                    }
                    idx = end + 1
                    continue
                }
            }
            // Italic *...*
            if (text[idx] == '*' && !text.startsWith("**", idx)) {
                val end = findClosingSingleAsterisk(text, idx + 1)
                if (end > idx + 1) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendFormattedInline(
                            text = text.substring(idx + 1, end),
                            accentColor = accentColor,
                            inlineCodeBg = inlineCodeBg,
                            mathColor = mathColor
                        )
                    }
                    idx = end + 1
                    continue
                }
            }
            append(text[idx])
            idx++
        }
    }

    private fun findClosingSingleAsterisk(text: String, startFrom: Int): Int {
        var i = startFrom
        while (i < text.length) {
            if (text[i] == '*' && !text.startsWith("**", i)) {
                val inner = text.substring(startFrom, i)
                if (inner.isNotBlank() && !inner.startsWith(" ") && !inner.endsWith(" ")) {
                    return i
                }
            }
            i++
        }
        return -1
    }

    private fun findClosingSingleDollar(text: String, openDollarIdx: Int): Int {
        if (openDollarIdx + 1 >= text.length) return -1
        if (text[openDollarIdx + 1].isWhitespace()) return -1
        var i = openDollarIdx + 1
        while (i < text.length) {
            val ch = text[i]
            if (ch == '\n' || ch == '\r') return -1
            if (ch == '$' && text[i - 1] != '\\') {
                if (i + 1 < text.length && text[i + 1] == '$') {
                    i += 2
                    continue
                }
                if (text[i - 1].isWhitespace()) return -1
                val candidate = text.substring(openDollarIdx + 1, i)
                if (candidate.length <= 160 && isLikelyMathExpression(candidate, text.getOrNull(i + 1))) {
                    return i
                }
                return -1
            }
            i++
        }
        return -1
    }

    private fun isLikelyMathExpression(candidate: String, charAfterClose: Char?): Boolean {
        if (candidate.isBlank()) return false
        if (charAfterClose != null && charAfterClose.isDigit()) return false
        val hasBackslash = candidate.contains('\\')
        val hasMathOps = candidate.any { it in charArrayOf('^', '_', '=', '<', '>', '+', '*', '/') }
        if (hasBackslash || hasMathOps) return true

        val words = candidate.lowercase().split(Regex("""\s+""")).filter { it.isNotBlank() }
        if (words.size >= 2 && words.any { it in currencyProseWords }) {
            return false
        }
        if (words.size == 1) {
            // Single token like x, 3, -4, (x-1), {1,3}
            return candidate.all { !it.isWhitespace() } &&
                !Regex("""\d{1,3}(,\d{3})+""").matches(candidate)
        }
        if (',' in candidate && words.all { it.trim(',', ' ', '(', ')', '{', '}').length <= 6 }) {
            return true
        }
        // Negative numbers or expressions with hyphens like x - 1 or (-1)
        return candidate.contains('-') || candidate.contains('(') || candidate.contains(')')
    }

    fun latexToUnicodeMath(raw: String, resolveScriptsToUnicode: Boolean = false): String {
        var s = raw.trim()
        if (s.isEmpty()) return ""

        // Clean \left and \right sizing prefixes
        s = s.replace("\\left(", "(")
            .replace("\\right)", ")")
            .replace("\\left[", "[")
            .replace("\\right]", "]")
            .replace("\\left\\{", "{")
            .replace("\\right\\}", "}")
            .replace("\\left|", "|")
            .replace("\\right|", "|")
            .replace("\\left.", "")
            .replace("\\right.", "")

        // Expand \frac{a}{b}, \dfrac{a}{b}, \tfrac{a}{b}
        s = expandFractions(s)

        // Expand \sqrt[n]{x} and \sqrt{x}
        s = expandSquareRoots(s)

        // Unwrap \text{...}, \mathrm{...}, \mathbf{...}, etc.
        s = unwrapTextCommands(s)

        // Replace LaTeX commands using longest match first
        for (cmd in sortedLatexKeys) {
            val replacement = latexSymbolMap.getValue(cmd)
            if (cmd.length > 2 && cmd[1].isLetter()) {
                val regex = Regex(Regex.escape(cmd) + "(?![A-Za-z])")
                s = s.replace(regex, Regex.escapeReplacement(replacement))
            } else {
                s = s.replace(cmd, replacement)
            }
        }

        s = s.replace(Regex("""\s{2,}"""), " ").trim()

        if (resolveScriptsToUnicode) {
            s = applyUnicodeScripts(s)
        }
        return s
    }

    private fun expandFractions(input: String): String {
        var s = input
        val commands = listOf("\\dfrac{", "\\tfrac{", "\\frac{")
        var safety = 0
        while (safety++ < 25) {
            val hit = commands
                .map { cmd -> cmd to s.indexOf(cmd) }
                .filter { it.second >= 0 }
                .minByOrNull { it.second } ?: break
            val start = hit.second
            val firstArgStart = start + hit.first.length - 1
            val (numRaw, afterFirst) = readBraceGroup(s, firstArgStart) ?: break
            var secondStart = afterFirst
            while (secondStart < s.length && s[secondStart].isWhitespace()) secondStart++
            if (secondStart >= s.length || s[secondStart] != '{') break
            val (denRaw, afterSecond) = readBraceGroup(s, secondStart) ?: break

            val num = latexToUnicodeMath(numRaw)
            val den = latexToUnicodeMath(denRaw)
            val numWrapped = if (needsParenWrap(num)) "($num)" else num
            val denWrapped = if (needsParenWrap(den)) "($den)" else den
            val replacement = "$numWrapped / $denWrapped"
            s = s.substring(0, start) + replacement + s.substring(afterSecond)
        }
        return s
    }

    private fun expandSquareRoots(input: String): String {
        var s = input
        var safety = 0
        while (safety++ < 25) {
            val idx = s.indexOf("\\sqrt")
            if (idx < 0) break
            var cursor = idx + "\\sqrt".length
            var rootDegree: String? = null
            while (cursor < s.length && s[cursor].isWhitespace()) cursor++
            if (cursor < s.length && s[cursor] == '[') {
                val closeBracket = s.indexOf(']', cursor + 1)
                if (closeBracket > cursor) {
                    rootDegree = s.substring(cursor + 1, closeBracket).trim()
                    cursor = closeBracket + 1
                    while (cursor < s.length && s[cursor].isWhitespace()) cursor++
                }
            }
            if (cursor >= s.length || s[cursor] != '{') break
            val (innerRaw, afterGroup) = readBraceGroup(s, cursor) ?: break
            val inner = latexToUnicodeMath(innerRaw)
            val prefix = if (!rootDegree.isNullOrBlank()) "$rootDegree√" else "√"
            val formatted = if (inner.length == 1 && inner[0].isLetterOrDigit()) {
                "$prefix$inner"
            } else {
                "$prefix($inner)"
            }
            s = s.substring(0, idx) + formatted + s.substring(afterGroup)
        }
        return s
    }

    private fun unwrapTextCommands(input: String): String {
        var s = input
        var safety = 0
        while (safety++ < 25) {
            val hit = textWrapperCommands
                .map { cmd -> cmd to s.indexOf(cmd) }
                .filter { it.second >= 0 }
                .minByOrNull { it.second } ?: break
            val start = hit.second
            val braceStart = start + hit.first.length - 1
            val (inner, afterGroup) = readBraceGroup(s, braceStart) ?: break
            s = s.substring(0, start) + inner + s.substring(afterGroup)
        }
        return s
    }

    private fun readBraceGroup(s: String, openBraceIdx: Int): Pair<String, Int>? {
        if (openBraceIdx !in s.indices || s[openBraceIdx] != '{') return null
        var depth = 0
        var i = openBraceIdx
        while (i < s.length) {
            when (s[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return s.substring(openBraceIdx + 1, i) to (i + 1)
                    }
                }
            }
            i++
        }
        return null
    }

    private fun needsParenWrap(expr: String): Boolean {
        val t = expr.trim()
        if (t.startsWith("(") && t.endsWith(")")) return false
        return t.any { it in charArrayOf('+', '-', '=', ' ') }
    }

    private fun applyUnicodeScripts(math: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < math.length) {
            val ch = math[i]
            if ((ch == '^' || ch == '_') && i + 1 < math.length) {
                val map = if (ch == '^') superscriptMap else subscriptMap
                if (math[i + 1] == '{') {
                    val group = readBraceGroup(math, i + 1)
                    if (group != null) {
                        val content = group.first.trim()
                        if (content.isNotEmpty() && content.all { map.containsKey(it) }) {
                            content.forEach { sb.append(map.getValue(it)) }
                        } else {
                            sb.append(ch).append('(').append(content).append(')')
                        }
                        i = group.second
                        continue
                    }
                } else {
                    val next = math[i + 1]
                    val mapped = map[next]
                    if (mapped != null) {
                        sb.append(mapped)
                        i += 2
                        continue
                    }
                }
            }
            sb.append(ch)
            i++
        }
        return sb.toString()
    }

    private fun AnnotatedString.Builder.appendMathWithScripts(math: String) {
        var i = 0
        while (i < math.length) {
            val ch = math[i]
            if ((ch == '^' || ch == '_') && i + 1 < math.length) {
                val shift = if (ch == '^') BaselineShift.Superscript else BaselineShift.Subscript
                if (math[i + 1] == '{') {
                    val group = readBraceGroup(math, i + 1)
                    if (group != null) {
                        withStyle(SpanStyle(baselineShift = shift, fontSize = 11.sp)) {
                            append(group.first)
                        }
                        i = group.second
                        continue
                    }
                } else if (math[i + 1].isLetterOrDigit() || math[i + 1] == '-') {
                    val tokenStart = i + 1
                    var tokenEnd = tokenStart
                    if (math[tokenEnd] == '-') tokenEnd++
                    while (tokenEnd < math.length && math[tokenEnd].isDigit()) {
                        tokenEnd++
                    }
                    if (tokenEnd == tokenStart && math[tokenStart].isLetter()) {
                        tokenEnd++
                    }
                    val token = math.substring(tokenStart, tokenEnd)
                    if (token.isNotEmpty()) {
                        withStyle(SpanStyle(baselineShift = shift, fontSize = 11.sp)) {
                            append(token)
                        }
                        i = tokenEnd
                        continue
                    }
                }
            }
            append(ch)
            i++
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.text.HtmlCompat
import com.example.R
import com.example.data.ai.AiExecutedCodeBlock
import com.example.data.ai.AiGroundingCitation
import com.example.ui.theme.LocalNovaColors

internal sealed interface MarkdownSegment {
    data class TextBlock(val lines: List<String>) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
    data class EquationBlock(val latex: String) : MarkdownSegment
    data object Divider : MarkdownSegment
}

internal object AiMarkdownParser {
    private val dividerRegex = Regex("""^([-*_])\1{1,}$""")
    private val numberedListRegex = Regex("""^(\d+[.)])\s+(.+)$""")

    fun splitSegments(markdown: String): List<MarkdownSegment> {
        val segments = mutableListOf<MarkdownSegment>()
        val textLines = mutableListOf<String>()
        val codeLines = mutableListOf<String>()
        val mathLines = mutableListOf<String>()
        var inCode = false
        var codeLang = ""
        var inMathBlock = false
        var mathEndToken = "$$"

        fun flushTextLines() {
            if (textLines.isNotEmpty()) {
                segments.add(MarkdownSegment.TextBlock(textLines.toList()))
                textLines.clear()
            }
        }

        for (rawLine in markdown.lines()) {
            val trimmed = rawLine.trim()
            val leadingTrimmed = rawLine.trimStart()

            if (!inMathBlock && leadingTrimmed.startsWith("```")) {
                if (!inCode) {
                    flushTextLines()
                    inCode = true
                    codeLang = leadingTrimmed.removePrefix("```").trim().ifBlank { "code" }
                } else {
                    segments.add(MarkdownSegment.CodeBlock(codeLang, codeLines.joinToString("\n")))
                    codeLines.clear()
                    inCode = false
                    codeLang = ""
                }
                continue
            }

            if (inCode) {
                codeLines.add(rawLine)
                continue
            }

            if (inMathBlock) {
                if (trimmed == mathEndToken || trimmed.endsWith(mathEndToken)) {
                    val contentPart = trimmed.removeSuffix(mathEndToken).trim()
                    if (contentPart.isNotEmpty()) mathLines.add(contentPart)
                    val joined = mathLines.joinToString("\n").trim()
                    if (joined.isNotEmpty()) {
                        segments.add(MarkdownSegment.EquationBlock(joined))
                    }
                    mathLines.clear()
                    inMathBlock = false
                } else {
                    mathLines.add(rawLine)
                }
                continue
            }

            // Single-line display equation $$...$$ or \[...\]
            if ((trimmed.startsWith("$$") && trimmed.endsWith("$$") && trimmed.length > 4) ||
                (trimmed.startsWith("\\[") && trimmed.endsWith("\\]") && trimmed.length > 4)
            ) {
                flushTextLines()
                val inner = if (trimmed.startsWith("$$")) {
                    trimmed.removePrefix("$$").removeSuffix("$$").trim()
                } else {
                    trimmed.removePrefix("\\[").removeSuffix("\\]").trim()
                }
                if (inner.isNotEmpty()) {
                    segments.add(MarkdownSegment.EquationBlock(inner))
                }
                continue
            }

            // Multi-line display equation opener $$ or \[
            if (trimmed == "$$" || trimmed.startsWith("$$") && !trimmed.substring(2).contains("$$")) {
                flushTextLines()
                inMathBlock = true
                mathEndToken = "$$"
                val firstPart = trimmed.removePrefix("$$").trim()
                if (firstPart.isNotEmpty()) mathLines.add(firstPart)
                continue
            }
            if (trimmed == "\\[" || (trimmed.startsWith("\\[") && !trimmed.substring(2).contains("\\]"))) {
                flushTextLines()
                inMathBlock = true
                mathEndToken = "\\]"
                val firstPart = trimmed.removePrefix("\\[").trim()
                if (firstPart.isNotEmpty()) mathLines.add(firstPart)
                continue
            }

            // Markdown horizontal divider (---, ***, ___, --)
            if (dividerRegex.matches(trimmed)) {
                flushTextLines()
                segments.add(MarkdownSegment.Divider)
                continue
            }

            textLines.add(rawLine)
        }

        if (inCode && codeLines.isNotEmpty()) {
            segments.add(MarkdownSegment.CodeBlock(codeLang, codeLines.joinToString("\n")))
        } else if (inMathBlock && mathLines.isNotEmpty()) {
            segments.add(MarkdownSegment.EquationBlock(mathLines.joinToString("\n").trim()))
        } else {
            flushTextLines()
        }
        return segments
    }

    internal fun matchNumberedList(trimmedLine: String): Pair<String, String>? {
        val match = numberedListRegex.matchEntire(trimmedLine) ?: return null
        return match.groupValues[1] to match.groupValues[2]
    }
}

@Composable
internal fun AiMarkdownContent(
    text: String,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectable: Boolean = true
) {
    val segments = remember(text) { AiMarkdownParser.splitSegments(text) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val codeBg = LocalNovaColors.current.panelInner
    val onSurface = MaterialTheme.colorScheme.onSurface

    val body: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            segments.forEach { segment ->
                when (segment) {
                    is MarkdownSegment.CodeBlock -> {
                        AiCodeBlockCard(
                            language = segment.language,
                            code = segment.code,
                            onCopyCode = { onCopyCode(segment.code) }
                        )
                    }
                    is MarkdownSegment.EquationBlock -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = codeBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    primaryColor.copy(alpha = 0.28f),
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Text(
                                text = AiMathFormatter.formatEquationBlock(segment.latex, onSurface),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                ),
                                color = onSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                    MarkdownSegment.Divider -> {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    is MarkdownSegment.TextBlock -> {
                        segment.lines.forEach { line ->
                            val trimmed = line.trim()
                            val numbered = AiMarkdownParser.matchNumberedList(trimmed)
                            when {
                                trimmed.isEmpty() -> Spacer(modifier = Modifier.padding(vertical = 1.dp))
                                trimmed.startsWith("#### ") -> {
                                    Text(
                                        text = AiMathFormatter.formatInlineMarkdownAndMath(
                                            trimmed.removePrefix("#### "), primaryColor, codeBg, onSurface
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                }
                                trimmed.startsWith("### ") -> {
                                    Text(
                                        text = AiMathFormatter.formatInlineMarkdownAndMath(
                                            trimmed.removePrefix("### "), primaryColor, codeBg, onSurface
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                }
                                trimmed.startsWith("## ") -> {
                                    Text(
                                        text = AiMathFormatter.formatInlineMarkdownAndMath(
                                            trimmed.removePrefix("## "), primaryColor, codeBg, onSurface
                                        ),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryColor
                                    )
                                }
                                trimmed.startsWith("# ") -> {
                                    Text(
                                        text = AiMathFormatter.formatInlineMarkdownAndMath(
                                            trimmed.removePrefix("# "), primaryColor, codeBg, onSurface
                                        ),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = onSurface
                                    )
                                }
                                trimmed.startsWith("> ") -> {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(codeBg, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = AiMathFormatter.formatInlineMarkdownAndMath(
                                                trimmed.removePrefix("> "), primaryColor, codeBg, onSurface
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontStyle = FontStyle.Italic,
                                            color = onSurface
                                        )
                                    }
                                }
                                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "•",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = primaryColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = AiMathFormatter.formatInlineMarkdownAndMath(
                                                trimmed.drop(2), primaryColor, codeBg, onSurface
                                            ),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                numbered != null -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = numbered.first,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = primaryColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = AiMathFormatter.formatInlineMarkdownAndMath(
                                                numbered.second, primaryColor, codeBg, onSurface
                                            ),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                else -> {
                                    Text(
                                        text = AiMathFormatter.formatInlineMarkdownAndMath(
                                            line, primaryColor, codeBg, onSurface
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (selectable) {
        SelectionContainer(modifier = modifier) {
            body()
        }
    } else {
        androidx.compose.foundation.layout.Box(modifier = modifier) {
            body()
        }
    }
}

@Composable
private fun AiCodeBlockCard(
    language: String,
    code: String,
    onCopyCode: () -> Unit
) {
    val novaColors = LocalNovaColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = novaColors.sidebarSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(novaColors.panelInner)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = language.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                TextButton(
                    onClick = onCopyCode,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("ai_copy_code_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ai_copy_code),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Text(
                text = code,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            )
        }
    }
}

@Composable
internal fun AiExecutedCodeCard(
    blocks: List<AiExecutedCodeBlock>,
    onCopyCode: (String) -> Unit
) {
    val novaColors = LocalNovaColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = novaColors.panelInner,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, novaColors.mintAccent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = novaColors.mintAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${stringResource(R.string.ai_code_executed_title)} • ${block.language}",
                                style = MaterialTheme.typography.labelMedium,
                                color = novaColors.mintAccent
                            )
                        }
                        if (block.code.isNotBlank()) {
                            TextButton(
                                onClick = { onCopyCode(block.code) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(stringResource(R.string.ai_copy_code), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (block.code.isNotBlank()) {
                        Text(
                            text = block.code,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        )
                    }
                    if (block.output.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = stringResource(R.string.ai_code_output_prefix, block.output),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = novaColors.mintAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiSourcesAndSuggestionsCard(
    citations: List<AiGroundingCitation>,
    searchSuggestionsHtml: String,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val novaColors = LocalNovaColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (citations.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = novaColors.panelInner,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .testTag("ai_citations_card")
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_sources_title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        citations.take(8).forEachIndexed { idx, citation ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                    .clickable {
                                        runCatching {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(citation.uri)).apply {
                                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }.onFailure {
                                            onShowMessage(context.getString(R.string.ai_open_link_no_browser, citation.title))
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${citation.title}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (searchSuggestionsHtml.isNotBlank()) {
            val suggestionChips = remember(searchSuggestionsHtml) {
                extractSearchSuggestionChips(searchSuggestionsHtml)
            }
            val fallbackPlainText = remember(searchSuggestionsHtml, suggestionChips) {
                if (suggestionChips.isEmpty()) {
                    HtmlCompat.fromHtml(searchSuggestionsHtml, HtmlCompat.FROM_HTML_MODE_COMPACT)
                        .toString()
                        .replace(Regex("""\s+"""), " ")
                        .trim()
                } else {
                    ""
                }
            }
            if (suggestionChips.isNotEmpty() || fallbackPlainText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = novaColors.panelInner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .testTag("ai_search_suggestions_card")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.ai_related_topics),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (suggestionChips.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                suggestionChips.take(6).forEach { (label, url) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                runCatching {
                                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                    context.startActivity(intent)
                                                }.onFailure {
                                                    onShowMessage(context.getString(R.string.ai_open_link_no_browser, label))
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = fallbackPlainText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

private val HTML_ANCHOR_REGEX = Regex(
    """<a\b[^>]*\bhref\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""",
    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
)

internal fun extractSearchSuggestionChips(html: String): List<Pair<String, String>> {
    if (html.isBlank()) return emptyList()
    return HTML_ANCHOR_REGEX.findAll(html)
        .mapNotNull { match ->
            val rawUrl = HtmlCompat.fromHtml(match.groupValues[1], HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString()
                .trim()
            val rawLabel = HtmlCompat.fromHtml(match.groupValues[2], HtmlCompat.FROM_HTML_MODE_COMPACT)
                .toString()
                .replace(Regex("""\s+"""), " ")
                .trim()
            if (rawUrl.startsWith("http://", ignoreCase = true) ||
                rawUrl.startsWith("https://", ignoreCase = true)
            ) {
                val label = rawLabel.ifBlank { rawUrl }
                label to rawUrl
            } else {
                null
            }
        }
        .distinctBy { it.second }
        .toList()
}

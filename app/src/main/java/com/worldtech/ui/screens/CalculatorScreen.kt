package com.worldtech.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worldtech.R
import com.worldtech.data.model.ToolCatalog
import com.worldtech.data.model.ToolDescriptor
import com.worldtech.ui.state.CalculatorUiState
import com.worldtech.ui.theme.DmMonoFontFamily
import com.worldtech.ui.theme.LocalWorldtechColors

private enum class KeyStyle {
    NUMBER,
    UTILITY,
    OPERATOR,
    EQUALS,
    SCIENCE
}

private data class CalcKey(
    val label: String,
    val style: KeyStyle,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
fun CalculatorScreen(
    state: CalculatorUiState,
    angleUnit: String,
    isOfflineMode: Boolean,
    isOnline: Boolean,
    onToggleAngleUnit: () -> Unit,
    onToggleScientific: (Boolean) -> Unit,
    onToken: (String) -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    onToggleSign: () -> Unit,
    onEquals: () -> Unit,
    onCopyResult: (String) -> Unit,
    onAskAi: () -> Unit,
    onOpenTool: (ToolDescriptor) -> Unit,
    modifier: Modifier = Modifier
) {
    val popularTools = remember {
        ToolCatalog.popularToolIds.mapNotNull { ToolCatalog.byId(it) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        val isWide = maxWidth >= 840.dp
        val isCompactHeight = maxHeight < 520.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                CalculatorCard(
                    state = state,
                    angleUnit = angleUnit,
                    isCompactHeight = isCompactHeight,
                    onToggleAngleUnit = onToggleAngleUnit,
                    onToggleScientific = onToggleScientific,
                    onToken = onToken,
                    onClear = onClear,
                    onDelete = onDelete,
                    onToggleSign = onToggleSign,
                    onEquals = onEquals,
                    onCopyResult = onCopyResult,
                    onAskAi = onAskAi,
                    modifier = Modifier.weight(1.5f)
                )
                PopularToolsPanel(
                    tools = popularTools,
                    isOfflineMode = isOfflineMode,
                    isOnline = isOnline,
                    onOpenTool = onOpenTool,
                    modifier = Modifier.weight(0.75f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CalculatorCard(
                    state = state,
                    angleUnit = angleUnit,
                    isCompactHeight = isCompactHeight,
                    onToggleAngleUnit = onToggleAngleUnit,
                    onToggleScientific = onToggleScientific,
                    onToken = onToken,
                    onClear = onClear,
                    onDelete = onDelete,
                    onToggleSign = onToggleSign,
                    onEquals = onEquals,
                    onCopyResult = onCopyResult,
                    onAskAi = onAskAi,
                    modifier = Modifier.fillMaxWidth()
                )
                PopularToolsPanel(
                    tools = popularTools,
                    isOfflineMode = isOfflineMode,
                    isOnline = isOnline,
                    onOpenTool = onOpenTool,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun CalculatorCard(
    state: CalculatorUiState,
    angleUnit: String,
    isCompactHeight: Boolean,
    onToggleAngleUnit: () -> Unit,
    onToggleScientific: (Boolean) -> Unit,
    onToken: (String) -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    onToggleSign: () -> Unit,
    onEquals: () -> Unit,
    onCopyResult: (String) -> Unit,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline,
            shape = RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar inside card
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = worldtechColors.accentTintBg,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier.border(
                            1.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            RoundedCornerShape(7.dp)
                        )
                    ) {
                        Text(
                            text = stringResource(
                                if (state.isScientific) R.string.calc_label_scientific else R.string.calc_label_standard
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        color = worldtechColors.mintTintBg,
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .clickable(onClick = onToggleAngleUnit)
                            .border(
                                1.dp,
                                worldtechColors.mintAccent.copy(alpha = 0.3f),
                                RoundedCornerShape(7.dp)
                            )
                            .testTag("angle_unit_pill")
                    ) {
                        Text(
                            text = angleUnit,
                            style = MaterialTheme.typography.labelSmall,
                            color = worldtechColors.mintAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Basic / Scientific mode switcher
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(worldtechColors.panelInner)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ModeChip(
                        label = stringResource(R.string.calc_mode_basic),
                        selected = !state.isScientific,
                        tag = "tab_basic",
                        onClick = { onToggleScientific(false) }
                    )
                    ModeChip(
                        label = stringResource(R.string.calc_mode_scientific),
                        selected = state.isScientific,
                        tag = "tab_scientific",
                        onClick = { onToggleScientific(true) }
                    )
                }
            }

            // Display panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(worldtechColors.panelInner)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onCopyResult(state.previewResult) },
                            modifier = Modifier.testTag("copy_calc_result")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.tool_copy_result),
                                tint = worldtechColors.mutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (state.expression.isNotBlank()) {
                            Surface(
                                color = worldtechColors.accentTintBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAskAi)
                                    .testTag("calc_ask_ai_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.calc_ask_ai),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = state.expression.ifBlank { "0" },
                        fontFamily = DmMonoFontFamily,
                        fontSize = 15.sp,
                        color = worldtechColors.mutedText,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .testTag("calc_expression")
                    )
                }

                Text(
                    text = state.previewResult,
                    fontFamily = DmMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    color = if (state.hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("calc_result")
                )
            }

            // Scientific keypad row
            AnimatedVisibility(visible = state.isScientific) {
                val scienceRows = remember(onToken) {
                    listOf(
                        listOf(
                            CalcKey("sin", KeyStyle.SCIENCE, "key_sin") { onToken("sin(") },
                            CalcKey("cos", KeyStyle.SCIENCE, "key_cos") { onToken("cos(") },
                            CalcKey("tan", KeyStyle.SCIENCE, "key_tan") { onToken("tan(") },
                            CalcKey("log", KeyStyle.SCIENCE, "key_log") { onToken("log(") },
                            CalcKey("ln", KeyStyle.SCIENCE, "key_ln") { onToken("ln(") }
                        ),
                        listOf(
                            CalcKey("abs", KeyStyle.SCIENCE, "key_abs") { onToken("abs(") },
                            CalcKey("x!", KeyStyle.SCIENCE, "key_fact") { onToken("!") },
                            CalcKey("e", KeyStyle.SCIENCE, "key_e") { onToken("e") },
                            CalcKey("Ans", KeyStyle.SCIENCE, "key_ans") { onToken("Ans") },
                            CalcKey("√", KeyStyle.SCIENCE, "key_sci_sqrt") { onToken("√(") }
                        )
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    scienceRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                KeyButton(
                                    key = key,
                                    height = 44.dp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Standard 5x5 keypad
            val basicRows = remember(onClear, onDelete, onToken, onToggleSign, onEquals) {
                listOf(
                    listOf(
                        CalcKey("AC", KeyStyle.UTILITY, "key_ac", onClear),
                        CalcKey("⌫", KeyStyle.UTILITY, "key_del", onDelete),
                        CalcKey("(", KeyStyle.UTILITY, "key_lparen") { onToken("(") },
                        CalcKey(")", KeyStyle.UTILITY, "key_rparen") { onToken(")") },
                        CalcKey("÷", KeyStyle.OPERATOR, "key_div") { onToken("÷") }
                    ),
                    listOf(
                        CalcKey("7", KeyStyle.NUMBER, "key_7") { onToken("7") },
                        CalcKey("8", KeyStyle.NUMBER, "key_8") { onToken("8") },
                        CalcKey("9", KeyStyle.NUMBER, "key_9") { onToken("9") },
                        CalcKey("×", KeyStyle.OPERATOR, "key_mul") { onToken("×") },
                        CalcKey("%", KeyStyle.OPERATOR, "key_mod") { onToken("%") }
                    ),
                    listOf(
                        CalcKey("4", KeyStyle.NUMBER, "key_4") { onToken("4") },
                        CalcKey("5", KeyStyle.NUMBER, "key_5") { onToken("5") },
                        CalcKey("6", KeyStyle.NUMBER, "key_6") { onToken("6") },
                        CalcKey("−", KeyStyle.OPERATOR, "key_sub") { onToken("−") },
                        CalcKey("xʸ", KeyStyle.OPERATOR, "key_pow") { onToken("^") }
                    ),
                    listOf(
                        CalcKey("1", KeyStyle.NUMBER, "key_1") { onToken("1") },
                        CalcKey("2", KeyStyle.NUMBER, "key_2") { onToken("2") },
                        CalcKey("3", KeyStyle.NUMBER, "key_3") { onToken("3") },
                        CalcKey("+", KeyStyle.OPERATOR, "key_add") { onToken("+") },
                        CalcKey("√", KeyStyle.OPERATOR, "key_sqrt") { onToken("√(") }
                    ),
                    listOf(
                        CalcKey("±", KeyStyle.UTILITY, "key_sign", onToggleSign),
                        CalcKey("0", KeyStyle.NUMBER, "key_0") { onToken("0") },
                        CalcKey(".", KeyStyle.NUMBER, "key_dot") { onToken(".") },
                        CalcKey("π", KeyStyle.OPERATOR, "key_pi") { onToken("π") },
                        CalcKey("=", KeyStyle.EQUALS, "key_equals", onEquals)
                    )
                )
            }

            val basicKeyHeight = if (isCompactHeight) 44.dp else 54.dp
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                basicRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            KeyButton(
                                key = key,
                                height = basicKeyHeight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(
                    if (angleUnit == "RAD") R.string.calc_hint_rad else R.string.calc_hint_deg
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = worldtechColors.mutedText
            )
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 12.sp,
            color = if (selected) MaterialTheme.colorScheme.onSurface else worldtechColors.mutedText
        )
    }
}

@Composable
private fun KeyButton(
    key: CalcKey,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    val shape = RoundedCornerShape(12.dp)

    val containerModifier = when (key.style) {
        KeyStyle.EQUALS -> Modifier.background(
            Brush.linearGradient(
                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
            )
        )
        KeyStyle.OPERATOR -> Modifier.background(worldtechColors.operatorBg)
        KeyStyle.SCIENCE -> Modifier.background(worldtechColors.mintTintBg)
        KeyStyle.UTILITY -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
        KeyStyle.NUMBER -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
    }

    val textColor = when (key.style) {
        KeyStyle.EQUALS -> MaterialTheme.colorScheme.onPrimary
        KeyStyle.OPERATOR -> MaterialTheme.colorScheme.primary
        KeyStyle.SCIENCE -> worldtechColors.mintAccent
        KeyStyle.UTILITY -> worldtechColors.mutedText
        KeyStyle.NUMBER -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .height(height)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .then(containerModifier)
            .clickable(onClick = key.onClick)
            .testTag(key.tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = key.label,
            fontFamily = if (key.style == KeyStyle.SCIENCE) DmMonoFontFamily else MaterialTheme.typography.titleMedium.fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = when (key.style) {
                KeyStyle.EQUALS -> 22.sp
                KeyStyle.SCIENCE -> 13.sp
                else -> 16.sp
            },
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun PopularToolsPanel(
    tools: List<ToolDescriptor>,
    isOfflineMode: Boolean,
    isOnline: Boolean,
    onOpenTool: (ToolDescriptor) -> Unit,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outline,
            RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = worldtechColors.accentTintBg,
                shape = RoundedCornerShape(7.dp)
            ) {
                Text(
                    text = stringResource(R.string.quick_access),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            Text(
                text = stringResource(R.string.popular_tools),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tools.forEach { tool ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(worldtechColors.panelInner)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable { onOpenTool(tool) }
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("popular_tool_${tool.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(worldtechColors.accentTintBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tool.badge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                        Text(
                            text = stringResource(tool.nameRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            val showOfflineStatus = isOfflineMode || !isOnline
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showOfflineStatus) worldtechColors.accentTintBg else worldtechColors.mintTintBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (showOfflineStatus) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else worldtechColors.mintAccent.copy(alpha = 0.25f),
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (showOfflineStatus) R.string.offline_mode_badge else R.string.cloud_sync_active
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showOfflineStatus) MaterialTheme.colorScheme.primary else worldtechColors.mintAccent
                    )
                    Text(
                        text = stringResource(
                            if (showOfflineStatus) R.string.offline_sync_desc else R.string.cloud_sync_desc
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = worldtechColors.mutedText
                    )
                }
            }
        }
    }
}

package com.worldtech.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worldtech.R
import com.worldtech.data.model.ToolCatalog
import com.worldtech.data.model.ToolDescriptor
import com.worldtech.data.model.ToolSection
import com.worldtech.ui.theme.LocalWorldtechColors

@Composable
fun ToolsGridScreen(
    selectedSection: ToolSection?,
    searchQuery: String,
    onSelectSection: (ToolSection?) -> Unit,
    onOpenTool: (ToolDescriptor) -> Unit,
    onOpenTranslator: () -> Unit,
    onOpenFinanceTrends: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    val trimmedQuery = searchQuery.trim().lowercase()

    val localizedEntries = ToolCatalog.allTools.map { tool ->
        val locName = stringResource(tool.nameRes)
        val locDesc = stringResource(tool.descriptionRes)
        val locSection = stringResource(tool.section.labelRes)
        Triple(tool, locName, locDesc to locSection)
    }

    val filteredTools = if (trimmedQuery.isNotEmpty()) {
        localizedEntries.filter { (tool, locName, descAndSection) ->
            val (locDesc, locSection) = descAndSection
            (locName + " " + locDesc + " " + locSection + " " + tool.name + " " + tool.description)
                .lowercase()
                .contains(trimmedQuery)
        }.map { it.first }
    } else if (selectedSection == null) {
        ToolCatalog.allTools
    } else {
        ToolCatalog.allTools.filter { it.section == selectedSection }
    }

    val heading = when {
        trimmedQuery.isNotEmpty() -> "${filteredTools.size}"
        selectedSection == ToolSection.CONVERTERS -> stringResource(R.string.tools_converters)
        selectedSection == ToolSection.FINANCE -> stringResource(R.string.tools_finance)
        selectedSection == ToolSection.MORE_TOOLS -> stringResource(R.string.tools_more)
        else -> stringResource(R.string.nav_tools)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 960.dp -> 3
            maxWidth >= 560.dp -> 2
            else -> 1
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(columns) }) {
                Column(
                    modifier = Modifier.padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedSection == null,
                            onClick = { onSelectSection(null) },
                            label = { Text(stringResource(R.string.tools_all)) }
                        )
                        FilterChip(
                            selected = selectedSection == ToolSection.CONVERTERS,
                            onClick = { onSelectSection(ToolSection.CONVERTERS) },
                            label = { Text(stringResource(R.string.tools_converters)) }
                        )
                        FilterChip(
                            selected = selectedSection == ToolSection.FINANCE,
                            onClick = { onSelectSection(ToolSection.FINANCE) },
                            label = { Text(stringResource(R.string.tools_finance)) }
                        )
                        FilterChip(
                            selected = selectedSection == ToolSection.MORE_TOOLS,
                            onClick = { onSelectSection(ToolSection.MORE_TOOLS) },
                            label = { Text(stringResource(R.string.tools_more)) }
                        )
                    }

                    if (trimmedQuery.isEmpty() && selectedSection == null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = worldtechColors.accentTintBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenTranslator)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .testTag("tools_open_translator_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "⇄",
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.translator_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.translator_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 12.sp,
                                        color = worldtechColors.mutedText
                                    )
                                }
                            }
                        }
                    }

                    if (trimmedQuery.isEmpty() && (selectedSection == null || selectedSection == ToolSection.FINANCE)) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = worldtechColors.accentTintBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenFinanceTrends)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                .testTag("tools_open_finance_trends")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.trends_open_card_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.trends_open_card_desc),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 12.sp,
                                        color = worldtechColors.mutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (filteredTools.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.tools_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.tools_empty_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = worldtechColors.mutedText
                            )
                        }
                    }
                }
            } else {
                items(filteredTools, key = { it.id }) { tool ->
                    ToolCard(
                        tool = tool,
                        onOpen = { onOpenTool(tool) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolCard(
    tool: ToolDescriptor,
    onOpen: () -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .testTag("tool_card_${tool.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(worldtechColors.accentTintBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tool.badge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                Text(
                    text = stringResource(tool.section.labelRes).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = worldtechColors.mutedText
                )
            }

            Text(
                text = stringResource(tool.nameRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = stringResource(tool.descriptionRes),
                style = MaterialTheme.typography.bodyMedium,
                color = worldtechColors.mutedText,
                minLines = 2
            )

            Spacer(modifier = Modifier.height(2.dp))

            Button(
                onClick = onOpen,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_tool_${tool.id}")
            ) {
                Text(
                    text = stringResource(R.string.tools_open),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

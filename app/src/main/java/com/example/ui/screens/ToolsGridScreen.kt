package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ToolCatalog
import com.example.data.model.ToolDescriptor
import com.example.data.model.ToolSection
import com.example.ui.theme.LocalNovaColors

@Composable
fun ToolsGridScreen(
    section: ToolSection,
    searchQuery: String,
    onOpenTool: (ToolDescriptor) -> Unit,
    modifier: Modifier = Modifier
) {
    val novaColors = LocalNovaColors.current
    val trimmedQuery = searchQuery.trim().lowercase()

    val filteredTools = if (trimmedQuery.isNotEmpty()) {
        ToolCatalog.allTools.filter { tool ->
            (tool.name + " " + tool.description + " " + tool.section.label)
                .lowercase()
                .contains(trimmedQuery)
        }
    } else {
        ToolCatalog.allTools.filter { it.section == section }
    }

    val eyebrow = when {
        trimmedQuery.isNotEmpty() -> "SEARCH RESULTS"
        section == ToolSection.CONVERTERS -> "UNIT CONVERSION"
        section == ToolSection.FINANCE -> "MONEY & PLANNING"
        else -> "MORE UTILITIES"
    }

    val heading = when {
        trimmedQuery.isNotEmpty() -> "Matching tools (${filteredTools.size})"
        section == ToolSection.CONVERTERS -> "Converters"
        section == ToolSection.FINANCE -> "Financial calculators"
        else -> "More tools"
    }

    val subtitle = when {
        trimmedQuery.isNotEmpty() -> "Showing all matching tools across Nova Calc."
        section == ToolSection.CONVERTERS -> "Convert common measurements with clearly defined unit systems."
        section == ToolSection.FINANCE -> "Estimates for budgeting. Confirm tax and lending terms with the relevant provider."
        else -> "Dates, percentages, computing, and everyday utilities."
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = novaColors.accentTintBg,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = novaColors.mutedText
                    )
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
                                text = "No matching tools",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try searching for length, loan, tax, temperature, or BMI.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = novaColors.mutedText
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
    val novaColors = LocalNovaColors.current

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
                        .background(novaColors.accentTintBg),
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
                    text = tool.section.label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = novaColors.mutedText
                )
            }

            Text(
                text = tool.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = tool.description,
                style = MaterialTheme.typography.bodyMedium,
                color = novaColors.mutedText,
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
                    text = "Open tool",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

package com.worldtech.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worldtech.R
import com.worldtech.data.ai.AiModelChoice
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.AiResponseLength
import com.worldtech.data.ai.AiResponseStyle
import com.worldtech.data.local.AiConversationEntity
import com.worldtech.ui.theme.LocalWorldtechColors
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun AiConversationsDialog(
    conversations: List<AiConversationEntity>,
    activeConversationId: String,
    onSelectConversation: (String) -> Unit,
    onCreateNewConversation: () -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onToggleArchive: (String, Boolean) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val worldtechColors = LocalWorldtechColors.current
    var search by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var renamingTarget by remember { mutableStateOf<AiConversationEntity?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    renamingTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            title = { Text(stringResource(R.string.ai_rename_chat_title)) },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(80) },
                    label = { Text(stringResource(R.string.ai_conversation_title_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = renameDraft.trim()
                        if (cleaned.isNotEmpty()) {
                            onRenameConversation(target.id, cleaned)
                        }
                        renamingTarget = null
                    }
                ) {
                    Text(stringResource(R.string.ai_save_btn))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) {
                    Text(stringResource(R.string.history_cancel))
                }
            }
        )
    }

    val filtered = remember(conversations, search, showArchived) {
        val q = search.trim()
        conversations.filter { conv ->
            conv.archived == showArchived &&
                (q.isEmpty() || conv.title.contains(q, ignoreCase = true))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .testTag("ai_conversations_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ai_conversations_btn),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = {
                                onCreateNewConversation()
                                onDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("ai_dialog_new_chat")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ai_clear_chat))
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_button))
                        }
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(stringResource(R.string.ai_search_chats_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showArchived,
                        onClick = { showArchived = false },
                        label = { Text(stringResource(R.string.ai_chats_active_tab, conversations.count { !it.archived })) }
                    )
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = true },
                        label = { Text(stringResource(R.string.ai_chats_archived_tab, conversations.count { it.archived })) }
                    )
                }

                if (filtered.isEmpty()) {
                    Surface(
                        color = worldtechColors.panelInner,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(if (showArchived) R.string.ai_no_archived_chats else R.string.ai_no_active_chats),
                            style = MaterialTheme.typography.bodyMedium,
                            color = worldtechColors.mutedText,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(filtered, key = { it.id }) { conv ->
                            val isActive = conv.id == activeConversationId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isActive) worldtechColors.accentTintBg else worldtechColors.panelInner,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        1.dp,
                                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onSelectConversation(conv.id)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = if (isActive) MaterialTheme.colorScheme.primary else worldtechColors.mutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val convMode = AiReasoningMode.fromWireName(conv.modeName)
                                        val activeLocale = LocalConfiguration.current.locales.let {
                                            if (it.isEmpty) Locale.getDefault() else it[0]
                                        }
                                        Text(
                                            text = "${stringResource(convMode.badgeTitleRes)} • ${
                                                DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, activeLocale)
                                                    .format(Date(conv.updatedAtMillis))
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = worldtechColors.mutedText
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            renameDraft = conv.title
                                            renamingTarget = conv
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.ai_rename_cd), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onToggleArchive(conv.id, !conv.archived) }
                                    ) {
                                        Icon(
                                            imageVector = if (conv.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            contentDescription = stringResource(if (conv.archived) R.string.ai_unarchive_cd else R.string.ai_archive_cd),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteConversation(conv.id) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.ai_delete_chat_cd),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiPersonalizationDialog(
    config: AiPersonalizationConfig,
    onSave: (AiPersonalizationConfig) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val worldtechColors = LocalWorldtechColors.current

    var modelChoice by remember(config) { mutableStateOf(config.modelChoice) }
    var defaultMode by remember(config) { mutableStateOf(config.defaultMode) }
    var responseLength by remember(config) { mutableStateOf(config.responseLength) }
    var responseStyle by remember(config) { mutableStateOf(config.responseStyle) }
    var memoryEnabled by remember(config) { mutableStateOf(config.memoryEnabled) }
    var autoVerifyMath by remember(config) { mutableStateOf(config.autoVerifyMath) }
    var ttsAutoSpeak by remember(config) { mutableStateOf(config.ttsAutoSpeak) }
    var memoryNotes by remember(config) { mutableStateOf(config.memoryNotes) }
    var newMemoryDraft by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp)
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                .testTag("ai_personalization_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = stringResource(R.string.ai_personalization_btn),
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_button))
                    }
                }

                // Model / Provider Routing
                Text(stringResource(R.string.ai_model_routing_label), style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AiModelChoice.selectableChoices().forEach { choice ->
                        val selected = modelChoice == choice
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) worldtechColors.accentTintBg else worldtechColors.panelInner,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    1.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    modelChoice = choice
                                }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = stringResource(choice.displayNameRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(choice.subtitleRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = worldtechColors.mutedText
                                )
                            }
                        }
                    }
                    if (!com.worldtech.data.ai.OpenAiService.isConfigured()) {
                        Text(
                            text = stringResource(R.string.settings_openai_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = worldtechColors.mutedText
                        )
                    }
                }

                // Default Assistant Mode
                Text(stringResource(R.string.settings_ai_default_mode), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiReasoningMode.entries.forEach { m ->
                        FilterChip(
                            selected = defaultMode == m,
                            onClick = { defaultMode = m },
                            label = { Text(stringResource(m.badgeTitleRes)) }
                        )
                    }
                }

                // Response Length
                Text(stringResource(R.string.ai_prefs_length), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiResponseLength.entries.forEach { len ->
                        FilterChip(
                            selected = responseLength == len,
                            onClick = { responseLength = len },
                            label = { Text(stringResource(len.labelRes)) }
                        )
                    }
                }

                // Response Style
                Text(stringResource(R.string.ai_prefs_style), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiResponseStyle.entries.forEach { style ->
                        FilterChip(
                            selected = responseStyle == style,
                            onClick = { responseStyle = style },
                            label = { Text(stringResource(style.labelRes)) }
                        )
                    }
                }

                // Toggles
                SettingSwitchRow(
                    title = stringResource(R.string.ai_prefs_memory_toggle),
                    subtitle = stringResource(R.string.ai_memory_toggle_subtitle),
                    checked = memoryEnabled,
                    onCheckedChange = { memoryEnabled = it }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.ai_prefs_verify_math),
                    subtitle = stringResource(R.string.ai_verify_math_subtitle),
                    checked = autoVerifyMath,
                    onCheckedChange = { autoVerifyMath = it }
                )
                SettingSwitchRow(
                    title = stringResource(R.string.ai_prefs_tts_auto),
                    subtitle = stringResource(R.string.ai_tts_auto_subtitle),
                    checked = ttsAutoSpeak,
                    onCheckedChange = { ttsAutoSpeak = it }
                )

                // Memory Notes Editor
                Text(stringResource(R.string.ai_memory_notes_count, memoryNotes.size), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newMemoryDraft,
                        onValueChange = { newMemoryDraft = it.take(200) },
                        placeholder = { Text(stringResource(R.string.ai_memory_example_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val clean = newMemoryDraft.trim()
                            if (clean.isNotEmpty() && memoryNotes.size < 30) {
                                memoryNotes = (memoryNotes + clean).distinct()
                                newMemoryDraft = ""
                            }
                        },
                        enabled = newMemoryDraft.isNotBlank() && memoryNotes.size < 30,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.ai_add_btn))
                    }
                }

                if (memoryNotes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        memoryNotes.forEach { note ->
                            InputChip(
                                selected = true,
                                onClick = { memoryNotes = memoryNotes.filterNot { it == note } },
                                label = { Text(note, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                trailingIcon = {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.ai_remove_memory_cd), modifier = Modifier.size(14.dp))
                                }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { memoryNotes = emptyList() },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.ai_clear_memory_btn))
                    }
                }

                Button(
                    onClick = {
                        onSave(
                            AiPersonalizationConfig(
                                modelChoice = modelChoice,
                                defaultMode = defaultMode,
                                responseLength = responseLength,
                                responseStyle = responseStyle,
                                memoryEnabled = memoryEnabled,
                                autoVerifyMath = autoVerifyMath,
                                ttsAutoSpeak = ttsAutoSpeak,
                                memoryNotes = memoryNotes
                            )
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_save_personalization_button")
                ) {
                    Text(stringResource(R.string.settings_save))
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = worldtechColors.mutedText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

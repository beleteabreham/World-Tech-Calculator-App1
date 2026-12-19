package com.worldtech.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worldtech.R
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.ui.state.AiChatMessage
import com.worldtech.ui.theme.LocalWorldtechColors
import com.worldtech.util.OfflineTrialStatus

@Composable
internal fun AiTrialBanner(
    trialStatus: OfflineTrialStatus,
    isOnline: Boolean,
    onRequireEmailLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    val bgColor = when {
        trialStatus.isSignedIn -> worldtechColors.mintTintBg
        else -> worldtechColors.accentTintBg
    }
    val borderColor = when {
        trialStatus.isSignedIn -> worldtechColors.mintAccent.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    }
    val tintColor = when {
        trialStatus.isSignedIn -> worldtechColors.mintAccent
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .testTag("ai_trial_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        trialStatus.isSignedIn -> Icons.Rounded.VerifiedUser
                        !isOnline -> Icons.Rounded.OfflineBolt
                        else -> Icons.Rounded.PersonOutline
                    },
                    contentDescription = null,
                    tint = tintColor,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (trialStatus.isSignedIn) {
                            stringResource(R.string.ai_trial_signed_in_badge)
                        } else {
                            stringResource(R.string.ai_guest_mode_badge)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = tintColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = if (trialStatus.isSignedIn) {
                        trialStatus.userEmail.ifBlank {
                            if (isOnline) stringResource(R.string.online_status_label)
                            else stringResource(R.string.offline_status_label)
                        }
                    } else {
                        if (isOnline) stringResource(R.string.online_status_label)
                        else stringResource(R.string.offline_status_label)
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 11.sp,
                        color = worldtechColors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!trialStatus.isSignedIn) {
                OutlinedButton(
                    onClick = onRequireEmailLogin,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_banner_login_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.ai_trial_login_short),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
internal fun AiTrialGateCard(
    onRequireEmailLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(22.dp)
                )
                .testTag("ai_trial_gate_card")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.ai_trial_expired_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    text = stringResource(R.string.ai_trial_expired_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = worldtechColors.mutedText
                )

                Button(
                    onClick = onRequireEmailLogin,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("ai_trial_login_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Login,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ai_trial_expired_cta),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Text(
                    text = stringResource(R.string.ai_trial_expired_footer),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = worldtechColors.mutedText
                )
            }
        }
    }
}

private fun reasoningModeIcon(mode: AiReasoningMode): ImageVector = when (mode) {
    AiReasoningMode.AUTO_MODE -> Icons.Rounded.AutoAwesome
    AiReasoningMode.QUICK_ANSWER -> Icons.Rounded.Bolt
    AiReasoningMode.DEEP_THINKING -> Icons.Rounded.Psychology
    AiReasoningMode.DEEP_RESEARCH -> Icons.Rounded.Public
    AiReasoningMode.EXPERT_MODE -> Icons.Rounded.Code
}

private fun reasoningModeLabelRes(mode: AiReasoningMode): Int = mode.badgeTitleRes

@Composable
internal fun AiModeSelectorPill(
    selectedMode: AiReasoningMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val worldtechColors = LocalWorldtechColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = worldtechColors.accentTintBg,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                RoundedCornerShape(12.dp)
            )
            .testTag("ai_mode_selector_button")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = reasoningModeIcon(selectedMode),
                contentDescription = stringResource(R.string.ai_mode_selector_label),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = stringResource(reasoningModeLabelRes(selectedMode)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AiModePickerSheet(
    selectedMode: AiReasoningMode,
    onSelectMode: (AiReasoningMode) -> Unit,
    onDismiss: () -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("ai_mode_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.ai_mode_selector_label),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            AiReasoningMode.entries.forEach { mode ->
                val isSelected = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) worldtechColors.accentTintBg else worldtechColors.panelInner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            onSelectMode(mode)
                            onDismiss()
                        }
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("ai_mode_option_${mode.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = reasoningModeIcon(mode),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(reasoningModeLabelRes(mode)),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(mode.descriptionRes),
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.sp,
                                color = worldtechColors.mutedText
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AiEmptyState(
    isOnline: Boolean,
    reasoningMode: AiReasoningMode,
    modelBadgeText: String,
    onPickPrompt: (String) -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    val samplePrompts = when (reasoningMode) {
        AiReasoningMode.AUTO_MODE -> listOf(
            stringResource(R.string.ai_prompt_1),
            stringResource(R.string.ai_prompt_research_1),
            stringResource(R.string.ai_prompt_code_1)
        )
        AiReasoningMode.QUICK_ANSWER -> listOf(
            stringResource(R.string.ai_prompt_1),
            stringResource(R.string.ai_prompt_3),
            stringResource(R.string.ai_prompt_tutor_1)
        )
        AiReasoningMode.DEEP_THINKING -> listOf(
            stringResource(R.string.ai_prompt_deep_1),
            stringResource(R.string.ai_prompt_deep_2),
            stringResource(R.string.ai_prompt_finance_1)
        )
        AiReasoningMode.DEEP_RESEARCH -> listOf(
            stringResource(R.string.ai_prompt_research_1),
            stringResource(R.string.ai_prompt_research_2),
            stringResource(R.string.ai_prompt_research_3)
        )
        AiReasoningMode.EXPERT_MODE -> listOf(
            stringResource(R.string.ai_prompt_code_1),
            stringResource(R.string.ai_prompt_expert_2),
            stringResource(R.string.ai_prompt_expert_3)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!isOnline) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = worldtechColors.accentTintBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.ai_offline_active_notice),
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(worldtechColors.accentTintBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.ai_empty_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${stringResource(reasoningMode.badgeTitleRes)} • $modelBadgeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = stringResource(reasoningMode.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = worldtechColors.mutedText
                )
            }
        }

        samplePrompts.forEachIndexed { idx, prompt ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = worldtechColors.panelInner,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onPickPrompt(prompt) }
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                    .testTag("ai_sample_prompt_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AiMessageBubble(
    message: AiChatMessage,
    isLastModelMessage: Boolean,
    isSpeakingThisMessage: Boolean,
    onCopy: () -> Unit,
    onCopyCode: (String) -> Unit,
    onSave: () -> Unit,
    onExplainDeeper: () -> Unit,
    onVerifyAnswer: () -> Unit,
    onRegenerate: () -> Unit,
    onEditUserMessage: () -> Unit,
    onToggleSpeak: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val worldtechColors = LocalWorldtechColors.current
    val isUser = message.role == "user"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isUser) worldtechColors.accentTintBg else MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .widthIn(max = 580.dp)
                .then(if (!isUser) Modifier.fillMaxWidth() else Modifier)
                .border(
                    width = 1.dp,
                    color = if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!isUser && message.engineLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = worldtechColors.accentTintBg
                    ) {
                        Text(
                            text = message.engineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                if (message.attachmentNames.isNotEmpty()) {
                    Text(
                        text = message.attachmentNames.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (isUser) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onEditUserMessage) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ai_action_edit), fontSize = 12.sp)
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.tool_copy_result),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    AiMarkdownContent(
                        text = message.text,
                        onCopyCode = onCopyCode
                    )

                    if (message.executedCodeBlocks.isNotEmpty()) {
                        AiExecutedCodeCard(
                            blocks = message.executedCodeBlocks,
                            onCopyCode = onCopyCode
                        )
                    }

                    if (message.verificationNote.isNotBlank()) {
                        val isWarn = message.verificationNote.contains("warning", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isWarn) MaterialTheme.colorScheme.error.copy(alpha = 0.14f) else worldtechColors.mintTintBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message.verificationNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isWarn) MaterialTheme.colorScheme.error else worldtechColors.mintAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (message.citations.isNotEmpty() || message.searchSuggestionsHtml.isNotBlank()) {
                        AiSourcesAndSuggestionsCard(
                            citations = message.citations,
                            searchSuggestionsHtml = message.searchSuggestionsHtml,
                            onShowMessage = onShowMessage
                        )
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = onToggleSpeak) {
                            Icon(
                                imageVector = if (isSpeakingThisMessage) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(
                                    if (isSpeakingThisMessage) R.string.ai_action_stop_audio else R.string.ai_action_speak
                                ),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isLastModelMessage) {
                            TextButton(
                                onClick = onRegenerate,
                                modifier = Modifier.testTag("ai_bubble_regenerate")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.ai_action_regenerate), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        TextButton(
                            onClick = onExplainDeeper,
                            modifier = Modifier.testTag("ai_bubble_explain")
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ai_action_explain), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onVerifyAnswer,
                            modifier = Modifier.testTag("ai_bubble_verify")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.ai_action_verify), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TextButton(
                            onClick = onSave,
                            enabled = !message.savedToHistory
                        ) {
                            Icon(
                                imageVector = if (message.savedToHistory) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(if (message.savedToHistory) R.string.ai_saved else R.string.ai_save_history),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = stringResource(R.string.tool_copy_result),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

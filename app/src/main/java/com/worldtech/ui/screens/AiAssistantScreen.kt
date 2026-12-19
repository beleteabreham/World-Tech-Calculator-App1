package com.worldtech.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldtech.R
import com.worldtech.data.ai.AiMediaAttachment
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.local.AiConversationEntity
import com.worldtech.data.local.TranslationCacheEntity
import com.worldtech.ui.state.AiChatMessage
import com.worldtech.ui.state.AiUiState
import com.worldtech.ui.state.TranslatorUiState
import com.worldtech.ui.theme.LocalWorldtechColors
import com.worldtech.util.MediaAttachmentHelper
import com.worldtech.util.OfflineTrialStatus
import com.worldtech.util.VoiceAssistantController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    conversations: List<AiConversationEntity>,
    activeConversationId: String,
    messages: List<AiChatMessage>,
    pendingAttachments: List<AiMediaAttachment>,
    aiState: AiUiState,
    draftPrompt: String,
    reasoningMode: AiReasoningMode,
    personalization: AiPersonalizationConfig,
    trialStatus: OfflineTrialStatus,
    openTranslatorInitially: Boolean,
    onConsumeOpenTranslatorRequest: () -> Unit,
    translatorState: TranslatorUiState,
    recentTranslations: List<TranslationCacheEntity>,
    isOnline: Boolean,
    languageCode: String,
    onConsumeDraftPrompt: () -> Unit,
    onSelectReasoningMode: (AiReasoningMode) -> Unit,
    onSelectConversation: (String) -> Unit,
    onCreateNewConversation: () -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onToggleArchiveConversation: (String, Boolean) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSavePersonalization: (AiPersonalizationConfig) -> Unit,
    onRequireEmailLogin: () -> Unit,
    onAddAttachment: (AiMediaAttachment) -> Unit,
    onRemoveAttachment: (Int) -> Unit,
    onSendPrompt: (String) -> Unit,
    onStopGeneration: () -> Unit,
    onRegenerateLastResponse: () -> Unit,
    onEditAndResendMessage: (messageId: String, newPrompt: String) -> Unit,
    onCopyText: (String) -> Unit,
    onSaveToHistory: (messageId: String, userQuestion: String, aiAnswer: String) -> Unit,
    onTranslatorSourceChange: (String) -> Unit,
    onTranslatorTargetChange: (String) -> Unit,
    onTranslatorCustomTargetChange: (String) -> Unit,
    onTranslatorInputChange: (String) -> Unit,
    onSwapTranslatorLanguages: () -> Unit,
    onRunTranslation: () -> Unit,
    onSelectCachedTranslation: (TranslationCacheEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val worldtechColors = LocalWorldtechColors.current

    var activeMode by rememberSaveable { mutableStateOf("SOLVER") }
    var inputText by rememberSaveable { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showConversationsDialog by remember { mutableStateOf(false) }
    var showPersonalizationDialog by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showModePickerSheet by remember { mutableStateOf(false) }
    var isProcessingAttachment by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<AiChatMessage?>(null) }
    var editDraftText by remember { mutableStateOf("") }
    var lastAutoSpokenId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val imeBottomPx = WindowInsets.ime.getBottom(LocalDensity.current)

    val voiceController = remember(context) { VoiceAssistantController(context) }
    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }
    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val speakingMessageId by voiceController.speakingMessageId.collectAsStateWithLifecycle()

    val cameraDeniedMsg = stringResource(R.string.ai_camera_permission_denied)
    val micDeniedMsg = stringResource(R.string.ai_mic_permission_denied)
    val fileTooLargeMsg = stringResource(R.string.ai_file_too_large)
    val fileLoadErrorMsg = stringResource(R.string.ai_file_load_error)
    val voiceUnsupportedMsg = stringResource(R.string.ai_voice_unsupported)

    val loadUriIntoAttachment: (Uri) -> Unit = { uri ->
        scope.launch {
            isProcessingAttachment = true
            try {
                val result = withContext(Dispatchers.IO) {
                    MediaAttachmentHelper.readUriAsAttachment(context, uri)
                }
                result.onSuccess { attachment ->
                    onAddAttachment(attachment)
                }.onFailure { err ->
                    val msg = if (err.message == "FILE_TOO_LARGE") {
                        fileTooLargeMsg
                    } else {
                        err.localizedMessage ?: fileLoadErrorMsg
                    }
                    onShowMessage(msg)
                }
            } finally {
                isProcessingAttachment = false
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        pendingCameraUri = null
        if (success && uri != null) {
            loadUriIntoAttachment(uri)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (uri, _) = MediaAttachmentHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            onShowMessage(cameraDeniedMsg)
        }
    }

    val speechIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                inputText = if (inputText.isBlank()) spoken else "${inputText.trim()} $spoken"
            }
        }
    }

    val startVoiceListening: () -> Unit = {
        if (voiceController.isDirectSpeechRecognizerAvailable()) {
            voiceController.startListening(
                languageCode = languageCode,
                onPartialResult = { partial -> inputText = partial },
                onFinalResult = { finalText -> inputText = finalText },
                onError = { err -> onShowMessage(err) }
            )
        } else {
            runCatching {
                speechIntentLauncher.launch(voiceController.createRecognizerIntent(languageCode))
            }.onFailure {
                onShowMessage(voiceUnsupportedMsg)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            onShowMessage(micDeniedMsg)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            loadUriIntoAttachment(uri)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            loadUriIntoAttachment(uri)
        }
    }

    LaunchedEffect(openTranslatorInitially) {
        if (openTranslatorInitially) {
            activeMode = "TRANSLATOR"
            onConsumeOpenTranslatorRequest()
        }
    }

    LaunchedEffect(draftPrompt) {
        if (draftPrompt.isNotBlank()) {
            activeMode = "SOLVER"
            inputText = draftPrompt
            onConsumeDraftPrompt()
        }
    }

    val isStreaming = aiState is AiUiState.Streaming
    val isLoadingState = aiState is AiUiState.Loading
    LaunchedEffect(messages.size, isStreaming, isLoadingState, activeMode) {
        val total = messages.size + if (isStreaming || isLoadingState) 1 else 0
        if (total > 0 && activeMode == "SOLVER") {
            if (isStreaming) {
                listState.scrollToItem(total - 1)
                while (true) {
                    kotlinx.coroutines.delay(250L)
                    val curTotal = messages.size + 1
                    if (curTotal > 0) {
                        listState.scrollToItem(curTotal - 1)
                    }
                }
            } else {
                listState.animateScrollToItem(total - 1)
            }
        }
    }

    LaunchedEffect(messages.lastOrNull()?.id, aiState, personalization.ttsAutoSpeak) {
        val latest = messages.lastOrNull()
        if (personalization.ttsAutoSpeak &&
            aiState is AiUiState.Idle &&
            latest != null &&
            latest.role == "model" &&
            latest.id != lastAutoSpokenId &&
            (System.currentTimeMillis() - latest.createdAtMillis) < 10_000L
        ) {
            lastAutoSpokenId = latest.id
            voiceController.speak(latest.id, latest.text, languageCode)
        }
    }

    LaunchedEffect(imeBottomPx) {
        if (imeBottomPx > 0 && messages.isNotEmpty() && activeMode == "SOLVER") {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val isBusy = aiState is AiUiState.Loading || aiState is AiUiState.Streaming
    val canSend = !isBusy && (inputText.isNotBlank() || pendingAttachments.isNotEmpty())
    val lastModelMessageId = remember(messages) {
        messages.lastOrNull { it.role == "model" }?.id
    }

    val submitCurrentInput: () -> Unit = {
        val trimmed = inputText.trim()
        if ((trimmed.isNotEmpty() || pendingAttachments.isNotEmpty()) && !isBusy) {
            if (isListening) voiceController.stopListening()
            inputText = ""
            onSendPrompt(trimmed)
        }
    }

    val launchCamera: () -> Unit = {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            val (uri, _) = MediaAttachmentHelper.createCameraCaptureUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val toggleMic: () -> Unit = {
        if (isListening) {
            voiceController.stopListening()
        } else {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                startVoiceListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    if (showConversationsDialog) {
        AiConversationsDialog(
            conversations = conversations,
            activeConversationId = activeConversationId,
            onSelectConversation = onSelectConversation,
            onCreateNewConversation = onCreateNewConversation,
            onRenameConversation = onRenameConversation,
            onToggleArchive = onToggleArchiveConversation,
            onDeleteConversation = onDeleteConversation,
            onDismiss = { showConversationsDialog = false }
        )
    }

    if (showPersonalizationDialog) {
        AiPersonalizationDialog(
            config = personalization,
            onSave = onSavePersonalization,
            onDismiss = { showPersonalizationDialog = false }
        )
    }

    editingMessage?.let { targetMsg ->
        AlertDialog(
            onDismissRequest = { editingMessage = null },
            title = { Text(stringResource(R.string.ai_action_edit)) },
            text = {
                OutlinedTextField(
                    value = editDraftText,
                    onValueChange = { editDraftText = it },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val edited = editDraftText.trim()
                        editingMessage = null
                        if (edited.isNotEmpty()) {
                            onEditAndResendMessage(targetMsg.id, edited)
                        }
                    },
                    enabled = editDraftText.isNotBlank() && !isBusy
                ) {
                    Text(stringResource(R.string.ai_send))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMessage = null }) {
                    Text(stringResource(R.string.history_cancel))
                }
            }
        )
    }

    if (showModePickerSheet) {
        AiModePickerSheet(
            selectedMode = reasoningMode,
            onSelectMode = onSelectReasoningMode,
            onDismiss = { showModePickerSheet = false }
        )
    }

    if (showAttachSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAttachSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("ai_attach_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.ai_attach_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = worldtechColors.panelInner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachSheet = false
                            launchCamera()
                        }
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .testTag("ai_attach_camera_option")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.ai_camera_btn),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = worldtechColors.panelInner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachSheet = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .testTag("ai_attach_gallery_option")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.ai_gallery_btn),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = worldtechColors.panelInner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showAttachSheet = false
                            filePickerLauncher.launch(
                                arrayOf(
                                    "image/*",
                                    "application/pdf",
                                    "text/*",
                                    "application/json",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                                )
                            )
                        }
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .testTag("ai_attach_file_option")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AttachFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(R.string.ai_file_btn),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactVertical = maxHeight < 460.dp || imeBottomPx > 0

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = if (isCompactVertical) 6.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactVertical) 6.dp else 8.dp)
        ) {
            // Header + Chats / Settings / New Chat buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (!isCompactVertical) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.ai_eyebrow),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.ai_title),
                        style = if (isCompactVertical) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (activeMode == "SOLVER") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showConversationsDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ai_chats_button")
                        ) {
                            Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${stringResource(R.string.ai_conversations_btn)} (${conversations.count { !it.archived }})",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        IconButton(
                            onClick = { showPersonalizationDialog = true },
                            modifier = Modifier.testTag("ai_personalization_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.ai_personalization_btn),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (messages.isNotEmpty() || aiState is AiUiState.Error) {
                            IconButton(
                                onClick = onCreateNewConversation,
                                enabled = !isBusy,
                                modifier = Modifier.testTag("ai_clear_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.ai_clear_chat),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Friendly Guest Mode / Signed-In Sync Banner (auto-hides on compact height/keyboard)
            if (!isCompactVertical) {
                AiTrialBanner(
                    trialStatus = trialStatus,
                    isOnline = isOnline,
                    onRequireEmailLogin = onRequireEmailLogin
                )
            }

            // Mode Switcher: Solver vs Translator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = activeMode == "SOLVER",
                    onClick = { activeMode = "SOLVER" },
                    leadingIcon = {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.ai_tab_solver)) },
                    modifier = Modifier.testTag("ai_mode_solver")
                )
                FilterChip(
                    selected = activeMode == "TRANSLATOR",
                    onClick = { activeMode = "TRANSLATOR" },
                    leadingIcon = {
                        Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    label = { Text(stringResource(R.string.ai_tab_translator)) },
                    modifier = Modifier.testTag("ai_mode_translator")
                )
            }

            if (activeMode == "TRANSLATOR") {
                TranslatorPanel(
                    state = translatorState,
                    recentTranslations = recentTranslations,
                    isOnline = isOnline,
                    onSourceChange = onTranslatorSourceChange,
                    onTargetChange = onTranslatorTargetChange,
                    onCustomTargetChange = onTranslatorCustomTargetChange,
                    onInputChange = onTranslatorInputChange,
                    onSwapLanguages = onSwapTranslatorLanguages,
                    onTranslate = onRunTranslation,
                    onSelectCached = onSelectCachedTranslation,
                    onCopyText = onCopyText,
                    onShowMessage = onShowMessage,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {

            if (!isOnline && messages.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .testTag("ai_offline_chat_banner")
                ) {
                    Text(
                        text = stringResource(R.string.ai_offline_banner_chat),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Math & File Solver Feed
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty() && aiState is AiUiState.Idle) {
                    AiEmptyState(
                        isOnline = isOnline,
                        reasoningMode = reasoningMode,
                        modelBadgeText = stringResource(personalization.modelChoice.displayNameRes),
                        onPickPrompt = { prompt ->
                            if (!isBusy) onSendPrompt(prompt)
                        }
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(messages, key = { _, m -> m.id }) { index, msg ->
                            val precedingQuestion = if (msg.role == "model" && index > 0 && messages[index - 1].role == "user") {
                                messages[index - 1].text
                            } else {
                                msg.text.take(80)
                            }
                            AiMessageBubble(
                                message = msg,
                                isLastModelMessage = msg.id == lastModelMessageId && !isBusy,
                                isSpeakingThisMessage = speakingMessageId == msg.id,
                                onCopy = { onCopyText(msg.text) },
                                onCopyCode = onCopyText,
                                onSave = {
                                    onSaveToHistory(msg.id, precedingQuestion, msg.text)
                                },
                                onExplainDeeper = {
                                    if (!isBusy) {
                                        onSendPrompt(
                                            context.getString(R.string.ai_action_explain_prompt, msg.text.take(600))
                                        )
                                    }
                                },
                                onVerifyAnswer = {
                                    if (!isBusy) {
                                        onSendPrompt(
                                            context.getString(R.string.ai_action_verify_prompt, msg.text.take(600))
                                        )
                                    }
                                },
                                onRegenerate = {
                                    if (!isBusy) onRegenerateLastResponse()
                                },
                                onEditUserMessage = {
                                    if (!isBusy) {
                                        editDraftText = msg.text
                                        editingMessage = msg
                                    }
                                },
                                onToggleSpeak = {
                                    voiceController.speak(msg.id, msg.text, languageCode)
                                },
                                onShowMessage = onShowMessage
                            )
                        }

                        if (aiState is AiUiState.Loading) {
                            item(key = "ai_loading") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "${stringResource(R.string.ai_thinking)} (${stringResource(reasoningMode.badgeTitleRes)})",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = worldtechColors.mutedText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onStopGeneration) {
                                            Text(stringResource(R.string.ai_stop_generating))
                                        }
                                    }
                                }
                            }
                        }

                        if (aiState is AiUiState.Streaming) {
                            item(key = "ai_streaming") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                            RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "${stringResource(R.string.ai_title)} • ${stringResource(reasoningMode.badgeTitleRes)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            TextButton(onClick = onStopGeneration) {
                                                Text(stringResource(R.string.ai_stop_generating))
                                            }
                                        }
                                        AiMarkdownContent(
                                            text = aiState.partialText,
                                            onCopyCode = onCopyText,
                                            selectable = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (aiState is AiUiState.Error) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = aiState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (messages.any { it.role == "user" }) {
                            TextButton(
                                onClick = onRegenerateLastResponse,
                                modifier = Modifier.testTag("ai_error_retry_button")
                            ) {
                                Text(stringResource(R.string.ai_retry_btn), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (isListening) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = worldtechColors.accentTintBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.ai_voice_listening),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { voiceController.stopListening() }) {
                            Text(stringResource(R.string.history_cancel))
                        }
                    }
                }
            }

            if (isProcessingAttachment) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier.weight(1f).height(4.dp)
                    )
                    Text(
                        text = stringResource(R.string.ai_attach_loading),
                        style = MaterialTheme.typography.labelSmall,
                        color = worldtechColors.mutedText
                    )
                }
            }

            // Pending attachments preview strip
            if (pendingAttachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pendingAttachments.forEachIndexed { idx, attachment ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = worldtechColors.panelInner,
                            modifier = Modifier.border(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                RoundedCornerShape(12.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val bmp = attachment.previewBitmap
                                if (bmp != null) {
                                    val imageBmp = remember(bmp) { bmp.asImageBitmap() }
                                    Image(
                                        bitmap = imageBmp,
                                        contentDescription = attachment.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Description,
                                        contentDescription = attachment.displayName,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = attachment.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 120.dp)
                                )
                                IconButton(
                                    onClick = { onRemoveAttachment(idx) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.ai_remove_attachment_cd),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Unified Attach + AI Mode + Active Model Control Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showAttachSheet = true },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("ai_attach_button")
                ) {
                    Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val attachLabel = if (pendingAttachments.isNotEmpty()) {
                        "${stringResource(R.string.ai_attach_btn)} (${pendingAttachments.size})"
                    } else {
                        stringResource(R.string.ai_attach_btn)
                    }
                    Text(attachLabel, style = MaterialTheme.typography.labelLarge)
                }

                AiModeSelectorPill(
                    selectedMode = reasoningMode,
                    onClick = { showModePickerSheet = true }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = worldtechColors.panelInner,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showPersonalizationDialog = true }
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .testTag("ai_model_chip")
                ) {
                    Text(
                        text = stringResource(personalization.modelChoice.displayNameRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            // Composer with Mic + Send / Stop
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            stringResource(
                                if (pendingAttachments.isNotEmpty()) R.string.ai_attachment_hint else R.string.ai_input_hint
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    minLines = 1,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitCurrentInput() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input")
                )

                IconButton(
                    onClick = toggleMic,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("ai_mic_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.ai_voice_input_cd),
                        tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                if (isBusy) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.16f))
                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onStopGeneration)
                            .testTag("ai_stop_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.ai_stop_generating),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (canSend) {
                                    Brush.linearGradient(
                                        listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.tertiary)
                                    )
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                }
                            )
                            .clickable(enabled = canSend, onClick = submitCurrentInput)
                            .testTag("ai_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.ai_send),
                            tint = if (canSend) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                worldtechColors.mutedText
                            }
                        )
                    }
                }
            }
        }
        }
    }
}

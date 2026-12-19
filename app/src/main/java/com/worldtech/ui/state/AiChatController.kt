package com.worldtech.ui.state

import android.content.res.Resources
import android.util.Log
import androidx.annotation.StringRes
import com.worldtech.R
import com.worldtech.data.ai.AiExecutedCodeBlock
import com.worldtech.data.ai.AiGroundingCitation
import com.worldtech.data.ai.AiJsonCodec
import com.worldtech.data.ai.AiMediaAttachment
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.WorldtechAiService
import com.worldtech.data.firebase.AiCloudRepository
import com.worldtech.data.local.AiChatDao
import com.worldtech.data.local.AiConversationEntity
import com.worldtech.data.local.AiMessageEntity
import com.worldtech.data.local.AiPreferencesEntity
import com.worldtech.data.model.AiMessageRecord
import com.worldtech.domain.math.AngleUnit
import com.worldtech.domain.offline.OfflineAiSolver
import com.worldtech.util.OfflineTrialStatus
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val partialText: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String,
    val text: String,
    val attachmentNames: List<String> = emptyList(),
    val savedToHistory: Boolean = false,
    val engineLabel: String = "",
    val modelId: String = "",
    val citations: List<AiGroundingCitation> = emptyList(),
    val searchSuggestionsHtml: String = "",
    val executedCodeBlocks: List<AiExecutedCodeBlock> = emptyList(),
    val verificationNote: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@OptIn(ExperimentalCoroutinesApi::class)
class AiChatController(
    private val scope: CoroutineScope,
    private val aiService: WorldtechAiService,
    private val aiChatDao: AiChatDao,
    private val aiCloudRepository: AiCloudRepository?,
    private val isOfflineMode: Boolean,
    private val currentUserId: String,
    private val isOnline: () -> Boolean,
    private val getAngleUnit: () -> AngleUnit,
    private val refreshTrial: (Boolean) -> OfflineTrialStatus,
    private val onToast: (String) -> Unit,
    private val checkInternetNow: () -> Boolean = isOnline,
    private val getLocalizedResources: () -> Resources? = { null }
) {
    private fun str(@StringRes id: Int, fallback: String): String =
        getLocalizedResources()?.getString(id) ?: fallback

    private fun str(@StringRes id: Int, fallback: String, vararg args: Any): String =
        getLocalizedResources()?.getString(id, *args) ?: fallback
    private val _activeConversationId = MutableStateFlow(UUID.randomUUID().toString())
    val activeConversationId: StateFlow<String> = _activeConversationId.asStateFlow()

    private val _pendingAttachments = MutableStateFlow<List<AiMediaAttachment>>(emptyList())
    val pendingAttachments: StateFlow<List<AiMediaAttachment>> = _pendingAttachments.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _reasoningMode = MutableStateFlow(AiReasoningMode.AUTO_MODE)
    val reasoningMode: StateFlow<AiReasoningMode> = _reasoningMode.asStateFlow()

    private var activeGenerationJob: Job? = null
    private val cloudSyncMutex = Mutex()

    val conversations: StateFlow<List<AiConversationEntity>> =
        aiChatDao.observeConversations(currentUserId)
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    val personalization: StateFlow<AiPersonalizationConfig> =
        aiChatDao.observePreferences(currentUserId)
            .map { entity -> entity?.toConfig() ?: AiPersonalizationConfig() }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = AiPersonalizationConfig()
            )

    val messages: StateFlow<List<AiChatMessage>> =
        _activeConversationId
            .flatMapLatest { convId ->
                aiChatDao.observeMessages(convId).map { entities ->
                    entities.map { entity -> entity.toUiModel() }
                }
            }
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    init {
        if (!isOfflineMode && aiCloudRepository != null) {
            scope.launch {
                runCatching {
                    aiCloudRepository.observeAiPreferences(currentUserId).collect { cloudPrefs ->
                        if (cloudPrefs != null) {
                            val cfg = cloudPrefs.toPersonalizationConfig()
                            aiChatDao.upsertPreferences(cfg.toEntity(currentUserId))
                        }
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w(TAG, "Cloud AI prefs sync skipped", err)
                }
            }
            scope.launch {
                runCatching {
                    aiCloudRepository.observeConversations(currentUserId).collect { cloudConvs ->
                        cloudConvs.forEach { rec ->
                            if (rec.id.isNotBlank()) {
                                val cloudUpdated = rec.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                                val cloudCreated = rec.createdAt?.toDate()?.time ?: cloudUpdated
                                val existing = aiChatDao.getConversation(rec.id)
                                if (existing == null || cloudUpdated > existing.updatedAtMillis) {
                                    aiChatDao.upsertConversation(
                                        AiConversationEntity(
                                            id = rec.id,
                                            userId = currentUserId,
                                            title = rec.title,
                                            modeName = rec.mode,
                                            archived = rec.archived,
                                            createdAtMillis = existing?.createdAtMillis ?: cloudCreated,
                                            updatedAtMillis = cloudUpdated
                                        )
                                    )
                                }
                            }
                        }
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.w(TAG, "Cloud conversation list sync skipped", err)
                }
            }
        }

        // Apply saved default mode on initial load if no active conversation messages exist
        scope.launch {
            aiChatDao.observePreferences(currentUserId).collect { entity ->
                if (entity != null && messages.value.isEmpty()) {
                    _reasoningMode.value = AiReasoningMode.fromWireName(entity.defaultModeName)
                }
            }
        }
    }

    fun selectReasoningMode(mode: AiReasoningMode) {
        _reasoningMode.value = mode
    }

    fun savePersonalization(config: AiPersonalizationConfig) {
        _reasoningMode.value = config.defaultMode
        scope.launch {
            aiChatDao.upsertPreferences(config.toEntity(currentUserId))
            if (!isOfflineMode && aiCloudRepository != null) {
                val res = aiCloudRepository.saveAiPreferences(currentUserId, config)
                if (res.isFailure) {
                    onToast(str(R.string.ai_prefs_saved_local_sync, "Saved AI preferences locally; cloud sync pending."))
                } else {
                    onToast(str(R.string.ai_prefs_saved_cloud, "AI preferences & memory saved."))
                }
            } else {
                onToast(str(R.string.ai_prefs_saved_local, "AI preferences & memory saved locally."))
            }
        }
    }

    fun addAttachment(attachment: AiMediaAttachment) {
        _pendingAttachments.update { current ->
            if (current.size >= 3) {
                onToast(str(R.string.ai_attach_limit_toast, "Up to 3 attachments per prompt."))
                current
            } else {
                current + attachment
            }
        }
    }

    fun removeAttachment(index: Int) {
        _pendingAttachments.update { current ->
            current.filterIndexed { idx, _ -> idx != index }
        }
    }

    fun startNewConversation() {
        stopGeneration()
        _activeConversationId.value = UUID.randomUUID().toString()
        _pendingAttachments.value = emptyList()
        _aiState.value = AiUiState.Idle
        _reasoningMode.value = personalization.value.defaultMode
    }

    fun selectConversation(conversationId: String) {
        stopGeneration()
        _activeConversationId.value = conversationId
        _pendingAttachments.value = emptyList()
        _aiState.value = AiUiState.Idle
        scope.launch {
            val conv = aiChatDao.getConversation(conversationId)
            if (conv != null) {
                _reasoningMode.value = AiReasoningMode.fromWireName(conv.modeName)
            }
            // Pull cloud messages if signed in
            if (!isOfflineMode && aiCloudRepository != null) {
                try {
                    val cloudMsgs = aiCloudRepository.observeMessages(currentUserId, conversationId).firstOrNull()
                    if (!cloudMsgs.isNullOrEmpty()) {
                        aiChatDao.upsertMessages(
                            cloudMsgs.mapNotNull { rec ->
                                if (rec.id.isBlank()) null
                                else AiMessageEntity(
                                    id = rec.id,
                                    conversationId = conversationId,
                                    userId = currentUserId,
                                    role = rec.role,
                                    text = rec.text,
                                    engineLabel = rec.engineLabel,
                                    modelId = rec.modelId,
                                    citationsJson = rec.citationsJson,
                                    searchSuggestionsHtml = "",
                                    executedCodeJson = rec.executedCodeJson,
                                    attachmentNamesJson = rec.attachmentNamesJson,
                                    verificationNote = rec.verificationNote,
                                    savedToHistory = rec.savedToHistory,
                                    createdAtMillis = rec.clientOrderMillis
                                )
                            }
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Cloud message hydration skipped: ${e.message}")
                }
            }
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val clean = newTitle.trim().take(120)
        if (clean.isEmpty()) return
        scope.launch {
            val now = System.currentTimeMillis()
            aiChatDao.renameConversation(conversationId, clean, now)
            if (!isOfflineMode && aiCloudRepository != null) {
                aiCloudRepository.updateConversationMeta(currentUserId, conversationId, title = clean)
            }
        }
    }

    fun toggleArchiveConversation(conversationId: String, archived: Boolean) {
        scope.launch {
            val now = System.currentTimeMillis()
            aiChatDao.setConversationArchived(conversationId, archived, now)
            if (!isOfflineMode && aiCloudRepository != null) {
                aiCloudRepository.updateConversationMeta(currentUserId, conversationId, archived = archived)
            }
            if (archived && conversationId == _activeConversationId.value) {
                startNewConversation()
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        scope.launch {
            aiChatDao.deleteConversationWithMessages(conversationId)
            if (!isOfflineMode && aiCloudRepository != null) {
                val res = aiCloudRepository.deleteConversation(currentUserId, conversationId)
                if (res.isFailure) {
                    Log.w(TAG, "Cloud conversation delete failed: ${res.exceptionOrNull()?.message}")
                }
            }
            if (conversationId == _activeConversationId.value) {
                startNewConversation()
            }
            onToast(str(R.string.ai_chat_deleted, "Chat deleted"))
        }
    }

    suspend fun clearAllConversations() {
        stopGeneration()
        aiChatDao.deleteAllForUser(currentUserId)
        val cloudRepo = aiCloudRepository
        if (!isOfflineMode && cloudRepo != null) {
            val res = cloudRepo.deleteAllConversations(currentUserId)
            if (res.isFailure) {
                Log.w(TAG, "Cloud conversation clear failed: ${res.exceptionOrNull()?.message}")
            }
        }
        startNewConversation()
    }

    fun stopGeneration() {
        val job = activeGenerationJob
        activeGenerationJob = null
        if (job != null && job.isActive) {
            val partial = (_aiState.value as? AiUiState.Streaming)?.partialText?.trim().orEmpty()
            job.cancel()
            if (partial.isNotEmpty()) {
                val convId = _activeConversationId.value
                val modeName = str(_reasoningMode.value.shortLabelRes, _reasoningMode.value.shortLabel)
                val stoppedNote = str(R.string.ai_generation_stopped_note, "Generation stopped")
                val stoppedBadge = str(R.string.ai_stopped_badge, "Stopped")
                val partialMsg = AiChatMessage(
                    role = "model",
                    text = "$partial\n\n_($stoppedNote)_",
                    engineLabel = "$modeName • $stoppedBadge"
                )
                scope.launch {
                    persistMessage(convId, partialMsg)
                }
            }
        }
        _aiState.value = AiUiState.Idle
    }

    fun sendMessage(
        userPrompt: String,
        preferredLanguageLabel: String,
        historyOverride: List<AiChatMessage>? = null
    ) {
        val cleaned = userPrompt.trim()
        val attachmentsToSend = _pendingAttachments.value
        if (cleaned.isEmpty() && attachmentsToSend.isEmpty()) return

        val trialStatus = refreshTrial(isOfflineMode)
        val activeMode = _reasoningMode.value
        val config = personalization.value
        val convId = _activeConversationId.value
        val displayPrompt = if (cleaned.isNotEmpty()) {
            cleaned
        } else {
            val files = attachmentsToSend.joinToString { it.displayName }
            str(R.string.ai_solve_attached_prompt, "Solve the attached problem ($files)", files)
        }

        val currentMessages = historyOverride ?: messages.value
        val historySnapshot = sanitizeChatHistory(currentMessages)
        val userMsg = AiChatMessage(
            role = "user",
            text = displayPrompt,
            attachmentNames = attachmentsToSend.map { it.displayName },
            createdAtMillis = System.currentTimeMillis()
        )
        _pendingAttachments.value = emptyList()
        _aiState.value = AiUiState.Loading

        activeGenerationJob?.cancel()
        activeGenerationJob = scope.launch {
            val convToSync = ensureConversationCreatedLocal(convId, displayPrompt, activeMode)
            persistMessageLocal(convId, userMsg)
            launchCloudSync(convToSync, userMsg)

            if (!checkInternetNow()) {
                val offlineResult = OfflineAiSolver.solve(
                    prompt = cleaned,
                    attachments = attachmentsToSend,
                    mode = activeMode,
                    angleUnit = getAngleUnit()
                )
                if (offlineResult.solvedDirectly) {
                    val badge = if (isOfflineMode) {
                        val rem = trialStatus.formattedRemaining()
                        str(
                            R.string.ai_offline_trial_badge,
                            "Offline AI • Trial ($rem left)",
                            rem
                        )
                    } else {
                        val modeStr = str(activeMode.shortLabelRes, activeMode.shortLabel)
                        str(
                            R.string.ai_offline_mode_short_badge,
                            "Offline AI • $modeStr",
                            modeStr
                        )
                    }
                    val modelMsg = AiChatMessage(
                        role = "model",
                        text = offlineResult.answer,
                        engineLabel = badge,
                        modelId = "offline-engine",
                        createdAtMillis = System.currentTimeMillis()
                    )
                    persistMessage(convId, modelMsg)
                    _aiState.value = AiUiState.Idle
                } else {
                    onToast(
                        str(
                            R.string.ai_check_internet_toast,
                            "Please check your internet connection to use cloud AI."
                        )
                    )
                    _aiState.value = AiUiState.Error(
                        str(
                            R.string.ai_check_internet_error,
                            "No internet connection detected. Please check your Wi-Fi or mobile data and tap Retry."
                        )
                    )
                }
                return@launch
            }

            try {
                val result = aiService.streamChatReply(
                    history = historySnapshot,
                    userMessage = cleaned,
                    preferredLanguage = preferredLanguageLabel,
                    reasoningMode = activeMode,
                    personalization = config,
                    angleUnit = getAngleUnit(),
                    attachments = attachmentsToSend,
                    onPartialText = { partial ->
                        _aiState.value = AiUiState.Streaming(partial)
                    }
                )
                if (result.text.isNotBlank()) {
                    val intentStr = str(result.taskIntent.labelRes, result.taskIntent.label)
                    val modelMsg = AiChatMessage(
                        role = "model",
                        text = result.text,
                        engineLabel = "${result.providerLabel} • $intentStr",
                        modelId = result.modelId,
                        citations = result.citations,
                        searchSuggestionsHtml = result.searchSuggestionsHtml.orEmpty(),
                        executedCodeBlocks = result.executedCodeBlocks,
                        verificationNote = result.verificationNote.orEmpty(),
                        createdAtMillis = System.currentTimeMillis()
                    )
                    persistMessageLocal(convId, modelMsg)
                    launchCloudSync(conversation = null, msg = modelMsg, convId = convId)
                    _aiState.value = AiUiState.Idle
                } else {
                    _aiState.value = AiUiState.Error(
                        str(R.string.ai_empty_response_error, "AI returned an empty response.")
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "AI streaming timed out across models", e)
                val localFallback = OfflineAiSolver.solve(
                    prompt = cleaned,
                    attachments = attachmentsToSend,
                    mode = activeMode,
                    angleUnit = getAngleUnit()
                )
                if (localFallback.solvedDirectly) {
                    val offlineMsg = AiChatMessage(
                        role = "model",
                        text = localFallback.answer,
                        engineLabel = str(R.string.ai_offline_fallback_timeout, "Offline Fallback • Cloud Timed Out"),
                        modelId = "offline-engine",
                        createdAtMillis = System.currentTimeMillis()
                    )
                    persistMessageLocal(convId, offlineMsg)
                    launchCloudSync(conversation = null, msg = offlineMsg, convId = convId)
                    _aiState.value = AiUiState.Idle
                } else {
                    _aiState.value = AiUiState.Error(
                        str(R.string.ai_timeout_error, "AI request timed out. Please tap Retry.")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "Firebase AI generation failed (cause=${e.cause?.javaClass?.simpleName}: ${e.cause?.message})",
                    e
                )
                val isTransient = WorldtechAiService.isTransientAiFailure(e)
                val localFallback = if (isTransient) {
                    OfflineAiSolver.solve(
                        prompt = cleaned,
                        attachments = attachmentsToSend,
                        mode = activeMode,
                        angleUnit = getAngleUnit()
                    )
                } else null
                if (localFallback != null && localFallback.solvedDirectly) {
                    val offlineMsg = AiChatMessage(
                        role = "model",
                        text = localFallback.answer,
                        engineLabel = str(R.string.ai_offline_fallback_busy, "Offline Fallback • Cloud AI Busy"),
                        modelId = "offline-engine",
                        createdAtMillis = System.currentTimeMillis()
                    )
                    persistMessageLocal(convId, offlineMsg)
                    launchCloudSync(conversation = null, msg = offlineMsg, convId = convId)
                    _aiState.value = AiUiState.Idle
                } else {
                    _aiState.value = AiUiState.Error(
                        WorldtechAiService.formatUserErrorMessage(e, getLocalizedResources())
                    )
                }
            }
        }
    }

    fun regenerateLastResponse(preferredLanguageLabel: String) {
        val current = messages.value
        val lastUserIdx = current.indexOfLast { it.role == "user" }
        if (lastUserIdx < 0) return
        val lastUser = current[lastUserIdx]
        val truncatedHistory = current.take(lastUserIdx)
        val convId = _activeConversationId.value
        scope.launch {
            aiChatDao.deleteMessagesFrom(convId, lastUser.createdAtMillis)
            if (!isOfflineMode && aiCloudRepository != null) {
                val res = aiCloudRepository.deleteMessagesFrom(currentUserId, convId, lastUser.createdAtMillis)
                if (res.isFailure) {
                    Log.w(TAG, "Cloud truncate failed: ${res.exceptionOrNull()?.message}")
                }
            }
            sendMessage(lastUser.text, preferredLanguageLabel, historyOverride = truncatedHistory)
        }
    }

    fun editAndResendMessage(messageId: String, newPromptText: String, preferredLanguageLabel: String) {
        val clean = newPromptText.trim()
        if (clean.isEmpty()) return
        val current = messages.value
        val targetIdx = current.indexOfFirst { it.id == messageId }
        if (targetIdx < 0) return
        val target = current[targetIdx]
        val truncatedHistory = current.take(targetIdx)
        val convId = _activeConversationId.value
        scope.launch {
            aiChatDao.deleteMessagesFrom(convId, target.createdAtMillis)
            if (!isOfflineMode && aiCloudRepository != null) {
                val res = aiCloudRepository.deleteMessagesFrom(currentUserId, convId, target.createdAtMillis)
                if (res.isFailure) {
                    Log.w(TAG, "Cloud edit truncate failed: ${res.exceptionOrNull()?.message}")
                }
            }
            sendMessage(clean, preferredLanguageLabel, historyOverride = truncatedHistory)
        }
    }

    fun markMessageSavedToHistory(messageId: String) {
        val convId = _activeConversationId.value
        scope.launch {
            aiChatDao.markMessageSaved(messageId)
            if (!isOfflineMode && aiCloudRepository != null) {
                aiCloudRepository.markMessageSaved(currentUserId, convId, messageId)
            }
        }
    }

    private suspend fun ensureConversationCreatedLocal(
        convId: String,
        firstPrompt: String,
        mode: AiReasoningMode
    ): AiConversationEntity {
        val existing = aiChatDao.getConversation(convId)
        val now = System.currentTimeMillis()
        val title = existing?.title ?: firstPrompt.lines().firstOrNull().orEmpty().trim().take(52)
            .ifBlank { str(R.string.ai_untitled_chat, "AI Chat") }
        val updatedConv = AiConversationEntity(
            id = convId,
            userId = currentUserId,
            title = title,
            modeName = mode.name,
            archived = false,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now
        )
        aiChatDao.upsertConversation(updatedConv)
        return updatedConv
    }

    private suspend fun persistMessageLocal(convId: String, msg: AiChatMessage) {
        val citationsJson = AiJsonCodec.encodeCitations(msg.citations)
        val codeJson = AiJsonCodec.encodeCodeBlocks(msg.executedCodeBlocks)
        val attJson = AiJsonCodec.encodeStringList(msg.attachmentNames)

        aiChatDao.upsertMessage(
            AiMessageEntity(
                id = msg.id,
                conversationId = convId,
                userId = currentUserId,
                role = msg.role,
                text = msg.text,
                engineLabel = msg.engineLabel,
                modelId = msg.modelId,
                citationsJson = citationsJson,
                searchSuggestionsHtml = msg.searchSuggestionsHtml,
                executedCodeJson = codeJson,
                attachmentNamesJson = attJson,
                verificationNote = msg.verificationNote,
                savedToHistory = msg.savedToHistory,
                createdAtMillis = msg.createdAtMillis
            )
        )
    }

    private suspend fun persistMessage(convId: String, msg: AiChatMessage) {
        persistMessageLocal(convId, msg)
        launchCloudSync(conversation = null, msg = msg, convId = convId)
    }

    private fun launchCloudSync(
        conversation: AiConversationEntity?,
        msg: AiChatMessage,
        convId: String = conversation?.id.orEmpty()
    ) {
        if (isOfflineMode || aiCloudRepository == null || convId.isBlank()) return
        scope.launch(Dispatchers.IO) {
            cloudSyncMutex.withLock {
                try {
                    if (conversation != null) {
                        val convRes = aiCloudRepository.upsertConversation(
                            userId = currentUserId,
                            conversationId = conversation.id,
                            title = conversation.title,
                            mode = AiReasoningMode.fromWireName(conversation.modeName),
                            archived = conversation.archived
                        )
                        if (convRes.isFailure) {
                            Log.w(TAG, "Cloud conversation upsert failed: ${convRes.exceptionOrNull()?.message}")
                        }
                    }
                    val citationsJson = AiJsonCodec.encodeCitations(msg.citations)
                    val codeJson = AiJsonCodec.encodeCodeBlocks(msg.executedCodeBlocks)
                    val attJson = AiJsonCodec.encodeStringList(msg.attachmentNames)
                    val msgRes = aiCloudRepository.addMessage(
                        userId = currentUserId,
                        conversationId = convId,
                        messageId = msg.id,
                        record = AiMessageRecord(
                            userId = currentUserId,
                            conversationId = convId,
                            role = msg.role,
                            text = msg.text,
                            engineLabel = msg.engineLabel,
                            modelId = msg.modelId,
                            citationsJson = citationsJson,
                            executedCodeJson = codeJson,
                            attachmentNamesJson = attJson,
                            verificationNote = msg.verificationNote,
                            savedToHistory = msg.savedToHistory,
                            clientOrderMillis = msg.createdAtMillis
                        )
                    )
                    if (msgRes.isFailure) {
                        Log.w(TAG, "Cloud message sync failed: ${msgRes.exceptionOrNull()?.message}")
                    }
                } catch (err: CancellationException) {
                    throw err
                } catch (err: Exception) {
                    Log.w(TAG, "Background cloud chat sync failed: ${err.message}")
                }
            }
        }
    }

    private fun sanitizeChatHistory(messages: List<AiChatMessage>): List<Content> {
        val normalized = mutableListOf<AiChatMessage>()
        for (msg in messages) {
            if (msg.text.isBlank()) continue
            val role = if (msg.role == "model") "model" else "user"
            if (normalized.isEmpty()) {
                if (role == "user") normalized.add(msg.copy(role = role))
            } else if (normalized.last().role != role) {
                normalized.add(msg.copy(role = role))
            } else if (role == "user") {
                normalized[normalized.lastIndex] = msg.copy(role = role)
            }
        }
        while (normalized.isNotEmpty() && normalized.last().role == "user") {
            normalized.removeAt(normalized.lastIndex)
        }
        // Keep up to last 8 turns capped at 1800 chars each for fast mobile prefill latency
        return normalized.takeLast(8).map { msg ->
            content(role = msg.role) { text(msg.text.take(1800)) }
        }
    }

    companion object {
        private const val TAG = "AiChatController"
    }
}

private fun AiMessageEntity.toUiModel(): AiChatMessage = AiChatMessage(
    id = id,
    role = role,
    text = text,
    attachmentNames = AiJsonCodec.decodeStringList(attachmentNamesJson),
    savedToHistory = savedToHistory,
    engineLabel = engineLabel,
    modelId = modelId,
    citations = AiJsonCodec.decodeCitations(citationsJson),
    searchSuggestionsHtml = searchSuggestionsHtml,
    executedCodeBlocks = AiJsonCodec.decodeCodeBlocks(executedCodeJson),
    verificationNote = verificationNote,
    createdAtMillis = createdAtMillis
)

private fun AiPersonalizationConfig.toEntity(userId: String): AiPreferencesEntity = AiPreferencesEntity(
    userId = userId,
    modelChoiceName = modelChoice.name,
    defaultModeName = defaultMode.name,
    responseLengthName = responseLength.name,
    responseStyleName = responseStyle.name,
    memoryEnabled = memoryEnabled,
    autoVerifyMath = autoVerifyMath,
    ttsAutoSpeak = ttsAutoSpeak,
    memoryNotesJson = AiJsonCodec.encodeStringList(memoryNotes),
    updatedAtMillis = System.currentTimeMillis()
)

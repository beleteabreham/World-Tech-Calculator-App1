package com.worldtech.ui.state

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.worldtech.R
import com.worldtech.data.ai.AiMediaAttachment
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.WorldtechAiService
import com.worldtech.data.firebase.AiCloudRepository
import com.worldtech.data.firebase.WorldtechCalcRepository
import com.worldtech.data.local.AiConversationEntity
import com.worldtech.data.local.AppDatabase
import com.worldtech.data.local.LocalCalculationEntity
import com.worldtech.data.local.TranslationCacheEntity
import com.worldtech.data.model.CalculationRecord
import com.worldtech.data.model.ToolDescriptor
import com.worldtech.data.model.ToolSection
import com.worldtech.data.model.UserProfile
import com.worldtech.domain.math.AngleUnit
import com.worldtech.domain.math.MathEvaluator
import com.worldtech.domain.offline.OfflineCatalog
import com.worldtech.util.AppPreferencesManager
import com.worldtech.util.AppSettingsState
import com.worldtech.util.LanguageManager
import com.worldtech.util.NetworkMonitor
import com.worldtech.util.NumberFormattingStyle
import com.worldtech.util.OfflineTrialManager
import com.worldtech.util.OfflineTrialStatus
import com.worldtech.util.StorageStats
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class TranslatorUiState(
    val sourceCode: String = "auto",
    val targetCode: String = "am",
    val customTargetLanguage: String = "",
    val inputText: String = "",
    val translatedText: String = "",
    val pronunciationNote: String = "",
    val isTranslating: Boolean = false,
    val fromOfflineCache: Boolean = false,
    val errorMessage: String? = null
)

data class CalculatorUiState(
    val expression: String = "",
    val previewResult: String = "0",
    val lastAnswer: Double = 0.0,
    val isScientific: Boolean = false,
    val justCalculated: Boolean = false,
    val hasError: Boolean = false
)

enum class AppDestination(@StringRes val titleRes: Int) {
    CALCULATOR(R.string.nav_calculator),
    TOOLS(R.string.nav_tools),
    AI(R.string.nav_ai),
    HISTORY(R.string.nav_history),
    SUPPORT(R.string.nav_support),
    FINANCE_TRENDS(R.string.trends_title)
}

class WorldtechCalcViewModel(
    private val repository: WorldtechCalcRepository,
    private val localDatabase: AppDatabase,
    private val networkMonitor: NetworkMonitor,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String,
    val isOfflineMode: Boolean = false,
    initialLanguageCode: String = "SYSTEM",
    private val aiService: WorldtechAiService = WorldtechAiService(),
    private val trialManager: OfflineTrialManager? = null,
    private val aiCloudRepository: AiCloudRepository? = null,
    private val preferencesManager: AppPreferencesManager? = null,
    private val appContext: Context? = null
) : ViewModel() {

    private fun localizedRes(): Resources? =
        appContext?.let { LanguageManager.createLocalizedResources(it, languageCode.value).first }

    private fun lStr(@StringRes id: Int, fallback: String): String =
        localizedRes()?.getString(id) ?: fallback

    private fun lStr(@StringRes id: Int, fallback: String, vararg args: Any): String =
        localizedRes()?.getString(id, *args) ?: fallback

    val appSettings: StateFlow<AppSettingsState> = preferencesManager?.state
        ?: MutableStateFlow(AppSettingsState()).asStateFlow()

    private val _storageStats = MutableStateFlow(preferencesManager?.inspectStorage() ?: StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val initialAppSettings = preferencesManager?.state?.value ?: AppSettingsState()

    private val _destination = MutableStateFlow(
        AppDestination.entries.firstOrNull { it.name == initialAppSettings.defaultStartupTab }
            ?: AppDestination.CALCULATOR
    )
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _trendsOrigin = MutableStateFlow(AppDestination.TOOLS)
    val trendsOrigin: StateFlow<AppDestination> = _trendsOrigin.asStateFlow()

    private val _selectedToolSection = MutableStateFlow<ToolSection?>(null)
    val selectedToolSection: StateFlow<ToolSection?> = _selectedToolSection.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTool = MutableStateFlow<ToolDescriptor?>(null)
    val activeTool: StateFlow<ToolDescriptor?> = _activeTool.asStateFlow()

    private val _calculatorState = MutableStateFlow(
        CalculatorUiState(isScientific = initialAppSettings.defaultScientificCalc)
    )
    val calculatorState: StateFlow<CalculatorUiState> = _calculatorState.asStateFlow()

    private val _localAppearanceOverride = MutableStateFlow<String?>(
        if (isOfflineMode && preferencesManager != null) initialAppSettings.appearanceMode else null
    )
    private val _localLanguageOverride = MutableStateFlow<String?>(
        if (isOfflineMode && preferencesManager != null) initialAppSettings.languageCode else null
    )
    private val _localAngleOverride = MutableStateFlow<String?>(
        if (isOfflineMode && preferencesManager != null) initialAppSettings.angleUnit else null
    )
    private val _localCurrencyOverride = MutableStateFlow<String?>(
        if (isOfflineMode && preferencesManager != null) initialAppSettings.defaultCurrency else null
    )

    private val _aiDraftPrompt = MutableStateFlow("")
    val aiDraftPrompt: StateFlow<String> = _aiDraftPrompt.asStateFlow()

    private val aiController = AiChatController(
        scope = viewModelScope,
        aiService = aiService,
        aiChatDao = localDatabase.aiChatDao(),
        aiCloudRepository = aiCloudRepository,
        isOfflineMode = isOfflineMode,
        currentUserId = currentUserId,
        isOnline = { networkMonitor.isOnline.value },
        getAngleUnit = { currentAngleUnit() },
        refreshTrial = { startIfUnstarted -> refreshAiTrialStatus(startIfUnstarted) },
        onToast = { emitToast(it) },
        checkInternetNow = { networkMonitor.checkConnectivityNow() },
        getLocalizedResources = { localizedRes() }
    )

    val aiConversations: StateFlow<List<AiConversationEntity>> = aiController.conversations
    val activeAiConversationId: StateFlow<String> = aiController.activeConversationId
    val aiMessages: StateFlow<List<AiChatMessage>> = aiController.messages
    val pendingAttachments: StateFlow<List<AiMediaAttachment>> = aiController.pendingAttachments
    val aiState: StateFlow<AiUiState> = aiController.aiState
    val aiReasoningMode: StateFlow<AiReasoningMode> = aiController.reasoningMode
    val aiPersonalization: StateFlow<AiPersonalizationConfig> = aiController.personalization

    private val _aiTrialStatus = MutableStateFlow(
        OfflineTrialStatus(
            isSignedIn = !isOfflineMode,
            userEmail = userEmail
        )
    )
    val aiTrialStatus: StateFlow<OfflineTrialStatus> = _aiTrialStatus.asStateFlow()

    private val _aiOpenTranslatorRequested = MutableStateFlow(false)
    val aiOpenTranslatorRequested: StateFlow<Boolean> = _aiOpenTranslatorRequested.asStateFlow()

    private val _translatorState = MutableStateFlow(TranslatorUiState())
    val translatorState: StateFlow<TranslatorUiState> = _translatorState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val recentTranslations: StateFlow<List<TranslationCacheEntity>> =
        localDatabase.translationCacheDao().observeRecent()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val userProfileState: StateFlow<UserProfile?> = if (isOfflineMode) {
        flowOf(
            UserProfile(
                userId = currentUserId,
                displayName = "Offline User",
                appearanceMode = "DARK",
                defaultCurrency = "USD",
                angleUnit = "DEG",
                languageCode = initialLanguageCode
            )
        ).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )
    } else {
        repository.observeUserProfile(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing profile", firestoreError ?: error)
                emit(null)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = null
            )
    }

    val appearanceMode: StateFlow<String> = MutableStateFlow(initialAppSettings.appearanceMode).also { flow ->
        viewModelScope.launch {
            userProfileState.collect { profile ->
                val resolved = _localAppearanceOverride.value
                    ?: profile?.appearanceMode
                    ?: initialAppSettings.appearanceMode
                flow.value = resolved
                if (!isOfflineMode && _localAppearanceOverride.value == null && profile != null) {
                    preferencesManager?.update { it.copy(appearanceMode = resolved) }
                }
            }
        }
        viewModelScope.launch {
            _localAppearanceOverride.collect { override ->
                if (override != null) {
                    flow.value = override
                }
            }
        }
    }

    val languageCode: StateFlow<String> = MutableStateFlow(LanguageManager.sanitizeCode(initialLanguageCode)).also { flow ->
        viewModelScope.launch {
            userProfileState.collect { profile ->
                val resolved = _localLanguageOverride.value
                    ?: profile?.languageCode?.takeIf { it.isNotBlank() }
                    ?: initialLanguageCode
                val sanitized = LanguageManager.sanitizeCode(resolved)
                flow.value = sanitized
                if (!isOfflineMode && _localLanguageOverride.value == null && profile?.languageCode?.isNotBlank() == true) {
                    preferencesManager?.update { it.copy(languageCode = sanitized) }
                }
            }
        }
        viewModelScope.launch {
            _localLanguageOverride.collect { override ->
                if (override != null) {
                    flow.value = LanguageManager.sanitizeCode(override)
                }
            }
        }
    }

    val historyState: StateFlow<UiState<List<CalculationRecord>>> = if (isOfflineMode) {
        localDatabase.localCalculationDao().observeAll()
            .map<List<LocalCalculationEntity>, UiState<List<CalculationRecord>>> { entities ->
                UiState.Success(entities.map { it.toRecord() })
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(lStr(R.string.history_read_local_err, "Failed to read local history.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    } else {
        repository.observeCalculations(currentUserId)
            .map<List<CalculationRecord>, UiState<List<CalculationRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing calculation history", rootError)
                emit(UiState.Error(lStr(R.string.history_read_cloud_err, "Failed to sync cloud history.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    init {
        refreshAiTrialStatus(startIfUnstarted = false)
        if (isOfflineMode && trialManager != null) {
            viewModelScope.launch {
                while (isActive) {
                    delay(30_000L)
                    refreshAiTrialStatus(startIfUnstarted = false)
                }
            }
        }
        if (!isOfflineMode) {
            viewModelScope.launch {
                val res = repository.ensureUserProfile(
                    defaultDisplayName = userDisplayName.ifBlank { userEmail.substringBefore("@").ifBlank { "World Tech User" } },
                    defaultLanguageCode = LanguageManager.sanitizeCode(initialLanguageCode),
                    defaultAppearanceMode = initialAppSettings.appearanceMode,
                    defaultCurrency = initialAppSettings.defaultCurrency,
                    defaultAngleUnit = initialAppSettings.angleUnit
                )
                if (res.isFailure) {
                    Log.w(TAG, "Profile initialization failed", res.exceptionOrNull())
                }
            }
        }
    }

    override fun onCleared() {
        networkMonitor.release()
        super.onCleared()
    }

    fun refreshAiTrialStatus(startIfUnstarted: Boolean = false): OfflineTrialStatus {
        val status = trialManager?.getStatus(
            isSignedIn = !isOfflineMode,
            userEmail = userEmail,
            startIfUnstarted = startIfUnstarted
        ) ?: OfflineTrialStatus(
            isSignedIn = !isOfflineMode,
            userEmail = userEmail
        )
        _aiTrialStatus.value = status
        return status
    }

    fun selectAiReasoningMode(mode: AiReasoningMode) {
        aiController.selectReasoningMode(mode)
    }

    fun saveAiPersonalization(config: AiPersonalizationConfig) {
        aiController.savePersonalization(config)
    }

    fun startNewAiConversation() {
        aiController.startNewConversation()
    }

    fun selectAiConversation(conversationId: String) {
        aiController.selectConversation(conversationId)
    }

    fun renameAiConversation(conversationId: String, newTitle: String) {
        aiController.renameConversation(conversationId, newTitle)
    }

    fun toggleArchiveAiConversation(conversationId: String, archived: Boolean) {
        aiController.toggleArchiveConversation(conversationId, archived)
    }

    fun deleteAiConversation(conversationId: String) {
        aiController.deleteConversation(conversationId)
    }

    fun selectDestination(dest: AppDestination) {
        if (dest == AppDestination.AI && isOfflineMode) {
            refreshAiTrialStatus(startIfUnstarted = true)
        }
        _destination.value = dest
    }

    fun openFinanceTrends() {
        val current = _destination.value
        if (current != AppDestination.FINANCE_TRENDS) {
            _trendsOrigin.value = current
        }
        _destination.value = AppDestination.FINANCE_TRENDS
    }

    fun navigateBackFromTrends() {
        val origin = _trendsOrigin.value
        _destination.value = if (origin == AppDestination.FINANCE_TRENDS) {
            AppDestination.TOOLS
        } else {
            origin
        }
    }

    fun openFinanceToolsSection() {
        _selectedToolSection.value = ToolSection.FINANCE
        _destination.value = AppDestination.TOOLS
    }

    fun openTranslatorTab() {
        if (isOfflineMode) {
            refreshAiTrialStatus(startIfUnstarted = true)
        }
        _aiOpenTranslatorRequested.value = true
        _destination.value = AppDestination.AI
    }

    fun consumeOpenTranslatorRequest() {
        _aiOpenTranslatorRequested.value = false
    }

    fun selectToolSection(section: ToolSection?) {
        _selectedToolSection.value = section
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openTool(tool: ToolDescriptor) {
        _activeTool.value = tool
    }

    fun closeTool() {
        _activeTool.value = null
    }

    fun toggleScientificMode(scientific: Boolean) {
        _calculatorState.update { it.copy(isScientific = scientific) }
    }

    fun currentAngleUnitString(): String {
        return _localAngleOverride.value ?: userProfileState.value?.angleUnit ?: "DEG"
    }

    private fun currentAngleUnit(): AngleUnit {
        return if (currentAngleUnitString() == "RAD") AngleUnit.RAD else AngleUnit.DEG
    }

    fun currentDefaultCurrency(): String {
        return _localCurrencyOverride.value
            ?: userProfileState.value?.defaultCurrency?.takeIf { it.length == 3 }
            ?: "USD"
    }

    private fun formatCalcNumber(value: Double): String {
        val cfg = appSettings.value
        return MathEvaluator.formatResult(
            value = value,
            maxDecimals = cfg.decimalPrecision,
            useGrouping = cfg.numberFormatting == NumberFormattingStyle.GROUPED
        )
    }

    fun appendToken(token: String) {
        _calculatorState.update { state ->
            val resetOnDigit = state.justCalculated && token.firstOrNull()?.let {
                it in '0'..'9' || it == '.' || it == '(' || it == 'π' || it == 'e'
            } == true
            val base = if (resetOnDigit) "" else state.expression
            val inserted = if (token == "Ans") MathEvaluator.formatResult(state.lastAnswer) else token
            val nextExpr = base + inserted
            recomputePreview(state.copy(expression = nextExpr, justCalculated = false, hasError = false))
        }
    }

    fun clearCalculator() {
        _calculatorState.update {
            it.copy(expression = "", previewResult = "0", justCalculated = false, hasError = false)
        }
    }

    fun deleteLastChar() {
        _calculatorState.update { state ->
            if (state.justCalculated) {
                state.copy(expression = "", previewResult = "0", justCalculated = false, hasError = false)
            } else {
                val next = state.expression.dropLast(1)
                recomputePreview(state.copy(expression = next, hasError = false))
            }
        }
    }

    fun toggleSign() {
        _calculatorState.update { state ->
            val next = if (state.expression.isBlank()) "-" else "(-1×(${state.expression}))"
            recomputePreview(state.copy(expression = next, justCalculated = false, hasError = false))
        }
    }

    fun evaluateAndSave() {
        val current = _calculatorState.value
        val expr = current.expression.trim()
        if (expr.isEmpty()) return

        try {
            val value = MathEvaluator.evaluate(expr, current.lastAnswer, currentAngleUnit())
            val formatted = formatCalcNumber(value)
            val rawPlainExpr = MathEvaluator.formatResult(value)
            _calculatorState.value = current.copy(
                expression = rawPlainExpr,
                previewResult = formatted,
                lastAnswer = value,
                justCalculated = true,
                hasError = false
            )

            if (appSettings.value.autoSaveHistory) {
                saveCalculationToCloud(
                    category = "CALCULATOR",
                    toolId = "scientific",
                    toolName = lStr(R.string.nav_calculator, "Calculator"),
                    expression = expr,
                    result = formatted
                )
            }
        } catch (_: Exception) {
            _calculatorState.update {
                it.copy(previewResult = lStr(R.string.calc_error_label, "Error"), hasError = true, justCalculated = false)
            }
            emitToast(lStr(R.string.calc_invalid_expr, "Invalid expression"))
        }
    }

    private fun recomputePreview(state: CalculatorUiState): CalculatorUiState {
        if (state.expression.isBlank()) {
            return state.copy(previewResult = "0", hasError = false)
        }
        return try {
            val value = MathEvaluator.evaluate(state.expression, state.lastAnswer, currentAngleUnit())
            state.copy(previewResult = formatCalcNumber(value), hasError = false)
        } catch (_: Exception) {
            state.copy(previewResult = "…", hasError = false)
        }
    }

    fun askAiAboutCurrentCalculation() {
        val calc = _calculatorState.value
        val expr = calc.expression.trim()
        val result = calc.previewResult.trim()
        val draft = if (expr.isNotEmpty() && !calc.hasError) {
            lStr(R.string.calc_ask_ai_solved, "Explain step by step and verify: $expr = $result", expr, result)
        } else {
            lStr(R.string.calc_ask_ai_help, "Help me with this calculation: $expr", expr)
        }
        _aiDraftPrompt.value = draft
        _destination.value = AppDestination.AI
    }

    fun consumeAiDraftPrompt() {
        _aiDraftPrompt.value = ""
    }

    fun addAiAttachment(attachment: AiMediaAttachment) {
        aiController.addAttachment(attachment)
    }

    fun removeAiAttachment(index: Int) {
        aiController.removeAttachment(index)
    }

    fun sendAiMessage(userPrompt: String, preferredLanguageLabel: String) {
        aiController.sendMessage(userPrompt, preferredLanguageLabel)
    }

    fun stopAiGeneration() {
        aiController.stopGeneration()
    }

    fun regenerateLastAiResponse(preferredLanguageLabel: String) {
        aiController.regenerateLastResponse(preferredLanguageLabel)
    }

    fun editAndResendAiMessage(
        messageId: String,
        newPromptText: String,
        preferredLanguageLabel: String
    ) {
        aiController.editAndResendMessage(messageId, newPromptText, preferredLanguageLabel)
    }

    fun clearAiChat() {
        aiController.startNewConversation()
    }

    // Translator actions
    fun updateTranslatorSource(code: String) {
        _translatorState.update { it.copy(sourceCode = code, errorMessage = null) }
    }

    fun updateTranslatorTarget(code: String) {
        _translatorState.update { it.copy(targetCode = code, customTargetLanguage = "", errorMessage = null) }
    }

    fun updateTranslatorCustomLanguage(name: String) {
        _translatorState.update { it.copy(customTargetLanguage = name, errorMessage = null) }
    }

    fun updateTranslatorInput(text: String) {
        _translatorState.update { it.copy(inputText = text, errorMessage = null) }
    }

    fun swapTranslatorLanguages() {
        _translatorState.update { state ->
            if (state.sourceCode == "auto") {
                state.copy(sourceCode = state.targetCode, targetCode = "en")
            } else {
                state.copy(sourceCode = state.targetCode, targetCode = state.sourceCode)
            }
        }
    }

    fun loadCachedTranslation(entry: TranslationCacheEntity) {
        _translatorState.update {
            it.copy(
                sourceCode = entry.sourceLangCode,
                targetCode = entry.targetLangCode,
                inputText = entry.sourceText,
                translatedText = entry.translatedText,
                pronunciationNote = entry.notes,
                fromOfflineCache = true,
                errorMessage = null
            )
        }
    }

    fun runTranslation() {
        refreshAiTrialStatus(startIfUnstarted = isOfflineMode)
        val state = _translatorState.value
        val cleaned = state.inputText.trim()
        if (cleaned.isEmpty()) return

        val sourceOption = LanguageManager.translatorLanguages.firstOrNull { it.code == state.sourceCode }
        val targetOption = LanguageManager.translatorLanguages.firstOrNull { it.code == state.targetCode }
        val customLang = state.customTargetLanguage.trim()

        val sourceLabel = if (state.sourceCode == "auto") {
            lStr(R.string.translator_auto_detected, "Auto-detected language")
        } else {
            "${sourceOption?.englishName ?: state.sourceCode} (${sourceOption?.nativeName ?: state.sourceCode})"
        }
        val targetLabel = if (customLang.isNotEmpty()) {
            customLang
        } else {
            "${targetOption?.englishName ?: state.targetCode} (${targetOption?.nativeName ?: state.targetCode})"
        }
        val targetCodeKey = if (customLang.isNotEmpty()) "custom:${customLang.lowercase()}" else state.targetCode

        viewModelScope.launch {
            _translatorState.update { it.copy(isTranslating = true, errorMessage = null, fromOfflineCache = false) }

            // Check live internet & Room cache first when offline
            if (!networkMonitor.checkConnectivityNow()) {
                val cached = localDatabase.translationCacheDao().findCached(
                    sourceLangCode = state.sourceCode,
                    targetLangCode = targetCodeKey,
                    query = cleaned
                )
                if (cached != null) {
                    _translatorState.update {
                        it.copy(
                            translatedText = cached.translatedText,
                            pronunciationNote = cached.notes,
                            isTranslating = false,
                            fromOfflineCache = true
                        )
                    }
                    return@launch
                }

                // Fallback to bundled offline phrasebook match if available
                val phraseMatch = OfflineCatalog.offlinePhrases.firstOrNull {
                    it.english.equals(cleaned, ignoreCase = true) ||
                        it.concept.equals(cleaned, ignoreCase = true)
                }
                if (phraseMatch != null && customLang.isEmpty()) {
                    val translated = phraseMatch.textFor(state.targetCode)
                    _translatorState.update {
                        it.copy(
                            translatedText = translated,
                            pronunciationNote = lStr(
                                R.string.translator_phrasebook_note,
                                "Offline Phrasebook • ${phraseMatch.concept}",
                                phraseMatch.concept
                            ),
                            isTranslating = false,
                            fromOfflineCache = true
                        )
                    }
                    return@launch
                }

                emitToast(lStr(R.string.ai_check_internet_toast, "Please check your internet connection to use cloud AI."))
                _translatorState.update {
                    it.copy(
                        isTranslating = false,
                        errorMessage = lStr(
                            R.string.translator_offline_uncached,
                            "No internet connection and this phrase is not cached yet. Browse Offline Phrasebook below or connect to translate live."
                        )
                    )
                }
                return@launch
            }

            try {
                val out = aiService.translateText(
                    text = cleaned,
                    sourceLanguageLabel = sourceLabel,
                    targetLanguageLabel = targetLabel
                )
                if (out.translatedText.isNotBlank()) {
                    val existingCached = localDatabase.translationCacheDao().findCached(
                        sourceLangCode = state.sourceCode,
                        targetLangCode = targetCodeKey,
                        query = cleaned
                    )
                    localDatabase.translationCacheDao().insert(
                        TranslationCacheEntity(
                            id = existingCached?.id ?: 0L,
                            sourceLangCode = state.sourceCode,
                            targetLangCode = targetCodeKey,
                            sourceLangName = sourceLabel,
                            targetLangName = targetLabel,
                            sourceText = cleaned,
                            translatedText = out.translatedText,
                            notes = out.pronunciationNote
                        )
                    )
                    _translatorState.update {
                        it.copy(
                            translatedText = out.translatedText,
                            pronunciationNote = out.pronunciationNote,
                            isTranslating = false,
                            fromOfflineCache = false,
                            errorMessage = null
                        )
                    }
                } else {
                    _translatorState.update {
                        it.copy(
                            isTranslating = false,
                            errorMessage = lStr(R.string.translator_empty_error, "Empty translation returned.")
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(
                    TAG,
                    "Translation failed (cause=${e.cause?.javaClass?.simpleName}: ${e.cause?.message})",
                    e
                )
                _translatorState.update {
                    it.copy(
                        isTranslating = false,
                        errorMessage = WorldtechAiService.formatUserErrorMessage(e, localizedRes())
                    )
                }
            }
        }
    }

    fun saveAiMessageToHistory(messageId: String, userQuestion: String, aiAnswer: String) {
        val summaryLine = aiAnswer.lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val aiToolTitle = lStr(R.string.nav_ai, "AI Assistant")
        val fallbackQuery = lStr(R.string.ai_untitled_chat, "AI Chat")
        viewModelScope.launch {
            if (isOfflineMode) {
                localDatabase.localCalculationDao().insert(
                    LocalCalculationEntity(
                        id = UUID.randomUUID().toString(),
                        category = "AI",
                        toolId = "gemini_ai",
                        toolName = aiToolTitle,
                        expression = userQuestion.ifBlank { fallbackQuery }.take(300),
                        result = summaryLine.ifBlank { aiAnswer }.take(200),
                        note = aiAnswer.take(300)
                    )
                )
                aiController.markMessageSavedToHistory(messageId)
                emitToast(lStr(R.string.toast_saved_offline, "Saved offline"))
            } else {
                val res = repository.addCalculation(
                    category = "AI",
                    toolId = "gemini_ai",
                    toolName = aiToolTitle,
                    expression = userQuestion.ifBlank { fallbackQuery }.take(300),
                    result = summaryLine.ifBlank { aiAnswer }.take(200),
                    note = aiAnswer.take(300)
                )
                if (res.isSuccess) {
                    aiController.markMessageSavedToHistory(messageId)
                    emitToast(lStr(R.string.ai_saved, "Saved to cloud history"))
                } else {
                    emitToast(
                        res.exceptionOrNull()?.localizedMessage
                            ?: lStr(R.string.toast_save_failed, "Failed to save AI answer")
                    )
                }
            }
        }
    }

    fun saveCalculationToCloud(
        category: String,
        toolId: String,
        toolName: String,
        expression: String,
        result: String,
        note: String? = null
    ) {
        viewModelScope.launch {
            if (isOfflineMode) {
                localDatabase.localCalculationDao().insert(
                    LocalCalculationEntity(
                        id = UUID.randomUUID().toString(),
                        category = category,
                        toolId = toolId,
                        toolName = toolName,
                        expression = expression.take(300),
                        result = result.take(200),
                        note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
                    )
                )
            } else {
                val res = repository.addCalculation(
                    category = category,
                    toolId = toolId,
                    toolName = toolName,
                    expression = expression,
                    result = result,
                    note = note
                )
                if (res.isFailure) {
                    localDatabase.localCalculationDao().insert(
                        LocalCalculationEntity(
                            id = UUID.randomUUID().toString(),
                            category = category,
                            toolId = toolId.trim().take(40),
                            toolName = toolName.trim().take(80),
                            expression = expression.take(300),
                            result = result.take(200),
                            note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
                        )
                    )
                    val detail = res.exceptionOrNull()?.localizedMessage ?: "error"
                    emitToast(
                        lStr(
                            R.string.toast_cloud_sync_failed,
                            "Saved locally; cloud sync failed: $detail",
                            detail
                        )
                    )
                }
            }
        }
    }

    fun deleteCalculation(calcId: String) {
        viewModelScope.launch {
            if (isOfflineMode) {
                localDatabase.localCalculationDao().deleteById(calcId)
                emitToast(lStr(R.string.toast_entry_deleted, "Entry deleted"))
            } else {
                val res = repository.deleteCalculation(currentUserId, calcId)
                if (res.isSuccess) {
                    emitToast(lStr(R.string.toast_entry_deleted, "Entry deleted"))
                } else {
                    emitToast(
                        res.exceptionOrNull()?.localizedMessage
                            ?: lStr(R.string.toast_delete_failed, "Failed to delete entry")
                    )
                }
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            if (isOfflineMode) {
                localDatabase.localCalculationDao().clearAll()
                emitToast(lStr(R.string.toast_local_history_cleared, "Local history cleared"))
            } else {
                val res = repository.clearCalculations(currentUserId)
                if (res.isSuccess) {
                    emitToast(lStr(R.string.toast_cloud_history_cleared, "Cloud history cleared"))
                } else {
                    emitToast(
                        res.exceptionOrNull()?.localizedMessage
                            ?: lStr(R.string.toast_clear_failed, "Failed to clear history")
                    )
                }
            }
        }
    }

    fun updateUserPreferences(
        appearanceMode: String,
        defaultCurrency: String,
        angleUnit: String,
        languageCode: String = this.languageCode.value
    ) {
        val cleanLang = LanguageManager.sanitizeCode(languageCode)
        _localAppearanceOverride.value = appearanceMode
        _localLanguageOverride.value = cleanLang
        _localAngleOverride.value = angleUnit
        _localCurrencyOverride.value = defaultCurrency
        preferencesManager?.update {
            it.copy(
                appearanceMode = appearanceMode,
                defaultCurrency = defaultCurrency,
                angleUnit = angleUnit,
                languageCode = cleanLang
            )
        }
        _calculatorState.update { recomputePreview(it) }
        if (isOfflineMode) {
            emitToast(lStr(R.string.toast_saved_device, "Saved on device"))
            return
        }
        viewModelScope.launch {
            val res = repository.updatePreferences(
                userId = currentUserId,
                appearanceMode = appearanceMode,
                defaultCurrency = defaultCurrency,
                angleUnit = angleUnit,
                languageCode = cleanLang,
                displayNameFallback = userDisplayName.ifBlank { userEmail.substringBefore("@").ifBlank { "World Tech User" } }
            )
            if (res.isSuccess) {
                emitToast(lStr(R.string.toast_prefs_synced, "Preferences synced to cloud"))
            } else {
                emitToast(
                    res.exceptionOrNull()?.localizedMessage
                        ?: lStr(R.string.toast_prefs_sync_failed, "Failed to sync preferences")
                )
            }
        }
    }

    fun updateExtendedAppSettings(newSettings: AppSettingsState) {
        preferencesManager?.update { newSettings }
        val updated = preferencesManager?.state?.value ?: newSettings
        _calculatorState.update { recomputePreview(it) }
        updateUserPreferences(
            appearanceMode = updated.appearanceMode,
            defaultCurrency = updated.defaultCurrency,
            angleUnit = updated.angleUnit,
            languageCode = updated.languageCode
        )
    }

    fun toggleAppUpdatesNotifications(enabled: Boolean) {
        preferencesManager?.update { it.copy(appUpdatesNotifications = enabled) }
    }

    fun toggleAnnouncementsNotifications(enabled: Boolean) {
        preferencesManager?.update { it.copy(announcementsNotifications = enabled) }
    }

    fun updateMonthlyBudgetTarget(target: Double) {
        val clean = if (target.isFinite() && target >= 0.0) target else 0.0
        preferencesManager?.update { it.copy(monthlyBudgetTarget = clean) }
    }

    fun refreshStorageStats() {
        _storageStats.value = preferencesManager?.inspectStorage() ?: StorageStats()
    }

    fun clearAppCache() {
        val freed = preferencesManager?.clearAppCache() ?: 0L
        refreshStorageStats()
        val label = _storageStats.value.formatBytes(freed)
        emitToast(lStr(R.string.toast_cache_cleared, "Cleared $label of cache", label))
    }

    fun clearTranslationCache() {
        viewModelScope.launch {
            localDatabase.translationCacheDao().clearAll()
            refreshStorageStats()
            emitToast(lStr(R.string.toast_translation_cache_cleared, "Offline translation cache cleared"))
        }
    }

    fun clearAllAiChats() {
        viewModelScope.launch {
            aiController.clearAllConversations()
            refreshStorageStats()
            emitToast(lStr(R.string.toast_ai_chats_cleared, "AI chat history cleared"))
        }
    }

    fun updateLanguageCode(newCode: String) {
        val profile = userProfileState.value
        updateUserPreferences(
            appearanceMode = appearanceMode.value,
            defaultCurrency = _localCurrencyOverride.value ?: profile?.defaultCurrency ?: "USD",
            angleUnit = _localAngleOverride.value ?: profile?.angleUnit ?: "DEG",
            languageCode = newCode
        )
    }

    fun toggleQuickAppearance() {
        val next = if (appearanceMode.value == "LIGHT") "DARK" else "LIGHT"
        val profile = userProfileState.value
        updateUserPreferences(
            appearanceMode = next,
            defaultCurrency = _localCurrencyOverride.value ?: profile?.defaultCurrency ?: "USD",
            angleUnit = _localAngleOverride.value ?: profile?.angleUnit ?: "DEG",
            languageCode = languageCode.value
        )
    }

    fun toggleAngleUnit() {
        val nextAngle = if (currentAngleUnitString() == "DEG") "RAD" else "DEG"
        val profile = userProfileState.value
        updateUserPreferences(
            appearanceMode = appearanceMode.value,
            defaultCurrency = _localCurrencyOverride.value ?: profile?.defaultCurrency ?: "USD",
            angleUnit = nextAngle,
            languageCode = languageCode.value
        )
    }

    fun exportHistoryCsv(context: Context) {
        val exportRes = LanguageManager.createLocalizedResources(context, languageCode.value).first
        val state = historyState.value
        val records = (state as? UiState.Success)?.data.orEmpty()
        if (records.isEmpty()) {
            emitToast(exportRes.getString(R.string.toast_no_export))
            return
        }

        val isoFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        val csv = buildString {
            appendLine("Category,Tool,Expression,Result,Note,Timestamp")
            records.forEach { rec ->
                val ts = rec.createdAt?.toDate()?.let { isoFormatter.format(it) } ?: ""
                val row = listOf(
                    rec.category,
                    rec.toolName,
                    rec.expression,
                    rec.result,
                    rec.note.orEmpty(),
                    ts
                ).joinToString(",") { cell ->
                    val safeCell = neutralizeCsvFormula(cell)
                    "\"" + safeCell.replace("\"", "\"\"") + "\""
                }
                appendLine(row)
            }
        }

        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "world-tech-calculator-history.csv")
            file.writeText(csv)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, exportRes.getString(R.string.export_csv_subject))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(shareIntent, exportRes.getString(R.string.export_csv_chooser))
            )
        } catch (e: Exception) {
            Log.e(TAG, "CSV export failed: ${e::class.java.simpleName}")
            emitToast(exportRes.getString(R.string.toast_export_failed, e::class.java.simpleName))
        }
    }

    private fun neutralizeCsvFormula(raw: String): String {
        val trimmed = raw.trimStart()
        if (trimmed.isEmpty()) return raw
        val startsWithTabOrCr = raw[0] == '\t' || raw[0] == '\r'
        val startsWithFormulaChar = trimmed[0] == '=' || trimmed[0] == '+' || trimmed[0] == '-' || trimmed[0] == '@'
        val isPlainNumber = PLAIN_NUMBER_REGEX.matches(trimmed)
        return if (startsWithTabOrCr || (startsWithFormulaChar && !isPlainNumber)) {
            "'$raw"
        } else {
            raw
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    companion object {
        const val OFFLINE_USER_ID = "offline_guest"
        private const val TAG = "WorldTechCalcVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
        private val PLAIN_NUMBER_REGEX = Regex("^-?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?$")
    }
}

package com.example.ui.state

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.NovaCalcRepository
import com.example.data.model.CalculationRecord
import com.example.data.model.ToolDescriptor
import com.example.data.model.UserProfile
import com.example.domain.math.AngleUnit
import com.example.domain.math.MathEvaluator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CalculatorUiState(
    val expression: String = "",
    val previewResult: String = "0",
    val lastAnswer: Double = 0.0,
    val isScientific: Boolean = false,
    val justCalculated: Boolean = false,
    val hasError: Boolean = false
)

enum class AppDestination(val title: String, val subtitle: String) {
    CALCULATOR("Calculator", "Fast, clear answers for everyday math."),
    CONVERTERS("Converters", "Convert measurements with clear unit definitions."),
    FINANCE("Finance", "Useful estimates for everyday money decisions."),
    TOOLS("More tools", "Dates, percentages, computing, and everyday utilities."),
    HISTORY("History", "Cloud-synced history & CSV export.")
}

class NovaCalcViewModel(
    private val repository: NovaCalcRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String
) : ViewModel() {

    private val _destination = MutableStateFlow(AppDestination.CALCULATOR)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTool = MutableStateFlow<ToolDescriptor?>(null)
    val activeTool: StateFlow<ToolDescriptor?> = _activeTool.asStateFlow()

    private val _calculatorState = MutableStateFlow(CalculatorUiState())
    val calculatorState: StateFlow<CalculatorUiState> = _calculatorState.asStateFlow()

    private val _localAppearanceOverride = MutableStateFlow<String?>(null)

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    val userProfileState: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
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

    val appearanceMode: StateFlow<String> = MutableStateFlow("DARK").also { flow ->
        viewModelScope.launch {
            userProfileState.collect { profile ->
                flow.value = _localAppearanceOverride.value ?: profile?.appearanceMode ?: "DARK"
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

    val historyState: StateFlow<UiState<List<CalculationRecord>>> =
        repository.observeCalculations(currentUserId)
            .map<List<CalculationRecord>, UiState<List<CalculationRecord>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing calculation history", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync cloud history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(
                userDisplayName.ifBlank { userEmail.substringBefore("@").ifBlank { "Nova User" } }
            )
            if (res.isFailure) {
                Log.w(TAG, "Profile initialization failed", res.exceptionOrNull())
            }
        }
    }

    fun selectDestination(dest: AppDestination) {
        _destination.value = dest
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

    private fun currentAngleUnit(): AngleUnit {
        return if (userProfileState.value?.angleUnit == "RAD") AngleUnit.RAD else AngleUnit.DEG
    }

    fun currentDefaultCurrency(): String {
        return userProfileState.value?.defaultCurrency?.takeIf { it.length == 3 } ?: "USD"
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
            val formatted = MathEvaluator.formatResult(value)
            _calculatorState.value = current.copy(
                expression = "$expr =",
                previewResult = formatted,
                lastAnswer = value,
                justCalculated = true,
                hasError = false
            )
            // Keep formatted answer as next base when operator is pressed
            _calculatorState.update { it.copy(expression = formatted) }

            saveCalculationToCloud(
                category = "CALCULATOR",
                toolId = "scientific",
                toolName = "Calculator",
                expression = expr,
                result = formatted
            )
        } catch (e: Exception) {
            _calculatorState.update {
                it.copy(previewResult = "Error", hasError = true, justCalculated = false)
            }
            emitToast(e.message ?: "Invalid expression")
        }
    }

    private fun recomputePreview(state: CalculatorUiState): CalculatorUiState {
        if (state.expression.isBlank()) {
            return state.copy(previewResult = "0", hasError = false)
        }
        return try {
            val value = MathEvaluator.evaluate(state.expression, state.lastAnswer, currentAngleUnit())
            state.copy(previewResult = MathEvaluator.formatResult(value), hasError = false)
        } catch (_: Exception) {
            state.copy(previewResult = "…", hasError = false)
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
            val res = repository.addCalculation(
                category = category,
                toolId = toolId,
                toolName = toolName,
                expression = expression,
                result = result,
                note = note
            )
            if (res.isFailure) {
                emitToast("Saved locally in session; cloud sync failed: ${res.exceptionOrNull()?.localizedMessage ?: "unknown error"}")
            }
        }
    }

    fun deleteCalculation(calcId: String) {
        viewModelScope.launch {
            val res = repository.deleteCalculation(currentUserId, calcId)
            if (res.isSuccess) {
                emitToast("Entry deleted")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to delete entry")
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            val res = repository.clearCalculations(currentUserId)
            if (res.isSuccess) {
                emitToast("Cloud history cleared")
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to clear history")
            }
        }
    }

    fun updateUserPreferences(
        appearanceMode: String,
        defaultCurrency: String,
        angleUnit: String
    ) {
        _localAppearanceOverride.value = appearanceMode
        viewModelScope.launch {
            val res = repository.updatePreferences(
                userId = currentUserId,
                appearanceMode = appearanceMode,
                defaultCurrency = defaultCurrency,
                angleUnit = angleUnit
            )
            if (res.isSuccess) {
                emitToast("Preferences synced to cloud")
                // Re-evaluate calculator preview if angle unit changed
                _calculatorState.update { recomputePreview(it) }
            } else {
                emitToast(res.exceptionOrNull()?.localizedMessage ?: "Failed to update preferences")
            }
        }
    }

    fun toggleQuickAppearance() {
        val next = if (appearanceMode.value == "LIGHT") "DARK" else "LIGHT"
        val profile = userProfileState.value
        updateUserPreferences(
            appearanceMode = next,
            defaultCurrency = profile?.defaultCurrency ?: "USD",
            angleUnit = profile?.angleUnit ?: "DEG"
        )
    }

    fun toggleAngleUnit() {
        val profile = userProfileState.value
        val nextAngle = if ((profile?.angleUnit ?: "DEG") == "DEG") "RAD" else "DEG"
        updateUserPreferences(
            appearanceMode = appearanceMode.value,
            defaultCurrency = profile?.defaultCurrency ?: "USD",
            angleUnit = nextAngle
        )
    }

    fun exportHistoryCsv(context: Context) {
        val state = historyState.value
        val records = (state as? UiState.Success)?.data.orEmpty()
        if (records.isEmpty()) {
            emitToast("No calculations to export yet")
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
                    "\"" + cell.replace("\"", "\"\"") + "\""
                }
                appendLine(row)
            }
        }

        try {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "nova-calc-history.csv")
            file.writeText(csv)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Nova Calc Calculation History")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export CSV history"))
        } catch (e: Exception) {
            Log.e(TAG, "CSV export failed", e)
            emitToast("Unable to export CSV: ${e.localizedMessage ?: "error"}")
        }
    }

    fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private companion object {
        const val TAG = "NovaCalcVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

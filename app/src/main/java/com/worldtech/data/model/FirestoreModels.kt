package com.worldtech.data.model

import androidx.annotation.Keep
import com.worldtech.data.ai.AiModelChoice
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.ai.AiResponseLength
import com.worldtech.data.ai.AiResponseStyle
import com.worldtech.util.LanguageManager
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val appearanceMode: String = "DARK",
    val defaultCurrency: String = "USD",
    val angleUnit: String = "DEG",
    val languageCode: String = "SYSTEM",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeCurrency = defaultCurrency.trim().uppercase()
            .takeIf { CURRENCY_REGEX.matches(it) } ?: "USD"
        return mapOf(
            "userId" to userId,
            "displayName" to displayName.trim().take(80),
            "appearanceMode" to appearanceMode.takeIf { it in ALLOWED_APPEARANCE }.orEmpty().ifEmpty { "DARK" },
            "defaultCurrency" to safeCurrency,
            "angleUnit" to angleUnit.takeIf { it in ALLOWED_ANGLE }.orEmpty().ifEmpty { "DEG" },
            "languageCode" to LanguageManager.sanitizeCode(languageCode),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    companion object {
        val ALLOWED_APPEARANCE = setOf("SYSTEM", "DARK", "LIGHT")
        val ALLOWED_ANGLE = setOf("DEG", "RAD")
        private val CURRENCY_REGEX = Regex("^[A-Z]{3}$")
    }
}

@Keep
@IgnoreExtraProperties
data class CalculationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "CALCULATOR",
    val toolId: String = "",
    val toolName: String = "",
    val expression: String = "",
    val result: String = "",
    val note: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val safeCategory = category.takeIf { it in ALLOWED_CATEGORIES } ?: "CALCULATOR"
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "category" to safeCategory,
            "toolId" to toolId.trim().ifBlank { "tool" }.take(40),
            "toolName" to toolName.trim().ifBlank { "Calculator" }.take(80),
            "expression" to expression.trim().ifBlank { "-" }.take(300),
            "result" to result.trim().ifBlank { "-" }.take(200),
            "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    companion object {
        val ALLOWED_CATEGORIES = setOf("CALCULATOR", "CONVERTER", "FINANCE", "UTILITY", "AI")
    }
}

@Keep
@IgnoreExtraProperties
data class AiUserPreferences(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelChoice: String = AiModelChoice.AUTO.name,
    val defaultMode: String = AiReasoningMode.QUICK_ANSWER.name,
    val responseLength: String = AiResponseLength.BALANCED.name,
    val responseStyle: String = AiResponseStyle.STRUCTURED.name,
    val memoryEnabled: Boolean = true,
    val autoVerifyMath: Boolean = true,
    val ttsAutoSpeak: Boolean = false,
    val memoryNotes: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toPersonalizationConfig(): AiPersonalizationConfig = AiPersonalizationConfig(
        modelChoice = AiModelChoice.fromWireName(modelChoice),
        defaultMode = AiReasoningMode.fromWireName(defaultMode),
        responseLength = AiResponseLength.fromWireName(responseLength),
        responseStyle = AiResponseStyle.fromWireName(responseStyle),
        memoryEnabled = memoryEnabled,
        autoVerifyMath = autoVerifyMath,
        ttsAutoSpeak = ttsAutoSpeak,
        memoryNotes = memoryNotes.map { it.trim() }.filter { it.isNotEmpty() }.take(30)
    )

    fun toCreateMap(): Map<String, Any> {
        val safeModel = AiModelChoice.entries.firstOrNull { it.name == modelChoice.trim().uppercase() }?.name
            ?: AiModelChoice.AUTO.name
        val safeMode = AiReasoningMode.fromWireName(defaultMode).name
        val safeLength = AiResponseLength.fromWireName(responseLength).name
        val safeStyle = AiResponseStyle.fromWireName(responseStyle).name
        return mapOf(
            "userId" to userId,
            "modelChoice" to safeModel,
            "defaultMode" to safeMode,
            "responseLength" to safeLength,
            "responseStyle" to safeStyle,
            "memoryEnabled" to memoryEnabled,
            "autoVerifyMath" to autoVerifyMath,
            "ttsAutoSpeak" to ttsAutoSpeak,
            "memoryNotes" to memoryNotes.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(30),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun toUpdateMap(): Map<String, Any> {
        val safeModel = AiModelChoice.entries.firstOrNull { it.name == modelChoice.trim().uppercase() }?.name
            ?: AiModelChoice.AUTO.name
        val safeMode = AiReasoningMode.fromWireName(defaultMode).name
        val safeLength = AiResponseLength.fromWireName(responseLength).name
        val safeStyle = AiResponseStyle.fromWireName(responseStyle).name
        return mapOf(
            "modelChoice" to safeModel,
            "defaultMode" to safeMode,
            "responseLength" to safeLength,
            "responseStyle" to safeStyle,
            "memoryEnabled" to memoryEnabled,
            "autoVerifyMath" to autoVerifyMath,
            "ttsAutoSpeak" to ttsAutoSpeak,
            "memoryNotes" to memoryNotes.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(30),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AiConversationRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Chat",
    val mode: String = AiReasoningMode.QUICK_ANSWER.name,
    val archived: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "title" to title.trim().ifBlank { "New Chat" }.take(120),
        "mode" to AiReasoningMode.fromWireName(mode).name,
        "archived" to archived,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class AiMessageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val text: String = "",
    val engineLabel: String = "",
    val modelId: String = "",
    val citationsJson: String = "[]",
    val executedCodeJson: String = "[]",
    val attachmentNamesJson: String = "[]",
    val verificationNote: String = "",
    val savedToHistory: Boolean = false,
    val clientOrderMillis: Long = System.currentTimeMillis(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "conversationId" to conversationId.take(128),
        "role" to if (role == "model") "model" else "user",
        "text" to text.trim().ifBlank { "(empty)" }.take(20_000),
        "engineLabel" to engineLabel.take(120),
        "modelId" to modelId.take(64),
        "citationsJson" to citationsJson.take(12_000),
        "executedCodeJson" to executedCodeJson.take(12_000),
        "attachmentNamesJson" to attachmentNamesJson.take(1_000),
        "verificationNote" to verificationNote.take(1_000),
        "savedToHistory" to savedToHistory,
        "clientOrderMillis" to clientOrderMillis.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

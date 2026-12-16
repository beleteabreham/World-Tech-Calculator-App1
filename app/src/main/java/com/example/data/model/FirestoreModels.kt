package com.example.data.model

import androidx.annotation.Keep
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
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(80),
        "appearanceMode" to appearanceMode.takeIf { it in ALLOWED_APPEARANCE } .orEmpty().ifEmpty { "DARK" },
        "defaultCurrency" to defaultCurrency.uppercase().take(3).padEnd(3, 'D'),
        "angleUnit" to angleUnit.takeIf { it in ALLOWED_ANGLE }.orEmpty().ifEmpty { "DEG" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    companion object {
        val ALLOWED_APPEARANCE = setOf("SYSTEM", "DARK", "LIGHT")
        val ALLOWED_ANGLE = setOf("DEG", "RAD")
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
        val raw = mutableMapOf<String, Any?>(
            "userId" to userId,
            "category" to category,
            "toolId" to toolId.take(40),
            "toolName" to toolName.take(80),
            "expression" to expression.take(300),
            "result" to result.take(200),
            "note" to note?.trim()?.takeIf { it.isNotEmpty() }?.take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

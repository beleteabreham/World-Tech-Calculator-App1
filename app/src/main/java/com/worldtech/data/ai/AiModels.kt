package com.worldtech.data.ai

import android.graphics.Bitmap
import androidx.annotation.StringRes
import com.worldtech.R
import com.google.firebase.ai.type.ThinkingLevel
import org.json.JSONArray
import org.json.JSONObject

enum class AiReasoningMode(
    val shortLabel: String,
    val badgeTitle: String,
    val description: String,
    @StringRes val shortLabelRes: Int,
    @StringRes val badgeTitleRes: Int,
    @StringRes val descriptionRes: Int
) {
    AUTO_MODE(
        shortLabel = "Auto",
        badgeTitle = "Auto Mode",
        description = "Automatically selects the best speed, reasoning depth, and math verification",
        shortLabelRes = R.string.ai_mode_auto,
        badgeTitleRes = R.string.ai_mode_auto,
        descriptionRes = R.string.ai_mode_desc_auto
    ),
    QUICK_ANSWER(
        shortLabel = "Quick",
        badgeTitle = "Quick Answer",
        description = "Fast, direct explanations and everyday solutions",
        shortLabelRes = R.string.ai_mode_quick,
        badgeTitleRes = R.string.ai_mode_quick,
        descriptionRes = R.string.ai_mode_desc_quick
    ),
    DEEP_THINKING(
        shortLabel = "Deep Think",
        badgeTitle = "Deep Thinking",
        description = "Step-by-step reasoning, fact checks, and verification",
        shortLabelRes = R.string.ai_mode_deep_thinking,
        badgeTitleRes = R.string.ai_mode_deep_thinking,
        descriptionRes = R.string.ai_mode_desc_deep
    ),
    DEEP_RESEARCH(
        shortLabel = "Research",
        badgeTitle = "Deep Research",
        description = "In-depth multi-angle analysis and structured synthesis",
        shortLabelRes = R.string.ai_mode_deep_research,
        badgeTitleRes = R.string.ai_mode_deep_research,
        descriptionRes = R.string.ai_mode_desc_research
    ),
    EXPERT_MODE(
        shortLabel = "Expert",
        badgeTitle = "Expert Mode",
        description = "STEM proofs, engineering code, and live Python calculation",
        shortLabelRes = R.string.ai_mode_expert,
        badgeTitleRes = R.string.ai_mode_expert,
        descriptionRes = R.string.ai_mode_desc_expert
    );

    companion object {
        fun fromWireName(raw: String?): AiReasoningMode {
            val upper = raw?.trim()?.uppercase().orEmpty()
            entries.firstOrNull { it.name == upper }?.let { return it }
            return when (upper) {
                "SMART", "STUDY_TUTOR" -> QUICK_ANSWER
                "DEEP_MATH", "FINANCE_PRO" -> DEEP_THINKING
                "CODE_TECH" -> EXPERT_MODE
                "AUTO" -> AUTO_MODE
                else -> AUTO_MODE
            }
        }
    }
}

enum class AiModelChoice(
    val displayName: String,
    val subtitle: String,
    @StringRes val displayNameRes: Int,
    @StringRes val subtitleRes: Int,
    val modelId: String?,
    val isAvailable: Boolean,
    val requiresBilling: Boolean,
    val isOpenAi: Boolean = false
) {
    AUTO(
        displayName = "Auto Mode",
        subtitle = "Automatically chooses the best AI model for your task",
        displayNameRes = R.string.ai_model_auto_name,
        subtitleRes = R.string.ai_model_auto_desc,
        modelId = null,
        isAvailable = true,
        requiresBilling = false
    ),
    GEMINI_4_HYDROGEN(
        displayName = "Gemini 4 Hydrogen",
        subtitle = "Flagship balanced intelligence for reasoning, STEM & multimodal",
        displayNameRes = R.string.ai_model_hydrogen_name,
        subtitleRes = R.string.ai_model_hydrogen_desc,
        modelId = "gemini-4-hydrogen",
        isAvailable = true,
        requiresBilling = false
    ),
    GEMINI_3_8_FLASH(
        displayName = "Gemini 3.8 Flash",
        subtitle = "High-speed general & multimodal analysis",
        displayNameRes = R.string.ai_model_flash_name,
        subtitleRes = R.string.ai_model_flash_desc,
        modelId = "gemini-3.8-flash",
        isAvailable = true,
        requiresBilling = false
    ),
    GEMINI_3_5_FLASH_LITE(
        displayName = "Gemini 3.5 Flash-Lite",
        subtitle = "Ultra-fast responses for quick Q&A and summaries",
        displayNameRes = R.string.ai_model_flash_lite_name,
        subtitleRes = R.string.ai_model_flash_lite_desc,
        modelId = "gemini-3.5-flash-lite",
        isAvailable = true,
        requiresBilling = false
    ),
    GEMINI_4_ARGON(
        displayName = "Gemini 4 Argon (Pro)",
        subtitle = "Maximum frontier reasoning (Requires Firebase Blaze billing)",
        displayNameRes = R.string.ai_model_argon_name,
        subtitleRes = R.string.ai_model_argon_desc,
        modelId = "gemini-4-argon",
        isAvailable = true,
        requiresBilling = true
    ),
    OPENAI_GPT_4O(
        displayName = "OpenAI GPT-4o",
        subtitle = "High-accuracy multimodal OpenAI model (Requires OPENAI_API_KEY)",
        displayNameRes = R.string.ai_model_gpt4o_name,
        subtitleRes = R.string.ai_model_gpt4o_desc,
        modelId = "gpt-4o",
        isAvailable = OpenAiService.isConfigured(),
        requiresBilling = true,
        isOpenAi = true
    ),
    OPENAI_GPT_4O_MINI(
        displayName = "OpenAI GPT-4o Mini",
        subtitle = "Fast OpenAI model (Requires OPENAI_API_KEY)",
        displayNameRes = R.string.ai_model_gpt4o_mini_name,
        subtitleRes = R.string.ai_model_gpt4o_mini_desc,
        modelId = "gpt-4o-mini",
        isAvailable = OpenAiService.isConfigured(),
        requiresBilling = true,
        isOpenAi = true
    );

    companion object {
        fun selectableChoices(): List<AiModelChoice> = entries.filter { it.isAvailable }

        fun fromWireName(raw: String?): AiModelChoice {
            val upper = raw?.trim()?.uppercase().orEmpty()
            return entries.firstOrNull { it.name == upper && it.isAvailable } ?: AUTO
        }
    }
}

enum class AiResponseLength(
    val label: String,
    val instruction: String,
    @StringRes val labelRes: Int
) {
    CONCISE("Concise", "Keep answers brief, high-signal, and scannable on mobile.", R.string.ai_len_concise),
    BALANCED("Balanced", "Give a clear, well-structured explanation with key steps and summary.", R.string.ai_len_balanced),
    DETAILED("Detailed", "Provide thorough step-by-step reasoning, edge cases, and practical examples.", R.string.ai_len_detailed);

    companion object {
        fun fromWireName(raw: String?): AiResponseLength =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: BALANCED
    }
}

enum class AiResponseStyle(
    val label: String,
    val instruction: String,
    @StringRes val labelRes: Int
) {
    STRUCTURED("Structured", "Use clean headings, bullet points, and highlighted final answers.", R.string.ai_style_structured),
    NATURAL("Conversational", "Respond naturally and warmly while staying precise and factual.", R.string.ai_style_natural),
    TECHNICAL("Technical", "Use exact formal notation, production-grade code, and complexity/precision notes.", R.string.ai_style_technical),
    TUTOR("Study Tutor", "Teach intuition first, walk through steps clearly, and include a quick practice check.", R.string.ai_style_tutor);

    companion object {
        fun fromWireName(raw: String?): AiResponseStyle =
            entries.firstOrNull { it.name == raw?.trim()?.uppercase() } ?: STRUCTURED
    }
}

enum class AiTaskIntent(
    val label: String,
    @StringRes val labelRes: Int
) {
    WEB_RESEARCH("Research & Synthesis", R.string.ai_intent_research),
    CODING_STEM("Coding & Engineering", R.string.ai_intent_coding),
    MATH_FINANCE("Math & Quantitative", R.string.ai_intent_math),
    MULTIMODAL_DOC("Vision & Document Analysis", R.string.ai_intent_multimodal),
    MULTILINGUAL("Multilingual Assistance", R.string.ai_intent_multilingual),
    GENERAL_QA("General Knowledge", R.string.ai_intent_general)
}

data class AiPersonalizationConfig(
    val modelChoice: AiModelChoice = AiModelChoice.AUTO,
    val defaultMode: AiReasoningMode = AiReasoningMode.AUTO_MODE,
    val responseLength: AiResponseLength = AiResponseLength.BALANCED,
    val responseStyle: AiResponseStyle = AiResponseStyle.STRUCTURED,
    val memoryEnabled: Boolean = true,
    val autoVerifyMath: Boolean = true,
    val ttsAutoSpeak: Boolean = false,
    val memoryNotes: List<String> = emptyList()
)

data class AiMediaAttachment(
    val displayName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val extractedText: String? = null,
    val previewBitmap: Bitmap? = null,
    val isImage: Boolean = mimeType.startsWith("image/")
)

data class AiGroundingCitation(
    val title: String,
    val uri: String
)

data class AiExecutedCodeBlock(
    val language: String,
    val code: String,
    val output: String,
    val outcome: String
)

data class AiGenerationResult(
    val text: String,
    val modelId: String,
    val providerLabel: String,
    val taskIntent: AiTaskIntent,
    val citations: List<AiGroundingCitation> = emptyList(),
    val searchSuggestionsHtml: String? = null,
    val executedCodeBlocks: List<AiExecutedCodeBlock> = emptyList(),
    val verificationNote: String? = null
)

data class AiTranslationOutput(
    val translatedText: String,
    val pronunciationNote: String
)

data class AiModelAttemptSpec(
    val modelId: String,
    val thinkingLevel: ThinkingLevel,
    val timeoutMs: Long,
    val enableCodeExecution: Boolean
)

object AiJsonCodec {
    fun encodeStringList(items: List<String>): String {
        if (items.isEmpty()) return "[]"
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decodeStringList(json: String?): List<String> {
        if (json.isNullOrBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).takeIf { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeCitations(items: List<AiGroundingCitation>): String {
        if (items.isEmpty()) return "[]"
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(JSONObject().apply {
                put("title", c.title)
                put("uri", c.uri)
            })
        }
        return arr.toString()
    }

    fun decodeCitations(json: String?): List<AiGroundingCitation> {
        if (json.isNullOrBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val uri = obj.optString("uri").trim()
                if (uri.isBlank()) return@mapNotNull null
                AiGroundingCitation(
                    title = obj.optString("title").ifBlank { uri },
                    uri = uri
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeCodeBlocks(items: List<AiExecutedCodeBlock>): String {
        if (items.isEmpty()) return "[]"
        val arr = JSONArray()
        items.forEach { b ->
            arr.put(JSONObject().apply {
                put("language", b.language)
                put("code", b.code)
                put("output", b.output)
                put("outcome", b.outcome)
            })
        }
        return arr.toString()
    }

    fun decodeCodeBlocks(json: String?): List<AiExecutedCodeBlock> {
        if (json.isNullOrBlank() || json == "[]") return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val code = obj.optString("code")
                val output = obj.optString("output")
                if (code.isBlank() && output.isBlank()) return@mapNotNull null
                AiExecutedCodeBlock(
                    language = obj.optString("language").ifBlank { "PYTHON" },
                    code = code,
                    output = output,
                    outcome = obj.optString("outcome")
                )
            }
        }.getOrDefault(emptyList())
    }
}

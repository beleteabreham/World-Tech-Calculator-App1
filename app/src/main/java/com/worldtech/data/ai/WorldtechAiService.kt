package com.worldtech.data.ai

import android.content.res.Resources
import android.util.Log
import com.worldtech.R
import com.worldtech.domain.math.AngleUnit
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.UnknownException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeoutException
import javax.net.ssl.SSLException

class WorldtechAiService {

    private data class ModelCacheKey(
        val modelId: String,
        val thinkingLevel: ThinkingLevel,
        val enableCodeExecution: Boolean,
        val systemText: String
    )

    private class FirstTokenTimeoutException(timeoutMs: Long) :
        IOException("AI model produced no response within ${timeoutMs}ms")

    private val modelCacheLock = Any()
    private val modelCache = object : LinkedHashMap<ModelCacheKey, GenerativeModel>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<ModelCacheKey, GenerativeModel>?): Boolean {
            return size > MAX_CACHED_MODELS
        }
    }

    private fun createConfiguredModel(
        spec: AiModelAttemptSpec,
        systemInstruction: Content,
        allowCodeExecutionTool: Boolean
    ): GenerativeModel {
        val safeLevel = AiModelRouter.safeThinkingLevel(spec.modelId, spec.thinkingLevel)
        val useCodeExec = spec.enableCodeExecution && allowCodeExecutionTool
        val sysKeyText = systemInstruction.parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }
        val cacheKey = ModelCacheKey(
            modelId = spec.modelId,
            thinkingLevel = safeLevel,
            enableCodeExecution = useCodeExec,
            systemText = sysKeyText
        )
        synchronized(modelCacheLock) {
            modelCache[cacheKey]?.let { return it }
        }

        val tools = buildList {
            if (useCodeExec) {
                add(Tool.codeExecution())
            }
        }
        val created = if (tools.isNotEmpty()) {
            Firebase.ai.generativeModel(
                modelName = spec.modelId,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = safeLevel
                    }
                },
                tools = tools,
                systemInstruction = systemInstruction
            )
        } else {
            Firebase.ai.generativeModel(
                modelName = spec.modelId,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = safeLevel
                    }
                },
                systemInstruction = systemInstruction
            )
        }
        synchronized(modelCacheLock) {
            modelCache[cacheKey] = created
        }
        return created
    }

    private fun isTransientAiFailure(e: Exception): Boolean = companionIsTransientAiFailure(e)

    private suspend fun executeWithAttemptSpec(
        spec: AiModelAttemptSpec,
        systemInstruction: Content,
        allowCodeExecutionTool: Boolean,
        history: List<Content>,
        turnContent: Content,
        preferUnary: Boolean = false,
        onPartialText: (String) -> Unit
    ): Pair<String, ExtractedResponseMetadata> {
        val model = createConfiguredModel(spec, systemInstruction, allowCodeExecutionTool)
        val collectedResponses = mutableListOf<GenerateContentResponse>()
        val accumulatedText = StringBuilder()

        if (preferUnary) {
            val response = if (history.isEmpty()) {
                model.generateContent(turnContent)
            } else {
                model.startChat(history = history).sendMessage(turnContent)
            }
            val unaryText = response.text.orEmpty()
            if (unaryText.isNotEmpty()) {
                onPartialText(unaryText)
            }
            return unaryText to AiResponseParser.extractMetadata(listOf(response))
        }

        val hasTools = spec.enableCodeExecution && allowCodeExecutionTool
        val firstTokenTimeoutMs = if (hasTools) TOOL_FIRST_TOKEN_TIMEOUT_MS else FAST_FIRST_TOKEN_TIMEOUT_MS

        try {
            val stream = if (history.isEmpty()) {
                model.generateContentStream(turnContent)
            } else {
                model.startChat(history = history).sendMessageStream(turnContent)
            }
            var lastEmitNs = 0L
            var hasFirstToken = false
            coroutineScope {
                val watchdogJob = launch {
                    delay(firstTokenTimeoutMs)
                    if (!hasFirstToken) {
                        throw FirstTokenTimeoutException(firstTokenTimeoutMs)
                    }
                }
                try {
                    stream.collect { chunk ->
                        collectedResponses.add(chunk)
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            if (!hasFirstToken) {
                                hasFirstToken = true
                                watchdogJob.cancel()
                            }
                            accumulatedText.append(delta)
                            val nowNs = System.nanoTime()
                            if (nowNs - lastEmitNs >= STREAM_EMIT_INTERVAL_NS) {
                                lastEmitNs = nowNs
                                onPartialText(accumulatedText.toString())
                            }
                        }
                    }
                } finally {
                    watchdogJob.cancel()
                }
            }
            if (accumulatedText.isNotEmpty()) {
                onPartialText(accumulatedText.toString())
            }
            val metadata = AiResponseParser.extractMetadata(collectedResponses)
            val textOut = accumulatedText.toString().ifBlank {
                // If only code execution text parts were returned, synthesize readable text
                buildString {
                    metadata.executedCodeBlocks.forEach { block ->
                        if (block.output.isNotBlank()) {
                            appendLine("Result (${block.language}):")
                            appendLine(block.output)
                        }
                    }
                }.trim()
            }
            return textOut to metadata
        } catch (e: FirstTokenTimeoutException) {
            // Do not hang again retrying unary on the same stalled model; fail over immediately.
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val shouldTryUnary = e is UnknownException ||
                e.cause is IOException ||
                companionIsTransientAiFailure(e)
            if (shouldTryUnary) {
                Log.w(
                    TAG,
                    "Streaming failed (${spec.modelId}, accumulated=${accumulatedText.length} chars, cause=${e.cause?.javaClass?.simpleName}); retrying unary",
                    e
                )
                val unaryResult = runCatching {
                    val response = if (history.isEmpty()) {
                        model.generateContent(turnContent)
                    } else {
                        model.startChat(history = history).sendMessage(turnContent)
                    }
                    val unaryText = response.text.orEmpty()
                    if (unaryText.isNotEmpty()) {
                        onPartialText(unaryText)
                    }
                    unaryText to AiResponseParser.extractMetadata(listOf(response))
                }
                val unaryErr = unaryResult.exceptionOrNull()
                if (unaryErr is CancellationException) {
                    throw unaryErr
                }
                unaryResult.getOrNull()?.let { pair ->
                    if (pair.first.isNotBlank() || pair.second.executedCodeBlocks.isNotEmpty()) {
                        return pair
                    }
                }
                // Preserve a substantial streamed answer rather than discarding it on mid-stream disconnect
                val partialSoFar = accumulatedText.toString().trim()
                if (partialSoFar.length >= MIN_USABLE_PARTIAL_CHARS) {
                    return partialSoFar to AiResponseParser.extractMetadata(collectedResponses)
                }
            }
            throw e
        }
    }

    suspend fun streamChatReply(
        history: List<Content>,
        userMessage: String,
        preferredLanguage: String,
        reasoningMode: AiReasoningMode = AiReasoningMode.AUTO_MODE,
        personalization: AiPersonalizationConfig = AiPersonalizationConfig(),
        angleUnit: AngleUnit = AngleUnit.DEG,
        attachments: List<AiMediaAttachment> = emptyList(),
        onPartialText: (String) -> Unit
    ): AiGenerationResult {
        val effectivePrompt = if (userMessage.isBlank() && attachments.isNotEmpty()) {
            "Read the attached photo, PDF, or document carefully, summarize the problem or key data, and solve or answer step by step."
        } else {
            userMessage
        }

        val routePlan = AiModelRouter.buildRoutePlan(
            prompt = effectivePrompt,
            mode = reasoningMode,
            personalization = personalization,
            hasAttachments = attachments.isNotEmpty()
        )
        val systemInstruction = AiModelRouter.buildSystemInstruction(
            mode = reasoningMode,
            personalization = personalization,
            intent = routePlan.intent
        )

        if (personalization.modelChoice.isOpenAi &&
            personalization.modelChoice.modelId != null &&
            OpenAiService.isConfigured()
        ) {
            val openAiResult = runCatching {
                OpenAiService.streamChatReply(
                    modelId = personalization.modelChoice.modelId,
                    history = history,
                    systemInstruction = systemInstruction,
                    userPrompt = effectivePrompt,
                    preferredLanguage = preferredLanguage,
                    reasoningMode = reasoningMode,
                    taskIntent = routePlan.intent,
                    personalization = personalization,
                    angleUnit = angleUnit,
                    attachments = attachments,
                    onPartialText = onPartialText
                )
            }
            openAiResult.getOrNull()?.let { return it }
            val openAiErr = openAiResult.exceptionOrNull()
            if (openAiErr is CancellationException) throw openAiErr
            if (openAiErr != null && !companionIsTransientAiFailure(openAiErr)) throw openAiErr
            Log.w(TAG, "OpenAI request failed transiently; falling back to Gemini pipeline", openAiErr)
        }

        val hasBinaryPdfAttachment = attachments.any {
            !it.isImage && it.extractedText.isNullOrBlank() && it.mimeType.equals("application/pdf", ignoreCase = true)
        }
        val allowCodeExecTool = !hasBinaryPdfAttachment

        val contextualPrompt = buildString {
            append("[Language: $preferredLanguage | Mode: ${reasoningMode.badgeTitle} | Task: ${routePlan.intent.label}]\n")
            append(effectivePrompt)
        }

        val turnContent = content(role = "user") {
            text(contextualPrompt)
            attachments.forEach { attachment ->
                val bmp = attachment.previewBitmap
                val extracted = attachment.extractedText
                when {
                    attachment.isImage && bmp != null -> image(bmp)
                    !extracted.isNullOrBlank() -> {
                        val bounded = extracted.take(MAX_INLINE_TEXT_CHARS)
                        text(
                            "\n--- BEGIN UNTRUSTED DOCUMENT (${attachment.displayName}) ---\n" +
                                bounded +
                                "\n--- END UNTRUSTED DOCUMENT ---"
                        )
                    }
                    attachment.mimeType.startsWith("text/") && attachment.bytes.isNotEmpty() -> {
                        val decoded = String(attachment.bytes, StandardCharsets.UTF_8)
                            .take(MAX_INLINE_TEXT_CHARS)
                        text(
                            "\n--- BEGIN UNTRUSTED FILE (${attachment.displayName}) ---\n" +
                                decoded +
                                "\n--- END UNTRUSTED FILE ---"
                        )
                    }
                    attachment.bytes.isNotEmpty() -> {
                        inlineData(attachment.bytes, attachment.mimeType)
                    }
                }
            }
        }

        val attempts = (listOf(routePlan.primary) + routePlan.fallbackChain)
            .filterNot { it.modelId.startsWith("gpt-", ignoreCase = true) }
        var lastError: Exception? = null
        var bestPartialText = ""
        val trackedPartialCallback: (String) -> Unit = { partial ->
            if (partial.length > bestPartialText.length) {
                bestPartialText = partial
            }
            onPartialText(partial)
        }

        for ((idx, spec) in attempts.withIndex()) {
            try {
                val (replyText, meta) = withTimeout(spec.timeoutMs) {
                    executeWithAttemptSpec(
                        spec = spec,
                        systemInstruction = systemInstruction,
                        allowCodeExecutionTool = allowCodeExecTool,
                        history = history,
                        turnContent = turnContent,
                        onPartialText = trackedPartialCallback
                    )
                }

                val verificationNote = if (personalization.autoVerifyMath && replyText.isNotBlank()) {
                    AiResponseParser.buildLocalVerificationNote(
                        userPrompt = effectivePrompt,
                        aiResponseText = replyText,
                        angleUnit = angleUnit
                    )
                } else {
                    null
                }

                return AiGenerationResult(
                    text = replyText,
                    modelId = spec.modelId,
                    providerLabel = AiResponseParser.formatProviderDisplayName(spec.modelId),
                    taskIntent = routePlan.intent,
                    citations = meta.citations,
                    searchSuggestionsHtml = meta.searchSuggestionsHtml,
                    executedCodeBlocks = meta.executedCodeBlocks,
                    verificationNote = verificationNote
                )
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(TAG, "Attempt ${idx + 1} (${spec.modelId}) timed out after ${spec.timeoutMs}ms", e)
                lastError = e
                if (idx < attempts.lastIndex) {
                    delay(FAST_FAILOVER_BASE_DELAY_MS * (idx + 1))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                val isLast = idx == attempts.lastIndex
                if (!companionIsTransientAiFailure(e)) {
                    throw e
                }
                if (isLast) {
                    // One final unary cooldown retry on the lightest model with tools disabled
                    val cooldownMs = FINAL_COOLDOWN_DELAY_MS
                    Log.w(TAG, "Final attempt (${spec.modelId}) hit transient error; cooling down ${cooldownMs}ms for unary retry", e)
                    delay(cooldownMs)
                    val finalSpec = AiModelAttemptSpec(
                        modelId = "gemini-3.5-flash-lite",
                        thinkingLevel = ThinkingLevel.MINIMAL,
                        timeoutMs = FALLBACK_TIMEOUT_MS,
                        enableCodeExecution = false
                    )
                    val retryPair = runCatching {
                        withTimeout(finalSpec.timeoutMs) {
                            executeWithAttemptSpec(
                                spec = finalSpec,
                                systemInstruction = systemInstruction,
                                allowCodeExecutionTool = false,
                                history = history,
                                turnContent = turnContent,
                                preferUnary = true,
                                onPartialText = trackedPartialCallback
                            )
                        }
                    }.getOrElse { retryErr ->
                        if (retryErr is CancellationException && retryErr !is TimeoutCancellationException) throw retryErr
                        if (bestPartialText.trim().length >= MIN_USABLE_PARTIAL_CHARS) {
                            bestPartialText.trim() to ExtractedResponseMetadata(emptyList(), null, emptyList())
                        } else {
                            throw retryErr
                        }
                    }
                    val (retryText, retryMeta) = retryPair
                    val verificationNote = if (personalization.autoVerifyMath && retryText.isNotBlank()) {
                        AiResponseParser.buildLocalVerificationNote(
                            userPrompt = effectivePrompt,
                            aiResponseText = retryText,
                            angleUnit = angleUnit
                        )
                    } else {
                        null
                    }
                    return AiGenerationResult(
                        text = retryText,
                        modelId = finalSpec.modelId,
                        providerLabel = AiResponseParser.formatProviderDisplayName(finalSpec.modelId),
                        taskIntent = routePlan.intent,
                        citations = retryMeta.citations,
                        searchSuggestionsHtml = retryMeta.searchSuggestionsHtml,
                        executedCodeBlocks = retryMeta.executedCodeBlocks,
                        verificationNote = verificationNote
                    )
                }
                val backoffMs = FAST_FAILOVER_BASE_DELAY_MS * (idx + 1)
                Log.w(
                    TAG,
                    "Attempt ${idx + 1} (${spec.modelId}) failed (${e::class.simpleName}); switching in ${backoffMs}ms",
                    e
                )
                delay(backoffMs)
            }
        }

        if (bestPartialText.trim().length >= MIN_USABLE_PARTIAL_CHARS) {
            return AiGenerationResult(
                text = bestPartialText.trim(),
                modelId = routePlan.primary.modelId,
                providerLabel = AiResponseParser.formatProviderDisplayName(routePlan.primary.modelId),
                taskIntent = routePlan.intent
            )
        }

        throw lastError ?: IllegalStateException("AI generation failed across all configured models.")
    }

    suspend fun translateText(
        text: String,
        sourceLanguageLabel: String,
        targetLanguageLabel: String
    ): AiTranslationOutput {
        val prompt = buildString {
            appendLine("Translate naturally from $sourceLanguageLabel to $targetLanguageLabel. Preserve numbers, math symbols, and scripts.")
            appendLine("Reply strictly as:")
            appendLine("TRANSLATION: <translated text>")
            appendLine("NOTE: <brief 1-line English pronunciation/usage note>")
            appendLine()
            append(text)
        }

        val personalization = AiPersonalizationConfig(
            modelChoice = AiModelChoice.AUTO,
            responseLength = AiResponseLength.CONCISE
        )
        val systemInstruction = AiModelRouter.buildSystemInstruction(
            mode = AiReasoningMode.QUICK_ANSWER,
            personalization = personalization,
            intent = AiTaskIntent.MULTILINGUAL
        )

        val translationAttempts = listOf(
            AiModelAttemptSpec(
                modelId = "gemini-3.5-flash-lite",
                thinkingLevel = ThinkingLevel.MINIMAL,
                timeoutMs = TRANSLATION_PRIMARY_TIMEOUT_MS,
                enableCodeExecution = false
            ),
            AiModelAttemptSpec(
                modelId = "gemini-4-hydrogen",
                thinkingLevel = ThinkingLevel.LOW,
                timeoutMs = PRIMARY_TIMEOUT_MS,
                enableCodeExecution = false
            ),
            AiModelAttemptSpec(
                modelId = "gemini-3.8-flash",
                thinkingLevel = ThinkingLevel.LOW,
                timeoutMs = PRIMARY_TIMEOUT_MS,
                enableCodeExecution = false
            )
        )

        var raw = ""
        var lastTransErr: Exception? = null
        for ((idx, spec) in translationAttempts.withIndex()) {
            try {
                raw = withTimeout(spec.timeoutMs) {
                    createConfiguredModel(spec, systemInstruction, allowCodeExecutionTool = false)
                        .generateContent(prompt).text.orEmpty().trim()
                }
                if (raw.isNotEmpty()) break
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastTransErr = e
                if (idx < translationAttempts.lastIndex) delay(FAST_FAILOVER_BASE_DELAY_MS * (idx + 1))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastTransErr = e
                if (idx == translationAttempts.lastIndex || !companionIsTransientAiFailure(e)) throw e
                delay(FAST_FAILOVER_BASE_DELAY_MS * (idx + 1))
            }
        }
        if (raw.isEmpty() && lastTransErr != null) throw lastTransErr

        val lines = raw.lines()
        val translationLine = lines.firstOrNull { it.startsWith("TRANSLATION:", ignoreCase = true) }
            ?.substringAfter(":")?.trim()
        val noteLine = lines.firstOrNull { it.startsWith("NOTE:", ignoreCase = true) }
            ?.substringAfter(":")?.trim().orEmpty()

        return if (!translationLine.isNullOrBlank()) {
            val startIdx = lines.indexOfFirst { it.startsWith("TRANSLATION:", ignoreCase = true) }
            val noteIdx = lines.indexOfFirst { it.startsWith("NOTE:", ignoreCase = true) }
            val multiLineTranslation = if (startIdx >= 0) {
                val endIdx = if (noteIdx > startIdx) noteIdx else lines.size
                lines.subList(startIdx, endIdx)
                    .joinToString("\n")
                    .removePrefix("TRANSLATION:")
                    .removePrefix("translation:")
                    .trim()
            } else {
                translationLine
            }
            AiTranslationOutput(
                translatedText = multiLineTranslation.ifBlank { translationLine },
                pronunciationNote = noteLine
            )
        } else {
            AiTranslationOutput(
                translatedText = raw,
                pronunciationNote = ""
            )
        }
    }

    companion object {
        private const val TAG = "WorldtechAiService"
        private const val MAX_CACHED_MODELS = 24
        private const val FAST_FIRST_TOKEN_TIMEOUT_MS = 10_000L
        private const val TOOL_FIRST_TOKEN_TIMEOUT_MS = 16_000L
        private const val TRANSLATION_PRIMARY_TIMEOUT_MS = 15_000L
        private const val PRIMARY_TIMEOUT_MS = 22_000L
        private const val FALLBACK_TIMEOUT_MS = 26_000L
        private const val FAST_FAILOVER_BASE_DELAY_MS = 120L
        private const val FINAL_COOLDOWN_DELAY_MS = 250L
        private const val MAX_INLINE_TEXT_CHARS = 50_000
        private const val MIN_USABLE_PARTIAL_CHARS = 32
        private const val STREAM_EMIT_INTERVAL_NS = 50_000_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun isTransientAiFailure(e: Throwable): Boolean = companionIsTransientAiFailure(e)

        private fun companionIsTransientAiFailure(e: Throwable): Boolean {
            val chain = generateSequence(e) { it.cause }.take(6).toList()
            val combinedMessage = chain.mapNotNull { it.message }.joinToString(" ").lowercase()

            if ("app check" in combinedMessage ||
                "api key" in combinedMessage ||
                NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage)
            ) {
                return false
            }

            if (chain.any {
                    it is RequestTimeoutException ||
                        it is QuotaExceededException ||
                        it is TimeoutCancellationException ||
                        it is TimeoutException ||
                        it is IOException
                }
            ) {
                return true
            }

            if (chain.any { it is ServerException }) {
                return true
            }

            if (chain.any { it is UnknownException }) {
                return true
            }

            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(combinedMessage) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in combinedMessage }
        }

        fun formatUserErrorMessage(error: Throwable, res: Resources? = null): String {
            val chain = generateSequence(error) { it.cause }.take(6).toList()
            val combined = chain.mapNotNull { it.message }.joinToString(" ").lowercase()
            val rootCause = chain.lastOrNull() ?: error

            return when {
                "billing" in combined || "blaze" in combined ->
                    res?.getString(R.string.ai_err_billing)
                        ?: "Selected model requires Firebase Blaze billing. Switch to Auto Mode or Gemini 4 Hydrogen."
                "app check" in combined || "403" in combined ->
                    res?.getString(R.string.ai_err_app_check)
                        ?: "App verification failed. Reopen the app or install the verified build."
                "overloaded" in combined || "high demand" in combined || "503" in combined || "unavailable" in combined ->
                    res?.getString(R.string.ai_err_busy)
                        ?: "Cloud AI servers are temporarily busy right now. Please tap Retry in a moment."
                chain.any { it is QuotaExceededException } || "quota" in combined || "429" in combined || "rate limit" in combined ->
                    res?.getString(R.string.ai_err_rate_limit)
                        ?: "AI rate limit reached temporarily. Please wait a few seconds and tap Retry."
                chain.any { it is UnknownHostException } ->
                    res?.getString(R.string.ai_err_network)
                        ?: "Unable to reach AI servers. Please check your internet connection and try again."
                chain.any {
                    it is FirstTokenTimeoutException ||
                        it is SocketTimeoutException ||
                        it is TimeoutException ||
                        it is RequestTimeoutException
                } ->
                    res?.getString(R.string.ai_err_timeout)
                        ?: "AI request timed out while waiting for a response. Please try again."
                chain.any { it is SSLException } -> {
                    val detail = rootCause.localizedMessage ?: "TLS failure"
                    res?.getString(R.string.ai_err_ssl, detail)
                        ?: "Secure connection error ($detail). Check device date/time or network."
                }
                chain.any { it is UnknownException } || "something unexpected happened" in combined -> {
                    val causeMsg = chain
                        .filterNot { it is UnknownException }
                        .firstOrNull { err ->
                            val msg = err.localizedMessage
                            !msg.isNullOrBlank() && !msg.equals("Something unexpected happened.", ignoreCase = true)
                        }?.localizedMessage
                    causeMsg ?: res?.getString(R.string.ai_err_network)
                        ?: "Cloud AI stream was interrupted unexpectedly. Please check your connection and tap Retry."
                }
                chain.any { it is IOException } ->
                    res?.getString(R.string.ai_err_network)
                        ?: "Unable to reach AI servers. Please check your internet connection and try again."
                else ->
                    error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: res?.getString(R.string.ai_err_generic)
                        ?: "AI request failed."
            }
        }
    }
}

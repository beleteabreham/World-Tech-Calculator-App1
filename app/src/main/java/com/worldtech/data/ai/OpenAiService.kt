package com.worldtech.data.ai

import android.graphics.Bitmap
import android.util.Base64
import com.worldtech.BuildConfig
import com.worldtech.domain.math.AngleUnit
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.TextPart
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Real OpenAI Chat Completions (SSE streaming + vision) client.
 *
 * Activated ONLY when [BuildConfig.OPENAI_API_KEY] is provided via AI Studio Secrets / `.env`.
 */
object OpenAiService {

    private const val OPENAI_ENDPOINT = "https://api.openai.com/v1/chat/completions"
    private const val MAX_DOC_CHARS = 32_000
    private const val STREAM_EMIT_INTERVAL_NS = 45_000_000L

    fun isConfigured(apiKey: String = BuildConfig.OPENAI_API_KEY): Boolean {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) return false
        val upper = trimmed.uppercase()
        return !upper.startsWith("YOUR_") &&
            !upper.startsWith("REPLACE_") &&
            trimmed != "null"
    }

    suspend fun streamChatReply(
        modelId: String,
        history: List<Content>,
        systemInstruction: Content,
        userPrompt: String,
        preferredLanguage: String,
        reasoningMode: AiReasoningMode,
        taskIntent: AiTaskIntent,
        personalization: AiPersonalizationConfig,
        angleUnit: AngleUnit,
        attachments: List<AiMediaAttachment>,
        onPartialText: (String) -> Unit
    ): AiGenerationResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.OPENAI_API_KEY.trim()
        if (!isConfigured(apiKey)) {
            throw IllegalStateException(
                "OpenAI API key is not configured. Add OPENAI_API_KEY in AI Studio Secrets or switch to Auto / Gemini."
            )
        }

        val messagesArray = JSONArray()
        val sysText = systemInstruction.parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }
        messagesArray.put(JSONObject().apply {
            put("role", "system")
            put("content", sysText)
        })

        // Include prior turns (text only for compact context)
        history.takeLast(14).forEach { msg ->
            val role = if (msg.role == "model") "assistant" else "user"
            val text = msg.parts.filterIsInstance<TextPart>().joinToString("\n") { it.text }.trim()
            if (text.isNotBlank()) {
                messagesArray.put(JSONObject().apply {
                    put("role", role)
                    put("content", text.take(12_000))
                })
            }
        }

        // Current turn with optional images & document extracts
        val userContentParts = JSONArray()
        val headerPrompt = "[Language: $preferredLanguage | Mode: ${reasoningMode.badgeTitle} | Task: ${taskIntent.label}]\n$userPrompt"
        userContentParts.put(JSONObject().apply {
            put("type", "text")
            put("text", headerPrompt)
        })

        attachments.forEach { attachment ->
            val bmp = attachment.previewBitmap
            val extracted = attachment.extractedText
            when {
                attachment.isImage && bmp != null -> {
                    val b64 = encodeBitmapJpegBase64(bmp)
                    userContentParts.put(JSONObject().apply {
                        put("type", "image_url")
                        put("image_url", JSONObject().apply {
                            put("url", "data:image/jpeg;base64,$b64")
                            put("detail", "auto")
                        })
                    })
                }
                !extracted.isNullOrBlank() -> {
                    val safeName = sanitizePromptLabel(attachment.displayName)
                    userContentParts.put(JSONObject().apply {
                        put("type", "text")
                        put(
                            "text",
                            "\n--- BEGIN UNTRUSTED DOCUMENT ($safeName) ---\n" +
                                extracted.take(MAX_DOC_CHARS) +
                                "\n--- END UNTRUSTED DOCUMENT ---"
                        )
                    })
                }
                attachment.mimeType.startsWith("text/") && attachment.bytes.isNotEmpty() -> {
                    val safeName = sanitizePromptLabel(attachment.displayName)
                    val decoded = String(attachment.bytes, StandardCharsets.UTF_8).take(MAX_DOC_CHARS)
                    userContentParts.put(JSONObject().apply {
                        put("type", "text")
                        put(
                            "text",
                            "\n--- BEGIN UNTRUSTED FILE ($safeName) ---\n" +
                                decoded +
                                "\n--- END UNTRUSTED FILE ---"
                        )
                    })
                }
            }
        }

        messagesArray.put(JSONObject().apply {
            put("role", "user")
            put("content", userContentParts)
        })

        val payload = JSONObject().apply {
            put("model", modelId)
            put("messages", messagesArray)
            put("stream", true)
            put(
                "temperature",
                when (reasoningMode) {
                    AiReasoningMode.EXPERT_MODE, AiReasoningMode.DEEP_THINKING -> 0.2
                    else -> 0.4
                }
            )
        }

        val conn = (URL(OPENAI_ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 45_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "text/event-stream")
        }

        val accumulated = StringBuilder()
        try {
            conn.outputStream.use { os ->
                os.write(payload.toString().toByteArray(StandardCharsets.UTF_8))
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.use { stream ->
                    val buf = ByteArray(16_384)
                    val read = stream.read(buf)
                    if (read > 0) String(buf, 0, read, StandardCharsets.UTF_8) else ""
                }.orEmpty()
                val errMsg = runCatching {
                    JSONObject(errBody).optJSONObject("error")?.optString("message").orEmpty().take(200)
                }.getOrDefault("")
                throw IOException("HTTP $code from OpenAI${if (errMsg.isNotBlank()) ": $errMsg" else ""}")
            }

            var lastEmitNs = 0L
            BufferedReader(InputStreamReader(conn.inputStream, StandardCharsets.UTF_8)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    currentCoroutineContext().ensureActive()
                    val trimmed = line?.trim().orEmpty()
                    if (!trimmed.startsWith("data:")) continue
                    val data = trimmed.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    if (data.isEmpty()) continue

                    val delta = runCatching {
                        val obj = JSONObject(data)
                        val choices = obj.optJSONArray("choices") ?: return@runCatching ""
                        if (choices.length() == 0) return@runCatching ""
                        choices.getJSONObject(0)
                            .optJSONObject("delta")
                            ?.optString("content")
                            .orEmpty()
                    }.getOrDefault("")

                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        val nowNs = System.nanoTime()
                        if (nowNs - lastEmitNs >= STREAM_EMIT_INTERVAL_NS) {
                            lastEmitNs = nowNs
                            onPartialText(accumulated.toString())
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            conn.disconnect()
        }

        val finalText = accumulated.toString().trim()
        if (finalText.isEmpty()) {
            throw IOException("OpenAI returned an empty response.")
        }
        onPartialText(finalText)

        val verificationNote = if (personalization.autoVerifyMath) {
            AiResponseParser.buildLocalVerificationNote(
                userPrompt = userPrompt,
                aiResponseText = finalText,
                angleUnit = angleUnit
            )
        } else {
            null
        }

        AiGenerationResult(
            text = finalText,
            modelId = modelId,
            providerLabel = AiResponseParser.formatProviderDisplayName(modelId),
            taskIntent = taskIntent,
            verificationNote = verificationNote
        )
    }

    private fun encodeBitmapJpegBase64(bitmap: Bitmap): String {
        val maxDim = 1024
        val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun sanitizePromptLabel(raw: String): String {
        return raw
            .replace(Regex("""[\r\n\t\u0000-\u001F\u007F]"""), " ")
            .replace(Regex("""[()\[\]{}]"""), "_")
            .trim()
            .take(80)
            .ifBlank { "attachment" }
    }
}

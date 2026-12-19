package com.worldtech.util

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.worldtech.R
import com.worldtech.ui.screens.AiMathFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceAssistantController(context: Context) {
    private val appContext = context.applicationContext

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var speechRecognizer: SpeechRecognizer? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private var pendingSpeechText: String? = null
    private var pendingSpeechLocale: Locale = Locale.getDefault()

    private fun ensureTts(onReady: () -> Unit) {
        val current = tts
        if (current != null && ttsReady) {
            onReady()
            return
        }
        if (current == null) {
            tts = TextToSpeech(appContext) { status ->
                ttsReady = (status == TextToSpeech.SUCCESS)
                if (ttsReady) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            _speakingMessageId.value = null
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _speakingMessageId.value = null
                        }
                    })
                    onReady()
                }
            }
        }
    }

    fun speak(messageId: String, rawText: String, languageCode: String) {
        val cleanText = stripMarkdownForSpeech(rawText)
        if (cleanText.isBlank()) return

        if (_isSpeaking.value && _speakingMessageId.value == messageId) {
            stopSpeaking()
            return
        }

        val locale = LanguageManager.resolveLocale(appContext, languageCode)
        pendingSpeechText = cleanText
        pendingSpeechLocale = locale
        _speakingMessageId.value = messageId

        ensureTts {
            val engine = tts ?: return@ensureTts
            val res = engine.setLanguage(pendingSpeechLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.language = Locale.US
            }
            val spoken = pendingSpeechText ?: return@ensureTts
            _isSpeaking.value = true
            engine.speak(spoken.take(3800), TextToSpeech.QUEUE_FLUSH, null, messageId)
        }
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
        _speakingMessageId.value = null
        pendingSpeechText = null
    }

    fun isDirectSpeechRecognizerAvailable(): Boolean =
        SpeechRecognizer.isRecognitionAvailable(appContext)

    fun createRecognizerIntent(languageCode: String): Intent {
        val locale = LanguageManager.resolveLocale(appContext, languageCode)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
    }

    fun startListening(
        languageCode: String,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        stopListening()
        val localizedRes = LanguageManager.createLocalizedResources(appContext, languageCode).first
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            onError(localizedRes.getString(R.string.voice_unavailable))
            return
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _isListening.value = false
            }

            override fun onError(error: Int) {
                _isListening.value = false
                val msg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> localizedRes.getString(R.string.voice_err_audio)
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> localizedRes.getString(R.string.voice_err_perm)
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        localizedRes.getString(R.string.voice_err_network)
                    SpeechRecognizer.ERROR_NO_MATCH -> localizedRes.getString(R.string.voice_err_no_match)
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> localizedRes.getString(R.string.voice_err_busy)
                    else -> localizedRes.getString(R.string.voice_err_generic, error)
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                if (best.isNotEmpty()) {
                    onFinalResult(best)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()?.trim().orEmpty()
                if (best.isNotEmpty()) {
                    onPartialResult(best)
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        _isListening.value = true
        recognizer.startListening(createRecognizerIntent(languageCode))
    }

    fun stopListening() {
        _isListening.value = false
        runCatching { speechRecognizer?.stopListening() }
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    fun release() {
        stopSpeaking()
        stopListening()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
    }

    companion object {
        fun stripMarkdownForSpeech(raw: String): String {
            val withoutCodeBlocks = raw.replace(Regex("""```[\s\S]*?```"""), " Code block omitted. ")
            val mathNormalized = AiMathFormatter.stripMathDelimitersToPlainText(withoutCodeBlocks)
            return mathNormalized
                .replace(Regex("""`([^`]+)`"""), "$1")
                .replace(Regex("""\*\*([^*]+)\*\*"""), "$1")
                .replace(Regex("""#+\s*"""), "")
                .replace(Regex("""\[([^\]]+)]\(([^)]+)\)"""), "$1")
                .replace(Regex("""\s+"""), " ")
                .trim()
        }
    }
}

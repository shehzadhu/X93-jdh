package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceAssistantManager(
    private val context: Context,
    private val onVoiceInputReceived: (String) -> Unit
) : RecognitionListener {

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var isTtsInitialized = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _voiceStatus = MutableStateFlow("Tap mic or say 'Shehzad' to talk")
    val voiceStatus: StateFlow<String> = _voiceStatus.asStateFlow()

    private val _isContinuousHotwordActive = MutableStateFlow(false)
    val isContinuousHotwordActive: StateFlow<Boolean> = _isContinuousHotwordActive.asStateFlow()

    init {
        initTts()
        initSpeechRecognizer()
    }

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsInitialized = true
                // Try Urdu/Hindi/English locale
                val urduLocale = Locale("ur", "PK")
                val result = tts?.setLanguage(urduLocale)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale.US
                }
                tts?.setPitch(1.05f)
                tts?.setSpeechRate(1.0f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _isSpeaking.value = true
                    }
                    override fun onDone(utteranceId: String?) {
                        _isSpeaking.value = false
                        if (_isContinuousHotwordActive.value) {
                            mainHandler.postDelayed({ startListeningInternal() }, 500)
                        }
                    }
                    override fun onError(utteranceId: String?) {
                        _isSpeaking.value = false
                    }
                })
            }
        }
    }

    private fun initSpeechRecognizer() {
        mainHandler.post {
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(this@VoiceAssistantManager)
                }
            }
        }
    }

    fun speak(text: String) {
        if (!isTtsInitialized || tts == null) return
        // Clean markdown symbols for natural speech
        val cleanText = text
            .replace(Regex("```[\\s\\S]*?```"), "Code block output completed.")
            .replace(Regex("[*#_`~>]"), "")
            .trim()

        _isSpeaking.value = true
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, "AgentVoiceUtterance")
    }

    fun stopSpeaking() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun toggleContinuousHotword() {
        if (_isContinuousHotwordActive.value) {
            _isContinuousHotwordActive.value = false
            stopListening()
            _voiceStatus.value = "Voice assistant paused"
        } else {
            _isContinuousHotwordActive.value = true
            startListening()
            _voiceStatus.value = "Listening for 'Shehzad' 24/7..."
        }
    }

    fun startListening() {
        if (_isSpeaking.value) {
            stopSpeaking()
        }
        mainHandler.post {
            startListeningInternal()
        }
    }

    private fun startListeningInternal() {
        try {
            if (speechRecognizer == null) {
                initSpeechRecognizer()
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
            }
            speechRecognizer?.startListening(intent)
            _isListening.value = true
            _voiceStatus.value = if (_isContinuousHotwordActive.value) "Listening for 'Shehzad'..." else "Listening..."
        } catch (e: Exception) {
            Log.e("VoiceAssistantManager", "Error starting recognizer: ${e.message}")
            _isListening.value = false
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                _isListening.value = false
            } catch (_: Exception) {}
        }
    }

    // SpeechRecognizer Listener Callbacks
    override fun onReadyForSpeech(params: Bundle?) {
        _isListening.value = true
    }

    override fun onBeginningOfSpeech() {
        _voiceStatus.value = "Voice detected..."
    }

    override fun onRmsChanged(rmsdB: Float) {}

    override fun onBufferReceived(buffer: ByteArray?) {}

    override fun onEndOfSpeech() {
        _isListening.value = false
        _voiceStatus.value = "Processing..."
    }

    override fun onError(error: Int) {
        _isListening.value = false
        // In continuous mode, restart listening seamlessly without user intervention
        if (_isContinuousHotwordActive.value && !_isSpeaking.value) {
            mainHandler.postDelayed({
                startListeningInternal()
            }, 800)
        } else {
            _voiceStatus.value = "Tap mic or say 'Shehzad'"
        }
    }

    override fun onResults(results: Bundle?) {
        _isListening.value = false
        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            val spokenText = matches[0].trim()
            handleSpokenText(spokenText)
        } else {
            if (_isContinuousHotwordActive.value) {
                mainHandler.postDelayed({ startListeningInternal() }, 500)
            }
        }
    }

    override fun onPartialResults(partialResults: Bundle?) {
        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        if (!matches.isNullOrEmpty()) {
            val partial = matches[0].trim()
            _voiceStatus.value = partial
        }
    }

    override fun onEvent(eventType: Int, params: Bundle?) {}

    private fun handleSpokenText(spokenText: String) {
        val lower = spokenText.lowercase(Locale.ROOT)
        // Check for wake word variations: "shehzad", "shahzad", "shehzad bhai", "hey shehzad"
        val containsWakeWord = lower.contains("shehzad") ||
                lower.contains("shahzad") ||
                lower.contains("shehzada") ||
                lower.contains("shehz") ||
                lower.contains("assistant")

        if (_isContinuousHotwordActive.value) {
            if (containsWakeWord) {
                // Strip the wake word prefix and pass the actual command, or acknowledge
                val command = spokenText
                    .replace(Regex("(?i)hey\\s*shehzad|shehzad\\s*bhai|shehzad"), "")
                    .trim()

                if (command.isBlank()) {
                    speak("Ji Shehzad, farmayein, main sun raha hoon!")
                    _voiceStatus.value = "Awaiting command..."
                    mainHandler.postDelayed({ startListeningInternal() }, 1500)
                } else {
                    _voiceStatus.value = "Heard: $command"
                    onVoiceInputReceived(command)
                }
            } else {
                // If hotword mode is on, keep looping until wake word or direct speech is received
                mainHandler.postDelayed({ startListeningInternal() }, 500)
            }
        } else {
            // Direct mic tap mode: execute whatever was spoken
            _voiceStatus.value = "Heard: $spokenText"
            onVoiceInputReceived(spokenText)
        }
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
            speechRecognizer = null
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Exception) {}
    }
}

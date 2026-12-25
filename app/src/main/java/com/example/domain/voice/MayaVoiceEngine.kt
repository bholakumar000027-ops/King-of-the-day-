package com.example.domain.voice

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
import android.speech.tts.Voice
import com.example.data.model.MayaLanguage
import com.example.data.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceEngineState(
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isTtsReady: Boolean = false,
    val isSpeechAvailable: Boolean = false,
    val rmsDb: Float = 0f,
    val partialTranscript: String = "",
    val finalTranscript: String = "",
    val lastSpokenText: String = "",
    val errorMessage: String? = null,
    val activeVoiceName: String = "",
    val availableVoices: List<VoiceOption> = emptyList(),
)

class MayaVoiceEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null

    private var currentLanguage: MayaLanguage = MayaLanguage.HINGLISH
    private var currentSpeed: Float = 0.96f
    private var currentPitch: Float = 1.08f
    private var preferredVoiceName: String = ""

    private val _state = MutableStateFlow(
        VoiceEngineState(
            isSpeechAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<VoiceEngineState> = _state.asStateFlow()

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                mainHandler.post {
                    if (status == TextToSpeech.SUCCESS) {
                        val voices = collectVoiceOptions()
                        applyVoiceSelection(preferredVoiceName, currentLanguage)
                        tts?.setSpeechRate(currentSpeed)
                        tts?.setPitch(currentPitch)
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post {
                                    _state.value = _state.value.copy(isSpeaking = true)
                                }
                            }

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post {
                                    _state.value = _state.value.copy(isSpeaking = false)
                                    onSpeechFinishedCallback?.invoke()
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post {
                                    _state.value = _state.value.copy(
                                        isSpeaking = false,
                                        errorMessage = "Speech playback encountered an issue.",
                                    )
                                }
                            }
                        })
                        _state.value = _state.value.copy(
                            isTtsReady = true,
                            availableVoices = voices,
                        )
                    } else {
                        _state.value = _state.value.copy(
                            isTtsReady = false,
                            errorMessage = "Text-to-Speech engine is unavailable on this device.",
                        )
                    }
                }
            }
        }.onFailure {
            _state.value = _state.value.copy(
                isTtsReady = false,
                errorMessage = "Unable to initialize voice output.",
            )
        }
    }

    private fun collectVoiceOptions(): List<VoiceOption> {
        val engineVoices: Set<Voice> = tts?.voices.orEmpty()
        return engineVoices
            .filter { voice ->
                val lang = voice.locale.language.lowercase()
                lang == "hi" || lang == "en"
            }
            .sortedWith(
                compareByDescending<Voice> { isFemaleVoiceHint(it) }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenBy { it.locale.toLanguageTag() }
            )
            .take(30)
            .map { voice ->
                val friendly = buildFriendlyVoiceName(voice)
                VoiceOption(
                    name = voice.name,
                    displayName = friendly,
                    localeTag = voice.locale.toLanguageTag(),
                    isFemaleHint = isFemaleVoiceHint(voice),
                    isOffline = !voice.isNetworkConnectionRequired,
                )
            }
    }

    private fun isFemaleVoiceHint(voice: Voice): Boolean {
        val n = voice.name.lowercase()
        return listOf("female", "woman", "sfg", "hid", "hie", "iob", "iol", "tpd", "enc", "f00", "f01", "f02")
            .any { n.contains(it) }
    }

    private fun buildFriendlyVoiceName(voice: Voice): String {
        val localeLabel = when (voice.locale.toLanguageTag()) {
            "hi-IN" -> "Hindi (India)"
            "en-IN" -> "English (India)"
            "en-US" -> "English (US)"
            "en-GB" -> "English (UK)"
            else -> voice.locale.displayName
        }
        val tag = if (isFemaleVoiceHint(voice)) "Soft Female" else "Natural"
        val mode = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
        return "$localeLabel • $tag ($mode)"
    }

    fun updateConfiguration(
        language: MayaLanguage,
        speed: Float,
        pitch: Float,
        voiceName: String,
    ) {
        currentLanguage = language
        currentSpeed = speed.coerceIn(0.6f, 1.5f)
        currentPitch = pitch.coerceIn(0.7f, 1.4f)
        preferredVoiceName = voiceName
        tts?.setSpeechRate(currentSpeed)
        tts?.setPitch(currentPitch)
        if (_state.value.isTtsReady) {
            applyVoiceSelection(voiceName, language)
        }
    }

    private fun applyVoiceSelection(voiceName: String, language: MayaLanguage) {
        val engine = tts ?: return
        val voices = engine.voices.orEmpty()
        val chosen = voices.firstOrNull { it.name == voiceName }
            ?: voices.firstOrNull {
                it.locale.language.equals(
                    if (language == MayaLanguage.HINDI) "hi" else "en",
                    ignoreCase = true,
                ) && isFemaleVoiceHint(it) && !it.isNetworkConnectionRequired
            }
            ?: voices.firstOrNull {
                it.locale.toLanguageTag().equals(language.speechLocaleTag, ignoreCase = true)
            }
            ?: voices.firstOrNull {
                it.locale.language.equals("en", ignoreCase = true)
            }

        if (chosen != null) {
            runCatching { engine.voice = chosen }
            _state.value = _state.value.copy(activeVoiceName = buildFriendlyVoiceName(chosen))
        } else {
            val targetLocale = Locale.forLanguageTag(language.speechLocaleTag)
            runCatching { engine.language = targetLocale }
            _state.value = _state.value.copy(activeVoiceName = targetLocale.displayName)
        }
    }

    fun startListening(
        language: MayaLanguage = currentLanguage,
        onFinalResult: (String) -> Unit,
    ) {
        mainHandler.post {
            // Stop speaking before listening so microphone doesn't capture MAYA's own voice
            stopSpeaking()
            destroyRecognizerOnly()

            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = _state.value.copy(
                    isListening = false,
                    isSpeechAvailable = false,
                    errorMessage = "Speech recognition service is unavailable on this device.",
                )
                return@post
            }

            onFinalResultCallback = onFinalResult
            val recognizer = runCatching {
                SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
            }.getOrNull() ?: run {
                _state.value = _state.value.copy(
                    isListening = false,
                    errorMessage = "Could not start SpeechRecognizer.",
                )
                return@post
            }

            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        partialTranscript = "",
                        errorMessage = null,
                    )
                }

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) {
                    _state.value = _state.value.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                }

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
                }

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Check your microphone."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "Network issue during speech recognition. Try offline voice pack or typing."
                        SpeechRecognizer.ERROR_NO_MATCH -> "I didn't catch that clearly. Please try again."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the mic to speak again."
                        else -> "Speech recognition stopped (code $error)."
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        rmsDb = 0f,
                        errorMessage = message,
                    )
                    destroyRecognizerOnly()
                }

                override fun onResults(results: Bundle?) {
                    val text = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim()
                    _state.value = _state.value.copy(
                        isListening = false,
                        rmsDb = 0f,
                        finalTranscript = text,
                        partialTranscript = text,
                    )
                    destroyRecognizerOnly()
                    if (text.isNotEmpty()) {
                        onFinalResultCallback?.invoke(text)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _state.value = _state.value.copy(partialTranscript = partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechLocaleTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            runCatching {
                recognizer.startListening(intent)
                _state.value = _state.value.copy(
                    isListening = true,
                    partialTranscript = "",
                    errorMessage = null,
                )
            }.onFailure {
                _state.value = _state.value.copy(
                    isListening = false,
                    errorMessage = "Could not open microphone listener.",
                )
                destroyRecognizerOnly()
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            runCatching { speechRecognizer?.stopListening() }
            _state.value = _state.value.copy(isListening = false, rmsDb = 0f)
            destroyRecognizerOnly()
        }
    }

    fun speak(
        text: String,
        language: MayaLanguage = currentLanguage,
        onFinished: (() -> Unit)? = null,
    ) {
        val cleanText = text
            .replace(Regex("""```[\s\S]*?```"""), "code snippet")
            .replace(Regex("""[*_`#]"""), "")
            .replace(Regex("""\[Local Sample Preview[^\]]*]"""), "")
            .trim()
        if (cleanText.isEmpty()) return

        mainHandler.post {
            onSpeechFinishedCallback = onFinished
            _state.value = _state.value.copy(lastSpokenText = cleanText, errorMessage = null)
            if (!_state.value.isTtsReady) {
                _state.value = _state.value.copy(
                    isSpeaking = false,
                    errorMessage = "Voice output engine is still initializing or unavailable.",
                )
                return@post
            }
            applyVoiceSelection(preferredVoiceName, language)
            tts?.setSpeechRate(currentSpeed)
            tts?.setPitch(currentPitch)
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
        }
    }

    fun repeatLastResponse() {
        val last = _state.value.lastSpokenText
        if (last.isNotBlank()) speak(last, currentLanguage)
    }

    fun stopSpeaking() {
        mainHandler.post {
            runCatching { tts?.stop() }
            _state.value = _state.value.copy(isSpeaking = false)
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private fun destroyRecognizerOnly() {
        runCatching {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun release() {
        mainHandler.post {
            destroyRecognizerOnly()
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
        }
    }
}

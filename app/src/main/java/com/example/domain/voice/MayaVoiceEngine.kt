package com.example.domain.voice

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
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
import com.example.data.model.VoicePreset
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
    val activeVoiceQuality: String = "Natural",
    val availableVoices: List<VoiceOption> = emptyList(),
)

/**
 * Pure JVM helper for natural sentence chunking, prosody preparation, and text normalization.
 */
object MayaSpeechProsody {
    private val DEVANAGARI_REGEX = Regex("""[\u0900-\u097F]""")
    private val URL_REGEX = Regex("""https?://\S+""")
    private val CODE_BLOCK_REGEX = Regex("""```[\s\S]*?```""")
    private val PREVIEW_TAG_REGEX = Regex("""\[Local Sample Preview[^\]]*]""")
    private val MARKDOWN_REGEX = Regex("""[*_`#>~]""")
    private val SENTENCE_SPLIT_REGEX = Regex("""(?<=[.!?।])\s+""")

    fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(CODE_BLOCK_REGEX, "I have shown the code on your screen.")
            .replace(PREVIEW_TAG_REGEX, "")
            .replace(URL_REGEX, "link")
            .replace(MARKDOWN_REGEX, "")
            .replace("•", ", ")
            .replace("↔", " to ")
            .replace("→", " then ")
            .replace("&", " and ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun splitIntoSentences(text: String, maxChunkChars: Int = 180): List<String> {
        val clean = sanitizeForSpeech(text)
        if (clean.isEmpty()) return emptyList()
        val rawParts = clean.split(SENTENCE_SPLIT_REGEX).map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        rawParts.forEach { part ->
            if (part.length <= maxChunkChars) {
                result.add(part)
            } else {
                // Break long sentences softly at commas/semicolons
                val clauses = part.split(Regex("""(?<=[,;:])\s+"""))
                val buf = StringBuilder()
                clauses.forEach { clause ->
                    if (buf.isNotEmpty() && buf.length + clause.length > maxChunkChars) {
                        result.add(buf.toString().trim())
                        buf.clear()
                    }
                    if (buf.isNotEmpty()) buf.append(' ')
                    buf.append(clause)
                }
                if (buf.isNotEmpty()) result.add(buf.toString().trim())
            }
        }
        return result
    }

    fun containsDevanagari(text: String): Boolean = DEVANAGARI_REGEX.containsMatchIn(text)

    fun intonationPitchForSentence(sentence: String, basePitch: Float): Float {
        val trimmed = sentence.trim()
        return when {
            trimmed.endsWith("?") -> (basePitch * 1.045f).coerceIn(0.75f, 1.38f)
            trimmed.endsWith("!") -> (basePitch * 1.025f).coerceIn(0.75f, 1.38f)
            trimmed.length < 36 -> (basePitch * 1.015f).coerceIn(0.75f, 1.38f)
            else -> basePitch.coerceIn(0.75f, 1.38f)
        }
    }

    fun intonationSpeedForSentence(sentence: String, baseSpeed: Float): Float {
        val trimmed = sentence.trim()
        return when {
            trimmed.endsWith("?") -> (baseSpeed * 0.96f).coerceIn(0.65f, 1.45f)
            trimmed.length > 120 -> (baseSpeed * 1.02f).coerceIn(0.65f, 1.45f)
            else -> baseSpeed.coerceIn(0.65f, 1.45f)
        }
    }
}

class MayaVoiceEngine(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onSpeechFinishedCallback: (() -> Unit)? = null
    private var lastUtteranceId: String = ""

    private var currentLanguage: MayaLanguage = MayaLanguage.HINGLISH
    private var currentSpeed: Float = VoicePreset.SOFT_WARM.speed
    private var currentPitch: Float = VoicePreset.SOFT_WARM.pitch
    private var currentPreset: VoicePreset = VoicePreset.SOFT_WARM
    private var naturalPausesEnabled: Boolean = true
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
                        configureAudioAttributes()
                        val voices = collectVoiceOptions()
                        applyVoiceSelection(preferredVoiceName, currentLanguage, forDevanagari = false)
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
                                    if (utteranceId == lastUtteranceId || utteranceId.isNullOrEmpty()) {
                                        _state.value = _state.value.copy(isSpeaking = false)
                                        val cb = onSpeechFinishedCallback
                                        onSpeechFinishedCallback = null
                                        cb?.invoke()
                                    }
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

    private fun configureAudioAttributes() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        runCatching { tts?.setAudioAttributes(attrs) }
    }

    fun refreshVoices() {
        mainHandler.post {
            if (_state.value.isTtsReady) {
                val voices = collectVoiceOptions()
                _state.value = _state.value.copy(availableVoices = voices)
                applyVoiceSelection(preferredVoiceName, currentLanguage, forDevanagari = false)
            }
        }
    }

    private fun collectVoiceOptions(): List<VoiceOption> {
        val engineVoices: Set<Voice> = tts?.voices.orEmpty()
        return engineVoices
            .filter { voice ->
                val lang = voice.locale.language.lowercase()
                lang == "hi" || lang == "en"
            }
            .map { voice ->
                val score = scoreFemaleNaturalness(voice)
                val qualityLabel = when {
                    voice.quality >= Voice.QUALITY_VERY_HIGH -> "Studio HD"
                    voice.quality >= Voice.QUALITY_HIGH -> "Premium Neural"
                    voice.quality >= Voice.QUALITY_NORMAL -> "Natural"
                    else -> "Standard"
                }
                VoiceOption(
                    name = voice.name,
                    displayName = buildFriendlyVoiceName(voice, qualityLabel),
                    localeTag = voice.locale.toLanguageTag(),
                    isFemaleHint = isFemaleVoiceHint(voice),
                    isOffline = !voice.isNetworkConnectionRequired,
                    qualityScore = score,
                    qualityLabel = qualityLabel,
                )
            }
            .sortedByDescending { it.qualityScore }
            .take(32)
    }

    private fun scoreFemaleNaturalness(voice: Voice): Int {
        var score = 0
        val name = voice.name.lowercase()
        val tag = voice.locale.toLanguageTag().lowercase()

        if (isFemaleVoiceHint(voice)) score += 120
        if (isLikelyMaleVoice(name)) score -= 180

        // Prefer high-quality neural/studio voices
        when {
            voice.quality >= Voice.QUALITY_VERY_HIGH -> score += 85
            voice.quality >= Voice.QUALITY_HIGH -> score += 60
            voice.quality >= Voice.QUALITY_NORMAL -> score += 25
        }
        if (listOf("neural", "wavenet", "natural", "hd", "studio", "network").any { name.contains(it) }) {
            score += 35
        }
        // Favor Indian Hindi & Indian English natural voices
        when {
            tag == "hi-in" -> score += 45
            tag == "en-in" -> score += 40
            tag == "en-us" -> score += 22
            tag == "en-gb" -> score += 18
        }
        // Small reliability bonus for local voices that work offline too
        if (!voice.isNetworkConnectionRequired) score += 12
        return score
    }

    private fun isFemaleVoiceHint(voice: Voice): Boolean {
        val n = voice.name.lowercase()
        if (isLikelyMaleVoice(n)) return false
        return FEMALE_VOICE_HINTS.any { n.contains(it) }
    }

    private fun isLikelyMaleVoice(lowerName: String): Boolean {
        return MALE_VOICE_HINTS.any { lowerName.contains(it) }
    }

    private fun buildFriendlyVoiceName(voice: Voice, qualityLabel: String): String {
        val localeLabel = when (voice.locale.toLanguageTag()) {
            "hi-IN" -> "Hindi (India)"
            "en-IN" -> "English (India)"
            "en-US" -> "English (US)"
            "en-GB" -> "English (UK)"
            else -> voice.locale.displayName
        }
        val persona = when {
            isFemaleVoiceHint(voice) -> "Soft Female"
            isLikelyMaleVoice(voice.name.lowercase()) -> "Male"
            else -> "Balanced"
        }
        val mode = if (voice.isNetworkConnectionRequired) "HD Online" else "Offline"
        return "$localeLabel • $persona • $qualityLabel ($mode)"
    }

    fun updateConfiguration(
        language: MayaLanguage,
        speed: Float,
        pitch: Float,
        voiceName: String,
        preset: VoicePreset = currentPreset,
        naturalPauses: Boolean = naturalPausesEnabled,
    ) {
        currentLanguage = language
        currentSpeed = speed.coerceIn(0.65f, 1.45f)
        currentPitch = pitch.coerceIn(0.75f, 1.38f)
        currentPreset = preset
        naturalPausesEnabled = naturalPauses
        preferredVoiceName = voiceName
        tts?.setSpeechRate(currentSpeed)
        tts?.setPitch(currentPitch)
        if (_state.value.isTtsReady) {
            applyVoiceSelection(voiceName, language, forDevanagari = language == MayaLanguage.HINDI)
        }
    }

    private fun applyVoiceSelection(
        voiceName: String,
        language: MayaLanguage,
        forDevanagari: Boolean,
    ) {
        val engine = tts ?: return
        val voices = engine.voices.orEmpty()

        val explicitChoice = if (voiceName.isNotBlank()) voices.firstOrNull { it.name == voiceName } else null
        val targetLangPrefix = if (forDevanagari || language == MayaLanguage.HINDI) "hi" else "en"

        val chosen = if (explicitChoice != null && (!forDevanagari || explicitChoice.locale.language.equals("hi", ignoreCase = true))) {
            explicitChoice
        } else {
            voices
                .filter { it.locale.language.equals(targetLangPrefix, ignoreCase = true) }
                .maxByOrNull { scoreFemaleNaturalness(it) }
                ?: explicitChoice
                ?: voices
                    .filter { it.locale.language.equals("en", ignoreCase = true) }
                    .maxByOrNull { scoreFemaleNaturalness(it) }
        }

        if (chosen != null) {
            runCatching { engine.voice = chosen }
            val qLabel = when {
                chosen.quality >= Voice.QUALITY_VERY_HIGH -> "Studio HD"
                chosen.quality >= Voice.QUALITY_HIGH -> "Premium Neural"
                else -> "Natural"
            }
            _state.value = _state.value.copy(
                activeVoiceName = buildFriendlyVoiceName(chosen, qLabel),
                activeVoiceQuality = qLabel,
            )
        } else {
            val targetLocale = Locale.forLanguageTag(
                if (forDevanagari) "hi-IN" else language.speechLocaleTag
            )
            runCatching { engine.language = targetLocale }
            _state.value = _state.value.copy(
                activeVoiceName = "${targetLocale.displayName} • Default Female-tuned",
                activeVoiceQuality = "Natural",
            )
        }
    }

    fun startListening(
        language: MayaLanguage = currentLanguage,
        onFinalResult: (String) -> Unit,
    ) {
        mainHandler.post {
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

    /**
     * Speaks text with soft female voice selection, dynamic sentence-level prosody,
     * Hindi/English auto-switching, and subtle natural breathing pauses between sentences.
     */
    fun speak(
        text: String,
        language: MayaLanguage = currentLanguage,
        onFinished: (() -> Unit)? = null,
    ) {
        val sentences = MayaSpeechProsody.splitIntoSentences(text)
        if (sentences.isEmpty()) return

        mainHandler.post {
            onSpeechFinishedCallback = onFinished
            val fullClean = sentences.joinToString(" ")
            _state.value = _state.value.copy(lastSpokenText = fullClean, errorMessage = null)

            if (!_state.value.isTtsReady) {
                _state.value = _state.value.copy(
                    isSpeaking = false,
                    errorMessage = "Voice output engine is still initializing or unavailable.",
                )
                return@post
            }

            val engine = tts ?: return@post
            val hasDevanagari = MayaSpeechProsody.containsDevanagari(fullClean)
            applyVoiceSelection(preferredVoiceName, language, forDevanagari = hasDevanagari)

            engine.stop()
            val pauseMs = if (naturalPausesEnabled) currentPreset.sentencePauseMs else 40L

            sentences.forEachIndexed { idx, sentence ->
                val isLast = idx == sentences.lastIndex
                val utteranceId = UUID.randomUUID().toString()
                if (isLast) lastUtteranceId = utteranceId

                val pitch = MayaSpeechProsody.intonationPitchForSentence(sentence, currentPitch)
                val speed = MayaSpeechProsody.intonationSpeedForSentence(sentence, currentSpeed)
                engine.setPitch(pitch)
                engine.setSpeechRate(speed)

                val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                engine.speak(sentence, queueMode, null, utteranceId)

                if (!isLast && pauseMs > 0L) {
                    engine.playSilentUtterance(pauseMs, TextToSpeech.QUEUE_ADD, "pause_$idx")
                }
            }
        }
    }

    fun openInstallTtsVoicePack() {
        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val settingsIntent = Intent("com.android.settings.TTS_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(installIntent) }
            .recoverCatching { context.startActivity(settingsIntent) }
            .onFailure {
                _state.value = _state.value.copy(
                    errorMessage = "Open Android Settings → Languages & Input → Text-to-speech output to download Hindi/English voice packs."
                )
            }
    }

    fun repeatLastResponse() {
        val last = _state.value.lastSpokenText
        if (last.isNotBlank()) speak(last, currentLanguage)
    }

    fun stopSpeaking() {
        mainHandler.post {
            lastUtteranceId = ""
            onSpeechFinishedCallback = null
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

    companion object {
        private val FEMALE_VOICE_HINTS = listOf(
            "female", "woman", "sfg", "hia", "hid", "hie", "iob", "iol",
            "tpc", "tpd", "enc", "ene", "ena", "ahp", "f00", "f01", "f02",
            "zira", "aria", "jenny", "samantha", "aditi", "raveena", "kavya", "priya", "maya",
        )
        private val MALE_VOICE_HINTS = listOf(
            "male", "man", "guy", "david", "ravi", "prabhat", "m00", "m01", "m02", "end", "enm",
        )
    }
}

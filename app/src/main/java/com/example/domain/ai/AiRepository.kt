package com.example.domain.ai

import com.example.data.model.DeviceSnapshot
import com.example.data.model.MayaIntent
import com.example.data.model.MayaLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class AiReplyChunk(
    val text: String,
    val isComplete: Boolean,
    val intent: MayaIntent,
    val isSamplePreview: Boolean = true,
)

data class AiRequestContext(
    val prompt: String,
    val language: MayaLanguage,
    val displayName: String,
    val memoriesSummary: String,
    val hasImageAttachment: Boolean = false,
    val isOnline: Boolean = true,
    val deviceSnapshot: DeviceSnapshot? = null,
    val pendingRemindersCount: Int = 0,
    val conversationHistoryCount: Int = 0,
)

/**
 * Single AI boundary interface so cloud Gemini via Firebase AI Logic can be plugged in
 * seamlessly once Firebase is enabled. Because Firebase setup was declined, the app uses
 * [LocalPreviewAiRepository] which returns clearly labeled local sample responses and never
 * embeds an API key or makes direct Gemini REST calls.
 */
interface AiRepository {
    val isCloudAiConnected: Boolean
    val backendStatusMessage: String

    fun streamReply(context: AiRequestContext): Flow<AiReplyChunk>
}

class LocalPreviewAiRepository : AiRepository {
    override val isCloudAiConnected: Boolean = false

    override val backendStatusMessage: String =
        "Cloud Gemini AI requires enabling Firebase AI Logic. Using clearly labeled local preview responses right now."

    override fun streamReply(context: AiRequestContext): Flow<AiReplyChunk> = flow {
        val classified = MayaIntentClassifier.classify(context.prompt)
        val fullResponse = buildSampleResponse(context, classified)
        val tokens = fullResponse.split(" ")
        val buffer = StringBuilder()

        tokens.forEachIndexed { index, word ->
            if (index > 0) buffer.append(' ')
            buffer.append(word)
            emit(
                AiReplyChunk(
                    text = buffer.toString(),
                    isComplete = index == tokens.lastIndex,
                    intent = classified.intent,
                    isSamplePreview = true,
                )
            )
            delay(22L)
        }
    }

    private fun buildSampleResponse(
        context: AiRequestContext,
        classified: ClassifiedCommand,
    ): String {
        val name = context.displayName.ifBlank { "Friend" }
        val lang = context.language
        val snapshot = context.deviceSnapshot
        val previewHeader = "[Local Sample Preview — Connect Firebase AI Logic for live Gemini responses]"

        if (!context.isOnline && classified.intent == MayaIntent.GENERAL_CHAT) {
            return when (lang) {
                MayaLanguage.HINDI ->
                    "आप अभी ऑफ़लाइन हैं, $name। लोकल नोट्स, रिमाइंडर्स, डिवाइस जानकारी और फोन कंट्रोल काम कर रहे हैं। लाइव Gemini जवाबों के लिए इंटरनेट और Firebase AI Logic सेटअप आवश्यक है।"
                MayaLanguage.ENGLISH ->
                    "You're offline right now, $name. Local notes, reminders, device info, and phone controls still work seamlessly. Live Gemini AI responses require internet connectivity and Firebase AI Logic."
                MayaLanguage.HINGLISH ->
                    "Abhi aap offline ho, $name. Local notes, reminders, device info aur phone controls bilkul kaam kar rahe hain! Live Gemini replies ke liye internet aur Firebase AI Logic zaroori hai."
            }
        }

        if (context.hasImageAttachment) {
            return "$previewHeader\n\n" + when (lang) {
                MayaLanguage.HINDI ->
                    "मैंने आपकी इमेज अटैचमेंट रिसीव कर ली है, $name। लाइव इमेज और डॉक्यूमेंट समझ (Multimodal Vision) के लिए Firebase AI Logic सक्षम करना आवश्यक है।"
                MayaLanguage.ENGLISH ->
                    "I received your attached image, $name! To run real multimodal image & document understanding, please enable Firebase AI Logic."
                MayaLanguage.HINGLISH ->
                    "Maine aapki attached image receive kar li hai, $name! Real image aur document analysis ke liye Firebase AI Logic enable karna zaroori hai."
            }
        }

        return when (classified.intent) {
            MayaIntent.DEVICE_INFO -> {
                val battery = snapshot?.let { "${it.batteryPercent}%${if (it.isCharging) " (Charging)" else ""}" } ?: "Unavailable"
                val time = snapshot?.formattedTime ?: "--:--"
                val date = snapshot?.formattedDate ?: ""
                val net = if (snapshot?.isConnected == true) snapshot.networkType else "Offline"
                when (lang) {
                    MayaLanguage.HINDI ->
                        "नमस्ते $name! अभी समय $time है ($date)। बैटरी: $battery, नेटवर्क: $net, और आपके ${context.pendingRemindersCount} रिमाइंडर्स बाकी हैं।"
                    MayaLanguage.ENGLISH ->
                        "Hello $name! It's $time on $date. Battery: $battery, Network: $net, and you have ${context.pendingRemindersCount} upcoming reminders."
                    MayaLanguage.HINGLISH ->
                        "Hey $name! Abhi time $time hai ($date). Battery: $battery, Network: $net, aur aapke ${context.pendingRemindersCount} reminders pending hain."
                }
            }

            MayaIntent.REMINDER -> {
                if (classified.missingTimeForReminder) {
                    when (lang) {
                        MayaLanguage.HINDI ->
                            "ज़रूर $name! '${classified.extractedTarget}' के लिए रिमाइंडर सेट कर सकती हूँ—बताइए किस समय और तारीख पर याद दिलाऊँ?"
                        MayaLanguage.ENGLISH ->
                            "Sure $name! I can remind you about '${classified.extractedTarget}'—what date and time should I set?"
                        MayaLanguage.HINGLISH ->
                            "Bilkul $name! '${classified.extractedTarget}' ka reminder set kar sakti hoon—kis time aur date pe yaad dilaun?"
                    }
                } else {
                    when (lang) {
                        MayaLanguage.HINDI ->
                            "बहुत अच्छा! रिमाइंडर्स स्क्रीन से समय कन्फर्म करके लोकल अलार्म शेड्यूल कर सकते हैं।"
                        MayaLanguage.ENGLISH ->
                            "Got it! I can schedule '${classified.extractedTarget}' locally with AlarmManager notifications."
                        MayaLanguage.HINGLISH ->
                            "Samajh gayi! '${classified.extractedTarget}' ko local AlarmManager reminder me save kar sakti hoon."
                    }
                }
            }

            MayaIntent.SENSITIVE_ACTION -> {
                classified.sensitiveReason ?: "This sensitive action requires your confirmation before continuing."
            }

            MayaIntent.GENERAL_CHAT -> {
                val p = context.prompt.lowercase()
                val body = when {
                    p.contains("code") || p.contains("kotlin") || p.contains("python") ->
                        "```kotlin\nfun greetMaya(name: String): String {\n    return \"Namaste \$name! Ready to build something amazing?\"\n}\n```\nSample Kotlin snippet — connect Firebase AI Logic for custom real-time coding assistance."
                    p.contains("math") || p.contains("solve") || Regex("""\d+\s*[+\-*/]\s*\d+""").containsMatchIn(p) ->
                        "For step-by-step live math solving and reasoning, connect Firebase AI Logic. Meanwhile, your offline tools, notes, and quick phone commands are ready!"
                    p.contains("translate") || p.contains("anuvad") ->
                        "Hindi ↔ English translation preview: \"मैं आपकी मदद करने के लिए यहाँ हूँ।\" → \"I am here to help you.\""
                    else -> when (lang) {
                        MayaLanguage.HINDI ->
                            "नमस्ते $name! मैं आपकी दोस्त माया हूँ। यह एक सैंपल प्रीव्यू जवाब है। असली स्मार्ट बातचीत के लिए Firebase AI Logic जोड़ें—तब तक आप मुझसे नोट्स, रिमाइंडर्स, ऐप्स खोलना और फोन कंट्रोल इस्तेमाल कर सकते हैं।"
                        MayaLanguage.ENGLISH ->
                            "Hey $name! I'm MAYA, your personal assistant. This is a sample preview reply. Enable Firebase AI Logic for live Gemini conversations—meanwhile, I can manage local notes, reminders, installed apps, voice, and supported phone controls!"
                        MayaLanguage.HINGLISH ->
                            "Hey $name! Main MAYA hoon, aapki smart assistant. Yeh ek sample preview reply hai—live Gemini AI ke liye Firebase AI Logic enable karna hoga. Tab tak aap voice, notes, reminders, routines aur phone controls use kar sakte ho!"
                    }
                }
                val memoryNote = if (context.memoriesSummary.isNotBlank()) {
                    "\n\nSaved local context active: ${context.memoriesSummary.take(120)}"
                } else ""
                "$previewHeader\n\n$body$memoryNote"
            }

            else -> {
                "$previewHeader\n\n" +
                    "Detected intent: **${classified.intent.displayName}**. " +
                    "You can run supported device actions directly from Home, Voice, or Phone Control."
            }
        }
    }
}

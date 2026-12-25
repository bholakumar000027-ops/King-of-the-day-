package com.example.domain.ai

import com.example.data.model.MayaIntent

data class ClassifiedCommand(
    val intent: MayaIntent,
    val confidence: Float,
    val extractedTarget: String = "",
    val missingTimeForReminder: Boolean = false,
    val sensitiveReason: String? = null,
)

object MayaIntentClassifier {

    fun classify(input: String): ClassifiedCommand {
        val text = input.trim().lowercase()
        if (text.isEmpty()) return ClassifiedCommand(MayaIntent.GENERAL_CHAT, 1f)

        // 1. Sensitive actions ALWAYS checked first for safety
        val sensitivePatterns = listOf(
            "call ", "phone lagao", "dial ", "sms ", "message bhejo", "send sms",
            "send message", "delete all", "sab delete", "clear data", "factory reset",
            "uninstall", "payment", "transfer money",
        )
        if (sensitivePatterns.any { text.contains(it) }) {
            val reason = when {
                text.contains("call") || text.contains("phone lagao") || text.contains("dial") ->
                    "Opening the dialer requires your confirmation before placing any call."
                text.contains("sms") || text.contains("message bhejo") || text.contains("send message") ->
                    "Preparing an SMS requires your review and confirmation."
                else -> "This action could modify or remove data. Please confirm first."
            }
            return ClassifiedCommand(
                intent = MayaIntent.SENSITIVE_ACTION,
                confidence = 0.92f,
                extractedTarget = input.trim(),
                sensitiveReason = reason,
            )
        }

        // 2. Reminders
        if (
            text.contains("remind") || text.contains("reminder") ||
            text.contains("yaad dila") || text.contains("alarm") ||
            text.contains("alert me")
        ) {
            val hasTime = Regex("""\b(\d{1,2}(:\d{2})?\s*(am|pm)?|tomorrow|kal|aaj|today|morning|subah|evening|shaam|night|raat|minutes?|min|hours?|ghante)\b""")
                .containsMatchIn(text)
            val cleanedTitle = input
                .replace(Regex("(?i)(maya,?|please|remind me to|set a? ?reminder (for|to)?|mujh?e|yaad dila dena|yaad dilao|set an? alarm (for)?)"), "")
                .trim()
                .ifEmpty { "Study / Task" }
            return ClassifiedCommand(
                intent = MayaIntent.REMINDER,
                confidence = 0.9f,
                extractedTarget = cleanedTitle,
                missingTimeForReminder = !hasTime && !text.contains("alarm"),
            )
        }

        // 3. Notes
        if (
            text.contains("create note") || text.contains("make a note") ||
            text.contains("take a note") || text.contains("save note") ||
            text.contains("note bana") || text.contains("likh lo") ||
            text.startsWith("note:") || text.startsWith("note ")
        ) {
            val cleaned = input
                .replace(Regex("(?i)(maya,?|please|create a? ?note|make a? ?note|take a? ?note|save note|note bana do|note banao|likh lo|note:?|that)"), "")
                .trim()
                .ifEmpty { input.trim() }
            return ClassifiedCommand(
                intent = MayaIntent.NOTE,
                confidence = 0.89f,
                extractedTarget = cleaned,
            )
        }

        // 4. Device Info (battery, time, date, internet, good morning)
        if (
            text.contains("battery") || text.contains("charging") ||
            text.contains("what time") || text.contains("time kya") || text.contains("samay") ||
            text.contains("date today") || text.contains("aaj ki tarikh") || text.contains("today's date") ||
            text.contains("internet") || text.contains("network") || text.contains("wifi status") ||
            text.contains("device info") || text.contains("phone info") || text.contains("good morning") ||
            text.contains("suprabhat")
        ) {
            return ClassifiedCommand(
                intent = MayaIntent.DEVICE_INFO,
                confidence = 0.91f,
                extractedTarget = text,
            )
        }

        // 5. Phone Control & Settings
        val controlTokens = listOf(
            "flashlight", "torch", "volume", "awaaz", "sound ", "brightness",
            "wifi settings", "wi-fi", "bluetooth", "mobile network", "location settings",
            "display settings", "battery settings", "accessibility", "hotspot",
            "airplane mode", "flight mode", "do not disturb", "dnd", "settings",
        )
        if (controlTokens.any { text.contains(it) }) {
            return ClassifiedCommand(
                intent = MayaIntent.PHONE_CONTROL,
                confidence = 0.9f,
                extractedTarget = text,
            )
        }

        // 6. App Launch
        if (
            text.contains("open ") || text.contains("launch ") ||
            text.contains("kholo") || text.contains("start ") ||
            text.contains("favorite apps")
        ) {
            val target = text
                .replace(Regex("(?i)(maya,?|please|open|launch|kholo|start|app)"), "")
                .trim()
            return ClassifiedCommand(
                intent = MayaIntent.APP_LAUNCH,
                confidence = 0.87f,
                extractedTarget = target,
            )
        }

        // 7. Web Search
        if (
            text.contains("search ") || text.contains("google ") ||
            text.contains("dhundo") || text.contains("look up")
        ) {
            val query = input
                .replace(Regex("(?i)(maya,?|please|search for|search on google|search|google|dhundo|look up)"), "")
                .trim()
                .ifEmpty { input.trim() }
            return ClassifiedCommand(
                intent = MayaIntent.WEB_SEARCH,
                confidence = 0.85f,
                extractedTarget = query,
            )
        }

        return ClassifiedCommand(MayaIntent.GENERAL_CHAT, 0.7f, input.trim())
    }
}

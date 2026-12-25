package com.example.domain.siri

import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

enum class SiriCardType {
    CALCULATION,
    CONVERSION,
    TIMER,
    ALARM,
    CALENDAR,
    MEDIA,
    STORAGE,
    FUN,
    NAVIGATION,
    COMMUNICATION,
    JOKE,
}

data class SiriSkillResult(
    val type: SiriCardType,
    val title: String,
    val value: String,
    val spokenReply: String,
    val subtitle: String = "",
    val timerSeconds: Int? = null,
    val alarmHour: Int? = null,
    val alarmMinute: Int? = null,
    val mediaAction: String? = null, // PLAY_PAUSE, NEXT, PREV, OPEN_MUSIC
    val calendarTitle: String? = null,
    val navigationQuery: String? = null,
    val nearbyQuery: String? = null,
    val emailMode: Boolean = false,
)

/**
 * Safe, zero-eval, pure-Kotlin Siri-style smart skills engine handling
 * calculations, unit conversions, timers, alarms, calendar events,
 * media playback controls, navigation, and classic Siri fun commands
 * in English, Hindi, and Hinglish.
 */
object MayaSiriSkillsEngine {

    private val HINDI_JOKES = listOf(
        "टीचर: बताओ, सबसे पुराना जानवर कौन है? छात्र: ज़ेब्रा! क्योंकि वह अभी भी ब्लैक एंड व्हाइट है।",
        "पप्पू: डॉक्टर साहब, मुझे भूलने की बीमारी हो गई है। डॉक्टर: कब से? पप्पू: क्या कब से?",
        "दोस्त: यार, मेरी घड़ी बंद हो गई है। दूसरा: शायद उसे भी वीकेंड चाहिए!",
    )

    private val ENGLISH_JOKES = listOf(
        "Why do programmers prefer dark mode? Because light attracts bugs!",
        "I told my phone a joke about batteries… it gave me zero reaction.",
        "Why did the AI go to school? To improve its neural networking!",
    )

    private val MOTIVATION = listOf(
        "Har chhota kadam badi jeet ki taraf le jaata hai. Aap bilkul sahi raaste par ho!",
        "Believe in yourself—every expert was once a beginner who kept going.",
        "आज की मेहनत कल की कामयाबी की सबसे मज़बूत नींव है। आगे बढ़ते रहो!",
    )

    fun evaluate(rawInput: String): SiriSkillResult? {
        val input = rawInput.trim()
        if (input.isEmpty()) return null
        val lower = input.lowercase()

        // 1. Timer ("set timer for 5 minutes", "10 sec ka timer lagao")
        if (lower.contains("timer") || lower.contains("countdown")) {
            val seconds = parseDurationSeconds(lower)
            if (seconds != null && seconds > 0) {
                val formatted = formatDuration(seconds)
                return SiriSkillResult(
                    type = SiriCardType.TIMER,
                    title = "Timer Ready",
                    value = formatted,
                    subtitle = "Opening Clock timer for $formatted",
                    spokenReply = "Setting a timer for $formatted right now.",
                    timerSeconds = seconds,
                )
            }
        }

        // 2. Alarm with explicit time ("alarm for 6:30 am", "subah 7 baje ka alarm")
        if (lower.contains("alarm")) {
            val hm = parseTimeHourMinute(lower)
            if (hm != null) {
                val (h, m) = hm
                val amPm = if (h >= 12) "PM" else "AM"
                val displayH = when {
                    h == 0 -> 12
                    h > 12 -> h - 12
                    else -> h
                }
                val formatted = String.format("%d:%02d %s", displayH, m, amPm)
                return SiriSkillResult(
                    type = SiriCardType.ALARM,
                    title = "Alarm",
                    value = formatted,
                    subtitle = "Opening Clock to confirm alarm",
                    spokenReply = "Setting an alarm for $formatted.",
                    alarmHour = h,
                    alarmMinute = m,
                )
            }
        }

        // 3. Calendar event ("schedule meeting", "add event", "calendar event")
        if (lower.contains("calendar") || lower.contains("schedule ") || lower.contains("add event") || lower.contains("meeting")) {
            val title = input
                .replace(Regex("(?i)(maya,?|please|add|create|schedule|calendar|event|on my calendar|for)"), "")
                .trim()
                .ifEmpty { "MAYA Event" }
            return SiriSkillResult(
                type = SiriCardType.CALENDAR,
                title = "Calendar Event",
                value = title,
                subtitle = "Opening Calendar to confirm date & time",
                spokenReply = "I opened Calendar so you can save $title.",
                calendarTitle = title,
            )
        }

        // 4. Media / Music playback controls
        when {
            lower.contains("next song") || lower.contains("next track") || lower.contains("skip song") || lower.contains("agla gaana") ->
                return SiriSkillResult(
                    type = SiriCardType.MEDIA,
                    title = "Media Control",
                    value = "Next Track",
                    subtitle = "Sent media key to active music player",
                    spokenReply = "Skipping to the next track.",
                    mediaAction = "NEXT",
                )
            lower.contains("previous song") || lower.contains("previous track") || lower.contains("pichla gaana") ->
                return SiriSkillResult(
                    type = SiriCardType.MEDIA,
                    title = "Media Control",
                    value = "Previous Track",
                    subtitle = "Sent media key to active music player",
                    spokenReply = "Going back to the previous track.",
                    mediaAction = "PREV",
                )
            lower.contains("pause music") || lower.contains("stop music") || lower.contains("gaana roko") || lower.contains("pause song") ->
                return SiriSkillResult(
                    type = SiriCardType.MEDIA,
                    title = "Media Control",
                    value = "Paused",
                    subtitle = "Sent Play/Pause key to active music player",
                    spokenReply = "Pausing music playback.",
                    mediaAction = "PLAY_PAUSE",
                )
            lower.contains("play music") || lower.contains("resume music") || lower.contains("gaana chalao") || lower.contains("play song") ->
                return SiriSkillResult(
                    type = SiriCardType.MEDIA,
                    title = "Media Control",
                    value = "Playing",
                    subtitle = "Launching or resuming music player",
                    spokenReply = "Resuming your music.",
                    mediaAction = "PLAY_PAUSE",
                )
        }

        // 5. Navigation & Nearby Places
        if (lower.startsWith("navigate to ") || lower.contains("directions to ") || lower.contains("rasta batao")) {
            val dest = input
                .replace(Regex("(?i)(maya,?|please|navigate to|directions to|take me to|rasta batao|ka)"), "")
                .trim()
                .ifEmpty { "Home" }
            return SiriSkillResult(
                type = SiriCardType.NAVIGATION,
                title = "Navigation",
                value = dest,
                subtitle = "Opening Maps navigation",
                spokenReply = "Opening directions to $dest.",
                navigationQuery = dest,
            )
        }
        if (lower.contains("nearby ") || lower.contains("find near me") || lower.contains("paas me")) {
            val place = input
                .replace(Regex("(?i)(maya,?|please|find|nearby|near me|paas me|dikhao)"), "")
                .trim()
                .ifEmpty { "restaurants" }
            return SiriSkillResult(
                type = SiriCardType.NAVIGATION,
                title = "Nearby Places",
                value = place,
                subtitle = "Searching Maps near you",
                spokenReply = "Searching for nearby $place on Maps.",
                nearbyQuery = place,
            )
        }

        // 6. Email shortcut
        if (lower.startsWith("send email") || lower.startsWith("email ") || lower.contains("compose email")) {
            return SiriSkillResult(
                type = SiriCardType.COMMUNICATION,
                title = "Compose Email",
                value = "Email App",
                subtitle = "Opening your email app for review",
                spokenReply = "Opening your email app so you can write and send it.",
                emailMode = true,
            )
        }

        // 7. Device Storage query
        if (lower.contains("storage") || lower.contains("space left") || lower.contains("memory left")) {
            return SiriSkillResult(
                type = SiriCardType.STORAGE,
                title = "Device Storage",
                value = "Checking…",
                subtitle = "Reading real StatFs storage stats",
                spokenReply = "Checking your available storage space.",
            )
        }

        // 8. Unit Conversion
        parseUnitConversion(lower)?.let { return it }

        // 9. Safe Calculator ("what is 125 * 8", "calculate 45 + 15", "square root of 144")
        parseCalculation(lower)?.let { return it }

        // 10. Classic Siri Fun commands
        if (lower.contains("flip a coin") || lower.contains("toss a coin") || lower.contains("sikka uchalo")) {
            val side = if (Random.nextBoolean()) "Heads" else "Tails"
            return SiriSkillResult(
                type = SiriCardType.FUN,
                title = "Coin Flip",
                value = side,
                subtitle = "Fair random toss",
                spokenReply = "It landed on $side!",
            )
        }
        if (lower.contains("roll a die") || lower.contains("roll dice") || lower.contains("dice")) {
            val num = Random.nextInt(1, 7)
            return SiriSkillResult(
                type = SiriCardType.FUN,
                title = "Roll Dice",
                value = num.toString(),
                subtitle = "1 to 6 random roll",
                spokenReply = "You rolled a $num!",
            )
        }
        if (lower.contains("random number")) {
            val nums = Regex("""\d+""").findAll(lower).map { it.value.toIntOrNull() }.filterNotNull().toList()
            val min = nums.getOrNull(0) ?: 1
            val max = (nums.getOrNull(1) ?: 100).coerceAtLeast(min + 1)
            val pick = Random.nextInt(min, max + 1)
            return SiriSkillResult(
                type = SiriCardType.FUN,
                title = "Random Number",
                value = pick.toString(),
                subtitle = "Between $min and $max",
                spokenReply = "Your random number between $min and $max is $pick.",
            )
        }
        if (lower.contains("joke") || lower.contains("chutkula") || lower.contains("hasao")) {
            val useHindi = lower.contains("hindi") || lower.contains("chutkula") || lower.contains("hasao")
            val joke = if (useHindi) HINDI_JOKES.random() else ENGLISH_JOKES.random()
            return SiriSkillResult(
                type = SiriCardType.JOKE,
                title = "Siri-Style Joke",
                value = joke,
                subtitle = if (useHindi) "Hindi Humor" else "Quick Laugh",
                spokenReply = joke,
            )
        }
        if (lower.contains("motivate") || lower.contains("quote") || lower.contains("inspiration")) {
            val quote = MOTIVATION.random()
            return SiriSkillResult(
                type = SiriCardType.JOKE,
                title = "Daily Motivation",
                value = quote,
                subtitle = "Keep shining",
                spokenReply = quote,
            )
        }

        return null
    }

    private fun parseDurationSeconds(text: String): Int? {
        var total = 0
        Regex("""(\d+)\s*(hour|hours|hr|hrs|ghanta|ghante)""").find(text)?.let {
            total += (it.groupValues[1].toIntOrNull() ?: 0) * 3600
        }
        Regex("""(\d+)\s*(minute|minutes|min|mins|m\b)""").find(text)?.let {
            total += (it.groupValues[1].toIntOrNull() ?: 0) * 60
        }
        Regex("""(\d+)\s*(second|seconds|sec|secs|s\b)""").find(text)?.let {
            total += it.groupValues[1].toIntOrNull() ?: 0
        }
        if (total == 0) {
            Regex("""(\d+)""").find(text)?.let {
                total = (it.groupValues[1].toIntOrNull() ?: 0) * 60
            }
        }
        return total.takeIf { it > 0 }
    }

    private fun formatDuration(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return buildString {
            if (h > 0) append("${h}h ")
            if (m > 0) append("${m}m ")
            if (s > 0 || (h == 0 && m == 0)) append("${s}s")
        }.trim()
    }

    private fun parseTimeHourMinute(text: String): Pair<Int, Int>? {
        val match = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""").find(text) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val amPm = match.groupValues[3].lowercase()
        if (hour !in 0..23 || minute !in 0..59) return null

        if (amPm == "pm" && hour in 1..11) hour += 12
        if (amPm == "am" && hour == 12) hour = 0
        if (amPm.isEmpty() && (text.contains("shaam") || text.contains("evening") || text.contains("raat")) && hour in 1..11) {
            hour += 12
        }
        return hour to minute
    }

    private fun parseUnitConversion(text: String): SiriSkillResult? {
        val match = Regex("""(-?\d+(?:\.\d+)?)\s*(km|kilometers?|mi|miles?|kg|kilograms?|lb|lbs|pounds?|c|celsius|f|fahrenheit|m|meters?|ft|feet)\s*(?:to|in|into|me)\s*(km|kilometers?|mi|miles?|kg|kilograms?|lb|lbs|pounds?|c|celsius|f|fahrenheit|m|meters?|ft|feet)""")
            .find(text) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(match.groupValues[2])
        val to = normalizeUnit(match.groupValues[3])

        val converted: Double? = when (from to to) {
            "km" to "mi" -> value * 0.621371
            "mi" to "km" -> value * 1.60934
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value * 0.453592
            "c" to "f" -> value * 9.0 / 5.0 + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            "m" to "ft" -> value * 3.28084
            "ft" to "m" -> value * 0.3048
            else -> null
        }
        converted ?: return null
        val formatted = String.format("%.2f %s", converted, to.uppercase())
        return SiriSkillResult(
            type = SiriCardType.CONVERSION,
            title = "Unit Conversion",
            value = formatted,
            subtitle = "${formatNum(value)} ${from.uppercase()} → $formatted",
            spokenReply = "${formatNum(value)} $from is $formatted.",
        )
    }

    private fun normalizeUnit(u: String): String = when {
        u.startsWith("km") || u.startsWith("kilo") -> if (u.contains("g")) "kg" else "km"
        u.startsWith("mi") -> "mi"
        u.startsWith("kg") -> "kg"
        u.startsWith("lb") || u.startsWith("pound") -> "lb"
        u.startsWith("c") -> "c"
        u.startsWith("f") && u != "ft" && !u.startsWith("feet") -> "f"
        u == "m" || u.startsWith("meter") -> "m"
        u == "ft" || u.startsWith("feet") -> "ft"
        else -> u
    }

    private fun parseCalculation(text: String): SiriSkillResult? {
        Regex("""square root of\s*(\d+(?:\.\d+)?)""").find(text)?.let { m ->
            val x = m.groupValues[1].toDoubleOrNull() ?: return null
            val res = sqrt(x)
            return SiriSkillResult(
                type = SiriCardType.CALCULATION,
                title = "Calculator",
                value = formatNum(res),
                subtitle = "√${formatNum(x)}",
                spokenReply = "The square root of ${formatNum(x)} is ${formatNum(res)}.",
            )
        }

        val expr = text
            .replace(Regex("""^(what is|calculate|calc|solve|kitna hota hai)\s*"""), "")
            .replace("times", "*")
            .replace("x", "*")
            .replace("plus", "+")
            .replace("minus", "-")
            .replace("divided by", "/")
            .replace("?", "")
            .trim()

        if (!expr.any { it in "+-*/^" } || !expr.all { it.isDigit() || it in "+-*/^(). " }) {
            return null
        }
        val result = SafeMathParser(expr).parseOrNull() ?: return null
        val display = formatNum(result)
        return SiriSkillResult(
            type = SiriCardType.CALCULATION,
            title = "Calculator",
            value = display,
            subtitle = expr,
            spokenReply = "$expr equals $display.",
        )
    }

    private fun formatNum(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString()
        else String.format("%.4f", v).trimEnd('0').trimEnd('.')

    private class SafeMathParser(private val str: String) {
        private var pos = -1
        private var ch = 0

        fun parseOrNull(): Double? = runCatching {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) return null
            if (x.isNaN() || x.isInfinite()) null else x
        }.getOrNull()

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(target: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == target) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                eat(')'.code)
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected char")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}

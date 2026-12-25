package com.example

import com.example.domain.voice.MayaSpeechProsody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MayaSpeechProsodyTest {

    @Test
    fun `detects devanagari hindi script accurately`() {
        assertTrue(MayaSpeechProsody.containsDevanagari("नमस्ते! मैं माया हूँ।"))
        assertFalse(MayaSpeechProsody.containsDevanagari("Hey! Main MAYA hoon."))
    }

    @Test
    fun `sanitizes markdown preview tags and code blocks for natural speech`() {
        val raw = "[Local Sample Preview — Connect Firebase] Hello **friend**! ```kotlin\nval x = 1\n```"
        val clean = MayaSpeechProsody.sanitizeForSpeech(raw)
        assertFalse(clean.contains("Local Sample Preview"))
        assertFalse(clean.contains("**"))
        assertTrue(clean.contains("shown the code on your screen"))
    }

    @Test
    fun `splits hindi and english text into natural sentences`() {
        val parts = MayaSpeechProsody.splitIntoSentences("नमस्ते! मैं माया हूँ। How can I help you today?")
        assertEquals(3, parts.size)
    }

    @Test
    fun `applies gentle pitch lift on questions`() {
        val base = 1.07f
        val questionPitch = MayaSpeechProsody.intonationPitchForSentence("Kaise ho aap?", base)
        val statementPitch = MayaSpeechProsody.intonationPitchForSentence("This is a regular detailed explanation sentence for testing.", base)
        assertTrue(questionPitch > statementPitch)
    }
}

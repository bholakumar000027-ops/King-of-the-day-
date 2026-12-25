package com.example

import com.example.data.model.MayaIntent
import com.example.data.model.MayaLanguage
import com.example.domain.ai.AiRequestContext
import com.example.domain.ai.LocalPreviewAiRepository
import com.example.domain.ai.MayaIntentClassifier
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MayaIntentClassifierTest {

    @Test
    fun `classifies sensitive call and sms commands`() {
        val call = MayaIntentClassifier.classify("Call mom right now")
        assertEquals(MayaIntent.SENSITIVE_ACTION, call.intent)

        val sms = MayaIntentClassifier.classify("Message bhejo Rahul ko")
        assertEquals(MayaIntent.SENSITIVE_ACTION, sms.intent)
    }

    @Test
    fun `classifies reminder with missing time for clarification`() {
        val result = MayaIntentClassifier.classify("MAYA, remind me to study")
        assertEquals(MayaIntent.REMINDER, result.intent)
        assertTrue(result.missingTimeForReminder)
    }

    @Test
    fun `classifies hinglish note creation`() {
        val result = MayaIntentClassifier.classify("Note bana do buy milk")
        assertEquals(MayaIntent.NOTE, result.intent)
        assertTrue(result.extractedTarget.contains("buy milk", ignoreCase = true))
    }

    @Test
    fun `classifies phone controls and app launch`() {
        assertEquals(MayaIntent.PHONE_CONTROL, MayaIntentClassifier.classify("Turn on flashlight").intent)
        assertEquals(MayaIntent.PHONE_CONTROL, MayaIntentClassifier.classify("Open wifi settings").intent)
        assertEquals(MayaIntent.APP_LAUNCH, MayaIntentClassifier.classify("Open YouTube").intent)
        assertEquals(MayaIntent.DEVICE_INFO, MayaIntentClassifier.classify("Good morning MAYA").intent)
        assertEquals(MayaIntent.WEB_SEARCH, MayaIntentClassifier.classify("Search Kotlin compose tips").intent)
    }

    @Test
    fun `local preview ai returns clearly labeled offline reply`() = runTest {
        val repo = LocalPreviewAiRepository()
        assertFalse(repo.isCloudAiConnected)
        val reply = repo.streamReply(
            AiRequestContext(
                prompt = "Hello MAYA",
                language = MayaLanguage.HINGLISH,
                displayName = "Test",
                memoriesSummary = "",
                isOnline = false,
            )
        ).last()
        assertTrue(reply.isComplete)
        assertTrue(reply.text.contains("offline", ignoreCase = true))
    }
}

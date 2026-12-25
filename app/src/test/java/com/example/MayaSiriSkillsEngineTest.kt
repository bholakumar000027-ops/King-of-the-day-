package com.example

import com.example.domain.siri.MayaSiriSkillsEngine
import com.example.domain.siri.SiriCardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MayaSiriSkillsEngineTest {

    @Test
    fun `evaluates safe arithmetic calculations`() {
        val mul = MayaSiriSkillsEngine.evaluate("What is 145 * 24?")
        assertNotNull(mul)
        assertEquals(SiriCardType.CALCULATION, mul?.type)
        assertEquals("3480", mul?.value)

        val root = MayaSiriSkillsEngine.evaluate("Square root of 144")
        assertEquals("12", root?.value)
    }

    @Test
    fun `converts units accurately`() {
        val kmToMi = MayaSiriSkillsEngine.evaluate("Convert 10 km to miles")
        assertNotNull(kmToMi)
        assertEquals(SiriCardType.CONVERSION, kmToMi?.type)
        assertTrue(kmToMi?.value?.startsWith("6.21") == true)

        val cToF = MayaSiriSkillsEngine.evaluate("100 c to f")
        assertTrue(cToF?.value?.startsWith("212") == true)
    }

    @Test
    fun `parses timers alarms calendar and media controls`() {
        val timer = MayaSiriSkillsEngine.evaluate("Set timer for 5 minutes")
        assertEquals(SiriCardType.TIMER, timer?.type)
        assertEquals(300, timer?.timerSeconds)

        val alarm = MayaSiriSkillsEngine.evaluate("Set alarm for 7:30 am")
        assertEquals(SiriCardType.ALARM, alarm?.type)
        assertEquals(7, alarm?.alarmHour)
        assertEquals(30, alarm?.alarmMinute)

        val nextTrack = MayaSiriSkillsEngine.evaluate("agla gaana")
        assertEquals(SiriCardType.MEDIA, nextTrack?.type)
        assertEquals("NEXT", nextTrack?.mediaAction)

        val event = MayaSiriSkillsEngine.evaluate("Schedule team meeting")
        assertEquals(SiriCardType.CALENDAR, event?.type)
    }

    @Test
    fun `supports coin flip dice roll jokes and storage`() {
        val coin = MayaSiriSkillsEngine.evaluate("Flip a coin")
        assertTrue(coin?.value == "Heads" || coin?.value == "Tails")

        val dice = MayaSiriSkillsEngine.evaluate("Roll dice")
        val roll = dice?.value?.toIntOrNull()
        assertNotNull(roll)
        assertTrue(roll in 1..6)

        val joke = MayaSiriSkillsEngine.evaluate("Tell me a joke")
        assertEquals(SiriCardType.JOKE, joke?.type)

        val storage = MayaSiriSkillsEngine.evaluate("Check storage left")
        assertEquals(SiriCardType.STORAGE, storage?.type)
    }
}

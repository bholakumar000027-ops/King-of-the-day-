package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MayaDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.domain.device.PhoneControlEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches MAYA AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MAYA AI", context.getString(R.string.app_name))
    }

    @Test
    fun `room database persists notes and reminders offline`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = MayaDatabase.getInstance(context)
        db.noteDao().insert(NoteEntity(title = "Study", content = "Kotlin Coroutines"))
        val notes = db.noteDao().observeNotes().first()
        assertTrue(notes.any { it.title == "Study" })

        val trigger = System.currentTimeMillis() + 60_000L
        db.reminderDao().insert(ReminderEntity(title = "Exam Prep", triggerAtMillis = trigger))
        val rems = db.reminderDao().observeReminders().first()
        assertTrue(rems.any { it.title == "Exam Prep" })
    }

    @Test
    fun `phone control engine returns device snapshot safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = PhoneControlEngine(context)
        val snapshot = engine.getDeviceSnapshot()
        assertTrue(snapshot.maxMediaVolume >= 1)
        assertTrue(snapshot.formattedTime.isNotBlank())
    }
}

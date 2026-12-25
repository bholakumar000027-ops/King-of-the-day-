package com.example.data.repository

import com.example.data.local.AppPreferenceDao
import com.example.data.local.AppPreferenceEntity
import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryDao
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageDao
import com.example.data.local.MessageEntity
import com.example.data.local.NoteDao
import com.example.data.local.NoteEntity
import com.example.data.local.NotificationLogDao
import com.example.data.local.NotificationLogEntity
import com.example.data.local.ReminderDao
import com.example.data.local.ReminderEntity
import com.example.data.local.RoutineDao
import com.example.data.local.RoutineEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class MayaDataRepository(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
    private val noteDao: NoteDao,
    private val reminderDao: ReminderDao,
    private val routineDao: RoutineDao,
    private val memoryDao: MemoryDao,
    private val appPreferenceDao: AppPreferenceDao,
    private val notificationLogDao: NotificationLogDao,
) {
    // Conversations & Messages
    val conversations: Flow<List<ConversationEntity>> = conversationDao.observeConversations()
    val favoriteMessages: Flow<List<MessageEntity>> = messageDao.observeFavoriteMessages()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        messageDao.observeMessages(conversationId)

    suspend fun createConversation(title: String, languageCode: String): Long =
        conversationDao.insert(
            ConversationEntity(
                title = title.trim().ifEmpty { "New chat with MAYA" }.take(60),
                languageCode = languageCode,
            )
        )

    suspend fun renameConversation(id: Long, title: String) {
        val current = conversationDao.getById(id) ?: return
        conversationDao.update(
            current.copy(title = title.trim().ifEmpty { current.title }.take(60), updatedAt = System.currentTimeMillis())
        )
    }

    suspend fun touchConversation(id: Long) {
        val current = conversationDao.getById(id) ?: return
        conversationDao.update(current.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun togglePinConversation(conversation: ConversationEntity) {
        conversationDao.update(conversation.copy(isPinned = !conversation.isPinned))
    }

    suspend fun deleteConversation(id: Long) = conversationDao.deleteById(id)

    suspend fun addMessage(message: MessageEntity): Long {
        val id = messageDao.insert(message)
        touchConversation(message.conversationId)
        return id
    }

    suspend fun updateMessageText(id: Long, text: String, isSample: Boolean) =
        messageDao.updateText(id, text, isSample)

    suspend fun toggleMessageFavorite(message: MessageEntity) =
        messageDao.setFavorite(message.id, !message.isFavorite)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        messageDao.getMessagesOnce(conversationId)

    suspend fun deleteMessage(id: Long) = messageDao.deleteById(id)

    // Notes
    val notes: Flow<List<NoteEntity>> = noteDao.observeNotes()

    suspend fun addNote(title: String, content: String, isVoiceNote: Boolean = false): Long =
        noteDao.insert(
            NoteEntity(
                title = title.trim().ifEmpty { "Quick Note" },
                content = content.trim(),
                isVoiceNote = isVoiceNote,
            )
        )

    suspend fun updateNote(note: NoteEntity) =
        noteDao.update(note.copy(updatedAt = System.currentTimeMillis()))

    suspend fun togglePinNote(note: NoteEntity) =
        noteDao.update(note.copy(isPinned = !note.isPinned, updatedAt = System.currentTimeMillis()))

    suspend fun deleteNote(id: Long) = noteDao.deleteById(id)

    // Reminders
    val reminders: Flow<List<ReminderEntity>> = reminderDao.observeReminders()

    suspend fun addReminder(reminder: ReminderEntity): Long = reminderDao.insert(reminder)

    suspend fun updateReminder(reminder: ReminderEntity) = reminderDao.update(reminder)

    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getById(id)

    suspend fun getPendingRemindersOnce(): List<ReminderEntity> = reminderDao.getPendingOnce()

    suspend fun deleteReminder(id: Long) = reminderDao.deleteById(id)

    // Routines
    val routines: Flow<List<RoutineEntity>> = routineDao.observeRoutines()

    suspend fun addRoutine(routine: RoutineEntity): Long = routineDao.insert(routine)

    suspend fun updateRoutine(routine: RoutineEntity) = routineDao.update(routine)

    suspend fun deleteRoutine(id: Long) = routineDao.deleteById(id)

    suspend fun ensureDefaultRoutines() {
        if (routineDao.getAllOnce().isEmpty()) {
            routineDao.insert(
                RoutineEntity(
                    name = "Good Morning MAYA",
                    triggerPhrase = "good morning",
                    description = "Warm greeting with current time, date, battery status, and upcoming reminders.",
                    actionsSummary = "Greeting • Time & Date • Battery • Reminders",
                    isEnabled = true,
                )
            )
            routineDao.insert(
                RoutineEntity(
                    name = "Study Focus Setup",
                    triggerPhrase = "study mode",
                    description = "Creates a quick study checklist note and opens Do Not Disturb settings.",
                    actionsSummary = "Study Note • DND Settings • Spoken Prompt",
                    isEnabled = true,
                )
            )
            routineDao.insert(
                RoutineEntity(
                    name = "Favorite Apps Hub",
                    triggerPhrase = "open my favorite apps",
                    description = "Opens your launcher with your starred favorite apps ready to tap.",
                    actionsSummary = "Navigate to Launcher • Filter Favorites",
                    isEnabled = true,
                )
            )
        }
    }

    // Memory
    val memories: Flow<List<MemoryEntity>> = memoryDao.observeMemories()

    suspend fun addMemory(category: String, key: String, value: String): Long =
        memoryDao.insert(
            MemoryEntity(
                category = category.trim().ifEmpty { "Preference" },
                memoryKey = key.trim(),
                memoryValue = value.trim(),
                isUserApproved = true,
                updatedAt = System.currentTimeMillis(),
            )
        )

    suspend fun updateMemory(memory: MemoryEntity) =
        memoryDao.update(memory.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteMemory(id: Long) = memoryDao.deleteById(id)

    // Installed app preferences
    val appPreferences: Flow<List<AppPreferenceEntity>> = appPreferenceDao.observePreferences()

    suspend fun toggleFavoriteApp(packageName: String) {
        val current = appPreferenceDao.getPreference(packageName)
        appPreferenceDao.upsert(
            AppPreferenceEntity(
                packageName = packageName,
                isFavorite = !(current?.isFavorite ?: false),
                lastOpenedAt = current?.lastOpenedAt ?: 0L,
            )
        )
    }

    suspend fun markAppOpened(packageName: String) {
        val current = appPreferenceDao.getPreference(packageName)
        appPreferenceDao.upsert(
            AppPreferenceEntity(
                packageName = packageName,
                isFavorite = current?.isFavorite ?: false,
                lastOpenedAt = System.currentTimeMillis(),
            )
        )
    }

    // Notification logs (only stored when user enables Notification Listener Service)
    val recentNotifications: Flow<List<NotificationLogEntity>> = notificationLogDao.observeRecentNotifications()

    suspend fun logNotification(appName: String, title: String, text: String) {
        notificationLogDao.insert(
            NotificationLogEntity(appName = appName, title = title, text = text)
        )
    }

    suspend fun clearNotificationLogs() = notificationLogDao.clearAll()

    // Full local data export as JSON
    suspend fun exportUserDataJson(displayName: String, languageCode: String): String {
        val root = JSONObject()
        root.put("exportedAt", System.currentTimeMillis())
        root.put("app", "MAYA AI Assistant")
        root.put("storage", "Local Device (Room + DataStore)")
        root.put("displayName", displayName)
        root.put("language", languageCode)

        val notesArr = JSONArray()
        noteDao.getAllOnce().forEach { n ->
            notesArr.put(
                JSONObject()
                    .put("title", n.title)
                    .put("content", n.content)
                    .put("pinned", n.isPinned)
                    .put("voiceNote", n.isVoiceNote)
            )
        }
        root.put("notes", notesArr)

        val remArr = JSONArray()
        reminderDao.getAllOnce().forEach { r ->
            remArr.put(
                JSONObject()
                    .put("title", r.title)
                    .put("triggerAtMillis", r.triggerAtMillis)
                    .put("repeat", r.repeatFrequency)
                    .put("completed", r.isCompleted)
            )
        }
        root.put("reminders", remArr)

        val memArr = JSONArray()
        memoryDao.getAllOnce().forEach { m ->
            memArr.put(
                JSONObject()
                    .put("category", m.category)
                    .put("key", m.memoryKey)
                    .put("value", m.memoryValue)
            )
        }
        root.put("memories", memArr)

        val routineArr = JSONArray()
        routineDao.getAllOnce().forEach { rt ->
            routineArr.put(
                JSONObject()
                    .put("name", rt.name)
                    .put("triggerPhrase", rt.triggerPhrase)
                    .put("enabled", rt.isEnabled)
            )
        }
        root.put("routines", routineArr)

        val msgArr = JSONArray()
        messageDao.getAllMessagesOnce().forEach { msg ->
            msgArr.put(
                JSONObject()
                    .put("conversationId", msg.conversationId)
                    .put("isUser", msg.isUser)
                    .put("text", msg.text)
                    .put("intent", msg.intentName)
                    .put("timestamp", msg.timestamp)
            )
        }
        root.put("messages", msgArr)

        return root.toString(2)
    }

    suspend fun clearAllUserData() {
        conversationDao.deleteAll()
        noteDao.deleteAll()
        reminderDao.deleteAll()
        routineDao.deleteAll()
        memoryDao.deleteAll()
        notificationLogDao.clearAll()
    }
}

package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.data.model.MayaLanguage
import com.example.data.model.RepeatFrequency
import com.example.domain.voice.MayaVoiceEngine
import com.example.ui.components.MayaBackdrop
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaTopBar
import com.example.ui.theme.LocalMayaColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun NotesScreen(
    notes: List<NoteEntity>,
    voiceEngine: MayaVoiceEngine,
    language: MayaLanguage,
    onAddNote: (String, String, Boolean) -> Unit,
    onUpdateNote: (NoteEntity) -> Unit,
    onTogglePin: (NoteEntity) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }

    var draftTitle by remember { mutableStateOf("") }
    var draftContent by remember { mutableStateOf("") }
    var draftIsVoice by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceEngine.startListening(language) { text ->
                draftContent = if (draftContent.isBlank()) text else "$draftContent\n$text"
                draftIsVoice = true
                if (draftTitle.isBlank()) draftTitle = text.take(28)
                showEditor = true
            }
        }
    }

    val filtered = remember(notes, query) {
        if (query.isBlank()) notes else notes.filter {
            it.title.contains(query, ignoreCase = true) || it.content.contains(query, ignoreCase = true)
        }
    }
    val formatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingNote = null
                    draftTitle = ""
                    draftContent = ""
                    draftIsVoice = false
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("notes_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create note", tint = Color.White)
            }
        },
    ) { padding ->
        MayaBackdrop(modifier = Modifier.padding(padding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                MayaTopBar(
                    title = "Smart Notes",
                    subtitle = "${notes.size} offline notes saved",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = {
                                val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (ok) {
                                    voiceEngine.startListening(language) { text ->
                                        draftTitle = text.take(28)
                                        draftContent = text
                                        draftIsVoice = true
                                        editingNote = null
                                        showEditor = true
                                    }
                                } else {
                                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.testTag("notes_voice_button"),
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = "Voice to note", tint = MaterialTheme.colorScheme.tertiary)
                        }
                    },
                )

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search notes…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No notes yet. Tap + to write a note or the microphone icon for voice-to-note.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { note ->
                            MayaGlassCard(
                                onClick = {
                                    editingNote = note
                                    draftTitle = note.title
                                    draftContent = note.content
                                    draftIsVoice = note.isVoiceNote
                                    showEditor = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            formatter.format(Date(note.updatedAt)) + if (note.isVoiceNote) " • Voice Note" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                    IconButton(onClick = { onTogglePin(note) }) {
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = stringResource(R.string.cd_pin),
                                            tint = if (note.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(note.content, style = MaterialTheme.typography.bodyMedium, maxLines = 4)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (editingNote == null) "New Note" else "Edit Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.testTag("note_title_input"),
                    )
                    OutlinedTextField(
                        value = draftContent,
                        onValueChange = { draftContent = it },
                        label = { Text("Content") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.testTag("note_content_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (draftTitle.isNotBlank() || draftContent.isNotBlank()) {
                            val existing = editingNote
                            if (existing == null) {
                                onAddNote(draftTitle, draftContent, draftIsVoice)
                            } else {
                                onUpdateNote(existing.copy(title = draftTitle.trim(), content = draftContent.trim()))
                            }
                            showEditor = false
                        }
                    },
                    modifier = Modifier.testTag("note_save_button"),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    draftTitleFromAssistant: String?,
    onClearDraft: () -> Unit,
    onSaveReminder: (Long?, String, String, Long, String) -> Unit,
    onToggleCompleted: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ReminderEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var triggerMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 60 * 60 * 1000L) }
    var repeatFreq by remember { mutableStateOf(RepeatFrequency.NONE.code) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* handled gracefully */ }

    LaunchedEffect(draftTitleFromAssistant) {
        if (!draftTitleFromAssistant.isNullOrBlank()) {
            editing = null
            title = draftTitleFromAssistant
            desc = "Scheduled via MAYA"
            triggerMillis = System.currentTimeMillis() + 30 * 60 * 1000L
            repeatFreq = RepeatFrequency.NONE.code
            showDialog = true
            onClearDraft()
        }
    }

    val formatter = remember { SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault()) }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    ensureNotificationPermission()
                    editing = null
                    title = ""
                    desc = ""
                    triggerMillis = System.currentTimeMillis() + 60 * 60 * 1000L
                    repeatFreq = RepeatFrequency.NONE.code
                    showDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("reminders_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add reminder", tint = Color.White)
            }
        },
    ) { padding ->
        MayaBackdrop(modifier = Modifier.padding(padding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                MayaTopBar(
                    title = "Reminders",
                    subtitle = "Scheduled with AlarmManager",
                    onBack = onBack,
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (reminders.isEmpty()) {
                        item {
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "No reminders yet. Tap + to schedule a local alert.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(reminders, key = { it.id }) { rem ->
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onToggleCompleted(rem) }) {
                                        Icon(
                                            imageVector = if (rem.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = "Toggle completed",
                                            tint = if (rem.isCompleted) LocalMayaColors.current.success else MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rem.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            textDecoration = if (rem.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        )
                                        Text(
                                            text = "${formatter.format(Date(rem.triggerAtMillis))} • ${RepeatFrequency.fromCode(rem.repeatFrequency).label}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.tertiary,
                                        )
                                    }
                                    IconButton(onClick = {
                                        editing = rem
                                        title = rem.title
                                        desc = rem.description
                                        triggerMillis = rem.triggerAtMillis
                                        repeatFreq = rem.repeatFrequency
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                                    }
                                    IconButton(onClick = { onDelete(rem.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (!rem.isCompleted) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onSnooze(rem) }) {
                                            Icon(Icons.Default.Snooze, contentDescription = null)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Snooze 10m")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        val cal = remember(triggerMillis) {
            Calendar.getInstance().apply { timeInMillis = triggerMillis }
        }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "New Reminder" else "Edit Reminder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("What should I remind you?") },
                        singleLine = true,
                        modifier = Modifier.testTag("reminder_title_input"),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Details (optional)") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val updated = Calendar.getInstance().apply {
                                            timeInMillis = triggerMillis
                                            set(y, m, d)
                                        }
                                        triggerMillis = updated.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH),
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Pick Date") }
                        OutlinedButton(
                            onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        val updated = Calendar.getInstance().apply {
                                            timeInMillis = triggerMillis
                                            set(Calendar.HOUR_OF_DAY, h)
                                            set(Calendar.MINUTE, min)
                                            set(Calendar.SECOND, 0)
                                        }
                                        triggerMillis = updated.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    false,
                                ).show()
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Pick Time") }
                    }
                    Text(
                        "Scheduled: ${formatter.format(Date(triggerMillis))}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RepeatFrequency.entries.forEach { freq ->
                            FilterChip(
                                selected = repeatFreq == freq.code,
                                onClick = { repeatFreq = freq.code },
                                label = { Text(freq.label) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onSaveReminder(editing?.id, title, desc, triggerMillis, repeatFreq)
                            showDialog = false
                        }
                    },
                    modifier = Modifier.testTag("reminder_save_button"),
                ) { Text("Schedule") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

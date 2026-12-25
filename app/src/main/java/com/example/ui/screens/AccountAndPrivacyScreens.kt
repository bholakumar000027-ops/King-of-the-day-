package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.local.MemoryEntity
import com.example.data.preferences.MayaUserPreferences
import com.example.service.MayaNotificationListenerService
import com.example.ui.components.MayaBackdrop
import com.example.ui.components.MayaConfirmDialog
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaTopBar
import com.example.ui.theme.LocalMayaColors

@Composable
fun MemoryScreen(
    memories: List<MemoryEntity>,
    memoryEnabled: Boolean,
    onToggleMemoryEnabled: (Boolean) -> Unit,
    onAddMemory: (String, String, String) -> Unit,
    onUpdateMemory: (MemoryEntity) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onExportData: () -> Unit,
    onBack: () -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MemoryEntity?>(null) }
    var category by remember { mutableStateOf("Preference") }
    var key by remember { mutableStateOf("") }
    var value by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editing = null
                    category = "Preference"
                    key = ""
                    value = ""
                    showDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("memory_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add memory", tint = Color.White)
            }
        },
    ) { padding ->
        MayaBackdrop(modifier = Modifier.padding(padding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                MayaTopBar(
                    title = "Personal AI Memory",
                    subtitle = "100% user-approved local memory",
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = onExportData) {
                            Icon(Icons.Default.Download, contentDescription = "Export data")
                        }
                    },
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item {
                        MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                            SettingToggleRow(
                                title = "Enable Personal Memory",
                                subtitle = "MAYA only remembers details you explicitly save here.",
                                checked = memoryEnabled,
                                onCheckedChange = onToggleMemoryEnabled,
                            )
                        }
                    }

                    if (memories.isEmpty()) {
                        item {
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        "No saved memories yet. Tap + to add your name preference, study goals, or favorite style.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    } else {
                        items(memories, key = { it.id }) { item ->
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                        Text(item.memoryKey, style = MaterialTheme.typography.titleMedium)
                                        Text(item.memoryValue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = {
                                        editing = item
                                        category = item.category
                                        key = item.memoryKey
                                        value = item.memoryValue
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                                    }
                                    IconButton(onClick = { onDeleteMemory(item.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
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
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editing == null) "Save Memory" else "Edit Memory") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                    OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Label (e.g., Study Time)") }, singleLine = true)
                    OutlinedTextField(value = value, onValueChange = { value = it }, label = { Text("Value") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (key.isNotBlank() && value.isNotBlank()) {
                        val existing = editing
                        if (existing == null) onAddMemory(category, key, value)
                        else onUpdateMemory(existing.copy(category = category.trim(), memoryKey = key.trim(), memoryValue = value.trim()))
                        showDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
fun PrivacyDashboardScreen(
    onExportData: () -> Unit,
    onDeleteAllData: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
    val listenerGranted = MayaNotificationListenerService.isPermissionGranted(context)

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPolicyDialog by remember { mutableStateOf<String?>(null) }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "Privacy Dashboard", subtitle = "Transparency & full data control", onBack = onBack)
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = LocalMayaColors.current.success)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Zero Secret Recording Pledge", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "• Microphone is active only when you tap Talk or explicitly enable the visible Wake-Word foreground service.\n" +
                            "• Sensitive actions (Dialer, SMS) always require confirmation.\n" +
                            "• No analytics SDKs, no hidden tracking, no private API keys in APK.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Permission Status", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    PermissionRow("Microphone (Voice)", micGranted)
                    PermissionRow("Notifications (Reminders)", notifGranted)
                    PermissionRow("Notification Listener (Optional)", listenerGranted)
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CloudOff, contentDescription = null, tint = LocalMayaColors.current.warning)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Storage: Local Device Only", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "All chats, notes, reminders, routines, and memories are stored locally in Room & DataStore because Firebase setup was declined.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onExportData, modifier = Modifier.weight(1f).testTag("privacy_export_button")) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete All", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showPolicyDialog = "PRIVACY" }, modifier = Modifier.weight(1f)) {
                        Text("Privacy Policy")
                    }
                    OutlinedButton(onClick = { showPolicyDialog = "TERMS" }, modifier = Modifier.weight(1f)) {
                        Text("Terms")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        MayaConfirmDialog(
            title = "Delete All Local Data?",
            message = "This permanently removes your saved chats, notes, reminders, routines, memories, and preferences from this device.",
            confirmLabel = "Delete Everything",
            onConfirm = {
                onDeleteAllData()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    showPolicyDialog?.let { mode ->
        AlertDialog(
            onDismissRequest = { showPolicyDialog = null },
            title = { Text(if (mode == "PRIVACY") "Privacy Policy" else "Terms of Use") },
            text = {
                Text(
                    if (mode == "PRIVACY") {
                        "MAYA AI stores your notes, reminders, chat history, routines, and approved memory locally on this device. No ambient audio is recorded or uploaded. Phone controls run through official Android APIs and user-initiated Intents."
                    } else {
                        "MAYA AI assists with reminders, notes, voice interaction, and supported Android Intents. Sensitive actions such as opening the dialer or SMS require your review and confirmation. Live cloud Gemini responses require enabling Firebase AI Logic."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = { Button(onClick = { showPolicyDialog = null }) { Text("Close") } },
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (granted) Icons.Default.CheckCircle else Icons.Default.Warning,
            contentDescription = null,
            tint = if (granted) LocalMayaColors.current.success else LocalMayaColors.current.warning,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            if (granted) "Allowed" else "Off",
            style = MaterialTheme.typography.labelMedium,
            color = if (granted) LocalMayaColors.current.success else LocalMayaColors.current.warning,
        )
    }
}

@Composable
fun ProfileScreen(
    prefs: MayaUserPreferences,
    onSaveProfile: (String, String) -> Unit,
    onThemeChange: (String) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
) {
    var name by remember(prefs.displayName) { mutableStateOf(prefs.displayName) }
    var email by remember(prefs.userEmail) { mutableStateOf(prefs.userEmail) }
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_maya_avatar) else null

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "Profile & Appearance", onBack = onBack)
            }
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AsyncImage(
                        model = R.drawable.img_maya_avatar,
                        contentDescription = stringResource(R.string.cd_maya_avatar),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(92.dp).clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(prefs.displayName, style = MaterialTheme.typography.headlineMedium)
                    Text("Local Guest Profile", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional local note)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { onSaveProfile(name, email) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Save Profile")
                    }
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("DARK" to "Dark", "LIGHT" to "Light", "SYSTEM" to "System").forEach { (code, label) ->
                            FilterChip(
                                selected = prefs.themeMode == code,
                                onClick = { onThemeChange(code) },
                                label = { Text(label) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    SettingToggleRow("Reduced Motion", "Keep AI orb calmer for comfort", prefs.reducedMotion, onReducedMotionChange)
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingToggleRow("Haptic Feedback", "Subtle tactile tap on mic & orb", prefs.hapticsEnabled, onHapticsChange)
                }
            }
            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Return to Guest Access Screen")
                }
            }
        }
    }
}

@Composable
fun HelpSupportScreen(onBack: () -> Unit) {
    val faqs = listOf(
        "What works offline?" to "Notes, voice-to-note, reminders (AlarmManager), routines, flashlight, volume, brightness, installed app launcher, battery/network info, and viewing cached chat history all work offline.",
        "How do I enable live Gemini AI?" to "Because Firebase setup was declined during project creation, AI chat uses clearly labeled local preview responses. Re-run Firebase setup in AI Studio to connect Gemini via Firebase AI Logic and Cloud Firestore.",
        "How do I improve Hindi voice quality?" to "Open Android Settings → System → Languages & Input → Text-to-speech output → Speech Services by Google, then download the Hindi (India) or English (India) female voice pack.",
        "Why does Wi-Fi / Bluetooth open Settings?" to "Modern Android versions restrict apps from silently toggling system radios. MAYA honestly opens the exact Android Settings screen instead of faking a toggle.",
    )
    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "Help & Support", subtitle = "Quick guide & troubleshooting", onBack = onBack)
            }
            items(faqs) { (q, a) ->
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(q, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AboutMayaScreen(onBack: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_maya_avatar) else null
    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "About MAYA", onBack = onBack)
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = R.drawable.img_maya_avatar,
                            contentDescription = stringResource(R.string.cd_maya_avatar),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(84.dp).clip(CircleShape),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("MAYA AI Assistant", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "Version ${BuildConfig.VERSION_NAME} • Native Kotlin & Compose",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Designed with a warm, friendly Hindi/English/Hinglish personality. Built on Clean Architecture, MVVM, Room, DataStore, Navigation Compose, Material 3, SpeechRecognizer, TextToSpeech, AlarmManager, and genuine Android Intent APIs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Current Backend Status", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "• Local Persistence: Active (Room + DataStore)\n" +
                            "• Voice Engine: Active (SpeechRecognizer + TextToSpeech)\n" +
                            "• Phone Control: Active (Android APIs & Intents)\n" +
                            "• Reminders & Alarms: Active (AlarmManager)\n" +
                            "• Cloud Gemini AI / Auth / Firestore: Disabled (Firebase setup declined; preview mode active)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

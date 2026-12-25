package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.data.local.RoutineEntity
import com.example.data.model.ExploreCategoryItem
import com.example.data.model.MayaLanguage
import com.example.ui.components.MayaBackdrop
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExploreScreen(
    items: List<ExploreCategoryItem>,
    onRunPrompt: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenReminders: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_explore_banner) else null
    var selectedCategory by remember { mutableStateOf("All") }
    val categories = remember(items) { listOf("All") + items.map { it.category }.distinct() }
    val filtered = remember(items, selectedCategory) {
        if (selectedCategory == "All") items else items.filter { it.category == selectedCategory }
    }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "Explore", subtitle = "Prompts, Skills & Smart Routines")
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(24.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_explore_banner,
                        contentDescription = stringResource(R.string.cd_explore_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text("Smart Assistant Hub", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Hindi • English • Hinglish workflows",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenRoutines, modifier = Modifier.weight(1f).testTag("explore_routines_btn")) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Routines", maxLines = 1)
                    }
                    Button(onClick = onOpenNotes, modifier = Modifier.weight(1f)) {
                        Text("Notes", maxLines = 1)
                    }
                    Button(onClick = onOpenReminders, modifier = Modifier.weight(1f)) {
                        Text("Reminders", maxLines = 1)
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    categories.take(4).forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, maxLines = 1) },
                        )
                    }
                }
            }

            items(filtered, key = { it.id }) { card ->
                MayaGlassCard(
                    onClick = { onRunPrompt(card.prompt) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(card.title, style = MaterialTheme.typography.titleMedium)
                                Text(card.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = card.tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryScreen(
    conversations: List<ConversationEntity>,
    favoriteMessages: List<MessageEntity>,
    onOpenConversation: (Long) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleFavoriteMessage: (MessageEntity) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("CHATS") } // CHATS, FAVORITES
    var renameTarget by remember { mutableStateOf<ConversationEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    val formatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val filtered = remember(conversations, query) {
        if (query.isBlank()) conversations else conversations.filter {
            it.title.contains(query, ignoreCase = true)
        }
    }

    MayaBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            MayaTopBar(title = "History", subtitle = "Local cached conversations & favorites")

            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = tab == "CHATS",
                    onClick = { tab = "CHATS" },
                    label = { Text("Chats (${conversations.size})") },
                )
                FilterChip(
                    selected = tab == "FAVORITES",
                    onClick = { tab = "FAVORITES" },
                    label = { Text("Favorites (${favoriteMessages.size})") },
                )
            }

            if (tab == "CHATS") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search conversations…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("history_search_input"),
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (tab == "CHATS") {
                    if (filtered.isEmpty()) {
                        item {
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "No saved chats yet. Start talking with MAYA from Home or Chat!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { conv ->
                            MayaGlassCard(
                                onClick = { onOpenConversation(conv.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${MayaLanguage.fromCode(conv.languageCode).label} • ${formatter.format(Date(conv.updatedAt))}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onTogglePin(conv) }) {
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = stringResource(R.string.cd_pin),
                                            tint = if (conv.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = {
                                        renameTarget = conv
                                        renameText = conv.title
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                                    }
                                    IconButton(onClick = { onDelete(conv.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (favoriteMessages.isEmpty()) {
                        item {
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Tap the heart icon on any MAYA reply to bookmark it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(favoriteMessages, key = { it.id }) { msg ->
                            MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            formatter.format(Date(msg.timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(onClick = { onToggleFavoriteMessage(msg) }) {
                                        Icon(Icons.Default.Favorite, contentDescription = "Unfavorite", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Conversation") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Title") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRename(target.id, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun RoutinesScreen(
    routines: List<RoutineEntity>,
    onSaveRoutine: (RoutineEntity) -> Unit,
    onToggleRoutine: (RoutineEntity) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onRunRoutine: (RoutineEntity) -> Unit,
    onBack: () -> Unit,
) {
    var editingRoutine by remember { mutableStateOf<RoutineEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingRoutine = null
                    showDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("routines_add_fab"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add routine", tint = Color.White)
            }
        },
    ) { padding ->
        MayaBackdrop(modifier = Modifier.padding(padding)) {
            Column(modifier = Modifier.fillMaxSize()) {
                MayaTopBar(title = "Smart Routines", subtitle = "Create, pause & run automations", onBack = onBack)

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(routines, key = { it.id }) { rt ->
                        MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rt.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Trigger: \"${rt.triggerPhrase}\"",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                                Switch(
                                    checked = rt.isEnabled,
                                    onCheckedChange = { onToggleRoutine(rt) },
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(rt.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = { onRunRoutine(rt) },
                                    enabled = rt.isEnabled,
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Run Now")
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = {
                                    editingRoutine = rt
                                    showDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit))
                                }
                                IconButton(onClick = { onDeleteRoutine(rt.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember(editingRoutine) { mutableStateOf(editingRoutine?.name.orEmpty()) }
        var phrase by remember(editingRoutine) { mutableStateOf(editingRoutine?.triggerPhrase.orEmpty()) }
        var desc by remember(editingRoutine) { mutableStateOf(editingRoutine?.description.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingRoutine == null) "New Routine" else "Edit Routine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Routine Name") }, singleLine = true)
                    OutlinedTextField(value = phrase, onValueChange = { phrase = it }, label = { Text("Trigger Phrase") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && phrase.isNotBlank()) {
                            onSaveRoutine(
                                RoutineEntity(
                                    id = editingRoutine?.id ?: 0L,
                                    name = name.trim(),
                                    triggerPhrase = phrase.trim(),
                                    description = desc.trim().ifEmpty { "Runs \"$phrase\" with MAYA." },
                                    actionsSummary = "Voice / Chat Trigger",
                                    isEnabled = editingRoutine?.isEnabled ?: true,
                                )
                            )
                            showDialog = false
                        }
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

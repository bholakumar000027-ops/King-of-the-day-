package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.MayaLanguage
import com.example.service.MayaQuickTileService
import com.example.ui.components.MayaConfirmDialog
import com.example.ui.components.SiriCommandSheet
import com.example.ui.navigation.MayaRoutes
import com.example.ui.screens.AboutMayaScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HelpSupportScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InstalledAppsScreen
import com.example.ui.screens.LanguageSettingsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.PrivacyDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.SettingsHubScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.VoiceSettingsScreen
import com.example.ui.screens.WakeWordSettingsScreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MayaTheme
import com.example.ui.viewmodel.MayaMainViewModel

private data class MayaBottomTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
    private val pendingShortcutAction = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingShortcutAction.value = intent?.action
        enableEdgeToEdge()
        setContent {
            val viewModel: MayaMainViewModel = viewModel()
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()

            MayaTheme(themeMode = prefs.themeMode) {
                MayaAppRoot(
                    viewModel = viewModel,
                    shortcutAction = pendingShortcutAction.value,
                    onConsumeShortcut = { pendingShortcutAction.value = null },
                    onMinimizeApp = { moveTaskToBack(true) },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingShortcutAction.value = intent.action
    }
}

@Composable
fun MayaAppRoot(
    viewModel: MayaMainViewModel,
    shortcutAction: String? = null,
    onConsumeShortcut: () -> Unit = {},
    onMinimizeApp: () -> Unit = {},
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val orbState by viewModel.currentOrbState.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()
    val isWakeRunning by viewModel.isWakeWordRunning.collectAsStateWithLifecycle()
    val deviceSnapshot by viewModel.deviceSnapshot.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val favoriteMessages by viewModel.favoriteMessages.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val recentNotifications by viewModel.recentNotifications.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val lastReply by viewModel.lastAssistantReply.collectAsStateWithLifecycle()
    val lastSiriCard by viewModel.lastSiriCard.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val pendingConfirm by viewModel.pendingConfirmation.collectAsStateWithLifecycle()
    val pendingReminderDraft by viewModel.pendingReminderDraftTitle.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val showSiriSheet = remember { mutableStateOf(false) }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusBanner()
    }

    LaunchedEffect(pendingReminderDraft) {
        if (!pendingReminderDraft.isNullOrBlank() && currentRoute != MayaRoutes.REMINDERS) {
            navController.navigate(MayaRoutes.REMINDERS)
        }
    }

    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            MayaQuickTileService.ACTION_OPEN_SIRI_OVERLAY -> {
                showSiriSheet.value = true
                onConsumeShortcut()
            }
            MayaQuickTileService.ACTION_OPEN_QUICK_NOTE -> {
                navController.navigate(MayaRoutes.NOTES)
                onConsumeShortcut()
            }
            MayaQuickTileService.ACTION_OPEN_REMINDERS -> {
                navController.navigate(MayaRoutes.REMINDERS)
                onConsumeShortcut()
            }
            MayaQuickTileService.ACTION_TOGGLE_FLASHLIGHT -> {
                viewModel.toggleFlashlight()
                onConsumeShortcut()
            }
        }
    }

    val bottomTabs = remember {
        listOf(
            MayaBottomTab(MayaRoutes.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
            MayaBottomTab(MayaRoutes.CHAT, R.string.nav_chat, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
            MayaBottomTab(MayaRoutes.CONTROL, R.string.nav_control, Icons.Filled.Tune, Icons.Outlined.Tune),
            MayaBottomTab(MayaRoutes.EXPLORE, R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
            MayaBottomTab(MayaRoutes.HISTORY, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
            MayaBottomTab(MayaRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
        )
    }

    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (showBottomBar && currentRoute != MayaRoutes.CHAT) {
                ExtendedFloatingActionButton(
                    onClick = { showSiriSheet.value = true },
                    icon = { Icon(Icons.Filled.Mic, contentDescription = null) },
                    text = { Text("Ask MAYA") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_ask_maya_siri"),
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                ) {
                    bottomTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        val label = stringResource(tab.labelRes)
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label,
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            modifier = Modifier.testTag("nav_${tab.route}"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = MayaRoutes.SPLASH,
            ) {
                composable(MayaRoutes.SPLASH) {
                    SplashScreen(
                        reducedMotion = prefs.reducedMotion,
                        onFinish = {
                            val next = when {
                                !prefs.onboardingCompleted -> MayaRoutes.ONBOARDING
                                !prefs.isGuestMode && !prefs.isSignedIn -> MayaRoutes.LOGIN
                                else -> MayaRoutes.HOME
                            }
                            navController.navigate(next) {
                                popUpTo(MayaRoutes.SPLASH) { inclusive = true }
                            }
                        },
                    )
                }

                composable(MayaRoutes.ONBOARDING) {
                    OnboardingScreen(
                        selectedLanguageCode = prefs.languageCode,
                        onLanguageSelected = { viewModel.setLanguage(it, prefs.autoDetectLanguage) },
                        onComplete = {
                            viewModel.completeOnboarding()
                            navController.navigate(MayaRoutes.LOGIN) {
                                popUpTo(MayaRoutes.ONBOARDING) { inclusive = true }
                            }
                        },
                    )
                }

                composable(MayaRoutes.LOGIN) {
                    LoginScreen(
                        initialName = prefs.displayName,
                        onContinueAsGuest = { name ->
                            viewModel.enterGuestMode(name)
                            navController.navigate(MayaRoutes.HOME) {
                                popUpTo(MayaRoutes.LOGIN) { inclusive = true }
                            }
                        },
                    )
                }

                composable(MayaRoutes.HOME) {
                    HomeDashboardScreen(
                        displayName = prefs.displayName,
                        orbState = orbState,
                        voiceState = voiceState,
                        deviceSnapshot = deviceSnapshot,
                        pendingRemindersCount = reminders.count { !it.isCompleted },
                        recentChats = conversations,
                        reducedMotion = prefs.reducedMotion,
                        hapticsEnabled = prefs.hapticsEnabled,
                        onOpenVoice = { navController.navigate(MayaRoutes.VOICE) },
                        onSendPrompt = { viewModel.sendUserPrompt(it) },
                        onOpenChat = { convId ->
                            if (convId == 0L) viewModel.startNewConversation()
                            else if (convId != null) viewModel.openConversation(convId)
                            navigateToTab(MayaRoutes.CHAT)
                        },
                        onOpenControl = { navigateToTab(MayaRoutes.CONTROL) },
                        onOpenApps = { navController.navigate(MayaRoutes.APPS) },
                        onOpenNotes = { navController.navigate(MayaRoutes.NOTES) },
                        onOpenReminders = { navController.navigate(MayaRoutes.REMINDERS) },
                        onOpenRoutines = { navController.navigate(MayaRoutes.ROUTINES) },
                        onOpenMemory = { navController.navigate(MayaRoutes.MEMORY) },
                        onOpenSettings = { navigateToTab(MayaRoutes.SETTINGS) },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                    )
                }

                composable(MayaRoutes.VOICE) {
                    VoiceAssistantScreen(
                        orbState = orbState,
                        voiceState = voiceState,
                        lastReply = lastReply,
                        currentLanguage = MayaLanguage.fromCode(prefs.languageCode),
                        continuousMode = prefs.continuousConversation,
                        reducedMotion = prefs.reducedMotion,
                        onSelectLanguage = { viewModel.setLanguage(it.code, prefs.autoDetectLanguage) },
                        onStartListening = { viewModel.startVoiceInput() },
                        onStopListening = { viewModel.voiceEngine.stopListening() },
                        onStopSpeaking = { viewModel.voiceEngine.stopSpeaking() },
                        onRepeat = { viewModel.voiceEngine.repeatLastResponse() },
                        onToggleContinuous = {
                            viewModel.updateVoiceSettings(
                                prefs.voiceSpeed,
                                prefs.voicePitch,
                                prefs.selectedVoiceName,
                                prefs.autoSpeakReplies,
                                !prefs.continuousConversation,
                            )
                        },
                        onClearError = { viewModel.voiceEngine.clearError() },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.CHAT) {
                    ChatScreen(
                        messages = activeMessages,
                        isGenerating = isGenerating,
                        isOnline = deviceSnapshot.isConnected,
                        onSendMessage = { text, img -> viewModel.sendUserPrompt(text, img) },
                        onStopGeneration = { viewModel.stopGeneration() },
                        onRegenerate = { viewModel.regenerateLastReply() },
                        onNewChat = { viewModel.startNewConversation() },
                        onToggleFavorite = { viewModel.toggleFavoriteMessage(it) },
                        onSpeakText = { viewModel.voiceEngine.speak(it) },
                        onShareText = { viewModel.phoneControl.shareText(it) },
                        onOpenVoice = { navController.navigate(MayaRoutes.VOICE) },
                        onToast = { viewModel.toast(context, it) },
                    )
                }

                composable(MayaRoutes.CONTROL) {
                    PhoneControlScreen(
                        snapshot = deviceSnapshot,
                        onRefresh = { viewModel.refreshDeviceSnapshot() },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                        onVolumePercentChange = { viewModel.setVolumePercent(it) },
                        onBrightnessPercentChange = { viewModel.setBrightnessPercent(it) },
                        onOpenSetting = { viewModel.openSystemSetting(it) },
                        onOpenApps = { navController.navigate(MayaRoutes.APPS) },
                        onQuickAction = { action ->
                            when (action) {
                                "CAMERA" -> viewModel.phoneControl.launchKnownApp("camera")
                                "ALARM" -> viewModel.phoneControl.setSystemAlarm(7, 0, "MAYA Morning Alarm")
                                "DIALER" -> viewModel.phoneControl.openDialer()
                                "SMS" -> viewModel.phoneControl.prepareSms()
                                "MAPS" -> viewModel.phoneControl.launchKnownApp("maps")
                            }
                        },
                    )
                }

                composable(MayaRoutes.APPS) {
                    InstalledAppsScreen(
                        apps = installedApps,
                        onLaunchApp = { viewModel.launchApp(it) },
                        onToggleFavorite = { viewModel.toggleFavoriteApp(it) },
                        onRefresh = { viewModel.loadInstalledApps() },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.EXPLORE) {
                    ExploreScreen(
                        items = viewModel.exploreItems,
                        onRunPrompt = { prompt ->
                            viewModel.sendUserPrompt(prompt)
                            navigateToTab(MayaRoutes.CHAT)
                        },
                        onOpenRoutines = { navController.navigate(MayaRoutes.ROUTINES) },
                        onOpenNotes = { navController.navigate(MayaRoutes.NOTES) },
                        onOpenReminders = { navController.navigate(MayaRoutes.REMINDERS) },
                    )
                }

                composable(MayaRoutes.ROUTINES) {
                    RoutinesScreen(
                        routines = routines,
                        onSaveRoutine = { viewModel.addOrUpdateRoutine(it) },
                        onToggleRoutine = { viewModel.toggleRoutineEnabled(it) },
                        onDeleteRoutine = { viewModel.deleteRoutine(it) },
                        onRunRoutine = { rt ->
                            viewModel.runRoutine(rt, onNavigateApps = { navController.navigate(MayaRoutes.APPS) })
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.HISTORY) {
                    HistoryScreen(
                        conversations = conversations,
                        favoriteMessages = favoriteMessages,
                        onOpenConversation = { id ->
                            viewModel.openConversation(id)
                            navigateToTab(MayaRoutes.CHAT)
                        },
                        onTogglePin = { viewModel.togglePinConversation(it) },
                        onRename = { id, title -> viewModel.renameConversation(id, title) },
                        onDelete = { viewModel.deleteConversation(it) },
                        onToggleFavoriteMessage = { viewModel.toggleFavoriteMessage(it) },
                    )
                }

                composable(MayaRoutes.NOTES) {
                    NotesScreen(
                        notes = notes,
                        voiceEngine = viewModel.voiceEngine,
                        language = MayaLanguage.fromCode(prefs.languageCode),
                        onAddNote = { t, c, v -> viewModel.addNote(t, c, v) },
                        onUpdateNote = { viewModel.updateNote(it) },
                        onTogglePin = { viewModel.togglePinNote(it) },
                        onDeleteNote = { viewModel.deleteNote(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.REMINDERS) {
                    RemindersScreen(
                        reminders = reminders,
                        draftTitleFromAssistant = pendingReminderDraft,
                        onClearDraft = { viewModel.clearReminderDraft() },
                        onSaveReminder = { id, t, d, time, freq -> viewModel.saveReminder(id, t, d, time, freq) },
                        onToggleCompleted = { viewModel.toggleReminderCompleted(it) },
                        onSnooze = { viewModel.snoozeReminder(it) },
                        onDelete = { viewModel.deleteReminder(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.SETTINGS) {
                    SettingsHubScreen(
                        prefs = prefs,
                        onNavigate = { route -> navController.navigate(route) },
                    )
                }

                composable(MayaRoutes.VOICE_SETTINGS) {
                    VoiceSettingsScreen(
                        prefs = prefs,
                        voiceState = voiceState,
                        onSave = { speed, pitch, voice, auto, cont, preset, pauses ->
                            viewModel.updateVoiceSettings(speed, pitch, voice, auto, cont, preset, pauses)
                        },
                        onPreview = { lang -> viewModel.previewVoice(lang) },
                        onStop = { viewModel.voiceEngine.stopSpeaking() },
                        onRefreshVoices = { viewModel.refreshVoiceList() },
                        onDownloadVoicePacks = { viewModel.openDownloadVoicePacks() },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.LANGUAGE_SETTINGS) {
                    LanguageSettingsScreen(
                        prefs = prefs,
                        onSelectLanguage = { code, auto -> viewModel.setLanguage(code, auto) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.WAKE_WORD_SETTINGS) {
                    WakeWordSettingsScreen(
                        prefs = prefs,
                        isServiceRunning = isWakeRunning,
                        onToggleWakeWord = { viewModel.setWakeWordEnabled(it) },
                        onToggleBatterySaver = { viewModel.setWakeWordBatterySaver(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.NOTIFICATION_SETTINGS) {
                    NotificationSettingsScreen(
                        prefs = prefs,
                        recentLogs = recentNotifications,
                        onUpdateSettings = { r, s, sound -> viewModel.updateNotificationSettings(r, s, sound) },
                        onOpenNotificationAccess = { viewModel.openSystemSetting("NOTIFICATION_LISTENER") },
                        onClearLogs = { viewModel.clearNotificationLogs() },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.MEMORY) {
                    MemoryScreen(
                        memories = memories,
                        memoryEnabled = prefs.memoryEnabled,
                        onToggleMemoryEnabled = { viewModel.setMemoryEnabled(it) },
                        onAddMemory = { c, k, v -> viewModel.addMemory(c, k, v) },
                        onUpdateMemory = { viewModel.updateMemory(it) },
                        onDeleteMemory = { viewModel.deleteMemory(it) },
                        onExportData = { viewModel.exportAllData() },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.PRIVACY) {
                    PrivacyDashboardScreen(
                        onExportData = { viewModel.exportAllData() },
                        onDeleteAllData = {
                            viewModel.deleteAllUserData()
                            navController.navigate(MayaRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.PROFILE) {
                    ProfileScreen(
                        prefs = prefs,
                        onSaveProfile = { n, e -> viewModel.updateProfile(n, e) },
                        onThemeChange = { viewModel.setThemeMode(it) },
                        onReducedMotionChange = { viewModel.setReducedMotion(it) },
                        onHapticsChange = { viewModel.setHapticsEnabled(it) },
                        onSignOut = {
                            viewModel.signOut()
                            navController.navigate(MayaRoutes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(MayaRoutes.HELP) {
                    HelpSupportScreen(onBack = { navController.popBackStack() })
                }

                composable(MayaRoutes.ABOUT) {
                    AboutMayaScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }

    if (showSiriSheet.value) {
        SiriCommandSheet(
            orbState = orbState,
            voiceState = voiceState,
            lastReply = lastReply,
            activeCard = lastSiriCard,
            isBackgroundVoiceOn = prefs.wakeWordEnabled || isWakeRunning,
            reducedMotion = prefs.reducedMotion,
            onSubmitText = { viewModel.sendUserPrompt(it, speakReply = true) },
            onStartListening = { viewModel.startVoiceInput() },
            onStopListening = { viewModel.voiceEngine.stopListening() },
            onStopSpeaking = { viewModel.voiceEngine.stopSpeaking() },
            onMinimizeToBackground = {
                showSiriSheet.value = false
                onMinimizeApp()
            },
            onToggleBackgroundVoice = { viewModel.setWakeWordEnabled(it) },
            onOpenFullVoice = {
                showSiriSheet.value = false
                navController.navigate(MayaRoutes.VOICE)
            },
            onDismiss = { showSiriSheet.value = false },
        )
    }

    pendingConfirm?.let { confirm ->
        MayaConfirmDialog(
            title = confirm.title,
            message = confirm.message,
            onConfirm = {
                confirm.onConfirm()
                viewModel.dismissConfirmation()
            },
            onDismiss = { viewModel.dismissConfirmation() },
        )
    }

    exportedJson?.let { json ->
        AlertDialog(
            onDismissRequest = { viewModel.clearExportedJson() },
            title = { Text("Exported User Data (JSON)") },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = json,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("MAYA Data Export", json))
                    viewModel.toast(context, "JSON copied to clipboard")
                    viewModel.clearExportedJson()
                }) { Text("Copy JSON") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.phoneControl.shareText(json, "Export MAYA AI Data") }) {
                    Text("Share")
                }
            },
        )
    }
}

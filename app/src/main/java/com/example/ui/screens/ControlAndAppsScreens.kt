package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NetworkCell
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.data.model.DeviceSnapshot
import com.example.data.model.InstalledAppInfo
import com.example.ui.components.MayaBackdrop
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaTopBar
import com.example.ui.theme.LocalMayaColors

private data class SettingShortcut(
    val key: String,
    val label: String,
    val icon: ImageVector,
)

@Composable
fun PhoneControlScreen(
    snapshot: DeviceSnapshot,
    onRefresh: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onVolumePercentChange: (Int) -> Unit,
    onBrightnessPercentChange: (Int) -> Unit,
    onOpenSetting: (String) -> Unit,
    onOpenApps: () -> Unit,
    onQuickAction: (String) -> Unit,
) {
    var volumeSlider by remember(snapshot.mediaVolume, snapshot.maxMediaVolume) {
        mutableFloatStateOf((snapshot.mediaVolume * 100f / snapshot.maxMediaVolume.coerceAtLeast(1)).coerceIn(0f, 100f))
    }
    var brightnessSlider by remember(snapshot.brightnessPercent) {
        mutableFloatStateOf(snapshot.brightnessPercent.toFloat())
    }

    val settingsList = remember {
        listOf(
            SettingShortcut("WIFI", "Wi-Fi Settings", Icons.Default.Wifi),
            SettingShortcut("BLUETOOTH", "Bluetooth Settings", Icons.Default.Bluetooth),
            SettingShortcut("MOBILE_NETWORK", "Mobile Network", Icons.Default.NetworkCell),
            SettingShortcut("LOCATION", "Location Settings", Icons.Default.LocationOn),
            SettingShortcut("DISPLAY", "Display Settings", Icons.Default.BrightnessHigh),
            SettingShortcut("SOUND", "Sound Settings", Icons.Default.VolumeUp),
            SettingShortcut("BATTERY", "Battery Settings", Icons.Default.BatteryStd),
            SettingShortcut("ACCESSIBILITY", "Accessibility", Icons.Default.AccessibilityNew),
            SettingShortcut("HOTSPOT", "Hotspot & Tether", Icons.Default.WifiTethering),
            SettingShortcut("AIRPLANE", "Airplane Mode", Icons.Default.AirplanemodeActive),
            SettingShortcut("DND", "Do Not Disturb", Icons.Default.DoNotDisturb),
        )
    }

    LaunchedEffect(Unit) { onRefresh() }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(
                    title = "Phone Control",
                    subtitle = "Genuine Android APIs & Intents",
                    actions = {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh status")
                        }
                    },
                )
            }

            // Live Device Info Card
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(snapshot.deviceModel, style = MaterialTheme.typography.titleMedium)
                            Text(snapshot.androidVersion, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            if (snapshot.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                            contentDescription = null,
                            tint = LocalMayaColors.current.success,
                        )
                        Text("${snapshot.batteryPercent}%", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${snapshot.formattedDate} • ${snapshot.formattedTime} • ${snapshot.networkType}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Sliders & Flashlight
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (snapshot.isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                contentDescription = null,
                                tint = if (snapshot.isFlashlightOn) LocalMayaColors.current.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Flashlight Torch", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (snapshot.hasFlashUnit) "Real CameraManager control" else "No flash unit detected",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = snapshot.isFlashlightOn,
                            onCheckedChange = { onToggleFlashlight() },
                            modifier = Modifier.testTag("control_flashlight_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Media Volume (${volumeSlider.toInt()}%)", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = volumeSlider,
                        onValueChange = { volumeSlider = it },
                        onValueChangeFinished = { onVolumePercentChange(volumeSlider.toInt()) },
                        valueRange = 0f..100f,
                        modifier = Modifier.testTag("control_volume_slider"),
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Brightness (${brightnessSlider.toInt()}%)${if (!snapshot.canWriteSettings) " • Permission needed" else ""}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Slider(
                        value = brightnessSlider,
                        onValueChange = { brightnessSlider = it },
                        onValueChangeFinished = { onBrightnessPercentChange(brightnessSlider.toInt()) },
                        valueRange = 5f..100f,
                        modifier = Modifier.testTag("control_brightness_slider"),
                    )
                }
            }

            // Quick App & Smart Action Intents
            item {
                Text("Quick Intents", style = MaterialTheme.typography.titleLarge)
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenApps,
                        modifier = Modifier.weight(1f).testTag("control_open_apps"),
                    ) {
                        Icon(Icons.Default.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apps", maxLines = 1)
                    }
                    Button(
                        onClick = { onQuickAction("CAMERA") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera", maxLines = 1)
                    }
                    Button(
                        onClick = { onQuickAction("ALARM") },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Alarm", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onQuickAction("DIALER") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dialer", maxLines = 1)
                    }
                    Button(onClick = { onQuickAction("SMS") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SMS", maxLines = 1)
                    }
                    Button(onClick = { onQuickAction("MAPS") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Maps", maxLines = 1)
                    }
                }
            }

            // System Settings Shortcuts
            item {
                Text("System Settings Screens", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Android restricts silent toggling of system radios. Tapping opens the genuine system screen.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(settingsList, key = { it.key }) { item ->
                MayaGlassCard(
                    onClick = { onOpenSetting(item.key) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(item.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun InstalledAppsScreen(
    apps: List<InstalledAppInfo>,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRefresh: () -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, FAV, RECENT

    LaunchedEffect(Unit) { onRefresh() }

    val filtered = remember(apps, query, filterMode) {
        val base = when (filterMode) {
            "FAV" -> apps.filter { it.isFavorite }
            "RECENT" -> apps.filter { it.lastOpenedAt > 0L }.sortedByDescending { it.lastOpenedAt }
            else -> apps
        }
        if (query.isBlank()) base else base.filter {
            it.label.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
        }
    }

    MayaBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            MayaTopBar(
                title = "App Launcher",
                subtitle = "${apps.size} launchable apps",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh apps")
                    }
                },
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed apps…") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("apps_search_input"),
            )

            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(selected = filterMode == "ALL", onClick = { filterMode = "ALL" }, label = { Text("All") })
                FilterChip(selected = filterMode == "FAV", onClick = { filterMode = "FAV" }, label = { Text("Favorites") })
                FilterChip(selected = filterMode == "RECENT", onClick = { filterMode = "RECENT" }, label = { Text("Recent") })
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filtered.isEmpty()) {
                    item {
                        MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = when (filterMode) {
                                    "FAV" -> "No favorite apps yet. Tap the star icon next to any app."
                                    "RECENT" -> "Launch any app from here to see it in Recent."
                                    else -> "No matching apps found."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.packageName }) { app ->
                        val bitmap: Bitmap? = remember(app.packageName) {
                            runCatching { app.icon?.toBitmap(width = 96, height = 96) }.getOrNull()
                        }
                        MayaGlassCard(
                            onClick = { onLaunchApp(app) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Apps, contentDescription = null)
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = { onToggleFavorite(app.packageName) },
                                ) {
                                    Icon(
                                        imageVector = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favorite app",
                                        tint = if (app.isFavorite) LocalMayaColors.current.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.domain.device

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import com.example.data.model.ActionResult
import com.example.data.model.DeviceSnapshot
import com.example.data.model.InstalledAppInfo
import com.example.data.model.MayaIntent
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhoneControlEngine(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private var torchEnabled = false

    fun getDeviceSnapshot(): DeviceSnapshot {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPercent = if (level >= 0 && scale > 0) (level * 100 / scale) else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val mediaVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val maxMediaVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

        val brightnessRaw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        val brightnessPercent = (brightnessRaw * 100 / 255).coerceIn(0, 100)

        val (connected, netType) = readNetworkStatus()
        val now = Date()
        val dateStr = SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(now)
        val timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(now)

        return DeviceSnapshot(
            batteryPercent = batteryPercent,
            isCharging = isCharging,
            mediaVolume = mediaVolume,
            maxMediaVolume = maxMediaVolume,
            brightnessPercent = brightnessPercent,
            isFlashlightOn = torchEnabled,
            isConnected = connected,
            networkType = netType,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            formattedDate = dateStr,
            formattedTime = timeStr,
            hasFlashUnit = findRearFlashCameraId() != null,
            canWriteSettings = Settings.System.canWrite(context),
        )
    }

    fun isOnline(): Boolean = readNetworkStatus().first

    private fun readNetworkStatus(): Pair<Boolean, String> {
        val network = connectivityManager.activeNetwork ?: return false to "Offline"
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false to "Offline"
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (!hasInternet) return false to "Offline"
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }
        return true to type
    }

    fun adjustVolume(increase: Boolean): ActionResult {
        val direction = if (increase) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        return runCatching {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI,
            )
            val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            ActionResult(true, "Media volume set to $current / $max.")
        }.getOrElse {
            ActionResult(false, "Unable to change media volume on this device.")
        }
    }

    fun setMediaVolumePercent(percent: Int): ActionResult {
        return runCatching {
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val target = (percent.coerceIn(0, 100) * max / 100).coerceIn(0, max)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            ActionResult(true, "Media volume set to ${(target * 100 / max)}%.")
        }.getOrElse {
            ActionResult(false, "Could not update media volume.")
        }
    }

    fun setBrightnessPercent(percent: Int): ActionResult {
        if (!Settings.System.canWrite(context)) {
            openIntentSafely(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                }
            )
            return ActionResult(
                false,
                "Please allow 'Modify system settings' to change brightness. Opened the permission screen.",
            )
        }
        return runCatching {
            val value = (percent.coerceIn(5, 100) * 255 / 100).coerceIn(10, 255)
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            ActionResult(true, "Screen brightness adjusted to ${percent.coerceIn(5, 100)}%.")
        }.getOrElse {
            ActionResult(false, "Unable to adjust screen brightness.")
        }
    }

    fun toggleFlashlight(targetState: Boolean? = null): ActionResult {
        val cameraId = findRearFlashCameraId()
            ?: return ActionResult(false, "No flashlight hardware detected on this device.")
        val next = targetState ?: !torchEnabled
        return runCatching {
            cameraManager.setTorchMode(cameraId, next)
            torchEnabled = next
            ActionResult(true, if (next) "Flashlight turned ON." else "Flashlight turned OFF.")
        }.getOrElse {
            ActionResult(false, "Could not control flashlight (it may be in use by another app).")
        }
    }

    private fun findRearFlashCameraId(): String? = runCatching {
        cameraManager.cameraIdList.firstOrNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            hasFlash && isBack
        } ?: cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }.getOrNull()

    fun openSystemSettings(settingKey: String): ActionResult {
        val (action, label) = when (settingKey.uppercase()) {
            "WIFI" -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi settings"
            "BLUETOOTH" -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth settings"
            "MOBILE_NETWORK" -> Settings.ACTION_DATA_ROAMING_SETTINGS to "Mobile network settings"
            "LOCATION" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS to "Location settings"
            "DISPLAY" -> Settings.ACTION_DISPLAY_SETTINGS to "Display settings"
            "SOUND" -> Settings.ACTION_SOUND_SETTINGS to "Sound settings"
            "BATTERY" -> Intent.ACTION_POWER_USAGE_SUMMARY to "Battery settings"
            "ACCESSIBILITY" -> Settings.ACTION_ACCESSIBILITY_SETTINGS to "Accessibility settings"
            "HOTSPOT" -> Settings.ACTION_WIRELESS_SETTINGS to "Hotspot & wireless settings"
            "AIRPLANE" -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane mode settings"
            "DND" -> Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS to "Do Not Disturb settings"
            "NOTIFICATION_LISTENER" -> Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS to "Notification access settings"
            else -> Settings.ACTION_SETTINGS to "System settings"
        }
        val opened = openIntentSafely(Intent(action))
        return if (opened) {
            ActionResult(true, "Opened $label. Toggle the option directly in system settings.")
        } else {
            openIntentSafely(Intent(Settings.ACTION_SETTINGS))
            ActionResult(false, "That settings screen isn't available directly. Opened main Settings instead.")
        }
    }

    fun getInstalledApps(): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
        }.getOrDefault(emptyList())

        return resolveInfos
            .map { info ->
                InstalledAppInfo(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    icon = runCatching { info.loadIcon(pm) }.getOrNull(),
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchAppByPackage(packageName: String, label: String = packageName): ActionResult {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: return ActionResult(false, "Could not find a launchable screen for $label.", intent = MayaIntent.APP_LAUNCH)
        return if (openIntentSafely(launchIntent)) {
            ActionResult(true, "Opening $label.", intent = MayaIntent.APP_LAUNCH)
        } else {
            ActionResult(false, "Unable to launch $label.", intent = MayaIntent.APP_LAUNCH)
        }
    }

    fun launchKnownApp(query: String): ActionResult {
        val q = query.lowercase()
        val specialIntent: Pair<Intent, String>? = when {
            q.contains("camera") -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) to "Camera"
            q.contains("gallery") || q.contains("photos") ->
                Intent(Intent.ACTION_VIEW).apply { type = "image/*" } to "Gallery"
            q.contains("youtube") -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")) to "YouTube"
            q.contains("chrome") || q.contains("browser") -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")) to "Browser"
            q.contains("map") -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=")) to "Maps"
            q.contains("play store") -> Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=")) to "Play Store"
            q.contains("dial") || q.contains("phone") -> Intent(Intent.ACTION_DIAL) to "Dialer"
            else -> null
        }

        val matchingInstalled = getInstalledApps().firstOrNull {
            it.label.lowercase().contains(q) && q.length >= 2
        }
        if (matchingInstalled != null) {
            return launchAppByPackage(matchingInstalled.packageName, matchingInstalled.label)
        }
        if (specialIntent != null) {
            val ok = openIntentSafely(specialIntent.first)
            return ActionResult(
                ok,
                if (ok) "Opening ${specialIntent.second}." else "${specialIntent.second} is not available on this device.",
                intent = MayaIntent.APP_LAUNCH,
            )
        }
        return ActionResult(false, "No installed app matched \"$query\".", intent = MayaIntent.APP_LAUNCH)
    }

    fun openDialer(phoneNumber: String = ""): ActionResult {
        val intent = Intent(Intent.ACTION_DIAL).apply {
            if (phoneNumber.isNotBlank()) data = Uri.parse("tel:$phoneNumber")
        }
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Opened dialer for your review." else "No dialer app available.", intent = MayaIntent.SENSITIVE_ACTION)
    }

    fun prepareSms(number: String = "", body: String = ""): ActionResult {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$number")
            putExtra("sms_body", body)
        }
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Prepared SMS draft in your messaging app." else "No SMS app available.", intent = MayaIntent.SENSITIVE_ACTION)
    }

    fun setSystemAlarm(hour: Int, minute: Int, message: String): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, message.ifBlank { "MAYA Alarm" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Opened Clock to confirm alarm." else "No Clock app supports setting alarms.", intent = MayaIntent.REMINDER)
    }

    fun setSystemTimer(seconds: Int, message: String = "MAYA Timer"): ActionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, message)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Opened Clock timer." else "No Clock app supports timers.", intent = MayaIntent.REMINDER)
    }

    fun addCalendarEvent(title: String, startMillis: Long = System.currentTimeMillis() + 3600_000L): ActionResult {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = android.provider.CalendarContract.Events.CONTENT_URI
            putExtra(android.provider.CalendarContract.Events.TITLE, title)
            putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 3600_000L)
        }
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Opened Calendar to save \"$title\"." else "No Calendar app available.", intent = MayaIntent.REMINDER)
    }

    fun dispatchMediaAction(action: String): ActionResult {
        val keyCode = when (action) {
            "NEXT" -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
            "PREV" -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        return runCatching {
            val down = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode)
            val up = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode)
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            ActionResult(true, "Sent media command ($action) to active player.")
        }.getOrElse {
            ActionResult(false, "Could not send media command.")
        }
    }

    fun openNearbySearch(query: String): ActionResult {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val ok = openIntentSafely(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")))
            || openIntentSafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/$encoded")))
        return ActionResult(ok, if (ok) "Searching nearby $query." else "Maps app unavailable.", intent = MayaIntent.APP_LAUNCH)
    }

    fun openEmailComposer(subject: String = ""): ActionResult {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            if (subject.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Opened email composer." else "No email app available.", intent = MayaIntent.SENSITIVE_ACTION)
    }

    fun openContactsPicker(): ActionResult {
        val intent = Intent(Intent.ACTION_VIEW, android.provider.ContactsContract.Contacts.CONTENT_URI)
        val ok = openIntentSafely(intent)
        return ActionResult(ok, if (ok) "Opened Contacts." else "No Contacts app available.", intent = MayaIntent.APP_LAUNCH)
    }

    fun readStorageSummary(): String {
        return runCatching {
            val stat = android.os.StatFs(android.os.Environment.getDataDirectory().path)
            val availGb = (stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
            val totalGb = (stat.totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0))
            String.format(Locale.getDefault(), "%.1f GB free of %.1f GB", availGb, totalGb)
        }.getOrDefault("Unavailable")
    }

    fun searchWeb(query: String): ActionResult {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val ok = openIntentSafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$encoded")))
        return ActionResult(ok, if (ok) "Searching web for \"$query\"." else "No browser available to search.", intent = MayaIntent.WEB_SEARCH)
    }

    fun openNavigation(destination: String): ActionResult {
        val encoded = URLEncoder.encode(destination, "UTF-8")
        val ok = openIntentSafely(Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$encoded")))
            || openIntentSafely(Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=$encoded")))
        return ActionResult(ok, if (ok) "Opening navigation to $destination." else "Maps app unavailable.", intent = MayaIntent.APP_LAUNCH)
    }

    fun shareText(text: String, title: String = "Share from MAYA AI"): ActionResult {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, title)
        val ok = openIntentSafely(chooser)
        return ActionResult(ok, if (ok) "Opened share sheet." else "Unable to share text.")
    }

    private fun openIntentSafely(intent: Intent): Boolean = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

package com.example.device

import android.content.ClipData
import android.content.ClipboardManager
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
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import com.example.domain.ActionType
import com.example.domain.DeviceTelemetry
import com.example.domain.ExecutionStep
import kotlinx.coroutines.delay

private const val TAG = "DeviceActionExecutor"

data class ExecutionOutcome(
    val success: Boolean,
    val logMessage: String,
    val spokenText: String? = null
)

class DeviceActionExecutor(private val context: Context) {

    private var currentTorchOn = false

    private val cameraManager by lazy {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }

    private val audioManager by lazy {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val online = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val net = cm?.activeNetwork
            val caps = cm?.getNetworkCapabilities(net)
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        } else {
            @Suppress("DEPRECATION")
            cm?.activeNetworkInfo?.isConnected == true
        }

        val hasFlash = findFlashCameraId() != null
        val mediaVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 5
        val maxMedia = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
        val ringVol = audioManager?.getStreamVolume(AudioManager.STREAM_RING) ?: 5
        val maxRing = audioManager?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 7
        val accessibilityEnabled = !Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ).isNullOrBlank()

        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val installedCount = runCatching {
            context.packageManager.queryIntentActivities(launcherIntent, PackageManager.MATCH_DEFAULT_ONLY).size
        }.getOrDefault(0)

        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = isCharging,
            isNetworkOnline = online,
            flashlightOn = currentTorchOn,
            hasFlashUnit = hasFlash,
            mediaVolume = mediaVol,
            maxMediaVolume = maxMedia,
            ringVolume = ringVol,
            maxRingVolume = maxRing,
            accessibilityBridgeActive = accessibilityEnabled,
            installedAppCount = installedCount
        )
    }

    fun setFlashlight(enabled: Boolean): Boolean {
        val camId = findFlashCameraId() ?: return false
        return try {
            cameraManager?.setTorchMode(camId, enabled)
            currentTorchOn = enabled
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to toggle torch", e)
            false
        }
    }

    fun setMediaVolume(value: Int) {
        try {
            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
            audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, value.coerceIn(0, max), 0)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to adjust media volume", e)
        }
    }

    fun setRingVolume(value: Int) {
        try {
            val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_RING) ?: 7
            audioManager?.setStreamVolume(AudioManager.STREAM_RING, value.coerceIn(0, max), 0)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to adjust ring volume", e)
        }
    }

    fun openAccessibilitySettings(): Boolean {
        return launchIntent(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    fun openSystemPanel(panel: String): Boolean {
        val action = when (panel.lowercase()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth", "bt" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "dnd", "zen", "do_not_disturb" ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                } else {
                    Settings.ACTION_SOUND_SETTINGS
                }
            "display", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "keyboard", "ime", "input" -> Settings.ACTION_INPUT_METHOD_SETTINGS
            "locale", "language" -> Settings.ACTION_LOCALE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return launchIntent(Intent(action))
    }

    fun getInstalledAppNames(limit: Int = 25): List<String> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return runCatching {
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
                .mapNotNull { it.loadLabel(pm)?.toString()?.trim()?.takeIf(String::isNotBlank) }
                .distinct()
                .sorted()
                .take(limit)
        }.getOrDefault(emptyList())
    }

    fun readClipboardText(): String {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = clipboard?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
            } else {
                ""
            }
        }.getOrDefault("")
    }

    fun shareText(text: String, title: String = "PulseTap"): Boolean {
        if (text.isBlank()) return false
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, title)
        return launchIntent(chooser)
    }

    suspend fun executeStep(step: ExecutionStep): ExecutionOutcome {
        return when (step.actionType) {
            ActionType.TOGGLE_FLASHLIGHT -> {
                val targetOn = when {
                    step.target.contains("off", ignoreCase = true) || step.target.contains("إيقاف") -> false
                    step.target.contains("on", ignoreCase = true) || step.target.contains("تشغيل") -> true
                    else -> !currentTorchOn
                }
                val ok = setFlashlight(targetOn)
                if (ok) {
                    ExecutionOutcome(true, if (targetOn) "Flashlight ON" else "Flashlight OFF")
                } else {
                    ExecutionOutcome(false, "Camera flash unit unavailable on this device")
                }
            }

            ActionType.SET_VOLUME -> {
                val lower = "${step.target} ${step.payload}".lowercase()
                val stream = if ("ring" in lower || "رنين" in lower) AudioManager.STREAM_RING else AudioManager.STREAM_MUSIC
                val max = audioManager?.getStreamMaxVolume(stream) ?: 15
                val desired = when {
                    "mute" in lower || "0" in lower || "صامت" in lower || "كتم" in lower -> 0
                    "max" in lower || "100" in lower || "أعلى" in lower -> max
                    "half" in lower || "50" in lower || "نصف" in lower -> max / 2
                    else -> lower.filter { it.isDigit() }.toIntOrNull()?.let { pct ->
                        if (pct > max) (pct.coerceIn(0, 100) * max) / 100 else pct.coerceIn(0, max)
                    } ?: (max / 2)
                }
                if (stream == AudioManager.STREAM_RING) setRingVolume(desired) else setMediaVolume(desired)
                ExecutionOutcome(true, "Volume set to $desired/$max")
            }

            ActionType.OPEN_APP -> {
                val query = step.target.ifBlank { step.payload }.trim()
                val intent = findLauncherIntentForApp(query)
                if (intent != null && launchIntent(intent)) {
                    ExecutionOutcome(true, "Launched $query")
                } else {
                    ExecutionOutcome(false, "App '$query' not installed on device")
                }
            }

            ActionType.WEB_SEARCH -> {
                val q = step.payload.ifBlank { step.target }
                val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                    putExtra("query", q)
                }
                val launched = launchIntent(searchIntent) || launchIntent(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(q)}"))
                )
                if (launched) ExecutionOutcome(true, "Searched: $q")
                else ExecutionOutcome(false, "No browser available for web search")
            }

            ActionType.OPEN_URL -> {
                val rawUrl = step.target.ifBlank { step.payload }.trim()
                val url = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) rawUrl else "https://$rawUrl"
                val ok = launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                if (ok) ExecutionOutcome(true, "Opened $url") else ExecutionOutcome(false, "Could not open URL")
            }

            ActionType.CALL_CONTACT -> {
                val number = step.target.ifBlank { step.payload }.trim()
                val ok = launchIntent(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")))
                if (ok) ExecutionOutcome(true, "Opened dialer for $number")
                else ExecutionOutcome(false, "No dialer app available")
            }

            ActionType.SEND_SMS -> {
                val recipient = step.target.trim()
                val body = step.payload.trim()
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(recipient)}")).apply {
                    putExtra("sms_body", body)
                }
                val ok = launchIntent(intent)
                if (ok) ExecutionOutcome(true, "Prepared SMS composer") else ExecutionOutcome(false, "No SMS app available")
            }

            ActionType.SEND_EMAIL -> {
                val to = step.target.trim()
                val body = step.payload.trim()
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(to)}")).apply {
                    putExtra(Intent.EXTRA_SUBJECT, "PulseTap Draft")
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                val ok = launchIntent(intent)
                if (ok) ExecutionOutcome(true, "Prepared email draft") else ExecutionOutcome(false, "No email app available")
            }

            ActionType.WHATSAPP_MESSAGE -> {
                val rawTarget = step.target.filter { it.isDigit() }
                val message = step.payload.trim()
                val url = buildString {
                    append("https://wa.me/")
                    if (rawTarget.isNotBlank()) append(rawTarget)
                    if (message.isNotBlank()) append("?text=${Uri.encode(message)}")
                }
                val ok = launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                if (ok) ExecutionOutcome(true, "Opened WhatsApp draft")
                else ExecutionOutcome(false, "Unable to open WhatsApp")
            }

            ActionType.SHARE_TEXT -> {
                val text = step.payload.ifBlank { step.target }.trim()
                val ok = shareText(text, step.title.ifBlank { "Share via PulseTap" })
                if (ok) ExecutionOutcome(true, "Opened Share Sheet")
                else ExecutionOutcome(false, "No app available to share")
            }

            ActionType.OPEN_CAMERA -> {
                val ok = launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)) ||
                    launchIntent(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                if (ok) ExecutionOutcome(true, "Opened Camera")
                else ExecutionOutcome(false, "No camera app available")
            }

            ActionType.CREATE_CALENDAR_EVENT -> {
                val title = step.target.ifBlank { step.payload.ifBlank { "PulseTap Event" } }
                val intent = Intent(Intent.ACTION_INSERT).apply {
                    data = CalendarContract.Events.CONTENT_URI
                    putExtra(CalendarContract.Events.TITLE, title)
                    putExtra(CalendarContract.Events.DESCRIPTION, step.payload)
                }
                val ok = launchIntent(intent)
                if (ok) ExecutionOutcome(true, "Opened calendar event editor") else ExecutionOutcome(false, "No calendar app available")
            }

            ActionType.SET_ALARM -> {
                val digits = "${step.target} ${step.payload}".split(":", " ")
                    .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
                val hour = digits.getOrNull(0)?.coerceIn(0, 23) ?: 7
                val minute = digits.getOrNull(1)?.coerceIn(0, 59) ?: 30
                val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, minute)
                    putExtra(AlarmClock.EXTRA_MESSAGE, step.payload.ifBlank { "PulseTap Alarm" })
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                }
                val ok = launchIntent(intent)
                if (ok) ExecutionOutcome(true, "Alarm configured for %02d:%02d".format(hour, minute))
                else ExecutionOutcome(false, "No clock app available")
            }

            ActionType.SET_TIMER -> {
                val minutes = "${step.target} ${step.payload}".filter { it.isDigit() }.toIntOrNull()?.coerceIn(1, 720) ?: 10
                val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, minutes * 60)
                    putExtra(AlarmClock.EXTRA_MESSAGE, step.target.ifBlank { "PulseTap Timer" })
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                }
                val ok = launchIntent(intent)
                if (ok) ExecutionOutcome(true, "Timer set for $minutes min")
                else ExecutionOutcome(false, "No clock app available")
            }

            ActionType.NAVIGATE_MAPS -> {
                val place = step.target.ifBlank { step.payload }
                val ok = launchIntent(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(place)}")))
                if (ok) ExecutionOutcome(true, "Opened Maps for $place")
                else ExecutionOutcome(false, "No maps app installed")
            }

            ActionType.OPEN_SETTINGS -> {
                val panel = step.target.ifBlank { step.payload }
                val ok = openSystemPanel(panel)
                if (ok) ExecutionOutcome(true, "Opened $panel settings")
                else ExecutionOutcome(false, "Unable to open settings")
            }

            ActionType.COPY_CLIPBOARD -> {
                val text = step.payload.ifBlank { step.target }
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("PulseTap", text))
                ExecutionOutcome(true, "Copied to clipboard")
            }

            ActionType.SPEAK_RESPONSE -> {
                val text = step.payload.ifBlank { step.target }
                ExecutionOutcome(true, "Queued voice readout", spokenText = text)
            }

            ActionType.WAIT_DELAY -> {
                val ms = step.target.filter { it.isDigit() }.toLongOrNull()?.coerceIn(300L, 5000L) ?: 900L
                delay(ms)
                ExecutionOutcome(true, "Paced ${ms}ms")
            }

            ActionType.INFO_REPLY -> {
                ExecutionOutcome(true, "Completed")
            }
        }
    }

    private fun findFlashCameraId(): String? {
        return try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager?.getCameraCharacteristics(id)
                chars?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun findLauncherIntentForApp(appNameQuery: String): Intent? {
        if (appNameQuery.isBlank()) return null
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = runCatching {
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())

        val q = appNameQuery.lowercase()
        val aliases = mapOf(
            "واتساب" to listOf("whatsapp"),
            "يوتيوب" to listOf("youtube"),
            "خرائط" to listOf("maps", "google maps"),
            "كاميرا" to listOf("camera"),
            "المتصفح" to listOf("chrome", "browser"),
            "جيميل" to listOf("gmail", "mail"),
            "الإعدادات" to listOf("settings"),
            "الساعة" to listOf("clock"),
            "التقويم" to listOf("calendar")
        )
        val searchTerms = listOf(q) + aliases.entries
            .filter { (ar, _) -> q.contains(ar) }
            .flatMap { it.value }

        val match = apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString().lowercase()
            val pkg = info.activityInfo.packageName.lowercase()
            searchTerms.any { term -> label.contains(term) || pkg.contains(term) }
        } ?: return null

        return pm.getLaunchIntentForPackage(match.activityInfo.packageName)
    }

    private fun launchIntent(intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Unable to launch intent ${intent.action}", e)
            false
        }
    }
}

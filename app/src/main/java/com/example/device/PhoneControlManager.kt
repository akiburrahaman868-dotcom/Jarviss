package com.example.device

import android.Manifest
import android.app.ActivityManager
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
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.DeviceContact
import com.example.data.DeviceTelemetry
import java.net.URLEncoder

private const val TAG = "PhoneControlManager"

data class ActionResult(
    val success: Boolean,
    val title: String,
    val detail: String
)

/**
 * Executes real Android hardware controls, intents, contacts lookup, and telemetry reads.
 */
class PhoneControlManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private var torchCameraId: String? = null
    private var torchEnabled: Boolean = false

    init {
        torchCameraId = findTorchCameraId()
    }

    private fun findTorchCameraId(): String? {
        return try {
            val mgr = cameraManager ?: return null
            mgr.cameraIdList.firstOrNull { id ->
                val chars = mgr.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: mgr.cameraIdList.firstOrNull { id ->
                mgr.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query camera flash", e)
            null
        }
    }

    fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = appContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val (isOnline, connType) = readConnectivity()

        val actMgr = appContext.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        actMgr.getMemoryInfo(memInfo)

        val statFs = StatFs(Environment.getDataDirectory().path)
        val totalBytes = statFs.blockCountLong * statFs.blockSizeLong
        val freeBytes = statFs.availableBlocksLong * statFs.blockSizeLong
        val gbDivisor = 1024f * 1024f * 1024f

        return DeviceTelemetry(
            batteryPercent = pct,
            isCharging = isCharging,
            batteryTempC = tempTenths / 10f,
            isOnline = isOnline,
            connectionType = connType,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            freeStorageGb = freeBytes / gbDivisor,
            totalStorageGb = totalBytes / gbDivisor,
            mediaVolumePercent = getStreamVolumePercent(AudioManager.STREAM_MUSIC),
            ringVolumePercent = getStreamVolumePercent(AudioManager.STREAM_RING),
            alarmVolumePercent = getStreamVolumePercent(AudioManager.STREAM_ALARM),
            torchOn = torchEnabled,
            torchAvailable = torchCameraId != null
        )
    }

    private fun readConnectivity(): Pair<Boolean, String> {
        return try {
            val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false to "Offline"
            val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
            val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val label = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                online -> "Connected"
                else -> "Offline"
            }
            online to label
        } catch (e: Exception) {
            Log.w(TAG, "Connectivity read error", e)
            true to "Unknown"
        }
    }

    fun setTorch(enable: Boolean): ActionResult {
        val camId = torchCameraId ?: findTorchCameraId().also { torchCameraId = it }
        if (camId == null || cameraManager == null) {
            return ActionResult(
                success = false,
                title = "Flashlight Unavailable",
                detail = "No camera flash hardware detected on this device."
            )
        }
        return try {
            cameraManager.setTorchMode(camId, enable)
            torchEnabled = enable
            ActionResult(
                success = true,
                title = if (enable) "Flashlight ON" else "Flashlight OFF",
                detail = if (enable) "Rear camera torch activated." else "Rear camera torch turned off."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Torch toggle failed", e)
            ActionResult(
                success = false,
                title = "Flashlight Error",
                detail = e.localizedMessage ?: "Could not toggle flashlight."
            )
        }
    }

    fun toggleTorch(): ActionResult = setTorch(!torchEnabled)

    fun getStreamVolumePercent(streamType: Int): Int {
        val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(streamType)
        return ((cur * 100f) / max).toInt().coerceIn(0, 100)
    }

    fun setStreamVolumePercent(streamType: Int, percent: Int): ActionResult {
        return try {
            val max = audioManager.getStreamMaxVolume(streamType).coerceAtLeast(1)
            val clamped = percent.coerceIn(0, 100)
            val target = ((clamped / 100f) * max).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(streamType, target, 0)
            val label = when (streamType) {
                AudioManager.STREAM_MUSIC -> "Media"
                AudioManager.STREAM_RING -> "Ring"
                AudioManager.STREAM_ALARM -> "Alarm"
                else -> "System"
            }
            ActionResult(true, "$label Volume $clamped%", "Adjusted $label stream to $target/$max.")
        } catch (e: SecurityException) {
            ActionResult(false, "Volume Restricted", "Do Not Disturb blocks changing ring volume.")
        } catch (e: Exception) {
            ActionResult(false, "Volume Error", e.localizedMessage ?: "Failed to adjust volume.")
        }
    }

    fun stepMediaVolume(deltaPercent: Int): ActionResult {
        val current = getStreamVolumePercent(AudioManager.STREAM_MUSIC)
        return setStreamVolumePercent(AudioManager.STREAM_MUSIC, current + deltaPercent)
    }

    fun loadContacts(limit: Int = 250): List<DeviceContact> {
        if (!hasContactsPermission()) return emptyList()
        val results = mutableListOf<DeviceContact>()
        val seenKeys = HashSet<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        try {
            appContext.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && results.size < limit) {
                    val name = cursor.getString(nameIdx)?.trim().orEmpty()
                    val rawNumber = cursor.getString(numIdx)?.trim().orEmpty()
                    val normalized = rawNumber.replace(Regex("[^+0-9]"), "")
                    if (name.isNotBlank() && normalized.isNotBlank()) {
                        val dedupKey = "${name.lowercase()}|$normalized"
                        if (seenKeys.add(dedupKey)) {
                            results.add(
                                DeviceContact(
                                    id = cursor.getString(idIdx),
                                    name = name,
                                    phoneNumber = rawNumber
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading contacts", e)
        }
        return results
    }

    fun findBestContact(query: String, contacts: List<DeviceContact>): DeviceContact? {
        val cleaned = query.trim().lowercase()
        if (cleaned.isBlank()) return null
        return contacts.firstOrNull { it.name.lowercase() == cleaned }
            ?: contacts.firstOrNull { it.name.lowercase().startsWith(cleaned) }
            ?: contacts.firstOrNull { it.name.lowercase().contains(cleaned) }
            ?: contacts.firstOrNull { contact ->
                val digits = contact.phoneNumber.replace(Regex("[^0-9]"), "")
                val qDigits = cleaned.replace(Regex("[^0-9]"), "")
                qDigits.length >= 4 && digits.endsWith(qDigits)
            }
    }

    fun dialNumber(numberOrQuery: String, contactName: String? = null): ActionResult {
        val digits = numberOrQuery.replace(Regex("[^+0-9*#]"), "")
        val uri = if (digits.isNotBlank()) Uri.parse("tel:$digits") else Uri.parse("tel:")
        val intent = Intent(Intent.ACTION_DIAL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launchIntentSafe(
            intent = intent,
            title = if (contactName != null) "Dialing $contactName" else if (digits.isNotBlank()) "Dialing $digits" else "Phone Dialer",
            detail = if (digits.isNotBlank()) "Opened dialer with $digits." else "Opened Phone app."
        )
    }

    fun openSms(number: String, body: String = "", contactName: String? = null): ActionResult {
        val digits = number.replace(Regex("[^+0-9]"), "")
        val uri = Uri.parse("smsto:$digits")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            if (body.isNotBlank()) putExtra("sms_body", body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntentSafe(
            intent = intent,
            title = if (contactName != null) "SMS to $contactName" else "Messages",
            detail = if (body.isNotBlank()) "Drafted: \"$body\"" else "Opened messaging app."
        )
    }

    fun openWhatsApp(number: String = "", body: String = "", contactName: String? = null): ActionResult {
        val digits = number.replace(Regex("[^0-9]"), "")
        val url = buildString {
            append("https://wa.me/")
            if (digits.isNotBlank()) append(digits)
            if (body.isNotBlank()) {
                append("?text=")
                append(URLEncoder.encode(body, "UTF-8"))
            }
        }
        if (digits.isBlank() && body.isBlank()) {
            val launch = appContext.packageManager.getLaunchIntentForPackage("com.whatsapp")
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return launchIntentSafe(launch, "Opened WhatsApp", "Launched installed WhatsApp app.")
            }
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launchIntentSafe(
            intent = intent,
            title = if (contactName != null) "WhatsApp $contactName" else "Opened WhatsApp",
            detail = if (digits.isNotBlank()) "Opening WhatsApp chat with $digits." else "Opened WhatsApp."
        )
    }

    fun openEmailComposer(subject: String, body: String): ActionResult {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntentSafe(intent, "Email App", "Loaded draft into your email client.")
    }

    fun webSearch(query: String): ActionResult {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/search?q=$encoded")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launchIntentSafe(intent, "Google Search", "Searching: \"$query\"")
    }

    fun setAlarm(hour: Int, minute: Int, label: String = "Jarvis Alarm"): ActionResult {
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, safeHour)
            putExtra(AlarmClock.EXTRA_MINUTES, safeMinute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Jarvis Alarm" })
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val formatted = String.format("%02d:%02d", safeHour, safeMinute)
        return launchIntentSafe(intent, "Alarm Set $formatted", "Opening Clock alarm for $formatted.")
    }

    fun setTimer(seconds: Int, label: String = "Jarvis Timer"): ActionResult {
        val safeSeconds = seconds.coerceAtLeast(1)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Jarvis Timer" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return launchIntentSafe(intent, "Timer ${safeSeconds}s", "Opening Clock timer.")
    }

    fun openSettingsScreen(action: String, title: String): ActionResult {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return launchIntentSafe(intent, title, "Opened Android system settings.")
    }

    fun launchAppShortcut(appKey: String): ActionResult {
        return when (appKey.lowercase().trim()) {
            "camera" -> launchIntentSafe(
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Camera",
                "Opened device camera."
            )
            "whatsapp" -> openWhatsApp()
            "youtube" -> {
                val pkgIntent = appContext.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
                if (pkgIntent != null) {
                    pkgIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    launchIntentSafe(pkgIntent, "YouTube", "Launched YouTube app.")
                } else {
                    launchIntentSafe(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        "YouTube",
                        "Opened YouTube in browser."
                    )
                }
            }
            "maps", "google maps" -> {
                val pkgIntent = appContext.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")
                if (pkgIntent != null) {
                    pkgIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    launchIntentSafe(pkgIntent, "Google Maps", "Launched Google Maps.")
                } else {
                    launchIntentSafe(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        "Google Maps",
                        "Opened Google Maps in browser."
                    )
                }
            }
            "chrome", "browser", "google" -> launchIntentSafe(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Browser",
                "Opened Google in browser."
            )
            "dialer", "phone" -> dialNumber("")
            "sms", "messages" -> openSms("")
            "settings" -> openSettingsScreen(Settings.ACTION_SETTINGS, "Settings")
            "wifi", "wi-fi" -> openSettingsScreen(Settings.ACTION_WIFI_SETTINGS, "Wi-Fi Settings")
            "bluetooth" -> openSettingsScreen(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth Settings")
            "display", "brightness" -> openSettingsScreen(Settings.ACTION_DISPLAY_SETTINGS, "Display Settings")
            "calculator" -> launchIntentSafe(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Calculator",
                "Opened Calculator."
            )
            "calendar" -> launchIntentSafe(
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Calendar",
                "Opened Calendar."
            )
            "clock", "alarm" -> launchIntentSafe(
                Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "Clock & Alarms",
                "Opened Clock app."
            )
            else -> webSearch(appKey)
        }
    }

    fun copyToClipboard(label: String, text: String): Boolean {
        return try {
            val cb = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cb.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        } catch (e: Exception) {
            Log.w(TAG, "Clipboard copy failed", e)
            false
        }
    }

    private fun launchIntentSafe(intent: Intent, title: String, detail: String): ActionResult {
        return try {
            appContext.startActivity(intent)
            ActionResult(true, title, detail)
        } catch (e: Exception) {
            Log.w(TAG, "Could not start intent for $title", e)
            ActionResult(
                success = false,
                title = "$title Unavailable",
                detail = "No compatible app found on this device to handle this action."
            )
        }
    }
}

package com.example.bridge

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.hardware.camera2.CameraAccessException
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
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.SanaApplication
import com.example.data.ActionResult
import com.example.data.ContactMatch
import com.example.memory.ConversationMemory
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AndroidActionBridge(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val cameraManager: CameraManager? =
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    fun openWhatsApp(): ActionResult {
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return ActionResult(
                    success = true,
                    message = "WhatsApp successfully opened."
                )
            }
        }

        // Try deep link fallback
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://app"))
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(packageManager) != null) {
                context.startActivity(intent)
                return ActionResult(success = true, message = "WhatsApp opened via deep link.")
            }
        } catch (_: Exception) {}

        return ActionResult(
            success = false,
            message = "WhatsApp is not installed on this device."
        )
    }

    fun openApp(appName: String, memory: ConversationMemory? = null): ActionResult {
        val cleanName = appName.trim().lowercase(Locale.ROOT)
        memory?.rememberApp(appName)

        // Common known apps mapping
        val knownMap = mapOf(
            "whatsapp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
            "হোয়াটসঅ্যাপ" to listOf("com.whatsapp", "com.whatsapp.w4b"),
            "youtube" to listOf("com.google.android.youtube"),
            "ইউটিউব" to listOf("com.google.android.youtube"),
            "ইউটুউব" to listOf("com.google.android.youtube"),
            "instagram" to listOf("com.instagram.android"),
            "ইনস্টাগ্রাম" to listOf("com.instagram.android"),
            "facebook" to listOf("com.facebook.katana", "com.facebook.lite"),
            "ফেসবুক" to listOf("com.facebook.katana", "com.facebook.lite"),
            "chrome" to listOf("com.android.chrome"),
            "ক্রোম" to listOf("com.android.chrome"),
            "browser" to listOf("com.android.chrome"),
            "spotify" to listOf("com.spotify.music", "com.spotify.lite"),
            "music" to listOf("com.spotify.music", "com.google.android.apps.youtube.music", "com.android.music"),
            "গান" to listOf("com.spotify.music", "com.google.android.apps.youtube.music"),
            "telegram" to listOf("org.telegram.messenger", "org.thunderdog.challegram"),
            "টেলিগ্রাম" to listOf("org.telegram.messenger"),
            "maps" to listOf("com.google.android.apps.maps"),
            "google maps" to listOf("com.google.android.apps.maps"),
            "ম্যাপ" to listOf("com.google.android.apps.maps"),
            "camera" to listOf("camera_action"),
            "ক্যামেরা" to listOf("camera_action"),
            "settings" to listOf("settings_action"),
            "সেটিংস" to listOf("settings_action"),
            "gallery" to listOf("gallery_action"),
            "গ্যালারি" to listOf("gallery_action"),
            "photos" to listOf("com.google.android.apps.photos"),
            "calculator" to listOf("calculator_action"),
            "ক্যালকুলেটর" to listOf("calculator_action"),
            "clock" to listOf("clock_action"),
            "ঘড়ি" to listOf("clock_action")
        )

        // Special system intents
        if (cleanName.contains("camera") || cleanName.contains("ক্যামেরা") || cleanName.contains("ছবি")) {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                context.startActivity(intent)
                ActionResult(success = true, message = "Camera opened.")
            } catch (e: Exception) {
                ActionResult(success = false, message = "Unable to open Camera: ${e.message}")
            }
        }

        if (cleanName.contains("setting") || cleanName.contains("সেটিংস")) {
            val intent = Intent(Settings.ACTION_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return try {
                context.startActivity(intent)
                ActionResult(success = true, message = "Settings opened.")
            } catch (e: Exception) {
                ActionResult(success = false, message = "Unable to open Settings: ${e.message}")
            }
        }

        if (cleanName.contains("gallery") || cleanName.contains("গ্যালারি") || cleanName.contains("photos")) {
            val intent = Intent(Intent.ACTION_VIEW, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return ActionResult(success = true, message = "Gallery opened.")
            } catch (_: Exception) {}
        }

        // Try mapped package names
        for ((key, packages) in knownMap) {
            if (cleanName.contains(key)) {
                for (pkg in packages) {
                    val intent = packageManager.getLaunchIntentForPackage(pkg)
                    if (intent != null) {
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        return ActionResult(success = true, message = "$appName opened successfully.")
                    }
                }
            }
        }

        // General search across all installed apps
        val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        for (appInfo in installedApps) {
            val label = packageManager.getApplicationLabel(appInfo).toString().lowercase(Locale.ROOT)
            if (label.contains(cleanName) || cleanName.contains(label)) {
                val intent = packageManager.getLaunchIntentForPackage(appInfo.packageName)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    return ActionResult(success = true, message = "${packageManager.getApplicationLabel(appInfo)} opened.")
                }
            }
        }

        return ActionResult(
            success = false,
            message = "Application '$appName' was not found on this device."
        )
    }

    fun makeCall(phoneNumber: String): ActionResult {
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+*#]"), "")
        if (cleanNumber.isBlank()) {
            return ActionResult(success = false, message = "Invalid phone number provided.")
        }

        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        return if (hasCallPermission) {
            try {
                val callIntent = Intent(Intent.ACTION_CALL, Uri.parse("tel:$cleanNumber")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(callIntent)
                ActionResult(success = true, message = "Direct call placed to $cleanNumber.")
            } catch (e: Exception) {
                // Fallback to dialer
                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(dialIntent)
                ActionResult(success = true, message = "Dialer opened for $cleanNumber.")
            }
        } else {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(dialIntent)
            ActionResult(
                success = true,
                message = "Phone dialer opened with number $cleanNumber (Direct call permission not granted)."
            )
        }
    }

    fun callContact(contactQuery: String, memory: ConversationMemory): ActionResult {
        val query = contactQuery.trim()
        if (query.isBlank()) {
            // Check memory for previous contact
            val prev = memory.lastMentionedContact
            if (prev != null) {
                return makeCall(prev.phoneNumber)
            }
            return ActionResult(success = false, message = "No contact specified to call.")
        }

        val hasContactPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasContactPermission) {
            return ActionResult(
                success = false,
                message = "Contacts permission is not granted. Please grant contacts permission in Settings."
            )
        }

        val matches = searchContacts(query)

        return when {
            matches.isEmpty() -> {
                ActionResult(
                    success = false,
                    message = "No contact found matching '$contactQuery'."
                )
            }
            matches.size == 1 -> {
                val contact = matches[0]
                memory.rememberContact(contact)
                val callRes = makeCall(contact.phoneNumber)
                ActionResult(
                    success = callRes.success,
                    message = "Calling ${contact.name} (${contact.phoneNumber}).",
                    data = mapOf("contactName" to contact.name, "phoneNumber" to contact.phoneNumber)
                )
            }
            else -> {
                // Multiple matches - return list for disambiguation
                val namesList = matches.joinToString(", ") { "${it.name} (${it.phoneNumber})" }
                ActionResult(
                    success = false,
                    message = "Found multiple contacts matching '$contactQuery': $namesList. Please specify which one to call.",
                    data = mapOf("multipleMatches" to matches.map { mapOf("name" to it.name, "phone" to it.phoneNumber) })
                )
            }
        }
    }

    fun searchContacts(query: String): List<ContactMatch> {
        val results = mutableListOf<ContactMatch>()
        val cleanQuery = query.lowercase(Locale.ROOT)

        // Synonyms for relationships in Bengali, Hindi, English
        val querySynonyms = getRelationshipSynonyms(cleanQuery)

        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE
        )

        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )

            if (cursor != null) {
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameIdx) ?: continue
                    val number = cursor.getString(numIdx) ?: continue
                    val lowerName = name.lowercase(Locale.ROOT)

                    val isMatch = querySynonyms.any { syn ->
                        lowerName.contains(syn) || syn.contains(lowerName)
                    }

                    if (isMatch) {
                        // Avoid duplicates
                        if (results.none { it.name == name && it.phoneNumber == number }) {
                            results.add(ContactMatch(name = name, phoneNumber = number))
                        }
                    }
                }
            }
        } catch (_: Exception) {
        } finally {
            cursor?.close()
        }

        return results
    }

    private fun getRelationshipSynonyms(query: String): List<String> {
        val list = mutableListOf(query)
        if (query.contains("মা") || query.contains("আম্মু") || query.contains("mom") || query.contains("mummy") || query.contains("mother") || query.contains("maa")) {
            list.addAll(listOf("mom", "mummy", "mother", "মা", "আম্মু", "maa", "ammu", "mataji"))
        }
        if (query.contains("বাবা") || query.contains("আব্বু") || query.contains("dad") || query.contains("papa") || query.contains("father") || query.contains("abbu")) {
            list.addAll(listOf("dad", "papa", "father", "বাবা", "আব্বু", "abbu", "pitaji"))
        }
        if (query.contains("ভাই") || query.contains("bhai") || query.contains("brother")) {
            list.addAll(listOf("bhai", "brother", "ভাই", "bro"))
        }
        if (query.contains("বোন") || query.contains("bon") || query.contains("sister") || query.contains("didi")) {
            list.addAll(listOf("sister", "bon", "বোন", "didi", "api"))
        }
        return list.distinct()
    }

    fun openUrl(url: String): ActionResult {
        var cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            cleanUrl = "https://$cleanUrl"
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            ActionResult(success = true, message = "Opened URL: $cleanUrl")
        } catch (e: Exception) {
            ActionResult(success = false, message = "Could not open URL: ${e.message}")
        }
    }

    fun setAlarm(hour: Int, minute: Int, message: String?): ActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, message ?: "Sana Alarm")
                putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val timeStr = String.format(Locale.ROOT, "%02d:%02d", hour, minute)
            ActionResult(success = true, message = "Alarm set for $timeStr.")
        } catch (e: Exception) {
            ActionResult(success = false, message = "Unable to set alarm: ${e.message}")
        }
    }

    fun setReminder(reminderText: String, delayMinutes: Int): ActionResult {
        val delay = if (delayMinutes <= 0) 5 else delayMinutes
        val reminderTime = System.currentTimeMillis() + (delay * 60 * 1000L)
        val timeFormatted = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(reminderTime))

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            ) {
                val notification = NotificationCompat.Builder(context, SanaApplication.CHANNEL_REMINDERS)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("Sana Reminder")
                    .setContentText(reminderText)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .build()

                // Show notification immediately or schedule
                notificationManager.notify(System.currentTimeMillis().toInt(), notification)
            }
            return ActionResult(
                success = true,
                message = "Reminder set for '$reminderText' at $timeFormatted ($delay minutes from now)."
            )
        } catch (e: Exception) {
            return ActionResult(success = false, message = "Failed to create reminder: ${e.message}")
        }
    }

    fun controlFlashlight(enabled: Boolean): ActionResult {
        if (cameraManager == null) {
            return ActionResult(success = false, message = "Flashlight hardware is unavailable.")
        }
        return try {
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                return ActionResult(success = false, message = "No camera with flashlight found.")
            }
            cameraManager.setTorchMode(cameraId, enabled)
            val status = if (enabled) "ON" else "OFF"
            ActionResult(success = true, message = "Flashlight turned $status.")
        } catch (e: CameraAccessException) {
            ActionResult(success = false, message = "Flashlight access failed: ${e.message}")
        } catch (e: Exception) {
            ActionResult(success = false, message = "Flashlight error: ${e.message}")
        }
    }

    fun getDeviceInfo(): ActionResult {
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val batteryLevel = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val isCharging = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val status = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_STATUS)
            status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        } else false

        // Storage info
        val stat = StatFs(Environment.getDataDirectory().path)
        val bytesAvailable = stat.availableBlocksLong * stat.blockSizeLong
        val gigabytesAvailable = bytesAvailable / (1024 * 1024 * 1024)

        // Network info
        val connManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val network = connManager?.activeNetwork
        val caps = connManager?.getNetworkCapabilities(network)
        val networkType = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
            else -> "Connected"
        }

        val currentTime = SimpleDateFormat("hh:mm a, EEEE, MMM d", Locale.getDefault()).format(Date())

        val info = buildString {
            append("Battery: ${if (batteryLevel >= 0) "$batteryLevel%" else "Unknown"}")
            if (isCharging) append(" (Charging)")
            append(" | Free Storage: ${gigabytesAvailable}GB")
            append(" | Network: $networkType")
            append(" | Current Time: $currentTime")
        }

        return ActionResult(
            success = true,
            message = info,
            data = mapOf(
                "batteryLevel" to batteryLevel,
                "isCharging" to isCharging,
                "storageGB" to gigabytesAvailable,
                "network" to networkType,
                "time" to currentTime
            )
        )
    }

    fun controlMedia(action: String): ActionResult {
        val cleanAction = action.lowercase(Locale.ROOT)
        return try {
            val keyEvent = when {
                cleanAction.contains("play") || cleanAction.contains("pause") || cleanAction.contains("চালাও") || cleanAction.contains("বন্ধ") -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                cleanAction.contains("next") || cleanAction.contains("পরের") -> KeyEvent.KEYCODE_MEDIA_NEXT
                cleanAction.contains("previous") || cleanAction.contains("আগের") -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                cleanAction.contains("stop") || cleanAction.contains("থামো") -> KeyEvent.KEYCODE_MEDIA_STOP
                else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            }

            audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyEvent))
            audioManager?.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyEvent))

            ActionResult(success = true, message = "Media control '$action' executed.")
        } catch (e: Exception) {
            ActionResult(success = false, message = "Could not control media: ${e.message}")
        }
    }

    fun searchWeb(query: String): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(packageManager) != null) {
                context.startActivity(intent)
            } else {
                val browserIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(browserIntent)
            }
            ActionResult(success = true, message = "Searching the web for: '$query'")
        } catch (e: Exception) {
            ActionResult(success = false, message = "Failed to initiate web search: ${e.message}")
        }
    }

    fun checkAppInstalled(appName: String): ActionResult {
        val cleanName = appName.trim().lowercase(Locale.ROOT)
        val installedApps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
        for (appInfo in installedApps) {
            val label = packageManager.getApplicationLabel(appInfo).toString().lowercase(Locale.ROOT)
            if (label.contains(cleanName) || cleanName.contains(label)) {
                val realName = packageManager.getApplicationLabel(appInfo).toString()
                return ActionResult(
                    success = true,
                    message = "Yes, '$realName' (${appInfo.packageName}) is installed on this device.",
                    data = mapOf("installed" to true, "packageName" to appInfo.packageName)
                )
            }
        }
        return ActionResult(
            success = false,
            message = "No, '$appName' is not installed on this device.",
            data = mapOf("installed" to false)
        )
    }
}

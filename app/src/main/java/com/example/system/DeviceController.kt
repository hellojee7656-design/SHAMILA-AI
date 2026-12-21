package com.example.system

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import com.example.model.DeviceStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DeviceController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val torchCameraId: String? by lazy {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                _isFlashlightOn.value = enabled
            }
        }
    }

    init {
        runCatching { cameraManager?.registerTorchCallback(torchCallback, null) }
    }

    fun release() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }

    fun getDeviceStatus(): DeviceStatus {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0

        val (connected, netLabel) = readNetworkStatus()

        return DeviceStatus(
            batteryPercent = percent,
            isCharging = isCharging,
            batteryTempC = tempTenths / 10f,
            networkLabel = netLabel,
            isConnected = connected,
            isFlashlightOn = _isFlashlightOn.value,
            hasFlashlight = torchCameraId != null
        )
    }

    fun readNetworkStatus(): Pair<Boolean, String> {
        val cm = connectivityManager ?: return false to "Unavailable"
        val network = cm.activeNetwork ?: return false to "Offline"
        val caps = cm.getNetworkCapabilities(network) ?: return false to "Offline"
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true to "Wi-Fi Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true to "Mobile Data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true to "Ethernet Connected"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> true to "VPN Active"
            else -> false to "Limited / Offline"
        }
    }

    fun setFlashlight(enabled: Boolean): Result<String> {
        val cm = cameraManager ?: return Result.failure(IllegalStateException("Camera service unavailable."))
        val id = torchCameraId ?: return Result.failure(UnsupportedOperationException("This device does not have a controllable flashlight."))
        return runCatching {
            cm.setTorchMode(id, enabled)
            _isFlashlightOn.value = enabled
            if (enabled) "Flashlight turned on." else "Flashlight turned off."
        }
    }

    fun toggleFlashlight(): Result<String> = setFlashlight(!_isFlashlightOn.value)

    fun openCamera(): Result<String> {
        return launchIntent(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera opened.")
    }

    fun openDialer(phoneNumber: String): Result<String> {
        val sanitized = phoneNumber.replace(Regex("""[^+\d*#]"""), "")
        val intent = Intent(Intent.ACTION_DIAL).apply {
            if (sanitized.isNotBlank()) {
                data = Uri.parse("tel:$sanitized")
            }
        }
        return launchIntent(intent, "Phone dialer opened for your review.")
    }

    fun openSettings(section: String): Result<String> {
        val action = when (section.lowercase().trim()) {
            "wifi", "wi-fi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display", "brightness" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound", "volume" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Intent.ACTION_POWER_USAGE_SUMMARY
            "apps", "applications" -> Settings.ACTION_APPLICATION_SETTINGS
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "notifications", "notification_access" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
                } else {
                    Settings.ACTION_SETTINGS
                }
            }
            "app_details" -> {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                return launchIntent(intent, "Opened SHAMILA AI app info settings.")
            }
            else -> Settings.ACTION_SETTINGS
        }
        return launchIntent(Intent(action), "Opened ${section.replaceFirstChar { it.uppercase() }} settings.")
    }

    fun openInstalledApp(appNameQuery: String): Result<String> {
        val query = appNameQuery.trim()
        if (query.isBlank()) return Result.failure(IllegalArgumentException("Please tell me which app to open."))

        val pm = context.packageManager
        val knownPackages = mapOf(
            "whatsapp" to "com.whatsapp",
            "whatsapp business" to "com.whatsapp.w4b",
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "gmail" to "com.google.android.gm",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "clock" to "com.google.android.deskclock",
            "calculator" to "com.google.android.calculator",
            "calendar" to "com.google.android.calendar"
        )

        val lower = query.lowercase()
        val directPkg = knownPackages.entries.firstOrNull { lower.contains(it.key) }?.value
        if (directPkg != null) {
            pm.getLaunchIntentForPackage(directPkg)?.let { intent ->
                return launchIntent(intent, "Opening $query.")
            }
        }

        // Search launcher activities exposed via <queries>
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val matches = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        val matched = matches.firstOrNull { info ->
            val label = info.loadLabel(pm).toString()
            label.contains(query, ignoreCase = true)
        } ?: return Result.failure(IllegalStateException("I couldn't find '$query' installed on this device."))

        val pkg = matched.activityInfo.packageName
        val label = matched.loadLabel(pm).toString()
        val launch = pm.getLaunchIntentForPackage(pkg)
            ?: return Result.failure(IllegalStateException("Unable to launch $label."))
        return launchIntent(launch, "Opening $label.")
    }

    fun getInstalledLauncherApps(): List<Pair<String, String>> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(mainIntent, 0)
            }
        }.getOrDefault(emptyList())

        return activities
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
    }

    fun launchIntent(intent: Intent, successMessage: String): Result<String> {
        return runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            successMessage
        }.recoverCatching {
            throw IllegalStateException("No compatible app or screen is available on this device.")
        }
    }
}

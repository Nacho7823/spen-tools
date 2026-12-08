package com.example.system

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.widget.Toast
import com.example.R
import com.example.overlay.LaunchableApp

class SystemActionsController(private val context: Context) {

    private val audioManager: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun queryLaunchableApps(includeIcons: Boolean = true): List<LaunchableApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        return resolveInfos
            .asSequence()
            .filter { it.activityInfo?.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                LaunchableApp(
                    packageName = info.activityInfo.packageName,
                    label = info.loadLabel(pm).toString(),
                    icon = if (includeIcons) runCatching { info.loadIcon(pm) }.getOrNull() else null,
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun getFavoriteLaunchableApps(favoritePackages: List<String>): List<LaunchableApp> {
        if (favoritePackages.isEmpty()) return emptyList()
        val pm = context.packageManager
        return favoritePackages.mapNotNull { pkg ->
            val launchIntent = pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
            val label = pm.getApplicationLabel(appInfo).toString()
            val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
            if (launchIntent.component == null && launchIntent.`package` == null) {
                return@mapNotNull null
            }
            LaunchableApp(packageName = pkg, label = label, icon = icon)
        }
    }

    fun launchApp(
        packageName: String,
        splitScreen: Boolean,
        accessibilityService: AccessibilityService? = null,
    ): Boolean {
        val pm = context.packageManager
        val launchIntent = pm.getLaunchIntentForPackage(packageName) ?: return false

        return if (splitScreen) {
            accessibilityService?.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK,
            )
            // Brief delay allows system split-screen transition to settle before launching adjacent app.
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { context.startActivity(launchIntent) }
            }, 140L)
            true
        } else {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launchIntent) }.isSuccess
        }
    }

    fun isReadLogsGranted(): Boolean {
        return context.checkSelfPermission(Manifest.permission.READ_LOGS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun adbReadLogsCommand(): String {
        return "adb shell pm grant ${context.packageName} android.permission.READ_LOGS"
    }

    fun copyAdbReadLogsCommand() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("ADB READ_LOGS", adbReadLogsCommand()))
        Toast.makeText(context, R.string.toast_adb_copied, Toast.LENGTH_SHORT).show()
    }

    fun copyDebugEvents(text: String, toastRes: Int = R.string.toast_debug_copied) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("S Pen Radial Debug", text))
        Toast.makeText(context, toastRes, Toast.LENGTH_SHORT).show()
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openRequestIgnoreBatteryOptimizations() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun canWriteBrightness(): Boolean = Settings.System.canWrite(context)

    fun getCurrentBrightness(): Int {
        return runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128).coerceIn(10, 255)
    }

    fun setBrightness(value: Int): Boolean {
        if (!canWriteBrightness()) return false
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value.coerceIn(10, 255),
            )
            true
        }.getOrDefault(false)
    }

    fun getMediaVolume(): Int = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

    fun getMaxMediaVolume(): Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)

    fun isMediaMuted(): Boolean {
        return audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || getMediaVolume() == 0
    }

    fun setMediaVolume(volume: Int) {
        val clamped = volume.coerceIn(0, getMaxMediaVolume())
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clamped, 0)
    }

    fun toggleMediaMute(): Boolean {
        val currentlyMuted = isMediaMuted()
        val direction = if (currentlyMuted) AudioManager.ADJUST_UNMUTE else AudioManager.ADJUST_MUTE
        audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
        return !currentlyMuted
    }

    fun triggerLightHaptic() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(28L)
            }
        }
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}

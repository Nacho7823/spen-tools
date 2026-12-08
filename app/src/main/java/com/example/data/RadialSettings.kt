package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "spen_radial_settings")

data class RadialSettings(
    val requiredClicks: Int = 3,
    val tripleClickWindowMs: Int = 750,
    val bounceGuardMs: Int = 50,
    val captureFastThrottledClicks: Boolean = true,
    val radialRadiusDp: Int = 118,
    val overlayOpacity: Float = 0.92f,
    val screenshotDelayMs: Int = 160,
    val autoCopyScreenshot: Boolean = true,
    val favoriteAppPackages: List<String> = emptyList(),
    val launchInSplitScreenByDefault: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val includeWindowManagerLogs: Boolean = false,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val REQUIRED_CLICKS = intPreferencesKey("required_clicks")
        val TRIPLE_CLICK_WINDOW_MS = intPreferencesKey("triple_click_window_ms_v2")
        val BOUNCE_GUARD_MS = intPreferencesKey("bounce_guard_ms")
        val CAPTURE_FAST_THROTTLED = booleanPreferencesKey("capture_fast_throttled")
        val RADIAL_RADIUS_DP = intPreferencesKey("radial_radius_dp")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val SCREENSHOT_DELAY_MS = intPreferencesKey("screenshot_delay_ms")
        val AUTO_COPY_SCREENSHOT = booleanPreferencesKey("auto_copy_screenshot")
        val FAVORITE_APPS = stringPreferencesKey("favorite_apps")
        val SPLIT_SCREEN_DEFAULT = booleanPreferencesKey("split_screen_default")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val INCLUDE_WM_LOGS = booleanPreferencesKey("include_wm_logs")
    }

    val settingsFlow: Flow<RadialSettings> = context.dataStore.data.map { prefs ->
        val rawApps = prefs[Keys.FAVORITE_APPS].orEmpty()
        val parsedApps = if (rawApps.isBlank()) {
            emptyList()
        } else {
            rawApps.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_FAVORITE_APPS)
        }

        RadialSettings(
            requiredClicks = (prefs[Keys.REQUIRED_CLICKS] ?: 3).coerceIn(2, 3),
            tripleClickWindowMs = (prefs[Keys.TRIPLE_CLICK_WINDOW_MS] ?: 750).coerceIn(250, 1200),
            bounceGuardMs = (prefs[Keys.BOUNCE_GUARD_MS] ?: 50).coerceIn(20, 150),
            captureFastThrottledClicks = prefs[Keys.CAPTURE_FAST_THROTTLED] ?: true,
            radialRadiusDp = (prefs[Keys.RADIAL_RADIUS_DP] ?: 118).coerceIn(96, 152),
            overlayOpacity = (prefs[Keys.OVERLAY_OPACITY] ?: 0.92f).coerceIn(0.65f, 1.0f),
            screenshotDelayMs = (prefs[Keys.SCREENSHOT_DELAY_MS] ?: 160).coerceIn(60, 400),
            autoCopyScreenshot = prefs[Keys.AUTO_COPY_SCREENSHOT] ?: true,
            favoriteAppPackages = parsedApps,
            launchInSplitScreenByDefault = prefs[Keys.SPLIT_SCREEN_DEFAULT] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            includeWindowManagerLogs = prefs[Keys.INCLUDE_WM_LOGS] ?: false,
        )
    }

    suspend fun updateRequiredClicks(clicks: Int) {
        context.dataStore.edit { it[Keys.REQUIRED_CLICKS] = clicks.coerceIn(2, 3) }
    }

    suspend fun updateTripleClickWindow(ms: Int) {
        context.dataStore.edit { it[Keys.TRIPLE_CLICK_WINDOW_MS] = ms.coerceIn(250, 1200) }
    }

    suspend fun updateBounceGuard(ms: Int) {
        context.dataStore.edit { it[Keys.BOUNCE_GUARD_MS] = ms.coerceIn(20, 150) }
    }

    suspend fun setCaptureFastThrottled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CAPTURE_FAST_THROTTLED] = enabled }
    }

    suspend fun updateRadialRadius(dp: Int) {
        context.dataStore.edit { it[Keys.RADIAL_RADIUS_DP] = dp.coerceIn(96, 152) }
    }

    suspend fun updateOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.OVERLAY_OPACITY] = opacity.coerceIn(0.65f, 1.0f) }
    }

    suspend fun updateScreenshotDelay(ms: Int) {
        context.dataStore.edit { it[Keys.SCREENSHOT_DELAY_MS] = ms.coerceIn(60, 400) }
    }

    suspend fun setAutoCopyScreenshot(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_COPY_SCREENSHOT] = enabled }
    }

    suspend fun toggleFavoriteApp(packageName: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_APPS]
                .orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableList()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else if (current.size < MAX_FAVORITE_APPS) {
                current.add(packageName)
            }
            prefs[Keys.FAVORITE_APPS] = current.joinToString(",")
        }
    }

    suspend fun setSplitScreenDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SPLIT_SCREEN_DEFAULT] = enabled }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setIncludeWindowManagerLogs(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_WM_LOGS] = enabled }
    }

    companion object {
        const val MAX_FAVORITE_APPS = 6
    }
}

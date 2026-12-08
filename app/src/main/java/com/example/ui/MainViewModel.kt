package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.RadialSettings
import com.example.data.SettingsRepository
import com.example.overlay.LaunchableApp
import com.example.service.SPenAccessibilityService
import com.example.spen.DebugEventEntry
import com.example.spen.RawLogEntry
import com.example.spen.SPenLiveTelemetry
import com.example.spen.SPenTelemetryBus
import com.example.system.SystemActionsController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CompanionTab {
    HOME,
    APPS,
    DEBUG,
    SETTINGS,
}

data class SystemPermissionsSnapshot(
    val isAccessibilityEnabled: Boolean = false,
    val canWriteBrightness: Boolean = false,
    val isReadLogsGranted: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val adbReadLogsCommand: String = "",
)

data class MainUiState(
    val isAccessibilityEnabled: Boolean = false,
    val canWriteBrightness: Boolean = false,
    val isReadLogsGranted: Boolean = false,
    val isLogcatReaderActive: Boolean = false,
    val logcatDiagnostic: String? = null,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val adbReadLogsCommand: String = "",
    val settings: RadialSettings = RadialSettings(),
    val telemetry: SPenLiveTelemetry = SPenLiveTelemetry(),
    val debugEvents: List<DebugEventEntry> = emptyList(),
    val rawLogs: List<RawLogEntry> = emptyList(),
    val installedApps: List<LaunchableApp> = emptyList(),
    val isLoadingApps: Boolean = true,
    val appSearchQuery: String = "",
    val inAppPreviewVisible: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)
    val actionsController = SystemActionsController(application)

    private val permissionsFlow = MutableStateFlow(
        SystemPermissionsSnapshot(adbReadLogsCommand = actionsController.adbReadLogsCommand()),
    )
    private val installedAppsFlow = MutableStateFlow<List<LaunchableApp>>(emptyList())
    private val loadingAppsFlow = MutableStateFlow(true)
    private val searchQueryFlow = MutableStateFlow("")
    private val inAppPreviewFlow = MutableStateFlow(false)

    val uiState: StateFlow<MainUiState> = combine(
        permissionsFlow,
        SPenTelemetryBus.isServiceConnected,
        SPenTelemetryBus.isLogcatReaderActive,
        SPenTelemetryBus.logcatDiagnostic,
        repository.settingsFlow,
        SPenTelemetryBus.telemetry,
        SPenTelemetryBus.debugEvents,
        SPenTelemetryBus.rawLogs,
        installedAppsFlow,
        loadingAppsFlow,
        searchQueryFlow,
        inAppPreviewFlow,
    ) { values ->
        val perms = values[0] as SystemPermissionsSnapshot
        val serviceConnected = values[1] as Boolean
        val logcatActive = values[2] as Boolean
        val logcatDiagnostic = values[3] as String?
        val settings = values[4] as RadialSettings
        val telemetry = values[5] as SPenLiveTelemetry
        @Suppress("UNCHECKED_CAST")
        val debugEvents = values[6] as List<DebugEventEntry>
        @Suppress("UNCHECKED_CAST")
        val rawLogs = values[7] as List<RawLogEntry>
        @Suppress("UNCHECKED_CAST")
        val apps = values[8] as List<LaunchableApp>
        val loading = values[9] as Boolean
        val query = values[10] as String
        val preview = values[11] as Boolean

        MainUiState(
            isAccessibilityEnabled = perms.isAccessibilityEnabled || serviceConnected,
            canWriteBrightness = perms.canWriteBrightness,
            isReadLogsGranted = perms.isReadLogsGranted,
            isLogcatReaderActive = logcatActive,
            logcatDiagnostic = logcatDiagnostic,
            isIgnoringBatteryOptimizations = perms.isIgnoringBatteryOptimizations,
            adbReadLogsCommand = perms.adbReadLogsCommand,
            settings = settings,
            telemetry = telemetry,
            debugEvents = debugEvents,
            rawLogs = rawLogs,
            installedApps = apps,
            isLoadingApps = loading,
            appSearchQuery = query,
            inAppPreviewVisible = preview,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MainUiState(adbReadLogsCommand = actionsController.adbReadLogsCommand()),
    )

    init {
        refreshPermissions()
        loadInstalledApps()
    }

    fun refreshPermissions() {
        val context = getApplication<Application>()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ).orEmpty()
        val expectedComponent = ComponentName(context, SPenAccessibilityService::class.java).flattenToString()
        val shortComponent = ComponentName(context, SPenAccessibilityService::class.java).flattenToShortString()
        val accEnabled = enabledServices.split(":").any {
            it.equals(expectedComponent, ignoreCase = true) ||
                it.equals(shortComponent, ignoreCase = true)
        }
        val readLogsGranted = actionsController.isReadLogsGranted()
        permissionsFlow.value = SystemPermissionsSnapshot(
            isAccessibilityEnabled = accEnabled,
            canWriteBrightness = actionsController.canWriteBrightness(),
            isReadLogsGranted = readLogsGranted,
            isIgnoringBatteryOptimizations = actionsController.isIgnoringBatteryOptimizations(),
            adbReadLogsCommand = actionsController.adbReadLogsCommand(),
        )
        if (readLogsGranted) {
            SPenTelemetryBus.requestStartLogcatIfIdle()
        }
    }

    fun retryLogcatReader() {
        refreshPermissions()
        if (!SPenTelemetryBus.isLogcatReaderActive.value) {
            SPenTelemetryBus.requestRetryLogcat()
        }
    }

    fun forceRestartLogcatReader() {
        refreshPermissions()
        SPenTelemetryBus.requestRetryLogcat()
    }

    fun clearDebugEvents() {
        SPenTelemetryBus.clearDebugEvents()
    }

    fun copyDebugEvents() {
        val events = SPenTelemetryBus.debugEvents.value
        val formatted = if (events.isEmpty()) {
            "Sin eventos"
        } else {
            events.joinToString("\n") { entry ->
                val lat = entry.latencyMs?.let { " [${it}ms]" }.orEmpty()
                "${entry.timeLabel} [${entry.kind.name}] ${entry.title}: ${entry.detail}$lat"
            }
        }
        actionsController.copyDebugEvents(formatted, R.string.toast_debug_copied)
    }

    fun clearRawLogs() {
        SPenTelemetryBus.clearRawLogs()
    }

    fun copyRawLogs() {
        val logs = SPenTelemetryBus.rawLogs.value
        val formatted = if (logs.isEmpty()) {
            "Sin logs"
        } else {
            logs.joinToString("\n") { it.line }
        }
        actionsController.copyDebugEvents(formatted, R.string.toast_raw_logs_copied)
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            loadingAppsFlow.value = true
            val apps = withContext(Dispatchers.IO) {
                actionsController.queryLaunchableApps(includeIcons = true)
            }
            installedAppsFlow.value = apps
            loadingAppsFlow.value = false
        }
    }

    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun toggleFavoriteApp(packageName: String) {
        viewModelScope.launch { repository.toggleFavoriteApp(packageName) }
    }

    fun updateRequiredClicks(clicks: Int) {
        viewModelScope.launch { repository.updateRequiredClicks(clicks) }
    }

    fun updateTripleClickWindow(ms: Int) {
        viewModelScope.launch { repository.updateTripleClickWindow(ms) }
    }

    fun updateBounceGuard(ms: Int) {
        viewModelScope.launch { repository.updateBounceGuard(ms) }
    }

    fun setCaptureFastThrottled(enabled: Boolean) {
        viewModelScope.launch { repository.setCaptureFastThrottled(enabled) }
    }

    fun updateRadialRadius(dp: Int) {
        viewModelScope.launch { repository.updateRadialRadius(dp) }
    }

    fun updateOpacity(opacity: Float) {
        viewModelScope.launch { repository.updateOpacity(opacity) }
    }

    fun updateScreenshotDelay(ms: Int) {
        viewModelScope.launch { repository.updateScreenshotDelay(ms) }
    }

    fun setAutoCopyScreenshot(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoCopyScreenshot(enabled) }
    }

    fun setSplitScreenDefault(enabled: Boolean) {
        viewModelScope.launch { repository.setSplitScreenDefault(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticFeedback(enabled) }
    }

    fun setIncludeWindowManagerLogs(enabled: Boolean) {
        viewModelScope.launch { repository.setIncludeWindowManagerLogs(enabled) }
    }

    fun triggerRadialPreview() {
        if (uiState.value.isAccessibilityEnabled) {
            SPenTelemetryBus.requestOverlayPreview()
        } else {
            inAppPreviewFlow.value = true
        }
    }

    fun dismissInAppPreview() {
        inAppPreviewFlow.value = false
    }
}

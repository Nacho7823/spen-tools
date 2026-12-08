package com.example.service

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.example.MainActivity
import com.example.R
import com.example.data.RadialSettings
import com.example.data.SettingsRepository
import com.example.overlay.FavoriteAppsOverlay
import com.example.overlay.OverlayState
import com.example.overlay.OverlayWindowHost
import com.example.overlay.QuickControlsOverlay
import com.example.overlay.RadialMenuOverlay
import com.example.overlay.RadialSector
import com.example.overlay.SelectiveCropOverlay
import com.example.spen.ClickDetectionResult
import com.example.spen.DebugEventKind
import com.example.spen.LogcatLineParser
import com.example.spen.RawLogHighlight
import com.example.spen.SPenTelemetryBus
import com.example.spen.TripleClickDetector
import com.example.system.ScreenshotStorageHelper
import com.example.system.SystemActionsController
import com.example.ui.theme.SPenRadialTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SPenAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private lateinit var settingsRepository: SettingsRepository
    private lateinit var actionsController: SystemActionsController
    private lateinit var windowManager: WindowManager
    private lateinit var overlayHost: OverlayWindowHost

    private val settingsState = MutableStateFlow(RadialSettings())
    private val overlayState = MutableStateFlow<OverlayState>(OverlayState.Hidden)

    private val tripleClickDetector = TripleClickDetector(
        windowMsProvider = { settingsState.value.tripleClickWindowMs.toLong() },
        bounceGuardMsProvider = { settingsState.value.bounceGuardMs.toLong() },
        requiredClicksProvider = { settingsState.value.requiredClicks },
    )

    @Volatile
    private var logcatProcess: Process? = null
    private var logcatJob: Job? = null
    private var activeIncludeWmLogs: Boolean? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        settingsRepository = SettingsRepository(applicationContext)
        actionsController = SystemActionsController(applicationContext)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayHost = OverlayWindowHost(this, windowManager)

        SPenTelemetryBus.setServiceConnected(true)

        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { updated ->
                val prevWm = activeIncludeWmLogs
                settingsState.value = updated
                renderOverlay(overlayState.value)
                if (prevWm != null && prevWm != updated.includeWindowManagerLogs && logcatJob?.isActive == true) {
                    syncLogcatWatcher(forceRestart = true)
                }
            }
        }

        serviceScope.launch {
            overlayState.collectLatest { state ->
                renderOverlay(state)
            }
        }

        serviceScope.launch {
            SPenTelemetryBus.retryLogcatTrigger.collectLatest { forceRestart ->
                syncLogcatWatcher(forceRestart = forceRestart)
            }
        }

        serviceScope.launch {
            SPenTelemetryBus.previewTrigger.collectLatest {
                val (cx, cy) = resolveScreenCenter()
                overlayState.value = OverlayState.RadialMenu(cx, cy)
            }
        }

        Log.i(TAG, "onServiceConnected readLogs=${isReadLogsGranted()} foreground=${SPenTelemetryBus.isAppForeground}")
        SPenTelemetryBus.appendDebugEvent(
            kind = DebugEventKind.SYSTEM,
            title = "Servicio conectado",
            detail = "READ_LOGS=${isReadLogsGranted()} · foreground=${SPenTelemetryBus.isAppForeground}",
        )
        if (SPenTelemetryBus.isAppForeground) {
            syncLogcatWatcher()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Triggering is driven solely by the filtered AirCommand logcat stream.
    }

    override fun onInterrupt() {
        dismissOverlay()
    }

    override fun onDestroy() {
        SPenTelemetryBus.setServiceConnected(false)
        stopLogcatWatcher()
        overlayHost.hideComposeOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun isReadLogsGranted(): Boolean {
        return checkSelfPermission(Manifest.permission.READ_LOGS) == PackageManager.PERMISSION_GRANTED
    }

    private fun syncLogcatWatcher(forceRestart: Boolean = false) {
        if (!isReadLogsGranted()) {
            stopLogcatWatcher()
            return
        }
        if (logcatJob?.isActive == true && !forceRestart) {
            return
        }
        stopLogcatWatcher()
        logcatJob = serviceScope.launch(Dispatchers.IO) {
            runLogcatWatcherLoop()
        }
    }

    private fun stopLogcatWatcher() {
        logcatJob?.cancel()
        logcatJob = null
        destroyLogcatProcess()
        SPenTelemetryBus.setLogcatReaderActive(false)
    }

    private fun destroyLogcatProcess() {
        val process = logcatProcess ?: return
        logcatProcess = null
        runCatching { process.destroy() }
    }

    private suspend fun CoroutineScope.runLogcatWatcherLoop() {
        while (isActive && isReadLogsGranted()) {
            val startedAtMs = System.currentTimeMillis()
            var receivedButtonEvent = false
            var lastNonLogLine: String? = null
            try {
                val includeWmLogs = settingsState.value.includeWindowManagerLogs
                activeIncludeWmLogs = includeWmLogs
                val cmd = buildList {
                    add("logcat")
                    add("-b")
                    add("main,system")
                    add("-T")
                    add("1")
                    add("-v")
                    add("time")
                    add(SPEN_GESTURE_LOG_FILTER)
                    add(AIR_COMMAND_LOG_FILTER)
                    add(AIR_COMMAND_FALLBACK_FILTER)
                    if (includeWmLogs) {
                        add(WINDOW_MANAGER_LOG_FILTER)
                    }
                    add("*:S")
                }
                Log.i(TAG, "Starting logcat process wm=$includeWmLogs")
                SPenTelemetryBus.appendDebugEvent(
                    kind = DebugEventKind.SYSTEM,
                    title = "Iniciando logcat",
                    detail = if (includeWmLogs) "-b main,system -T 1 -v time (+308)" else "-b main,system -T 1 -v time",
                )
                val process = ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .start()

                logcatProcess = process
                SPenTelemetryBus.setLogcatReaderActive(true)
                var lastGestureStartTimeMs: Long? = null

                process.inputStream.bufferedReader().use { reader ->
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        val receivedAtMs = System.currentTimeMillis()
                        if (includeWmLogs &&
                            line.contains("WindowManager") &&
                            !line.contains("Stylus", ignoreCase = true) &&
                            !line.contains("308")
                        ) {
                            continue
                        }
                        Log.d(TAG, "line: $line")

                        val eventTimeMs = LogcatLineParser.extractTimestampMs(line, receivedAtMs) ?: receivedAtMs
                        val pipeDelayMs = (receivedAtMs - eventTimeMs).takeIf { it in 0L..60_000L }
                        val logTimeLabel = LogcatLineParser.extractTimeLabel(line)

                        when {
                            isGestureStartLine(line) -> {
                                receivedButtonEvent = true
                                lastGestureStartTimeMs = eventTimeMs
                                SPenTelemetryBus.appendRawLog(line, RawLogHighlight.MATCH)
                                withContext(Dispatchers.Main.immediate) {
                                    handleDetectionResult(
                                        result = tripleClickDetector.registerPress(eventTimeMs),
                                        pipeDelayMs = pipeDelayMs,
                                        logTimeLabel = logTimeLabel,
                                        sourceTag = "gesture#2",
                                    )
                                }
                            }

                            isGestureThrottledLine(line) -> {
                                receivedButtonEvent = true
                                lastGestureStartTimeMs = null
                                SPenTelemetryBus.appendRawLog(line, RawLogHighlight.FAST_MATCH)
                                if (settingsState.value.captureFastThrottledClicks) {
                                    val blockCode = line.substringAfter(GESTURE_BLOCKED_PREFIX, "")
                                        .trim()
                                        .ifEmpty { "#3" }
                                    withContext(Dispatchers.Main.immediate) {
                                        handleDetectionResult(
                                            result = tripleClickDetector.registerPress(eventTimeMs),
                                            pipeDelayMs = pipeDelayMs,
                                            logTimeLabel = logTimeLabel,
                                            sourceTag = "rápido$blockCode",
                                        )
                                    }
                                }
                            }

                            line.contains(BUTTON_PRESSED_TOKEN) -> {
                                receivedButtonEvent = true
                                SPenTelemetryBus.appendRawLog(line, RawLogHighlight.MATCH)
                                val prevGestureMs = lastGestureStartTimeMs
                                if (prevGestureMs != null && kotlin.math.abs(eventTimeMs - prevGestureMs) <= GESTURE_TO_AIRCMD_DEDUP_MS) {
                                    lastGestureStartTimeMs = null
                                } else {
                                    withContext(Dispatchers.Main.immediate) {
                                        handleDetectionResult(
                                            result = tripleClickDetector.registerPress(eventTimeMs),
                                            pipeDelayMs = pipeDelayMs,
                                            logTimeLabel = logTimeLabel,
                                            sourceTag = "aircmd",
                                        )
                                    }
                                }
                            }

                            line.contains("Stylus buttons event: 308") -> {
                                SPenTelemetryBus.appendRawLog(line, RawLogHighlight.MATCH)
                            }

                            !LogcatLineParser.isLogLine(line) -> {
                                val trimmed = line.trim().takeIf { it.isNotEmpty() }
                                if (trimmed != null) {
                                    lastNonLogLine = trimmed
                                    SPenTelemetryBus.appendRawLog(trimmed, RawLogHighlight.ERROR)
                                    SPenTelemetryBus.appendDebugEvent(
                                        kind = DebugEventKind.ERROR,
                                        title = "Salida logcat",
                                        detail = trimmed,
                                    )
                                }
                            }

                            else -> {
                                SPenTelemetryBus.appendRawLog(line, RawLogHighlight.NORMAL)
                            }
                        }
                    }
                }
                val exitCode = runCatching { process.waitFor() }.getOrNull()
                if (exitCode != null && exitCode != 0 && lastNonLogLine == null) {
                    lastNonLogLine = "exit=$exitCode"
                }
                val durationMs = System.currentTimeMillis() - startedAtMs
                Log.w(TAG, "logcat exited code=$exitCode diag=$lastNonLogLine duration=${durationMs}ms")
                SPenTelemetryBus.appendDebugEvent(
                    kind = DebugEventKind.ERROR,
                    title = "logcat detenido",
                    detail = "code=${exitCode ?: "?"} · ${lastNonLogLine ?: "EOF"}",
                    latencyMs = durationMs,
                )
            } catch (t: Throwable) {
                lastNonLogLine = t.message
                Log.e(TAG, "logcat exception", t)
                SPenTelemetryBus.appendDebugEvent(
                    kind = DebugEventKind.ERROR,
                    title = "Error logcat",
                    detail = t.message ?: t.javaClass.simpleName,
                )
            } finally {
                SPenTelemetryBus.setLogcatReaderActive(false, diagnostic = lastNonLogLine)
                destroyLogcatProcess()
            }

            val runDurationMs = System.currentTimeMillis() - startedAtMs
            if (!receivedButtonEvent && runDurationMs < QUICK_DENIAL_THRESHOLD_MS) {
                Log.w(TAG, "Quick exit ($runDurationMs ms); waiting for foreground retry")
                break
            }
            if (isActive && isReadLogsGranted()) {
                delay(LOGCAT_RESTART_DELAY_MS)
            }
        }
    }

    private fun isGestureStartLine(line: String): Boolean {
        return line.contains(SPEN_GESTURE_TAG) && line.contains(GESTURE_START_TOKEN)
    }

    private fun isGestureThrottledLine(line: String): Boolean {
        return line.contains(SPEN_GESTURE_TAG) && line.contains(GESTURE_BLOCKED_PREFIX)
    }

    private fun handleDetectionResult(
        result: ClickDetectionResult,
        pipeDelayMs: Long?,
        logTimeLabel: String?,
        sourceTag: String,
    ) {
        Log.i(TAG, "clickResult=$result src=$sourceTag pipeDelay=${pipeDelayMs}ms")
        val timeText = logTimeLabel ?: LogcatLineParser.formatWallClock(System.currentTimeMillis())
        val required = settingsState.value.requiredClicks
        when (result) {
            is ClickDetectionResult.Ignored -> {
                SPenTelemetryBus.appendDebugEvent(
                    kind = DebugEventKind.BOUNCE,
                    title = "Rebote ignorado ($sourceTag)",
                    detail = "Guard < ${settingsState.value.bounceGuardMs} ms",
                    latencyMs = pipeDelayMs,
                    timeLabel = timeText,
                )
            }

            is ClickDetectionResult.Progress -> {
                SPenTelemetryBus.recordClickProgress(
                    clickCount = result.clickCount,
                    intervalMs = result.intervalMs,
                    pipeDelayMs = pipeDelayMs,
                    expiredGapMs = result.expiredGapMs,
                )
                val isReset = result.expiredGapMs != null
                val title = if (isReset) {
                    "Clic 1/$required (reiniciado · $sourceTag)"
                } else {
                    "Clic ${result.clickCount}/$required ($sourceTag)"
                }
                val detail = buildString {
                    if (result.expiredGapMs != null) {
                        append("pausa ${result.expiredGapMs} ms > ${settingsState.value.tripleClickWindowMs} ms")
                    } else if (result.intervalMs != null) {
                        append("Δ ${result.intervalMs} ms / ${settingsState.value.tripleClickWindowMs} ms")
                    } else {
                        append("inicio de secuencia")
                    }
                    if (pipeDelayMs != null) {
                        append(" · log +$pipeDelayMs ms")
                    }
                }
                SPenTelemetryBus.appendDebugEvent(
                    kind = if (isReset) DebugEventKind.RESET else DebugEventKind.CLICK,
                    title = title,
                    detail = detail,
                    latencyMs = pipeDelayMs,
                    timeLabel = timeText,
                )
            }

            is ClickDetectionResult.Triggered -> {
                SPenTelemetryBus.recordTrigger(pipeDelayMs = pipeDelayMs, requiredClicks = required)
                val renderStartMs = System.currentTimeMillis()
                if (settingsState.value.hapticFeedbackEnabled) {
                    actionsController.triggerLightHaptic()
                }
                val opened = overlayState.value is OverlayState.Hidden
                if (opened) {
                    val (cx, cy) = resolveScreenCenter()
                    overlayState.value = OverlayState.RadialMenu(cx, cy)
                } else {
                    dismissOverlay()
                }
                val dispatchMs = (System.currentTimeMillis() - renderStartMs).coerceAtLeast(0L)
                val clickLabel = if (required == 2) "Doble clic" else "Triple clic"
                SPenTelemetryBus.appendDebugEvent(
                    kind = DebugEventKind.TRIGGER,
                    title = if (opened) "$clickLabel → Menú ($sourceTag)" else "$clickLabel → Cerrar ($sourceTag)",
                    detail = "total ${result.totalSpanMs} ms · dispatch ${dispatchMs} ms" +
                        (pipeDelayMs?.let { " · log +$it ms" } ?: ""),
                    latencyMs = pipeDelayMs,
                    timeLabel = timeText,
                )
            }
        }
    }

    private fun resolveScreenCenter(): Pair<Float, Float> {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return (metrics.widthPixels / 2f) to (metrics.heightPixels / 2f)
    }

    private fun renderOverlay(state: OverlayState) {
        if (state is OverlayState.Hidden) {
            overlayHost.hideComposeOverlay()
            return
        }

        val currentSettings = settingsState.value
        overlayHost.showComposeOverlay {
            SPenRadialTheme(darkTheme = true) {
                when (state) {
                    is OverlayState.Hidden -> Unit

                    is OverlayState.RadialMenu -> {
                        RadialMenuOverlay(
                            anchorX = state.anchorX,
                            anchorY = state.anchorY,
                            radiusDp = currentSettings.radialRadiusDp,
                            opacity = currentSettings.overlayOpacity,
                            onSelectSector = { sector -> handleSectorSelected(sector, state) },
                            onDismiss = { dismissOverlay() },
                        )
                    }

                    is OverlayState.SelectiveCrop -> {
                        SelectiveCropOverlay(
                            screenshotBitmap = state.screenshotBitmap,
                            onConfirmCrop = { rect -> handleSelectiveCropConfirm(state.screenshotBitmap, rect) },
                            onCancel = { dismissOverlay() },
                        )
                    }

                    is OverlayState.QuickControls -> {
                        QuickControlsOverlay(
                            state = state,
                            opacity = currentSettings.overlayOpacity,
                            onBrightnessChange = { value ->
                                actionsController.setBrightness(value)
                                overlayState.value = state.copy(brightness = value)
                            },
                            onRequestBrightnessPermission = {
                                dismissOverlay()
                                actionsController.openWriteSettingsPermission()
                            },
                            onVolumeChange = { vol ->
                                actionsController.setMediaVolume(vol)
                                overlayState.value = state.copy(
                                    mediaVolume = vol,
                                    isMuted = vol == 0,
                                )
                            },
                            onToggleMute = {
                                val muted = actionsController.toggleMediaMute()
                                overlayState.value = state.copy(
                                    isMuted = muted,
                                    mediaVolume = actionsController.getMediaVolume(),
                                )
                            },
                            onLockScreen = {
                                dismissOverlay()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                                }
                            },
                            onBackToRadial = {
                                overlayState.value = OverlayState.RadialMenu(state.anchorX, state.anchorY)
                            },
                            onDismiss = { dismissOverlay() },
                        )
                    }

                    is OverlayState.FavoriteAppsPicker -> {
                        FavoriteAppsOverlay(
                            state = state,
                            opacity = currentSettings.overlayOpacity,
                            onLaunchApp = { pkg, split ->
                                dismissOverlay()
                                actionsController.launchApp(pkg, split, this@SPenAccessibilityService)
                            },
                            onOpenSettingsApp = {
                                dismissOverlay()
                                val intent = Intent(this@SPenAccessibilityService, MainActivity::class.java).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                startActivity(intent)
                            },
                            onBackToRadial = {
                                overlayState.value = OverlayState.RadialMenu(state.anchorX, state.anchorY)
                            },
                            onDismiss = { dismissOverlay() },
                        )
                    }
                }
            }
        }
    }

    private fun handleSectorSelected(sector: RadialSector, menuState: OverlayState.RadialMenu) {
        when (sector) {
            RadialSector.CLOSE -> dismissOverlay()

            RadialSector.SCREENSHOT -> {
                dismissOverlay()
                val delayMs = settingsState.value.screenshotDelayMs.toLong()
                mainHandler.postDelayed({ captureDisplay(selective = false) }, delayMs)
            }

            RadialSector.SELECTIVE -> {
                dismissOverlay()
                val delayMs = settingsState.value.screenshotDelayMs.toLong()
                mainHandler.postDelayed({ captureDisplay(selective = true) }, delayMs)
            }

            RadialSector.CONTROLS -> {
                overlayState.value = OverlayState.QuickControls(
                    anchorX = menuState.anchorX,
                    anchorY = menuState.anchorY,
                    brightness = actionsController.getCurrentBrightness(),
                    canWriteBrightness = actionsController.canWriteBrightness(),
                    mediaVolume = actionsController.getMediaVolume(),
                    maxMediaVolume = actionsController.getMaxMediaVolume(),
                    isMuted = actionsController.isMediaMuted(),
                )
            }

            RadialSector.APPS -> {
                val favoriteApps = actionsController.getFavoriteLaunchableApps(
                    settingsState.value.favoriteAppPackages,
                )
                overlayState.value = OverlayState.FavoriteAppsPicker(
                    anchorX = menuState.anchorX,
                    anchorY = menuState.anchorY,
                    apps = favoriteApps,
                    launchInSplitScreen = settingsState.value.launchInSplitScreenByDefault,
                )
            }
        }
    }

    private fun captureDisplay(selective: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Toast.makeText(this, R.string.toast_requires_android_11, Toast.LENGTH_SHORT).show()
            return
        }

        takeScreenshot(
            Display.DEFAULT_DISPLAY,
            mainExecutor,
            object : TakeScreenshotCallback {
                override fun onSuccess(screenshot: ScreenshotResult) {
                    val softwareBitmap = try {
                        val hardwareBuffer = screenshot.hardwareBuffer
                        try {
                            val wrapped = Bitmap.wrapHardwareBuffer(hardwareBuffer, screenshot.colorSpace)
                            wrapped?.copy(Bitmap.Config.ARGB_8888, false)
                        } finally {
                            hardwareBuffer.close()
                        }
                    } catch (_: Throwable) {
                        null
                    }

                    if (softwareBitmap == null) {
                        Toast.makeText(
                            this@SPenAccessibilityService,
                            R.string.toast_screenshot_error,
                            Toast.LENGTH_SHORT,
                        ).show()
                        return
                    }

                    if (selective) {
                        overlayState.value = OverlayState.SelectiveCrop(softwareBitmap)
                    } else {
                        saveAndNotify(softwareBitmap)
                    }
                }

                override fun onFailure(errorCode: Int) {
                    Toast.makeText(
                        this@SPenAccessibilityService,
                        "${getString(R.string.toast_screenshot_error)} (código $errorCode)",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            },
        )
    }

    private fun handleSelectiveCropConfirm(sourceBitmap: Bitmap, cropRect: Rect) {
        overlayState.value = OverlayState.Hidden

        serviceScope.launch {
            val cropped = withContext(Dispatchers.Default) {
                runCatching {
                    val safeLeft = cropRect.left.coerceIn(0, sourceBitmap.width - 2)
                    val safeTop = cropRect.top.coerceIn(0, sourceBitmap.height - 2)
                    val safeW = cropRect.width().coerceIn(2, sourceBitmap.width - safeLeft)
                    val safeH = cropRect.height().coerceIn(2, sourceBitmap.height - safeTop)
                    Bitmap.createBitmap(sourceBitmap, safeLeft, safeTop, safeW, safeH)
                }.getOrNull()
            }

            if (cropped != null) {
                saveAndNotify(cropped)
            } else {
                Toast.makeText(
                    this@SPenAccessibilityService,
                    R.string.toast_screenshot_error,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    private fun saveAndNotify(bitmap: Bitmap) {
        val copyClipboard = settingsState.value.autoCopyScreenshot
        serviceScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    ScreenshotStorageHelper.saveAndCopyBitmap(
                        context = applicationContext,
                        bitmap = bitmap,
                        copyToClipboard = copyClipboard,
                    )
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                }
            }

            val messageRes = if (result.galleryUri != null || result.clipboardCopied) {
                if (copyClipboard) R.string.toast_screenshot_saved else R.string.toast_screenshot_saved_gallery_only
            } else {
                R.string.toast_screenshot_error
            }
            Toast.makeText(this@SPenAccessibilityService, messageRes, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dismissOverlay() {
        overlayState.value = OverlayState.Hidden
    }

    companion object {
        private const val TAG = "SPenRadialLog"
        private const val SPEN_GESTURE_TAG = "SpenGestureManagerService"
        private const val SPEN_GESTURE_LOG_FILTER = "SpenGestureManagerService:V"
        private const val WINDOW_MANAGER_LOG_FILTER = "WindowManager:I"
        private const val GESTURE_START_TOKEN = "Start AirCommandUiService. #2"
        private const val GESTURE_BLOCKED_PREFIX = "Can not start AirCommandUiService."
        private const val AIR_COMMAND_LOG_FILTER = "[AirCmd_LC]_AirCommandMainController:V"
        private const val AIR_COMMAND_FALLBACK_FILTER = "AirCommandMainController:V"
        private const val BUTTON_PRESSED_TOKEN = ".button_pressed."
        private const val GESTURE_TO_AIRCMD_DEDUP_MS = 120L
        private const val QUICK_DENIAL_THRESHOLD_MS = 2_000L
        private const val LOGCAT_RESTART_DELAY_MS = 1_000L
    }
}

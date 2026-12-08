package com.example.spen

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicLong

enum class DebugEventKind {
    CLICK,
    TRIGGER,
    RESET,
    BOUNCE,
    SYSTEM,
    ERROR,
}

data class DebugEventEntry(
    val id: Long,
    val timeLabel: String,
    val kind: DebugEventKind,
    val title: String,
    val detail: String,
    val latencyMs: Long? = null,
)

enum class RawLogHighlight {
    NORMAL,
    MATCH,
    FAST_MATCH,
    ERROR,
}

data class RawLogEntry(
    val id: Long,
    val line: String,
    val highlight: RawLogHighlight = RawLogHighlight.NORMAL,
)

data class SPenLiveTelemetry(
    val currentClickCount: Int = 0,
    val lastIntervalMs: Long? = null,
    val lastPipeDelayMs: Long? = null,
    val lastExpiredGapMs: Long? = null,
    val triggerTotalCount: Int = 0,
)

object SPenTelemetryBus {
    private const val MAX_DEBUG_EVENTS = 100
    private const val MAX_RAW_LOGS = 200
    private val nextEventId = AtomicLong(1L)
    private val nextRawLogId = AtomicLong(1L)

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _isLogcatReaderActive = MutableStateFlow(false)
    val isLogcatReaderActive: StateFlow<Boolean> = _isLogcatReaderActive.asStateFlow()

    private val _logcatDiagnostic = MutableStateFlow<String?>(null)
    val logcatDiagnostic: StateFlow<String?> = _logcatDiagnostic.asStateFlow()

    @Volatile
    var isAppForeground: Boolean = false
        private set

    private val _telemetry = MutableStateFlow(SPenLiveTelemetry())
    val telemetry: StateFlow<SPenLiveTelemetry> = _telemetry.asStateFlow()

    private val _debugEvents = MutableStateFlow<List<DebugEventEntry>>(emptyList())
    val debugEvents: StateFlow<List<DebugEventEntry>> = _debugEvents.asStateFlow()

    private val _rawLogs = MutableStateFlow<List<RawLogEntry>>(emptyList())
    val rawLogs: StateFlow<List<RawLogEntry>> = _rawLogs.asStateFlow()

    private val _previewTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val previewTrigger: SharedFlow<Unit> = _previewTrigger.asSharedFlow()

    private val _retryLogcatTrigger = MutableSharedFlow<Boolean>(extraBufferCapacity = 4)
    val retryLogcatTrigger: SharedFlow<Boolean> = _retryLogcatTrigger.asSharedFlow()

    fun setAppForeground(foreground: Boolean) {
        isAppForeground = foreground
    }

    fun setServiceConnected(connected: Boolean) {
        _isServiceConnected.value = connected
        if (!connected) {
            _isLogcatReaderActive.value = false
        }
    }

    fun setLogcatReaderActive(active: Boolean, diagnostic: String? = null) {
        _isLogcatReaderActive.value = active
        _logcatDiagnostic.value = if (active) null else diagnostic
    }

    fun requestStartLogcatIfIdle() {
        _retryLogcatTrigger.tryEmit(false)
    }

    fun requestRetryLogcat() {
        _retryLogcatTrigger.tryEmit(true)
    }

    fun recordClickProgress(
        clickCount: Int,
        intervalMs: Long?,
        pipeDelayMs: Long? = null,
        expiredGapMs: Long? = null,
    ) {
        _telemetry.update {
            it.copy(
                currentClickCount = clickCount,
                lastIntervalMs = intervalMs ?: it.lastIntervalMs,
                lastPipeDelayMs = pipeDelayMs ?: it.lastPipeDelayMs,
                lastExpiredGapMs = expiredGapMs ?: it.lastExpiredGapMs,
            )
        }
    }

    fun recordTrigger(pipeDelayMs: Long? = null, requiredClicks: Int = 3) {
        _telemetry.update {
            it.copy(
                currentClickCount = requiredClicks,
                lastPipeDelayMs = pipeDelayMs ?: it.lastPipeDelayMs,
                triggerTotalCount = it.triggerTotalCount + 1,
            )
        }
    }

    fun appendDebugEvent(
        kind: DebugEventKind,
        title: String,
        detail: String,
        latencyMs: Long? = null,
        timeLabel: String = LogcatLineParser.formatWallClock(System.currentTimeMillis()),
    ) {
        val entry = DebugEventEntry(
            id = nextEventId.getAndIncrement(),
            timeLabel = timeLabel,
            kind = kind,
            title = title,
            detail = detail,
            latencyMs = latencyMs,
        )
        _debugEvents.update { current ->
            (current + entry).takeLast(MAX_DEBUG_EVENTS)
        }
    }

    fun appendRawLog(
        line: String,
        highlight: RawLogHighlight = RawLogHighlight.NORMAL,
    ) {
        val entry = RawLogEntry(
            id = nextRawLogId.getAndIncrement(),
            line = line,
            highlight = highlight,
        )
        _rawLogs.update { current ->
            (current + entry).takeLast(MAX_RAW_LOGS)
        }
    }

    fun clearDebugEvents() {
        _debugEvents.value = emptyList()
    }

    fun clearRawLogs() {
        _rawLogs.value = emptyList()
    }

    fun resetClickCounter() {
        _telemetry.update { it.copy(currentClickCount = 0) }
    }

    fun requestOverlayPreview() {
        _previewTrigger.tryEmit(Unit)
    }
}

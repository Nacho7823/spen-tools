package com.example.spen

sealed interface ClickDetectionResult {
    data object Ignored : ClickDetectionResult
    data class Progress(
        val clickCount: Int,
        val intervalMs: Long?,
        val expiredGapMs: Long? = null,
    ) : ClickDetectionResult

    data class Triggered(
        val totalSpanMs: Long,
    ) : ClickDetectionResult
}

class TripleClickDetector(
    private val windowMsProvider: () -> Long,
    private val bounceGuardMs: Long = DEFAULT_BOUNCE_GUARD_MS,
    private val bounceGuardMsProvider: () -> Long = { bounceGuardMs },
    private val requiredClicksProvider: () -> Int = { REQUIRED_CLICKS },
    private val timeProvider: () -> Long = { System.currentTimeMillis() },
) {
    private val pressTimestamps = ArrayDeque<Long>(4)
    private var lastAcceptedPressMs: Long? = null

    @Synchronized
    fun registerPress(eventTimeMs: Long = timeProvider()): ClickDetectionResult {
        val now = eventTimeMs
        val lastAccepted = lastAcceptedPressMs
        val activeBounceGuard = bounceGuardMsProvider().coerceIn(10L, 250L)
        if (lastAccepted != null && (now - lastAccepted) < activeBounceGuard) {
            return ClickDetectionResult.Ignored
        }

        val windowMs = windowMsProvider().coerceIn(250L, 1200L)
        val requiredClicks = requiredClicksProvider().coerceIn(2, 4)
        val expiredGapMs = pruneIfConsecutiveExpired(now, windowMs)

        val previous = pressTimestamps.lastOrNull()
        val interval = previous?.let { (now - it).coerceAtLeast(0L) }
        lastAcceptedPressMs = now
        pressTimestamps.addLast(now)

        return if (pressTimestamps.size >= requiredClicks) {
            val first = pressTimestamps.first()
            val totalSpan = (now - first).coerceAtLeast(0L)
            pressTimestamps.clear()
            ClickDetectionResult.Triggered(totalSpanMs = totalSpan)
        } else {
            ClickDetectionResult.Progress(
                clickCount = pressTimestamps.size,
                intervalMs = interval,
                expiredGapMs = expiredGapMs,
            )
        }
    }

    @Synchronized
    fun reset() {
        pressTimestamps.clear()
        lastAcceptedPressMs = null
    }

    @Synchronized
    fun currentCount(): Int {
        pruneIfConsecutiveExpired(timeProvider())
        return pressTimestamps.size
    }

    private fun pruneIfConsecutiveExpired(
        now: Long,
        windowMs: Long = windowMsProvider().coerceIn(250L, 1200L),
    ): Long? {
        val last = pressTimestamps.lastOrNull() ?: return null
        val gap = now - last
        if (gap > windowMs) {
            pressTimestamps.clear()
            return gap
        }
        return null
    }

    companion object {
        const val REQUIRED_CLICKS = 3
        const val DEFAULT_BOUNCE_GUARD_MS = 50L
    }
}

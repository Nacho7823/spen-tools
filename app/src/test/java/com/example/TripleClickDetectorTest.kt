package com.example

import com.example.spen.ClickDetectionResult
import com.example.spen.TripleClickDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripleClickDetectorTest {

    @Test
    fun `three logcat presses within consecutive window triggers radial menu`() {
        var now = 1_000L
        val detector = TripleClickDetector(
            windowMsProvider = { 500L },
            bounceGuardMs = 50L,
            timeProvider = { now },
        )

        val r1 = detector.registerPress()
        assertTrue(r1 is ClickDetectionResult.Progress)
        assertEquals(1, (r1 as ClickDetectionResult.Progress).clickCount)

        now += 200L
        val r2 = detector.registerPress()
        assertTrue(r2 is ClickDetectionResult.Progress)
        assertEquals(2, (r2 as ClickDetectionResult.Progress).clickCount)

        now += 220L
        val r3 = detector.registerPress()
        assertTrue(r3 is ClickDetectionResult.Triggered)
        assertEquals(420L, (r3 as ClickDetectionResult.Triggered).totalSpanMs)
        assertEquals(0, detector.currentCount())
    }

    @Test
    fun `gap exceeding consecutive window resets sequence cleanly`() {
        var now = 1_000L
        val detector = TripleClickDetector(
            windowMsProvider = { 450L },
            bounceGuardMs = 50L,
            timeProvider = { now },
        )

        detector.registerPress()
        now += 200L
        detector.registerPress()
        now += 500L
        val r3 = detector.registerPress()

        assertTrue(r3 is ClickDetectionResult.Progress)
        assertEquals(1, (r3 as ClickDetectionResult.Progress).clickCount)
    }

    @Test
    fun `bounce within guard window is ignored including right after trigger`() {
        var now = 1_000L
        val detector = TripleClickDetector(
            windowMsProvider = { 500L },
            bounceGuardMs = 50L,
            timeProvider = { now },
        )

        assertTrue(detector.registerPress() is ClickDetectionResult.Progress)
        now += 20L
        assertEquals(ClickDetectionResult.Ignored, detector.registerPress())

        now += 200L
        assertTrue(detector.registerPress() is ClickDetectionResult.Progress)
        now += 200L
        assertTrue(detector.registerPress() is ClickDetectionResult.Triggered)

        now += 25L
        assertEquals(ClickDetectionResult.Ignored, detector.registerPress())
        assertEquals(0, detector.currentCount())
    }

    @Test
    fun `fast clicks using log event timestamps trigger even if read in same wall-clock millisecond`() {
        val detector = TripleClickDetector(
            windowMsProvider = { 750L },
            bounceGuardMs = 50L,
            timeProvider = { 9_999L },
        )

        assertTrue(detector.registerPress(1_000L) is ClickDetectionResult.Progress)
        assertTrue(detector.registerPress(1_160L) is ClickDetectionResult.Progress)
        val r3 = detector.registerPress(1_320L)
        assertTrue(r3 is ClickDetectionResult.Triggered)
        assertEquals(320L, (r3 as ClickDetectionResult.Triggered).totalSpanMs)
    }

    @Test
    fun `double click mode triggers on second press and respects dynamic bounce guard`() {
        val detector = TripleClickDetector(
            windowMsProvider = { 600L },
            bounceGuardMsProvider = { 90L },
            requiredClicksProvider = { 2 },
        )

        assertTrue(detector.registerPress(1_000L) is ClickDetectionResult.Progress)
        assertEquals(ClickDetectionResult.Ignored, detector.registerPress(1_070L))
        val triggered = detector.registerPress(1_210L)
        assertTrue(triggered is ClickDetectionResult.Triggered)
        assertEquals(210L, (triggered as ClickDetectionResult.Triggered).totalSpanMs)
    }
}

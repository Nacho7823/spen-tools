package com.example

import com.example.spen.LogcatLineParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class LogcatLineParserTest {

    @Test
    fun `extracts time label and computes pipe delay from -v time line`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 8)
            set(Calendar.HOUR_OF_DAY, 15)
            set(Calendar.MINUTE, 27)
            set(Calendar.SECOND, 30)
            set(Calendar.MILLISECOND, 568)
        }
        val receivedAtMs = cal.timeInMillis + 42L
        val line = "12-08 15:27:30.568 I/[AirCmd_LC]_AirCommandMainController(28141): startCommand ID(18).button_pressed.PenInsert(true)"

        assertTrue(LogcatLineParser.isLogLine(line))
        assertEquals("15:27:30.568", LogcatLineParser.extractTimeLabel(line))
        assertEquals(42L, LogcatLineParser.computePipeDelayMs(line, receivedAtMs))
    }

    @Test
    fun `flags error output as non-log diagnostic`() {
        assertFalse(LogcatLineParser.isLogLine("read: unexpected EOF!"))
        assertTrue(LogcatLineParser.isLogLine("--------- beginning of main"))
    }
}

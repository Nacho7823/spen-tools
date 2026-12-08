package com.example.spen

import java.util.Calendar
import java.util.Locale

object LogcatLineParser {
    private val TIME_FORMAT_REGEX = Regex(
        """^(\d{2})-(\d{2})\s+(\d{2}):(\d{2}):(\d{2})\.(\d{3})\s+[VDIWEFA]/""",
    )
    private val BRIEF_LOG_PREFIX_REGEX = Regex("""^[VDIWEFA]/""")

    fun isLogLine(line: String): Boolean {
        return line.startsWith("---------") ||
            TIME_FORMAT_REGEX.containsMatchIn(line) ||
            BRIEF_LOG_PREFIX_REGEX.containsMatchIn(line)
    }

    fun extractTimeLabel(line: String): String? {
        val match = TIME_FORMAT_REGEX.find(line) ?: return null
        val (_, _, hour, min, sec, ms) = match.destructured
        return "$hour:$min:$sec.$ms"
    }

    fun extractTimestampMs(
        line: String,
        referenceNowMs: Long = System.currentTimeMillis(),
    ): Long? {
        val match = TIME_FORMAT_REGEX.find(line) ?: return null
        val month = match.groupValues[1].toIntOrNull() ?: return null
        val day = match.groupValues[2].toIntOrNull() ?: return null
        val hour = match.groupValues[3].toIntOrNull() ?: return null
        val minute = match.groupValues[4].toIntOrNull() ?: return null
        val second = match.groupValues[5].toIntOrNull() ?: return null
        val millis = match.groupValues[6].toIntOrNull() ?: return null

        val cal = Calendar.getInstance().apply {
            timeInMillis = referenceNowMs
            val nowMonth = get(Calendar.MONTH) + 1
            if (month == 12 && nowMonth == 1) {
                add(Calendar.YEAR, -1)
            } else if (month == 1 && nowMonth == 12) {
                add(Calendar.YEAR, 1)
            }
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, millis)
        }
        return cal.timeInMillis
    }

    fun computePipeDelayMs(
        line: String,
        receivedAtMs: Long = System.currentTimeMillis(),
    ): Long? {
        val logTimeMs = extractTimestampMs(line, receivedAtMs) ?: return null
        val delta = receivedAtMs - logTimeMs
        return if (delta in 0L..60_000L) delta else null
    }

    fun formatWallClock(timeMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
        return String.format(
            Locale.US,
            "%02d:%02d:%02d.%03d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            cal.get(Calendar.SECOND),
            cal.get(Calendar.MILLISECOND),
        )
    }
}

package com.youssef.dailytasks.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Dates {

    private val zone: ZoneId get() = ZoneId.systemDefault()

    private fun formatter(pattern: String) = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

    private fun local(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone)

    /** "Sat 6 Dec 2026, 04:12" */
    fun full(ms: Long): String = local(ms).format(formatter("EEE d MMM yyyy, HH:mm"))

    /** "6 Dec 2026" */
    fun date(ms: Long): String = local(ms).format(formatter("d MMM yyyy"))

    /** "04:12" */
    fun time(ms: Long): String = local(ms).format(formatter("HH:mm"))

    /** "Today 09:00", "Tomorrow 09:00", otherwise "Mon 8 Dec, 09:00". */
    fun friendly(ms: Long): String {
        val target = local(ms).toLocalDate()
        val today = LocalDate.now(zone)
        val prefix = when (target) {
            today -> "Today"
            today.plusDays(1) -> "Tomorrow"
            today.minusDays(1) -> "Yesterday"
            else -> local(ms).format(formatter("EEE d MMM"))
        }
        return "$prefix ${time(ms)}"
    }

    /** "in 2 h 10 min" / "in 4 days" / "3 h ago" */
    fun relative(ms: Long, now: Long = System.currentTimeMillis()): String {
        val diff = ms - now
        val future = diff >= 0
        val abs = kotlin.math.abs(diff)
        val minutes = abs / 60_000
        val text = when {
            minutes < 1 -> "less than a minute"
            minutes < 60 -> "$minutes min"
            minutes < 60 * 24 -> {
                val hours = minutes / 60
                val rest = minutes % 60
                if (rest == 0L) "$hours h" else "$hours h $rest min"
            }
            else -> {
                val days = minutes / (60 * 24)
                if (days == 1L) "1 day" else "$days days"
            }
        }
        return if (future) "in $text" else "$text ago"
    }
}

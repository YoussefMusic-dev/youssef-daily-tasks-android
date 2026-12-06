package com.youssef.dailytasks.data

/**
 * Pure arithmetic for the reminder sequence, kept free of Android so it can be
 * unit tested directly. The count the user picks is the total number of alarms,
 * the first one included, and every gap is exactly two hours.
 */
object AlarmTimes {
    const val INTERVAL_HOURS: Long = 2
    const val INTERVAL_MILLIS: Long = INTERVAL_HOURS * 60L * 60L * 1000L
    val ALLOWED_COUNTS: List<Int> = listOf(2, 3, 5, 8)
    const val DEFAULT_COUNT: Int = 2

    fun normalizeCount(count: Int): Int = if (count in ALLOWED_COUNTS) count else DEFAULT_COUNT

    /** All alarm times for one task, starting at [firstAtMillis]. */
    fun sequence(firstAtMillis: Long, count: Int): List<Long> {
        val safeCount = normalizeCount(count)
        return List(safeCount) { index -> firstAtMillis + index * INTERVAL_MILLIS }
    }
}

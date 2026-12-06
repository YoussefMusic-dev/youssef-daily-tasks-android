package com.youssef.dailytasks

import com.youssef.dailytasks.data.AlarmTimes
import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmTimesTest {

    private val start = 1_700_000_000_000L
    private val twoHours = 2L * 60L * 60L * 1000L

    @Test
    fun `two alarms are two hours apart and include the first`() {
        val times = AlarmTimes.sequence(start, 2)
        assertEquals(2, times.size)
        assertEquals(start, times[0])
        assertEquals(start + twoHours, times[1])
    }

    @Test
    fun `three alarms are three hours apart in total`() {
        val times = AlarmTimes.sequence(start, 3)
        assertEquals(listOf(start, start + twoHours, start + 2 * twoHours), times)
    }

    @Test
    fun `five alarms end eight hours after the first`() {
        val times = AlarmTimes.sequence(start, 5)
        assertEquals(5, times.size)
        assertEquals(start + 4 * twoHours, times.last())
    }

    @Test
    fun `eight alarms end fourteen hours after the first`() {
        val times = AlarmTimes.sequence(start, 8)
        assertEquals(8, times.size)
        assertEquals(start + 7 * twoHours, times.last())
    }

    @Test
    fun `every gap is exactly two hours for all allowed counts`() {
        AlarmTimes.ALLOWED_COUNTS.forEach { count ->
            val times = AlarmTimes.sequence(start, count)
            times.zipWithNext().forEach { (a, b) ->
                assertEquals("count=$count", twoHours, b - a)
            }
        }
    }

    @Test
    fun `unsupported counts fall back to two`() {
        assertEquals(2, AlarmTimes.normalizeCount(1))
        assertEquals(2, AlarmTimes.normalizeCount(4))
        assertEquals(2, AlarmTimes.normalizeCount(0))
        assertEquals(8, AlarmTimes.normalizeCount(8))
    }
}

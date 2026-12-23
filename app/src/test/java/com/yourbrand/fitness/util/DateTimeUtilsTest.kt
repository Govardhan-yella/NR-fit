package com.yourbrand.fitness.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Date

class DateTimeUtilsTest {

    @Test
    fun startOfDayIsMidnight() {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.MARCH, 15, 14, 37, 22)
        cal.set(Calendar.MILLISECOND, 456)
        val start = DateTimeUtils.getStartOfDay(cal.timeInMillis)
        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(0, startCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, startCal.get(Calendar.MINUTE))
        assertEquals(0, startCal.get(Calendar.SECOND))
        assertEquals(0, startCal.get(Calendar.MILLISECOND))
        assertEquals(cal.get(Calendar.YEAR), startCal.get(Calendar.YEAR))
        assertEquals(cal.get(Calendar.DAY_OF_MONTH), startCal.get(Calendar.DAY_OF_MONTH))
    }

    @Test
    fun todayBoundsContainNow() {
        val now = System.currentTimeMillis()
        assertTrue(DateTimeUtils.getTodayStartTimestamp() <= now)
        assertTrue(DateTimeUtils.getTodayEndTimestamp() >= now)
        assertEquals(
            DateTimeUtils.getTodayEndTimestamp() - DateTimeUtils.getTodayStartTimestamp(),
            86_399_999L
        )
    }

    @Test
    fun getStartOfDayTimestampMatchesLongVariant() {
        val date = Date(DateTimeUtils.getTodayStartTimestamp() + 3_600_000L)
        assertEquals(DateTimeUtils.getStartOfDay(date.time), DateTimeUtils.getStartOfDayTimestamp(date))
    }
}

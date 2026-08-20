package com.example.nexdue

import com.example.nexdue.domain.Priority
import com.example.nexdue.domain.PriorityCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PriorityCalculatorTest {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val now: Long = LocalDateTime.of(2026, 8, 20, 12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun dateOnly(daysFromNow: Long): Long =
        LocalDate.ofInstant(Instant.ofEpochMilli(now), zone).plusDays(daysFromNow)
            .atTime(23, 59, 59).atZone(zone).toInstant().toEpochMilli()

    private fun dateTime(daysFromNow: Long, hour: Int = 12): Long =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone).plusDays(daysFromNow)
            .withHour(hour).withMinute(0).withSecond(0).withNano(0)
            .atZone(zone).toInstant().toEpochMilli()

    @Test
    fun overdue_dateOnly() {
        assertEquals(Priority.OVERDUE, PriorityCalculator.priority(dateOnly(-1), false, now))
    }

    @Test
    fun due_today_is_very_high() {
        assertEquals(Priority.VERY_HIGH, PriorityCalculator.priority(dateOnly(0), false, now))
        assertEquals(Priority.VERY_HIGH, PriorityCalculator.priority(dateOnly(1), false, now))
        assertEquals(Priority.VERY_HIGH, PriorityCalculator.priority(dateOnly(2), false, now))
    }

    @Test
    fun due_within_week_is_high() {
        assertEquals(Priority.HIGH, PriorityCalculator.priority(dateOnly(3), false, now))
        assertEquals(Priority.HIGH, PriorityCalculator.priority(dateOnly(7), false, now))
    }

    @Test
    fun due_within_two_weeks_is_medium() {
        assertEquals(Priority.MEDIUM, PriorityCalculator.priority(dateOnly(8), false, now))
        assertEquals(Priority.MEDIUM, PriorityCalculator.priority(dateOnly(14), false, now))
    }

    @Test
    fun due_after_two_weeks_is_low() {
        assertEquals(Priority.LOW, PriorityCalculator.priority(dateOnly(15), false, now))
        assertEquals(Priority.LOW, PriorityCalculator.priority(dateOnly(30), false, now))
    }

    @Test
    fun time_based_task_not_overdue_until_instant_passes() {
        // Due today at 17:00, it is 12:00 now -> not overdue, very high.
        assertEquals(Priority.VERY_HIGH, PriorityCalculator.priority(dateTime(0, 17), true, now))
        // Due yesterday at 10:00 -> overdue.
        assertEquals(Priority.OVERDUE, PriorityCalculator.priority(dateTime(-1, 10), true, now))
        // Due today at 09:00 (already passed) -> overdue.
        assertEquals(Priority.OVERDUE, PriorityCalculator.priority(dateTime(0, 9), true, now))
    }

    @Test
    fun meter_fill_is_full_when_overdue_and_shrinks_with_distance() {
        assertEquals(1f, PriorityCalculator.meterFill(dateOnly(-1), false, now), 0.001f)
        assertTrue(PriorityCalculator.meterFill(dateOnly(0), false, now) > 0.9f)
        assertTrue(PriorityCalculator.meterFill(dateOnly(7), false, now) < 0.6f)
        assertTrue(PriorityCalculator.meterFill(dateOnly(7), false, now) > 0.4f)
        assertTrue(PriorityCalculator.meterFill(dateOnly(30), false, now) <= 0.08f)
    }

    @Test
    fun date_only_task_overdue_on_the_day_after() {
        // A task due "20 Aug" should be overdue when now is 21 Aug.
        val later = LocalDateTime.of(2026, 8, 21, 10, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals(Priority.OVERDUE, PriorityCalculator.priority(dateOnly(0), false, later))
    }

    @Test
    fun due_label_always_includes_time() {
        val withTime = LocalDateTime.of(2026, 8, 27, 9, 0).atZone(zone).toInstant().toEpochMilli()
        assertEquals("27 Aug 2026, 9:00 AM", PriorityCalculator.dueLabel(withTime, zone))
        // Date-only tasks are stored at end of day, so they render as 11:59 PM.
        val endOfDay = LocalDateTime.of(2026, 8, 27, 23, 59, 59).atZone(zone).toInstant().toEpochMilli()
        assertEquals("27 Aug 2026, 11:59 PM", PriorityCalculator.dueLabel(endOfDay, zone))
    }
}

package com.example.nexdue.domain

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class Priority(val order: Int, val label: String) {
    OVERDUE(0, "Overdue"),
    VERY_HIGH(1, "Very high"),
    HIGH(2, "High"),
    MEDIUM(3, "Medium"),
    LOW(4, "Low")
}

/**
 * Pure, stateless due-date priority logic.
 *
 * Priority is derived from [now] on every recomputation (never stored), so it
 * can never go stale. The meter fill is continuous: overdue tasks fill the bar
 * fully; future tasks fill proportionally to how close the due date is within a
 * two-week window.
 */
object PriorityCalculator {

    const val VERY_HIGH_DAYS = 2.0
    const val HIGH_DAYS = 7.0
    const val MEDIUM_DAYS = 14.0
    private const val DAY_MILLIS = 24.0 * 60 * 60 * 1000

    /**
     * Days until the task is due, as a fractional number.
     *
     * Tasks with a time use the exact instant (so a task due today at 17:00 is
     * not overdue yet). Date-only tasks use whole calendar days (so a task due
     * "Thursday" only becomes overdue once Thursday has passed).
     */
    fun daysUntil(
        dueAtEpochMillis: Long,
        hasTime: Boolean,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Double {
        if (hasTime) {
            return (dueAtEpochMillis - now).toDouble() / DAY_MILLIS
        }
        val dueDay = Instant.ofEpochMilli(dueAtEpochMillis).atZone(zone).toLocalDate().toEpochDay()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay()
        return (dueDay - today).toDouble()
    }

    fun priority(dueAtEpochMillis: Long, hasTime: Boolean, now: Long): Priority {
        val daysUntil = daysUntil(dueAtEpochMillis, hasTime, now)
        return when {
            daysUntil < 0.0 -> Priority.OVERDUE
            daysUntil <= VERY_HIGH_DAYS -> Priority.VERY_HIGH
            daysUntil <= HIGH_DAYS -> Priority.HIGH
            daysUntil <= MEDIUM_DAYS -> Priority.MEDIUM
            else -> Priority.LOW
        }
    }

    /**
     * Continuous fill between 0 and 1 used to render the meter.
     * Overdue => 1.0 (bar full). Future tasks fill toward 1.0 as the due date
     * approaches within the 14-day window.
     */
    fun meterFill(dueAtEpochMillis: Long, hasTime: Boolean, now: Long): Float {
        val daysUntil = daysUntil(dueAtEpochMillis, hasTime, now)
        if (daysUntil < 0.0) return 1f
        val fraction = 1.0 - (daysUntil / MEDIUM_DAYS)
        return fraction.coerceIn(0.08, 1.0).toFloat()
    }

    /**
     * Human-readable due moment. Always includes the time so every card reads
     * consistently: date-only tasks end at 11:59 PM, tasks with a time show it.
     */
    fun dueLabel(dueAtEpochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(dueAtEpochMillis), zone)
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a"))
}
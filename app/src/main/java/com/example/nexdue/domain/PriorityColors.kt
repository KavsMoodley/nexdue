package com.example.nexdue.domain

import androidx.compose.ui.graphics.Color

/** Color scale for the priority meter: green (low) -> yellow -> orange -> red. */
object PriorityColors {
    val low = Color(0xFF4CAF50)
    val medium = Color(0xFFFFC107)
    val high = Color(0xFFFF9800)
    val veryHigh = Color(0xFFF44336)
    val overdue = Color(0xFFD32F2F)
    val done = Color(0xFF90A4AE)

    fun forPriority(priority: Priority): Color = when (priority) {
        Priority.OVERDUE -> overdue
        Priority.VERY_HIGH -> veryHigh
        Priority.HIGH -> high
        Priority.MEDIUM -> medium
        Priority.LOW -> low
    }
}

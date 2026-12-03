package com.dayflow.planner.data

import java.time.LocalDate
import java.util.UUID

data class PlannerTask(
    val id: String = UUID.randomUUID().toString(),
    val date: String,
    val title: String,
    val startMinutes: Int,
    val durationMinutes: Int,
    val location: String = "",
    val equipment: String = "",
    val accentIndex: Int = 0
) {
    companion object {
        fun demoTasks(date: LocalDate): List<PlannerTask> = listOf(
            PlannerTask(
                date = date.toString(),
                title = "Workout",
                startMinutes = 13 * 60,
                durationMinutes = 30,
                location = "Gym",
                equipment = "Gym Gear",
                accentIndex = 0
            ),
            PlannerTask(
                date = date.toString(),
                title = "Online Class",
                startMinutes = 14 * 60,
                durationMinutes = 90,
                location = "Home",
                equipment = "Laptop",
                accentIndex = 1
            )
        )
    }
}

fun formatClock(minutes: Int): String {
    val safeMinutes = minutes.coerceIn(0, 23 * 60 + 59)
    return "%02d:%02d".format(safeMinutes / 60, safeMinutes % 60)
}

fun formatDuration(minutes: Int): String = when {
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

package com.example.nexdue.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A single outstanding piece of work for a module.
 *
 * [dueAtEpochMillis] is the exact instant the task is due. When a task has no
 * explicit time ([hasTime] == false) it is stored as the end of the due day
 * (23:59:59), so a task due "Thursday" does not become overdue until Thursday ends.
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** Module tag, e.g. "PROG", "INSY". Free text so new tags can be created on the fly. */
    val tag: String,
    val notes: String,
    val dueAtEpochMillis: Long,
    val hasTime: Boolean,
    val completed: Boolean = false,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
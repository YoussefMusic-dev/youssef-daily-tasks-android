package com.youssef.dailytasks.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A task. Nothing here is ever deleted automatically: every task stays in the table
 * for every status, and createdAt is written once and never touched again.
 */
@Entity(
    tableName = "tasks",
    indices = [Index("status"), Index("reminderAtMillis"), Index("updatedAt")]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val status: TaskStatus = TaskStatus.IN_PROGRESS,
    val reminderEnabled: Boolean = false,
    /** First alarm of the sequence. Null when no reminder is set. */
    val reminderAtMillis: Long? = null,
    /** Total alarms in the sequence: 2, 3, 5 or 8, the first one included. */
    val repeatCount: Int = AlarmTimes.DEFAULT_COUNT,
    /** Written once, when the task is first created. Never overwritten. */
    val createdAt: Long,
    val updatedAt: Long,
    /** Last time the status changed. Equal to createdAt for a brand new task. */
    val statusChangedAt: Long
)

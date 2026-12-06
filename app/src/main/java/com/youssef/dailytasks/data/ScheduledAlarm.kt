package com.youssef.dailytasks.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AlarmState { PENDING, FIRED, CANCELLED, MISSED }

enum class AlarmKind { REPEAT, SNOOZE }

/**
 * One row per alarm actually handed to AlarmManager. The unique index on
 * (taskId, kind, sequence) is what makes duplicate alarms impossible: a second
 * plan for the same task replaces the first instead of stacking on top of it.
 */
@Entity(
    tableName = "scheduled_alarms",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(value = ["taskId", "kind", "sequence"], unique = true),
        Index("triggerAtMillis"),
        Index("state")
    ]
)
data class ScheduledAlarm(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val kind: AlarmKind = AlarmKind.REPEAT,
    /** 0..count-1 for REPEAT alarms, always 0 for SNOOZE. */
    val sequence: Int = 0,
    val triggerAtMillis: Long,
    val state: AlarmState = AlarmState.PENDING,
    val firedAtMillis: Long? = null
)

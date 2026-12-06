package com.youssef.dailytasks.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One row per status change. The history is append-only: rows are never updated.
 * A task created today keeps its first row forever.
 */
@Entity(
    tableName = "status_changes",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [Index("taskId"), Index("changedAt")]
)
data class StatusChange(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    /** Null for the creation row, which is the first status the task ever had. */
    val fromStatus: TaskStatus?,
    val toStatus: TaskStatus,
    val changedAt: Long,
    val note: String? = null
)

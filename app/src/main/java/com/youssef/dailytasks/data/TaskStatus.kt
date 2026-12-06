package com.youssef.dailytasks.data

/**
 * The four task statuses. Exactly these, no more: the dashboard is built from them
 * and the user asked for these four by name.
 */
enum class TaskStatus(
    val label: String,
    val description: String
) {
    COMPLETED("Completed", "Done and finished"),
    IN_PROGRESS("In progress", "Being worked on now"),
    NOT_COMPLETED("Not completed", "Still open, not done"),
    FIXED("Fixed", "Was broken, now repaired");

    /** Completed and Fixed stop the remaining reminders for the task. */
    val stopsReminders: Boolean
        get() = this == COMPLETED || this == FIXED

    companion object {
        fun fromStorage(value: String?): TaskStatus =
            entries.firstOrNull { it.name == value } ?: IN_PROGRESS
    }
}

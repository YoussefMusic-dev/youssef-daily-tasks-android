package com.youssef.dailytasks.data

/** What the editor screen hands to the repository. */
data class TaskDraft(
    val title: String = "",
    val notes: String = "",
    val status: TaskStatus = TaskStatus.IN_PROGRESS,
    val reminderEnabled: Boolean = false,
    val reminderAtMillis: Long? = null,
    val repeatCount: Int = AlarmTimes.DEFAULT_COUNT
) {
    fun normalized(): TaskDraft = copy(
        title = title.trim(),
        notes = notes.trim(),
        repeatCount = AlarmTimes.normalizeCount(repeatCount),
        reminderAtMillis = if (reminderEnabled) reminderAtMillis else null
    )

    val isValid: Boolean get() = title.trim().isNotEmpty()
}

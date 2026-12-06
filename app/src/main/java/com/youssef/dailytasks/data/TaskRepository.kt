package com.youssef.dailytasks.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Injectable clock so tests can pin time. */
interface TimeSource {
    fun now(): Long
}

object SystemTimeSource : TimeSource {
    override fun now(): Long = System.currentTimeMillis()
}

/**
 * All reads and writes for tasks and their history. The rules that matter to the
 * user live here and are unit tested:
 *  - createdAt is written once and never overwritten;
 *  - a status change always appends a history row and bumps statusChangedAt;
 *  - editing anything else leaves statusChangedAt alone;
 *  - nothing is ever deleted unless the user explicitly asks for it.
 */
class TaskRepository(
    private val db: AppDatabase,
    private val time: TimeSource = SystemTimeSource
) {
    private val dao = db.taskDao()

    fun observeTasks(): Flow<List<Task>> = dao.observeAllTasks()

    fun observeTask(taskId: Long): Flow<Task?> = dao.observeTask(taskId)

    fun observeHistory(taskId: Long): Flow<List<StatusChange>> = dao.observeStatusChanges(taskId)

    fun observeAlarms(taskId: Long): Flow<List<ScheduledAlarm>> = dao.observeAlarmsForTask(taskId)

    fun observeNextAlarms(): Flow<Map<Long, Long>> =
        dao.observeNextAlarms().map { rows -> rows.associate { it.taskId to it.nextAt } }

    fun observeCounts(): Flow<Map<TaskStatus, Int>> =
        combine(dao.observeStatusCounts(), dao.observeTotalCount()) { counts, _ ->
            val base = TaskStatus.entries.associateWith { 0 }.toMutableMap()
            counts.forEach { base[it.status] = it.count }
            base.toMap()
        }

    fun observeTotal(): Flow<Int> = dao.observeTotalCount()

    suspend fun create(draft: TaskDraft): Long {
        val clean = draft.normalized()
        require(clean.isValid) { "A task needs a title" }
        val now = time.now()
        return db.withTransaction {
            val id = dao.insertTask(
                Task(
                    title = clean.title,
                    notes = clean.notes,
                    status = clean.status,
                    reminderEnabled = clean.reminderEnabled,
                    reminderAtMillis = clean.reminderAtMillis,
                    repeatCount = clean.repeatCount,
                    createdAt = now,
                    updatedAt = now,
                    statusChangedAt = now
                )
            )
            dao.insertStatusChange(
                StatusChange(
                    taskId = id,
                    fromStatus = null,
                    toStatus = clean.status,
                    changedAt = now,
                    note = "Task created"
                )
            )
            id
        }
    }

    /** Returns the saved task. createdAt is carried over untouched. */
    suspend fun update(taskId: Long, draft: TaskDraft): Task {
        val clean = draft.normalized()
        require(clean.isValid) { "A task needs a title" }
        val now = time.now()
        return db.withTransaction {
            val existing = dao.getTask(taskId) ?: error("Task $taskId no longer exists")
            val statusChanged = existing.status != clean.status
            val saved = existing.copy(
                title = clean.title,
                notes = clean.notes,
                status = clean.status,
                reminderEnabled = clean.reminderEnabled,
                reminderAtMillis = clean.reminderAtMillis,
                repeatCount = clean.repeatCount,
                createdAt = existing.createdAt,
                updatedAt = now,
                statusChangedAt = if (statusChanged) now else existing.statusChangedAt
            )
            dao.updateTask(saved)
            if (statusChanged) {
                dao.insertStatusChange(
                    StatusChange(
                        taskId = taskId,
                        fromStatus = existing.status,
                        toStatus = clean.status,
                        changedAt = now,
                        note = "Status changed"
                    )
                )
            }
            saved
        }
    }

    suspend fun changeStatus(taskId: Long, newStatus: TaskStatus, note: String? = null): Task {
        val now = time.now()
        return db.withTransaction {
            val existing = dao.getTask(taskId) ?: error("Task $taskId no longer exists")
            if (existing.status == newStatus) return@withTransaction existing
            val saved = existing.copy(
                status = newStatus,
                updatedAt = now,
                statusChangedAt = now,
                createdAt = existing.createdAt
            )
            dao.updateTask(saved)
            dao.insertStatusChange(
                StatusChange(
                    taskId = taskId,
                    fromStatus = existing.status,
                    toStatus = newStatus,
                    changedAt = now,
                    note = note ?: "Status changed"
                )
            )
            saved
        }
    }

    suspend fun getTask(taskId: Long): Task? = dao.getTask(taskId)

    suspend fun getHistory(taskId: Long): List<StatusChange> = dao.getStatusChanges(taskId)

    /** Only ever called from an explicit, confirmed user action. */
    suspend fun deletePermanently(taskId: Long) {
        db.withTransaction {
            dao.deleteUnfiredAlarmsForTask(taskId)
            dao.deleteStatusChangesForTask(taskId)
            dao.deleteAllAlarmsForTask(taskId)
            dao.deleteTaskRow(taskId)
        }
    }
}

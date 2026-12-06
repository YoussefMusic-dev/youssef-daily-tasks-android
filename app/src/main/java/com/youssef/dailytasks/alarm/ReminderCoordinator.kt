package com.youssef.dailytasks.alarm

import com.youssef.dailytasks.data.AlarmKind
import com.youssef.dailytasks.data.AlarmState
import com.youssef.dailytasks.data.AlarmTimes
import com.youssef.dailytasks.data.ScheduledAlarm
import com.youssef.dailytasks.data.SystemTimeSource
import com.youssef.dailytasks.data.Task
import com.youssef.dailytasks.data.TaskDao
import com.youssef.dailytasks.data.TimeSource

/**
 * Owns the alarm plan for every task.
 *
 * Rules, all enforced here:
 *  - a task has at most one live plan; syncing replaces it, so duplicates cannot pile up;
 *  - the plan is [Task.repeatCount] alarms, two hours apart, first one included;
 *  - Completed and Fixed cancel the remaining alarms;
 *  - a fired alarm is kept as history, a cancelled one is not;
 *  - after a reboot every still-pending alarm is re-armed; alarms that came due while
 *    the phone was off are marked missed rather than fired in a burst.
 */
class ReminderCoordinator(
    private val dao: TaskDao,
    private val scheduler: AlarmSchedulerApi,
    private val time: TimeSource = SystemTimeSource
) {

    data class PlanResult(
        val scheduled: List<ScheduledAlarm>,
        val skippedInPast: Int
    )

    data class RescheduleReport(
        val restored: Int,
        val missed: Int
    )

    suspend fun syncForTask(task: Task): PlanResult {
        cancelPending(task.id)

        if (task.status.stopsReminders || !task.reminderEnabled) {
            return PlanResult(emptyList(), 0)
        }
        val first = task.reminderAtMillis ?: return PlanResult(emptyList(), 0)

        val now = time.now()
        var skipped = 0
        val rows = mutableListOf<ScheduledAlarm>()
        AlarmTimes.sequence(first, task.repeatCount).forEachIndexed { index, triggerAt ->
            if (triggerAt <= now) {
                skipped++
            } else {
                rows += ScheduledAlarm(
                    taskId = task.id,
                    kind = AlarmKind.REPEAT,
                    sequence = index,
                    triggerAtMillis = triggerAt
                )
            }
        }
        if (rows.isEmpty()) return PlanResult(emptyList(), skipped)

        val ids = dao.insertAlarms(rows)
        val saved = rows.mapIndexed { index, row -> row.copy(id = ids[index]) }
        saved.forEach { scheduler.schedule(it, task.title) }
        return PlanResult(saved, skipped)
    }

    suspend fun cancelPending(taskId: Long) {
        dao.getPendingAlarms(taskId).forEach { alarm ->
            scheduler.cancel(alarm.id)
        }
        dao.deleteUnfiredAlarmsForTask(taskId)
    }

    suspend fun markFired(alarmId: Long, firedAt: Long) {
        dao.updateAlarmState(alarmId, AlarmState.FIRED, firedAt)
    }

    suspend fun markCancelled(alarmId: Long) {
        dao.updateAlarmState(alarmId, AlarmState.CANCELLED, null)
    }

    suspend fun snooze(task: Task, minutes: Int): ScheduledAlarm {
        // One snooze at a time per task: the unique index on (taskId, kind, sequence)
        // makes a second snooze replace the first instead of ringing twice.
        dao.getPendingAlarms(task.id)
            .filter { it.kind == AlarmKind.SNOOZE }
            .forEach {
                scheduler.cancel(it.id)
                dao.deleteAlarm(it.id)
            }
        val triggerAt = time.now() + minutes.coerceIn(1, 60) * 60_000L
        val draft = ScheduledAlarm(
            taskId = task.id,
            kind = AlarmKind.SNOOZE,
            sequence = 0,
            triggerAtMillis = triggerAt
        )
        val id = dao.insertAlarm(draft)
        val saved = draft.copy(id = id)
        scheduler.schedule(saved, task.title)
        return saved
    }

    suspend fun rescheduleAllAfterBoot(): RescheduleReport {
        val now = time.now()
        var restored = 0
        var missed = 0
        dao.getAllPendingAlarms().forEach { alarm ->
            val task = dao.getTask(alarm.taskId)
            if (task == null || task.status.stopsReminders || !task.reminderEnabled) {
                dao.updateAlarmState(alarm.id, AlarmState.CANCELLED, null)
                return@forEach
            }
            when {
                alarm.triggerAtMillis > now -> {
                    scheduler.schedule(alarm, task.title)
                    restored++
                }
                now - alarm.triggerAtMillis <= LATE_GRACE_MILLIS -> {
                    val at = now + IMMEDIATE_DELAY_MILLIS
                    dao.updateAlarmTrigger(alarm.id, at)
                    scheduler.schedule(alarm.copy(triggerAtMillis = at), task.title)
                    restored++
                }
                else -> {
                    dao.updateAlarmState(alarm.id, AlarmState.MISSED, null)
                    missed++
                }
            }
        }
        return RescheduleReport(restored, missed)
    }

    companion object {
        /** An alarm that came due while the phone was off fires if it is this fresh. */
        const val LATE_GRACE_MILLIS = 60L * 60L * 1000L
        const val IMMEDIATE_DELAY_MILLIS = 3_000L
    }
}

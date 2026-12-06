package com.youssef.dailytasks.alarm

import com.youssef.dailytasks.data.ScheduledAlarm

/** Thin seam over AlarmManager so the scheduling rules can be unit tested. */
interface AlarmSchedulerApi {
    fun canScheduleExact(): Boolean
    fun schedule(alarm: ScheduledAlarm, taskTitle: String)
    fun cancel(alarmId: Long)
}

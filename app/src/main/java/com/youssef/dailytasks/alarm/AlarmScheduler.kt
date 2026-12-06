package com.youssef.dailytasks.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.youssef.dailytasks.MainActivity
import com.youssef.dailytasks.data.ScheduledAlarm
import com.youssef.dailytasks.util.AlarmPermissions

/**
 * Hands alarms to AlarmManager.
 *
 * setAlarmClock is the strongest thing an app can ask for: it is exempt from Doze,
 * shows the alarm in the status bar, and wakes the device at the exact minute. It
 * needs the exact-alarm capability, which this app declares through USE_EXACT_ALARM.
 * When that capability is missing we degrade to setAndAllowWhileIdle and the UI
 * tells the user to grant it, instead of silently pretending the alarm is exact.
 */
class AlarmScheduler(private val context: Context) : AlarmSchedulerApi {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun canScheduleExact(): Boolean = AlarmPermissions.exactAlarmsAllowed(context)

    override fun schedule(alarm: ScheduledAlarm, taskTitle: String) {
        val operation = alarmPendingIntent(alarm.id, alarm.taskId, taskTitle)
        val triggerAt = alarm.triggerAtMillis
        if (canScheduleExact()) {
            val showIntent = PendingIntent.getActivity(
                context,
                showRequestCode(alarm.id),
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(MainActivity.EXTRA_OPEN_TASK_ID, alarm.taskId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), operation)
                return
            } catch (security: SecurityException) {
                // Capability was revoked between the check and the call: fall through.
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAt, operation)
        }
    }

    override fun cancel(alarmId: Long) {
        val operation = alarmPendingIntent(alarmId, -1L, null)
        alarmManager.cancel(operation)
        operation.cancel()
    }

    private fun alarmPendingIntent(alarmId: Long, taskId: Long, taskTitle: String?): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_TASK_ID, taskId)
            if (taskTitle != null) putExtra(AlarmReceiver.EXTRA_TASK_TITLE, taskTitle)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCode(alarmId: Long): Int = (alarmId and 0x7FFFFFFF).toInt()

    private fun showRequestCode(alarmId: Long): Int = ((alarmId and 0x7FFFFFFF).toInt()) + 500_000
}

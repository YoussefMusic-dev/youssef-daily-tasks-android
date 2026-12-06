package com.youssef.dailytasks.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
import com.youssef.dailytasks.appContainer
import com.youssef.dailytasks.data.AlarmState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * The moment an alarm comes due. Marks the row fired and starts the ringing service.
 * If the row was already cancelled or the task is Completed/Fixed, nothing rings.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Reminder"
        if (alarmId <= 0L || taskId <= 0L) return

        val container = context.appContainer
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            var shouldRing = false
            try {
                val alarm = container.database.taskDao().getAlarm(alarmId)
                val task = container.repository.getTask(taskId)
                if (alarm != null &&
                    alarm.state == AlarmState.PENDING &&
                    task != null &&
                    !task.status.stopsReminders
                ) {
                    container.coordinator.markFired(alarmId, System.currentTimeMillis())
                    shouldRing = true
                }
            } catch (error: Throwable) {
                // A failed bookkeeping write must never swallow a real alarm.
                Log.w(TAG, "Could not record alarm $alarmId as fired; ringing anyway", error)
                shouldRing = true
            } finally {
                if (shouldRing) ring(context, alarmId, taskId, title)
                pendingResult.finish()
            }
        }
    }

    private fun ring(context: Context, alarmId: Long, taskId: Long, title: String) {
        try {
            AlarmRingService.start(context, alarmId, taskId, title)
        } catch (error: Exception) {
            // Foreground service start can be refused on some OEM builds. The
            // notification with its full-screen intent is the fallback.
            Log.w(TAG, "Could not start ringing service; posting full-screen notification", error)
            AlarmNotifier.showRingingFallback(context, alarmId, taskId, title)
        }
    }

    companion object {
        private const val TAG = "AlarmReceiver"
        const val ACTION_FIRE = "com.youssef.dailytasks.action.FIRE_ALARM"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_TITLE = "task_title"
    }
}

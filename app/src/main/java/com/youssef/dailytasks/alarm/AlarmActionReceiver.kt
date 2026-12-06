package com.youssef.dailytasks.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.youssef.dailytasks.appContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Stop and Snooze, from the alarm screen or from the notification. */
class AlarmActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_STOP -> {
                AlarmRingService.stop(context)
                AlarmNotifier.cancel(context)
            }
            ACTION_SNOOZE -> {
                val taskId = intent.getLongExtra(AlarmRingService.EXTRA_TASK_ID, -1L)
                val alarmId = intent.getLongExtra(AlarmRingService.EXTRA_ALARM_ID, -1L)
                AlarmRingService.stop(context)
                AlarmNotifier.cancel(context)
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (taskId > 0L) {
                            val container = context.appContainer
                            val task = container.repository.getTask(taskId)
                            if (task != null) {
                                val minutes = container.settings.current().snoozeMinutes
                                container.coordinator.snooze(task, minutes)
                            }
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_STOP = "com.youssef.dailytasks.action.STOP_ALARM"
        const val ACTION_SNOOZE = "com.youssef.dailytasks.action.SNOOZE_ALARM"

        fun stopIntent(context: Context, alarmId: Long, taskId: Long): Intent =
            Intent(context, AlarmActionReceiver::class.java).apply {
                action = ACTION_STOP
                putExtra(AlarmRingService.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmRingService.EXTRA_TASK_ID, taskId)
            }

        fun snoozeIntent(context: Context, alarmId: Long, taskId: Long): Intent =
            Intent(context, AlarmActionReceiver::class.java).apply {
                action = ACTION_SNOOZE
                putExtra(AlarmRingService.EXTRA_ALARM_ID, alarmId)
                putExtra(AlarmRingService.EXTRA_TASK_ID, taskId)
            }

        fun stop(context: Context, alarmId: Long, taskId: Long) {
            context.sendBroadcast(stopIntent(context, alarmId, taskId))
        }

        fun snooze(context: Context, alarmId: Long, taskId: Long) {
            context.sendBroadcast(snoozeIntent(context, alarmId, taskId))
        }
    }
}

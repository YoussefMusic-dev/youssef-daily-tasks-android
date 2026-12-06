package com.youssef.dailytasks.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.youssef.dailytasks.R

object AlarmNotifier {

    const val CHANNEL_ALARM = "alarm_ringing"
    const val NOTIFICATION_ID = 4211

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ALARM,
            "Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setDescription("Ringing alarms for task reminders")
            setSound(null, null)          // the app plays the alarm itself, at alarm volume
            enableVibration(false)        // and vibrates itself, so it can be turned off
            setLockscreenVisibility(Notification.VISIBILITY_PUBLIC)
            setShowBadge(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun ringingNotification(
        context: Context,
        alarmId: Long,
        taskId: Long,
        title: String
    ): Notification {
        val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AlarmActivity.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmActivity.EXTRA_TASK_ID, taskId)
            putExtra(AlarmActivity.EXTRA_TASK_TITLE, title)
        }
        val fullScreen = PendingIntent.getActivity(
            context,
            requestCode(alarmId, 1),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 2),
            AlarmActionReceiver.stopIntent(context, alarmId, taskId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val snooze = PendingIntent.getBroadcast(
            context,
            requestCode(alarmId, 3),
            AlarmActionReceiver.snoozeIntent(context, alarmId, taskId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(title)
            .setContentText("Alarm")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setWhen(0)
            .setShowWhen(false)
            .setSilent(true)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .addAction(0, "Stop", stop)
            .addAction(0, "Snooze", snooze)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                }
            }
            .build()
    }

    /** Used only when the app is not allowed to start its ringing service at all. */
    fun showRingingFallback(context: Context, alarmId: Long, taskId: Long, title: String) {
        val notification = ringingNotification(context, alarmId, taskId, title)
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // No notification permission: nothing left to show. The alarm record is
            // still marked fired, so the app never claims it rang when it did not.
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun requestCode(alarmId: Long, offset: Int): Int =
        (alarmId and 0xFFFFFF).toInt() + offset * 1_000_000
}

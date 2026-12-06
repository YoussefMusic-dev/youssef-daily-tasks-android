package com.youssef.dailytasks.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat

/** One snapshot of everything that can stop an alarm from ringing. */
data class AlarmHealth(
    val notificationsGranted: Boolean,
    val exactAlarmsAllowed: Boolean,
    val fullScreenAllowed: Boolean,
    val batteryUnrestricted: Boolean
) {
    val alarmsReliable: Boolean
        get() = notificationsGranted && exactAlarmsAllowed && fullScreenAllowed

    val everythingReady: Boolean
        get() = alarmsReliable && batteryUnrestricted

    val problemCount: Int
        get() = listOf(notificationsGranted, exactAlarmsAllowed, fullScreenAllowed, batteryUnrestricted)
            .count { !it }
}

object AlarmPermissions {

    fun notificationsGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.areNotificationsEnabled()
    }

    fun exactAlarmsAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return manager.canScheduleExactAlarms()
    }

    fun fullScreenAllowed(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 34) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return manager.canUseFullScreenIntent()
    }

    fun batteryUnrestricted(context: Context): Boolean {
        val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return power.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun health(context: Context): AlarmHealth = AlarmHealth(
        notificationsGranted = notificationsGranted(context),
        exactAlarmsAllowed = exactAlarmsAllowed(context),
        fullScreenAllowed = fullScreenAllowed(context),
        batteryUnrestricted = batteryUnrestricted(context)
    )
}

package com.youssef.dailytasks.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.youssef.dailytasks.appContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * AlarmManager forgets everything when the phone restarts. Every pending alarm is
 * written to Room, so this rebuilds the whole plan from the database on boot.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED_ACTIONS) return

        val container = context.appContainer
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val report = container.coordinator.rescheduleAllAfterBoot()
                Log.i(TAG, "Rebuilt alarms: ${report.restored} restored, ${report.missed} missed")
            } catch (error: Throwable) {
                Log.e(TAG, "Could not rebuild alarms after $action", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON"
        )
    }
}

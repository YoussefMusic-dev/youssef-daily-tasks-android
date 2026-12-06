package com.youssef.dailytasks.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.dailytasks.appContainer
import com.youssef.dailytasks.data.AlarmSettings
import com.youssef.dailytasks.ui.theme.Navy
import com.youssef.dailytasks.ui.theme.NavySurface
import com.youssef.dailytasks.ui.theme.TealBright
import com.youssef.dailytasks.util.Dates

/**
 * The alarm itself, as a screen: takes over the display over the lock screen, and
 * offers nothing but Stop and Snooze. Launched by a full-screen intent, so it shows
 * even when the phone was locked and the app was closed.
 */
class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguard.requestDismissKeyguard(this, null)
        }

        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        val title = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Reminder"
        val settingsFlow = appContainer.settings.settings

        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(initialValue = AlarmSettings())
            AlarmScreen(
                title = title,
                clockText = Dates.time(System.currentTimeMillis()),
                snoozeMinutes = settings.snoozeMinutes,
                onStop = {
                    AlarmActionReceiver.stop(this, alarmId, taskId)
                    finishAndRemoveTask()
                },
                onSnooze = {
                    AlarmActionReceiver.snooze(this, alarmId, taskId)
                    finishAndRemoveTask()
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_TITLE = "task_title"

        fun intent(context: Context, alarmId: Long, taskId: Long, title: String): Intent =
            Intent(context, AlarmActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(EXTRA_ALARM_ID, alarmId)
                putExtra(EXTRA_TASK_ID, taskId)
                putExtra(EXTRA_TASK_TITLE, title)
            }
    }
}

@Composable
fun AlarmScreen(
    title: String,
    clockText: String,
    snoozeMinutes: Int,
    onStop: () -> Unit,
    onSnooze: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavySurface, Navy))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ALARM",
                color = TealBright,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = clockText,
                color = Color(0xFFF2F7FD),
                fontSize = 76.sp,
                fontWeight = FontWeight.Light
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = Color(0xFFE8EFF8),
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Task reminder",
                color = Color(0xFF9BABC0),
                fontSize = 14.sp
            )
            Spacer(Modifier.height(52.dp))
            Button(
                onClick = onStop,
                modifier = Modifier.fillMaxWidth().height(62.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TealBright,
                    contentColor = Navy
                )
            ) {
                Text("Stop", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE8EFF8))
            ) {
                Text("Snooze $snoozeMinutes min", fontSize = 17.sp)
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Stopping the alarm does not change the task status.",
                color = Color(0xFF718096),
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

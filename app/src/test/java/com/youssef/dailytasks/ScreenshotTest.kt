package com.youssef.dailytasks

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.youssef.dailytasks.data.AlarmKind
import com.youssef.dailytasks.data.AlarmState
import com.youssef.dailytasks.data.AlarmSettings
import com.youssef.dailytasks.data.ScheduledAlarm
import com.youssef.dailytasks.data.StatusChange
import com.youssef.dailytasks.data.Task
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.ui.DashboardScreen
import com.youssef.dailytasks.ui.SettingsScreen
import com.youssef.dailytasks.ui.TaskDetailScreen
import com.youssef.dailytasks.ui.TaskEditorScreen
import com.youssef.dailytasks.ui.theme.DailyTasksTheme
import com.youssef.dailytasks.alarm.AlarmScreen
import com.youssef.dailytasks.util.AlarmHealth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real screens off-device and writes PNGs, so the layout can be inspected
 * at full size without a phone. Same composables the app runs, no mock markup.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val outputDir = File("build/screenshots").apply { mkdirs() }

    private val now = 1_765_000_000_000L

    private fun sampleTasks(): List<Task> = listOf(
        Task(
            id = 1,
            title = "Renew the car licence",
            notes = "Take the old one and the insurance paper.",
            status = TaskStatus.IN_PROGRESS,
            reminderEnabled = true,
            reminderAtMillis = now + 90 * 60 * 1000,
            repeatCount = 3,
            createdAt = now - 3 * 24 * 60 * 60 * 1000,
            updatedAt = now - 40 * 60 * 1000,
            statusChangedAt = now - 40 * 60 * 1000
        ),
        Task(
            id = 2,
            title = "Call the dentist",
            status = TaskStatus.NOT_COMPLETED,
            reminderEnabled = true,
            reminderAtMillis = now + 26 * 60 * 60 * 1000,
            repeatCount = 2,
            createdAt = now - 2 * 24 * 60 * 60 * 1000,
            updatedAt = now - 2 * 24 * 60 * 60 * 1000,
            statusChangedAt = now - 2 * 24 * 60 * 60 * 1000
        ),
        Task(
            id = 3,
            title = "Pay the electricity bill",
            status = TaskStatus.COMPLETED,
            createdAt = now - 5 * 24 * 60 * 60 * 1000,
            updatedAt = now - 24 * 60 * 60 * 1000,
            statusChangedAt = now - 24 * 60 * 60 * 1000
        ),
        Task(
            id = 4,
            title = "Fix the kitchen tap",
            notes = "Washer replaced, no drip for two days.",
            status = TaskStatus.FIXED,
            createdAt = now - 9 * 24 * 60 * 60 * 1000,
            updatedAt = now - 6 * 24 * 60 * 60 * 1000,
            statusChangedAt = now - 6 * 24 * 60 * 60 * 1000
        )
    )

    private fun capture(name: String) {
        composeRule.waitForIdle()
        org.robolectric.Shadows.shadowOf(Looper.getMainLooper()).idle()
        val decor = composeRule.activity.window.decorView
        if (decor.width == 0 || decor.height == 0) {
            val width = 1233
            val height = 2673
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, width, height)
        }
        val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        decor.draw(Canvas(bitmap))
        FileOutputStream(File(outputDir, name)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun dashboard() {
        val tasks = sampleTasks()
        composeRule.setContent {
            DailyTasksTheme(darkTheme = false) {
                DashboardScreen(
                    tasks = tasks,
                    counts = mapOf(
                        TaskStatus.COMPLETED to 1,
                        TaskStatus.IN_PROGRESS to 1,
                        TaskStatus.NOT_COMPLETED to 1,
                        TaskStatus.FIXED to 1
                    ),
                    nextAlarms = mapOf(1L to now + 90 * 60 * 1000, 2L to now + 26 * 60 * 60 * 1000),
                    health = AlarmHealth(true, true, true, true),
                    onOpenTask = {},
                    onNewTask = {},
                    onOpenSettings = {}
                )
            }
        }
        capture("01-dashboard.png")
    }

    @Test
    fun dashboardDarkWithPermissionWarning() {
        val tasks = sampleTasks()
        composeRule.setContent {
            DailyTasksTheme(darkTheme = true) {
                DashboardScreen(
                    tasks = tasks,
                    counts = mapOf(
                        TaskStatus.COMPLETED to 1,
                        TaskStatus.IN_PROGRESS to 1,
                        TaskStatus.NOT_COMPLETED to 1,
                        TaskStatus.FIXED to 1
                    ),
                    nextAlarms = mapOf(1L to now + 90 * 60 * 1000),
                    health = AlarmHealth(false, true, false, false),
                    onOpenTask = {},
                    onNewTask = {},
                    onOpenSettings = {}
                )
            }
        }
        capture("02-dashboard-dark.png")
    }

    @Test
    fun taskDetail() {
        val task = sampleTasks().first()
        val history = listOf(
            StatusChange(1, task.id, null, TaskStatus.IN_PROGRESS, task.createdAt, "Task created"),
            StatusChange(2, task.id, TaskStatus.IN_PROGRESS, TaskStatus.NOT_COMPLETED, now - 2 * 60 * 60 * 1000, "Status changed"),
            StatusChange(3, task.id, TaskStatus.NOT_COMPLETED, TaskStatus.IN_PROGRESS, now - 40 * 60 * 1000, "Status changed")
        )
        val alarms = listOf(
            ScheduledAlarm(1, task.id, AlarmKind.REPEAT, 0, now + 90 * 60 * 1000, AlarmState.PENDING, null),
            ScheduledAlarm(2, task.id, AlarmKind.REPEAT, 1, now + 210 * 60 * 1000, AlarmState.PENDING, null),
            ScheduledAlarm(3, task.id, AlarmKind.REPEAT, 2, now + 330 * 60 * 1000, AlarmState.PENDING, null)
        )
        composeRule.setContent {
            DailyTasksTheme(darkTheme = false) {
                TaskDetailScreen(
                    task = task,
                    history = history,
                    alarms = alarms,
                    onBack = {},
                    onEdit = {},
                    onSaveStatus = {},
                    onDelete = {}
                )
            }
        }
        capture("03-task-detail.png")
    }

    @Test
    fun taskEditor() {
        composeRule.setContent {
            DailyTasksTheme(darkTheme = false) {
                TaskEditorScreen(
                    initial = null,
                    health = AlarmHealth(true, true, true, true),
                    onBack = {},
                    onSave = {}
                )
            }
        }
        capture("04-task-editor.png")
    }

    @Test
    fun taskEditorWithReminder() {
        val existing = sampleTasks().first().copy(
            reminderAtMillis = System.currentTimeMillis() + 3 * 60 * 60 * 1000,
            repeatCount = 3
        )
        composeRule.setContent {
            DailyTasksTheme(darkTheme = false) {
                TaskEditorScreen(
                    initial = existing,
                    health = AlarmHealth(true, true, true, true),
                    onBack = {},
                    onSave = {}
                )
            }
        }
        capture("07-task-editor-reminder.png")
    }

    @Test
    fun settings() {
        composeRule.setContent {
            DailyTasksTheme(darkTheme = false) {
                SettingsScreen(
                    health = AlarmHealth(notificationsGranted = true, exactAlarmsAllowed = false, fullScreenAllowed = true, batteryUnrestricted = false),
                    settings = AlarmSettings(ringtoneUri = null, vibrationEnabled = true, snoozeMinutes = 10, raiseVolumeToMax = true),
                    ringtoneName = "Bright Morning",
                    onBack = {},
                    onFixNotifications = {},
                    onFixExactAlarms = {},
                    onFixFullScreen = {},
                    onFixBattery = {},
                    onPickRingtone = {},
                    onVibrationChange = {},
                    onRaiseVolumeChange = {},
                    onSnoozeChange = { _ -> }
                )
            }
        }
        capture("05-settings.png")
    }

    @Test
    fun alarmScreen() {
        composeRule.setContent {
            DailyTasksTheme(darkTheme = true) {
                AlarmScreen(
                    title = "Renew the car licence",
                    clockText = "04:12",
                    snoozeMinutes = 10,
                    onStop = {},
                    onSnooze = {}
                )
            }
        }
        capture("06-alarm-screen.png")
    }
}

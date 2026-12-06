package com.youssef.dailytasks.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.dailytasks.data.AlarmTimes
import com.youssef.dailytasks.data.Task
import com.youssef.dailytasks.data.TaskDraft
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.ui.theme.StatusAmber
import com.youssef.dailytasks.ui.theme.accent
import com.youssef.dailytasks.util.AlarmHealth
import com.youssef.dailytasks.util.Dates
import com.youssef.dailytasks.util.SystemIntents
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun TaskEditorRoute(
    viewModel: AppViewModel,
    taskId: Long?,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var initial by remember { mutableStateOf<Task?>(null) }
    var loaded by remember { mutableStateOf(taskId == null) }
    val health by viewModel.health.collectAsStateWithLifecycle()

    LaunchedEffect(taskId) {
        if (taskId != null) {
            initial = viewModel.loadTask(taskId)
            loaded = true
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshHealth() }

    if (!loaded) return

    TaskEditorScreen(
        initial = initial,
        health = health,
        onBack = onDone,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                SystemIntents.notificationSettings(context)
            }
        },
        onOpenAlarmSettings = { SystemIntents.exactAlarmSettings(context) },
        onSave = { draft ->
            scope.launch {
                val outcome = viewModel.save(taskId, draft)
                val message = when {
                    outcome.scheduled > 1 -> "Saved. ${outcome.scheduled} alarms scheduled, 2 hours apart."
                    outcome.scheduled == 1 -> "Saved. 1 alarm scheduled."
                    else -> "Saved. No alarms scheduled."
                }
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                onDone()
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorScreen(
    initial: Task?,
    health: AlarmHealth,
    onBack: () -> Unit,
    onSave: (TaskDraft) -> Unit,
    onRequestNotifications: () -> Unit = {},
    onOpenAlarmSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val key = initial?.id ?: -1L

    var title by rememberSaveable(key) { mutableStateOf(initial?.title ?: "") }
    var notes by rememberSaveable(key) { mutableStateOf(initial?.notes ?: "") }
    var statusName by rememberSaveable(key) { mutableStateOf((initial?.status ?: TaskStatus.IN_PROGRESS).name) }
    var reminderEnabled by rememberSaveable(key) { mutableStateOf(initial?.reminderEnabled ?: false) }
    var repeatCount by rememberSaveable(key) { mutableStateOf(initial?.repeatCount ?: AlarmTimes.DEFAULT_COUNT) }
    var reminderAt by rememberSaveable(key) {
        mutableStateOf(initial?.reminderAtMillis ?: defaultReminderTime())
    }

    var showTitleError by rememberSaveable(key) { mutableStateOf(false) }

    val status = TaskStatus.fromStorage(statusName)
    val now = System.currentTimeMillis()
    val reminderInPast = reminderEnabled && reminderAt <= now
    val draft = TaskDraft(
        title = title,
        notes = notes,
        status = status,
        reminderEnabled = reminderEnabled,
        reminderAtMillis = if (reminderEnabled) reminderAt else null,
        repeatCount = repeatCount
    )
    val submit = {
        if (title.trim().isEmpty()) {
            showTitleError = true
        } else {
            onSave(draft)
        }
    }

    fun openDatePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = reminderAt }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = reminderAt
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                reminderAt = updated.timeInMillis
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openTimePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = reminderAt }
        TimePickerDialog(
            context,
            { _, hour, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = reminderAt
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                reminderAt = updated.timeInMillis
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (initial == null) "New task" else "Edit task") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { submit() },
                        enabled = !reminderInPast
                    ) { Text("Save", fontWeight = FontWeight.SemiBold) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp)
        ) {
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task") },
                    placeholder = { Text("What needs doing?") },
                    singleLine = true,
                    isError = showTitleError && title.isBlank(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskStatus.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { option ->
                                EditorStatusOption(
                                    status = option,
                                    selected = status == option,
                                    onClick = { statusName = option.name },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                if (status.stopsReminders) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Saving with ${status.label} cancels any remaining alarms for this task.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "Alarm reminder",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Rings like the phone's own alarm, even when the app is closed.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { reminderEnabled = it }
                            )
                        }

                        if (reminderEnabled) {
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "First alarm",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { openDatePicker() },
                                    modifier = Modifier.weight(1f)
                                ) { Text(Dates.date(reminderAt)) }
                                OutlinedButton(
                                    onClick = { openTimePicker() },
                                    modifier = Modifier.weight(1f)
                                ) { Text(Dates.time(reminderAt)) }
                            }
                            if (reminderInPast) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "That time has already passed. Pick a future time for the first alarm.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "How many alarms",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Total alarms, the first one included. Two hours between each.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AlarmTimes.ALLOWED_COUNTS.forEach { count ->
                                    FilterChip(
                                        selected = repeatCount == count,
                                        onClick = { repeatCount = count },
                                        label = { Text("$count times") }
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        text = "This task will ring ${AlarmTimes.normalizeCount(repeatCount)} times:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = AlarmTimes.sequence(reminderAt, repeatCount)
                                            .joinToString("  ·  ") { Dates.time(it) },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (!health.notificationsGranted) {
                                Spacer(Modifier.height(12.dp))
                                InlineWarning(
                                    text = "Notifications are off, so Android will not show the alarm screen. Turn them on to let the alarm appear over the lock screen.",
                                    actionLabel = "Allow notifications",
                                    onAction = onRequestNotifications
                                )
                            }
                            if (!health.exactAlarmsAllowed) {
                                Spacer(Modifier.height(10.dp))
                                InlineWarning(
                                    text = "Exact alarms are blocked for this app. Android may delay the alarm by minutes.",
                                    actionLabel = "Allow exact alarms",
                                    onAction = onOpenAlarmSettings
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = { submit() },
                    enabled = !reminderInPast,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { Text("Save task") }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (initial == null) {
                        "The creation date is recorded automatically when you save."
                    } else {
                        "Created ${Dates.full(initial!!.createdAt)}. Editing never changes that date."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EditorStatusOption(
    status: TaskStatus,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) status.accent().copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) BorderStroke(1.5.dp, status.accent()) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(8.dp).background(status.accent(), CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) status.accent() else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun InlineWarning(text: String, actionLabel: String, onAction: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StatusAmber.copy(alpha = 0.16f)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = StatusAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

private fun defaultReminderTime(): Long {
    val calendar = Calendar.getInstance().apply {
        add(Calendar.HOUR_OF_DAY, 1)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis
}

package com.youssef.dailytasks.ui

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.dailytasks.data.AlarmKind
import com.youssef.dailytasks.data.AlarmState
import com.youssef.dailytasks.data.ScheduledAlarm
import com.youssef.dailytasks.data.StatusChange
import com.youssef.dailytasks.data.Task
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.ui.components.StatusChip
import com.youssef.dailytasks.ui.theme.accent
import com.youssef.dailytasks.util.Dates
import kotlinx.coroutines.launch

@Composable
fun TaskDetailRoute(
    viewModel: AppViewModel,
    taskId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit
) {
    val task by viewModel.observeTask(taskId).collectAsStateWithLifecycle(initialValue = null)
    val history by viewModel.observeHistory(taskId).collectAsStateWithLifecycle(initialValue = emptyList())
    val alarms by viewModel.observeAlarms(taskId).collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    TaskDetailScreen(
        task = task,
        history = history,
        alarms = alarms,
        onBack = onBack,
        onEdit = onEdit,
        onSaveStatus = { status -> scope.launch { viewModel.changeStatus(taskId, status) } },
        onDelete = {
            scope.launch {
                viewModel.deleteTask(taskId)
                onDeleted()
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(
    task: Task?,
    history: List<StatusChange>,
    alarms: List<ScheduledAlarm>,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSaveStatus: (TaskStatus) -> Unit,
    onDelete: () -> Unit
) {
    var staged by remember(task?.id, task?.status) { mutableStateOf<TaskStatus?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    if (task == null) {
        Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
            Text(
                text = "This task no longer exists.",
                modifier = Modifier.padding(padding).padding(24.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    val pending = staged ?: task.status
    val hasPendingChange = pending != task.status

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Task") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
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
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                StatusChip(task.status)
                if (task.notes.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(Modifier.height(20.dp))
                SectionCard(title = "Status") {
                    Text(
                        text = "Pick a status, then press Save. The task moves to that section and keeps all its history.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskStatus.entries.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { status ->
                                    StatusOption(
                                        status = status,
                                        selected = pending == status,
                                        onClick = { staged = status },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                    if (hasPendingChange) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Move to ${pending.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { staged = null }) { Text("Cancel") }
                            TextButton(onClick = { onSaveStatus(pending); staged = null }) { Text("Save") }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                SectionCard(title = "Dates") {
                    InfoRow("Created", Dates.full(task.createdAt))
                    InfoRow("Last updated", Dates.full(task.updatedAt))
                    InfoRow("Last status change", Dates.full(task.statusChangedAt))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "The creation date is written once and never changes, whatever you edit later.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                SectionCard(title = "Reminders") {
                    if (!task.reminderEnabled || task.reminderAtMillis == null) {
                        Text(
                            text = "No alarm set for this task.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "${task.repeatCount} alarms, every 2 hours, starting ${Dates.full(task.reminderAtMillis)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (task.status.stopsReminders) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Remaining alarms were cancelled because the task is ${task.status.label}.",
                                style = MaterialTheme.typography.labelMedium,
                                color = task.status.accent()
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        alarms.forEach { alarm -> AlarmRow(alarm) }
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                SectionCard(title = "History") {
                    if (history.isEmpty()) {
                        Text(
                            text = "No history yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        history.reversed().forEachIndexed { index, change ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            HistoryRow(change)
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Delete this task permanently", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete permanently?") },
            text = {
                Text("This removes the task and its whole history. Nothing else in the app ever deletes a task on its own.")
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Keep it") }
            }
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StatusOption(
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
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(130.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun AlarmRow(alarm: ScheduledAlarm) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (alarm.kind == AlarmKind.SNOOZE) "Snooze" else "Alarm ${alarm.sequence + 1}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(90.dp)
        )
        Text(
            text = Dates.friendly(alarm.triggerAtMillis),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = when (alarm.state) {
                AlarmState.PENDING -> "Scheduled"
                AlarmState.FIRED -> "Rang"
                AlarmState.CANCELLED -> "Cancelled"
                AlarmState.MISSED -> "Missed"
            },
            style = MaterialTheme.typography.labelMedium,
            color = when (alarm.state) {
                AlarmState.PENDING -> MaterialTheme.colorScheme.primary
                AlarmState.FIRED -> MaterialTheme.colorScheme.onSurfaceVariant
                AlarmState.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                AlarmState.MISSED -> MaterialTheme.colorScheme.error
            },
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun HistoryRow(change: StatusChange) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (change.fromStatus != null) {
                Text(
                    text = change.fromStatus.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "  ->  ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = change.toStatus.label,
                style = MaterialTheme.typography.bodyMedium,
                color = change.toStatus.accent(),
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = Dates.full(change.changedAt),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (change.note != null) {
            Text(
                text = change.note,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

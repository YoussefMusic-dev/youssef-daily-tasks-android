package com.youssef.dailytasks.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.youssef.dailytasks.data.Task
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.ui.components.AlarmHealthBanner
import com.youssef.dailytasks.ui.components.EmptySection
import com.youssef.dailytasks.ui.components.SectionHeader
import com.youssef.dailytasks.ui.components.StatTile
import com.youssef.dailytasks.ui.components.TaskCard
import com.youssef.dailytasks.util.AlarmHealth
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardRoute(
    viewModel: AppViewModel,
    onOpenTask: (Long) -> Unit,
    onNewTask: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val counts by viewModel.counts.collectAsStateWithLifecycle()
    val nextAlarms by viewModel.nextAlarms.collectAsStateWithLifecycle()
    val health by viewModel.health.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
        viewModel.refreshHealth()
        onPauseOrDispose { }
    }

    DashboardScreen(
        tasks = tasks,
        counts = counts,
        nextAlarms = nextAlarms,
        health = health,
        onOpenTask = onOpenTask,
        onNewTask = onNewTask,
        onOpenSettings = onOpenSettings
    )
}

@Composable
fun DashboardScreen(
    tasks: List<Task>,
    counts: Map<TaskStatus, Int>,
    nextAlarms: Map<Long, Long>,
    health: AlarmHealth,
    onOpenTask: (Long) -> Unit,
    onNewTask: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val today = remember { LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault())) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewTask,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New task") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Youssef Daily Tasks",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = today,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskStatus.entries.forEach { status ->
                        StatTile(
                            status = status,
                            count = counts[status] ?: 0,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (health.problemCount > 0) {
                item {
                    Spacer(Modifier.height(14.dp))
                    AlarmHealthBanner(health = health, onFix = onOpenSettings)
                }
            }

            TaskStatus.entries.forEach { status ->
                val sectionTasks = tasks.filter { it.status == status }
                item(key = "header-${status.name}") {
                    SectionHeader(status = status, count = sectionTasks.size)
                }
                if (sectionTasks.isEmpty()) {
                    item(key = "empty-${status.name}") {
                        EmptySection(status)
                    }
                } else {
                    items(sectionTasks, key = { "${status.name}-${it.id}" }) { task ->
                        TaskCard(
                            task = task,
                            nextAlarm = nextAlarms[task.id],
                            onClick = { onOpenTask(task.id) }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            item {
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Everything stays saved, in every status. Nothing is deleted automatically.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

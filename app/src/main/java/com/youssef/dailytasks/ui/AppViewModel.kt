package com.youssef.dailytasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.youssef.dailytasks.AppContainer
import com.youssef.dailytasks.alarm.ReminderCoordinator
import com.youssef.dailytasks.data.AlarmSettings
import com.youssef.dailytasks.data.ScheduledAlarm
import com.youssef.dailytasks.data.SettingsRepository
import com.youssef.dailytasks.data.StatusChange
import com.youssef.dailytasks.data.Task
import com.youssef.dailytasks.data.TaskDraft
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.util.AlarmHealth
import com.youssef.dailytasks.util.AlarmPermissions
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn

data class SaveOutcome(
    val taskId: Long,
    val scheduled: Int,
    val skippedInPast: Int,
    val exactAlarms: Boolean
)

class AppViewModel(private val container: AppContainer) : ViewModel() {

    val tasks: StateFlow<List<Task>> = container.repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val counts: StateFlow<Map<TaskStatus, Int>> = container.repository.observeCounts()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            TaskStatus.entries.associateWith { 0 }
        )

    val nextAlarms: StateFlow<Map<Long, Long>> = container.repository.observeNextAlarms()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val settings: StateFlow<AlarmSettings> = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlarmSettings())

    private val _health = MutableStateFlow(AlarmPermissions.health(container.context))
    val health: StateFlow<AlarmHealth> = _health.asStateFlow()

    fun refreshHealth() {
        _health.value = AlarmPermissions.health(container.context)
    }

    fun observeTask(taskId: Long): Flow<Task?> = container.repository.observeTask(taskId)

    fun observeHistory(taskId: Long): Flow<List<StatusChange>> =
        container.repository.observeHistory(taskId)

    fun observeAlarms(taskId: Long): Flow<List<ScheduledAlarm>> =
        container.repository.observeAlarms(taskId)

    suspend fun loadTask(taskId: Long): Task? = container.repository.getTask(taskId)

    suspend fun save(taskId: Long?, draft: TaskDraft): SaveOutcome {
        val id = if (taskId == null) {
            container.repository.create(draft)
        } else {
            container.repository.update(taskId, draft)
            taskId
        }
        val saved = container.repository.getTask(id)
        val plan = if (saved != null) {
            container.coordinator.syncForTask(saved)
        } else {
            ReminderCoordinator.PlanResult(emptyList(), 0)
        }
        return SaveOutcome(
            taskId = id,
            scheduled = plan.scheduled.size,
            skippedInPast = plan.skippedInPast,
            exactAlarms = container.scheduler.canScheduleExact()
        )
    }

    suspend fun changeStatus(taskId: Long, status: TaskStatus) {
        val saved = container.repository.changeStatus(taskId, status)
        container.coordinator.syncForTask(saved)
    }

    suspend fun deleteTask(taskId: Long) {
        container.coordinator.cancelPending(taskId)
        container.repository.deletePermanently(taskId)
    }

    suspend fun settingsRepository(): SettingsRepository = container.settings

    fun canScheduleExact(): Boolean = container.scheduler.canScheduleExact()

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { AppViewModel(container) }
        }
    }
}

package com.youssef.dailytasks.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC, id DESC")
    fun observeAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun observeTask(taskId: Long): Flow<Task?>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTask(taskId: Long): Task?

    @Insert
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskRow(taskId: Long)

    @Query("SELECT status, COUNT(*) AS count FROM tasks GROUP BY status")
    fun observeStatusCounts(): Flow<List<StatusCount>>

    @Query("SELECT COUNT(*) FROM tasks")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM status_changes WHERE taskId = :taskId ORDER BY changedAt ASC, id ASC")
    fun observeStatusChanges(taskId: Long): Flow<List<StatusChange>>

    @Query("SELECT * FROM status_changes ORDER BY changedAt DESC, id DESC LIMIT :limit")
    fun observeRecentStatusChanges(limit: Int): Flow<List<StatusChange>>

    @Query("SELECT * FROM status_changes WHERE taskId = :taskId ORDER BY changedAt ASC, id ASC")
    suspend fun getStatusChanges(taskId: Long): List<StatusChange>

    @Insert
    suspend fun insertStatusChange(change: StatusChange): Long

    @Query("DELETE FROM status_changes WHERE taskId = :taskId")
    suspend fun deleteStatusChangesForTask(taskId: Long)

    @Insert
    suspend fun insertAlarms(alarms: List<ScheduledAlarm>): List<Long>

    @Insert
    suspend fun insertAlarm(alarm: ScheduledAlarm): Long

    @Query("SELECT * FROM scheduled_alarms WHERE id = :alarmId")
    suspend fun getAlarm(alarmId: Long): ScheduledAlarm?

    @Query("SELECT * FROM scheduled_alarms WHERE taskId = :taskId AND state = 'PENDING' ORDER BY triggerAtMillis ASC")
    suspend fun getPendingAlarms(taskId: Long): List<ScheduledAlarm>

    @Query("SELECT * FROM scheduled_alarms WHERE taskId = :taskId ORDER BY triggerAtMillis ASC")
    fun observeAlarmsForTask(taskId: Long): Flow<List<ScheduledAlarm>>

    @Query("SELECT * FROM scheduled_alarms WHERE state = 'PENDING' ORDER BY triggerAtMillis ASC")
    suspend fun getAllPendingAlarms(): List<ScheduledAlarm>

    @Query("SELECT * FROM scheduled_alarms WHERE state = 'PENDING' ORDER BY triggerAtMillis ASC")
    fun observeAllPendingAlarms(): Flow<List<ScheduledAlarm>>

    @Query(
        "SELECT taskId, MIN(triggerAtMillis) AS nextAt FROM scheduled_alarms " +
            "WHERE state = 'PENDING' GROUP BY taskId"
    )
    fun observeNextAlarms(): Flow<List<NextAlarm>>

    @Query("UPDATE scheduled_alarms SET state = :state, firedAtMillis = :firedAt WHERE id = :alarmId")
    suspend fun updateAlarmState(alarmId: Long, state: AlarmState, firedAt: Long?)

    @Query("UPDATE scheduled_alarms SET triggerAtMillis = :triggerAt WHERE id = :alarmId")
    suspend fun updateAlarmTrigger(alarmId: Long, triggerAt: Long)

    @Query("DELETE FROM scheduled_alarms WHERE taskId = :taskId AND state != 'FIRED'")
    suspend fun deleteUnfiredAlarmsForTask(taskId: Long)

    @Query("DELETE FROM scheduled_alarms WHERE taskId = :taskId")
    suspend fun deleteAllAlarmsForTask(taskId: Long)

    @Query("DELETE FROM scheduled_alarms WHERE id = :alarmId")
    suspend fun deleteAlarm(alarmId: Long)
}

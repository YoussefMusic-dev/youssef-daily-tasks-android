package com.youssef.dailytasks

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.youssef.dailytasks.alarm.AlarmSchedulerApi
import com.youssef.dailytasks.alarm.ReminderCoordinator
import com.youssef.dailytasks.data.AlarmKind
import com.youssef.dailytasks.data.AlarmState
import com.youssef.dailytasks.data.AlarmTimes
import com.youssef.dailytasks.data.AppDatabase
import com.youssef.dailytasks.data.ScheduledAlarm
import com.youssef.dailytasks.data.TaskDraft
import com.youssef.dailytasks.data.TaskRepository
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.data.TimeSource
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ReminderCoordinatorTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: TaskRepository
    private lateinit var coordinator: ReminderCoordinator
    private lateinit var scheduler: FakeScheduler
    private lateinit var time: FakeTime

    class FakeTime(var value: Long) : TimeSource {
        override fun now(): Long = value
    }

    class FakeScheduler : AlarmSchedulerApi {
        val scheduled = mutableListOf<ScheduledAlarm>()
        val cancelled = mutableListOf<Long>()
        var exact = true
        override fun canScheduleExact(): Boolean = exact
        override fun schedule(alarm: ScheduledAlarm, taskTitle: String) {
            scheduled += alarm
        }
        override fun cancel(alarmId: Long) {
            cancelled += alarmId
        }
    }

    private val now = 1_700_000_000_000L
    private val twoHours = AlarmTimes.INTERVAL_MILLIS

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        time = FakeTime(now)
        repository = TaskRepository(db, time)
        scheduler = FakeScheduler()
        coordinator = ReminderCoordinator(db.taskDao(), scheduler, time)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun taskWith(count: Int, firstAt: Long = now + 60_000L): Long =
        repository.create(
            TaskDraft(
                title = "Task $count",
                status = TaskStatus.IN_PROGRESS,
                reminderEnabled = true,
                reminderAtMillis = firstAt,
                repeatCount = count
            )
        )

    @Test
    fun `each allowed count schedules exactly that many alarms two hours apart`() = runTest {
        AlarmTimes.ALLOWED_COUNTS.forEach { count ->
            val id = taskWith(count)
            val task = repository.getTask(id)!!
            coordinator.syncForTask(task)

            val pending = db.taskDao().getPendingAlarms(id)
            assertEquals("count=$count", count, pending.size)
            assertEquals(now + 60_000L, pending.first().triggerAtMillis)
            pending.zipWithNext().forEach { (a, b) ->
                assertEquals("count=$count", twoHours, b.triggerAtMillis - a.triggerAtMillis)
            }
            assertEquals(count, scheduler.scheduled.count { it.taskId == id })
        }
    }

    @Test
    fun `syncing twice does not duplicate alarms`() = runTest {
        val id = taskWith(5)
        val task = repository.getTask(id)!!
        coordinator.syncForTask(task)
        coordinator.syncForTask(repository.getTask(id)!!)

        assertEquals(5, db.taskDao().getPendingAlarms(id).size)
    }

    @Test
    fun `completing a task cancels the remaining alarms`() = runTest {
        val id = taskWith(8)
        coordinator.syncForTask(repository.getTask(id)!!)
        assertEquals(8, db.taskDao().getPendingAlarms(id).size)

        val completed = repository.changeStatus(id, TaskStatus.COMPLETED)
        coordinator.syncForTask(completed)

        assertTrue(db.taskDao().getPendingAlarms(id).isEmpty())
        assertEquals(8, scheduler.cancelled.size)
    }

    @Test
    fun `marking a task fixed also cancels the remaining alarms`() = runTest {
        val id = taskWith(3)
        coordinator.syncForTask(repository.getTask(id)!!)

        val fixed = repository.changeStatus(id, TaskStatus.FIXED)
        coordinator.syncForTask(fixed)

        assertTrue(db.taskDao().getPendingAlarms(id).isEmpty())
    }

    @Test
    fun `not completed keeps its alarms`() = runTest {
        val id = taskWith(2)
        coordinator.syncForTask(repository.getTask(id)!!)

        val open = repository.changeStatus(id, TaskStatus.NOT_COMPLETED)
        coordinator.syncForTask(open)

        assertEquals(2, db.taskDao().getPendingAlarms(id).size)
    }

    @Test
    fun `alarms in the past are skipped instead of fired late`() = runTest {
        // Sequence is now-2h, now, now+2h. The first two are not in the future, so
        // only the third one is scheduled.
        val id = taskWith(3, firstAt = now - twoHours)
        val plan = coordinator.syncForTask(repository.getTask(id)!!)

        assertEquals("plan=$plan", 2, plan.skippedInPast)
        assertEquals("plan=$plan", 1, db.taskDao().getPendingAlarms(id).size)
    }

    @Test
    fun `snooze adds one alarm and a second snooze replaces it`() = runTest {
        val id = taskWith(2)
        val task = repository.getTask(id)!!

        coordinator.snooze(task, 10)
        time.value = now + 60_000L
        coordinator.snooze(task, 10)

        val snoozes = db.taskDao().getPendingAlarms(id).filter { it.kind == AlarmKind.SNOOZE }
        assertEquals(1, snoozes.size)
        assertEquals(time.value + 10 * 60_000L, snoozes.first().triggerAtMillis)
    }

    @Test
    fun `firing an alarm records it as fired and leaves the rest pending`() = runTest {
        val id = taskWith(3)
        coordinator.syncForTask(repository.getTask(id)!!)
        val first = db.taskDao().getPendingAlarms(id).first()

        coordinator.markFired(first.id, now + 61_000L)

        assertEquals(AlarmState.FIRED, db.taskDao().getAlarm(first.id)!!.state)
        assertEquals(2, db.taskDao().getPendingAlarms(id).size)
    }

    @Test
    fun `after a reboot future alarms are restored and stale ones marked missed`() = runTest {
        val id = taskWith(5)
        coordinator.syncForTask(repository.getTask(id)!!)

        // Phone off for a while: alarm 1 is long past, alarm 2 came due 30 minutes ago,
        // alarms 3 and 4 are still in the future.
        time.value = now + 60_000L + twoHours + 30 * 60_000L
        val report = coordinator.rescheduleAllAfterBoot()

        assertEquals("report=$report", 4, report.restored)
        assertEquals("report=$report", 1, report.missed)
    }

    @Test
    fun `a completed task is not resurrected by a reboot`() = runTest {
        val id = taskWith(2)
        coordinator.syncForTask(repository.getTask(id)!!)
        repository.changeStatus(id, TaskStatus.COMPLETED)
        time.value = now + 10_000L

        val report = coordinator.rescheduleAllAfterBoot()
        assertEquals(0, report.restored)
    }
}

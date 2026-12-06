package com.youssef.dailytasks

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.youssef.dailytasks.data.AppDatabase
import com.youssef.dailytasks.data.TaskDraft
import com.youssef.dailytasks.data.TaskRepository
import com.youssef.dailytasks.data.TaskStatus
import com.youssef.dailytasks.data.TimeSource
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TaskRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var time: FakeTime
    private lateinit var repository: TaskRepository

    class FakeTime(var value: Long) : TimeSource {
        override fun now(): Long = value
    }

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        time = FakeTime(1_000_000L)
        repository = TaskRepository(db, time)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `creating a task stamps creation, update and status time and writes the first history row`() = runTest {
        val id = repository.create(TaskDraft(title = "Pay the internet bill", status = TaskStatus.IN_PROGRESS))
        val task = repository.getTask(id)!!

        assertEquals(1_000_000L, task.createdAt)
        assertEquals(1_000_000L, task.updatedAt)
        assertEquals(1_000_000L, task.statusChangedAt)

        val history = repository.getHistory(id)
        assertEquals(1, history.size)
        assertEquals(null, history.first().fromStatus)
        assertEquals(TaskStatus.IN_PROGRESS, history.first().toStatus)
        assertEquals(1_000_000L, history.first().changedAt)
    }

    @Test
    fun `editing the title keeps the original creation date`() = runTest {
        val id = repository.create(TaskDraft(title = "Buy paint", status = TaskStatus.IN_PROGRESS))
        time.value = 5_000_000L

        repository.update(id, TaskDraft(title = "Buy white paint", notes = "Two litres", status = TaskStatus.IN_PROGRESS))
        val task = repository.getTask(id)!!

        assertEquals("Buy white paint", task.title)
        assertEquals(1_000_000L, task.createdAt)
        assertEquals(5_000_000L, task.updatedAt)
        assertEquals(1_000_000L, task.statusChangedAt)
    }

    @Test
    fun `editing without a status change adds no history row`() = runTest {
        val id = repository.create(TaskDraft(title = "Call the plumber"))
        time.value = 2_000_000L
        repository.update(id, TaskDraft(title = "Call the plumber tomorrow"))

        assertEquals(1, repository.getHistory(id).size)
    }

    @Test
    fun `changing the status appends history and never loses earlier rows`() = runTest {
        val id = repository.create(TaskDraft(title = "Fix the door", status = TaskStatus.IN_PROGRESS))

        time.value = 2_000_000L
        repository.update(id, TaskDraft(title = "Fix the door", status = TaskStatus.FIXED))
        time.value = 3_000_000L
        repository.changeStatus(id, TaskStatus.COMPLETED)

        val history = repository.getHistory(id)
        assertEquals(3, history.size)
        assertEquals(TaskStatus.FIXED, history[1].toStatus)
        assertEquals(TaskStatus.IN_PROGRESS, history[1].fromStatus)
        assertEquals(TaskStatus.COMPLETED, history[2].toStatus)

        val task = repository.getTask(id)!!
        assertEquals(TaskStatus.COMPLETED, task.status)
        assertEquals(3_000_000L, task.statusChangedAt)
        assertEquals(1_000_000L, task.createdAt)
    }

    @Test
    fun `tasks are counted per status and none of them disappear`() = runTest {
        repository.create(TaskDraft(title = "A", status = TaskStatus.IN_PROGRESS))
        repository.create(TaskDraft(title = "B", status = TaskStatus.COMPLETED))
        repository.create(TaskDraft(title = "C", status = TaskStatus.COMPLETED))
        repository.create(TaskDraft(title = "D", status = TaskStatus.FIXED))

        val counts = repository.observeCounts().first()
        assertEquals(1, counts[TaskStatus.IN_PROGRESS])
        assertEquals(2, counts[TaskStatus.COMPLETED])
        assertEquals(0, counts[TaskStatus.NOT_COMPLETED])
        assertEquals(1, counts[TaskStatus.FIXED])
        assertEquals(4, repository.observeTasks().first().size)
    }

    @Test
    fun `changing status moves the task between sections without touching anything else`() = runTest {
        val id = repository.create(TaskDraft(title = "Move me", status = TaskStatus.IN_PROGRESS))
        time.value = 9_000_000L
        repository.changeStatus(id, TaskStatus.NOT_COMPLETED)

        val inProgress = repository.observeTasks().first().filter { it.status == TaskStatus.IN_PROGRESS }
        val notCompleted = repository.observeTasks().first().filter { it.status == TaskStatus.NOT_COMPLETED }

        assertTrue(inProgress.isEmpty())
        assertEquals(1, notCompleted.size)
        assertEquals(id, notCompleted.first().id)
        assertEquals(1_000_000L, notCompleted.first().createdAt)
        assertNotEquals(0L, notCompleted.first().updatedAt)
    }

    @Test
    fun `reminder settings are saved with the task`() = runTest {
        val first = 2_000_000_000_000L
        val id = repository.create(
            TaskDraft(
                title = "Water the plants",
                status = TaskStatus.IN_PROGRESS,
                reminderEnabled = true,
                reminderAtMillis = first,
                repeatCount = 5
            )
        )
        val task = repository.getTask(id)!!
        assertEquals(true, task.reminderEnabled)
        assertEquals(first, task.reminderAtMillis)
        assertEquals(5, task.repeatCount)
    }

    @Test
    fun `an unsupported repeat count is stored as two`() = runTest {
        val id = repository.create(TaskDraft(title = "Odd count", repeatCount = 7))
        assertEquals(2, repository.getTask(id)!!.repeatCount)
    }
}

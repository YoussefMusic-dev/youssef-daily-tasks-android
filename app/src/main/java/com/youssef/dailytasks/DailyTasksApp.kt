package com.youssef.dailytasks

import android.app.Application
import android.content.Context
import com.youssef.dailytasks.alarm.AlarmNotifier
import com.youssef.dailytasks.alarm.AlarmScheduler
import com.youssef.dailytasks.alarm.AlarmSchedulerApi
import com.youssef.dailytasks.alarm.ReminderCoordinator
import com.youssef.dailytasks.data.AppDatabase
import com.youssef.dailytasks.data.SettingsRepository
import com.youssef.dailytasks.data.TaskRepository

/** Single wiring point. Small enough that a DI framework would be noise. */
class AppContainer(context: Context) {
    val context: Context = context.applicationContext
    private val appContext = this.context

    val database: AppDatabase = AppDatabase.get(appContext)
    val repository: TaskRepository = TaskRepository(database)
    val settings: SettingsRepository = SettingsRepository(appContext)
    val scheduler: AlarmSchedulerApi = AlarmScheduler(appContext)
    val coordinator: ReminderCoordinator = ReminderCoordinator(database.taskDao(), scheduler)
}

class DailyTasksApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        AlarmNotifier.ensureChannels(this)
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as DailyTasksApp).container

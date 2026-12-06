package com.youssef.dailytasks.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration

@Database(
    entities = [Task::class, StatusChange::class, ScheduledAlarm::class],
    version = AppDatabase.VERSION,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {
        /**
         * Version 1 is the first schema this app has ever had on Android: the earlier
         * product was a web app with no Room database, so there is nothing to migrate
         * from. From here on every schema change gets a real Migration, added to
         * [MIGRATIONS]; destructive fallback is deliberately not configured, so a
         * missing migration fails loudly instead of wiping the user's history.
         */
        const val VERSION = 1
        const val DATABASE_NAME = "youssef-tasks.db"

        val MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
                .addMigrations(*MIGRATIONS)
                .build()
    }
}

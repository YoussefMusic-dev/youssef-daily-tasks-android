package com.youssef.dailytasks.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter fun statusToString(value: TaskStatus?): String? = value?.name
    @TypeConverter fun stringToStatus(value: String?): TaskStatus? = value?.let { TaskStatus.fromStorage(it) }

    @TypeConverter fun alarmStateToString(value: AlarmState): String = value.name
    @TypeConverter fun stringToAlarmState(value: String): AlarmState = AlarmState.valueOf(value)

    @TypeConverter fun alarmKindToString(value: AlarmKind): String = value.name
    @TypeConverter fun stringToAlarmKind(value: String): AlarmKind = AlarmKind.valueOf(value)
}

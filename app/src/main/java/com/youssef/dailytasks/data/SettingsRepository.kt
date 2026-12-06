package com.youssef.dailytasks.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

data class AlarmSettings(
    val ringtoneUri: String? = null,
    val vibrationEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val raiseVolumeToMax: Boolean = true,
    val alarmExplainerSeen: Boolean = false
)

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "alarm_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val RINGTONE = stringPreferencesKey("ringtone_uri")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val SNOOZE = intPreferencesKey("snooze_minutes")
        val RAISE_VOLUME = booleanPreferencesKey("raise_volume_to_max")
        val EXPLAINER_SEEN = booleanPreferencesKey("alarm_explainer_seen")
    }

    val settings: Flow<AlarmSettings> = context.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            AlarmSettings(
                ringtoneUri = prefs[Keys.RINGTONE],
                vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
                snoozeMinutes = prefs[Keys.SNOOZE] ?: 10,
                raiseVolumeToMax = prefs[Keys.RAISE_VOLUME] ?: true,
                alarmExplainerSeen = prefs[Keys.EXPLAINER_SEEN] ?: false
            )
        }

    suspend fun current(): AlarmSettings = settings.first()

    suspend fun setRingtone(uri: String?) {
        context.settingsDataStore.edit { prefs ->
            if (uri == null) prefs.remove(Keys.RINGTONE) else prefs[Keys.RINGTONE] = uri
        }
    }

    suspend fun setVibration(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setSnoozeMinutes(minutes: Int) {
        context.settingsDataStore.edit { it[Keys.SNOOZE] = minutes.coerceIn(1, 60) }
    }

    suspend fun setRaiseVolumeToMax(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.RAISE_VOLUME] = enabled }
    }

    suspend fun markExplainerSeen() {
        context.settingsDataStore.edit { it[Keys.EXPLAINER_SEEN] = true }
    }
}

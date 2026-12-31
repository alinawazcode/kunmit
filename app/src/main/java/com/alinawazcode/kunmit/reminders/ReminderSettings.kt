package com.alinawazcode.kunmit.reminders

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.reminderDataStore by preferencesDataStore(name = "reminders")

data class ReminderPreferences(
    val dayEnabled: Boolean = false,
    val dayHour: Int = 13,
    val dayMinute: Int = 0,
    val nightEnabled: Boolean = false,
    val nightHour: Int = 20,
    val nightMinute: Int = 0,
)

class ReminderSettings(private val context: Context) {
    private val dayEnabled = booleanPreferencesKey("day_enabled")
    private val dayHour = intPreferencesKey("day_hour")
    private val dayMinute = intPreferencesKey("day_minute")
    private val nightEnabled = booleanPreferencesKey("night_enabled")
    private val nightHour = intPreferencesKey("night_hour")
    private val nightMinute = intPreferencesKey("night_minute")

    val preferences: Flow<ReminderPreferences> = context.reminderDataStore.data.map { data ->
        ReminderPreferences(
            dayEnabled = data[dayEnabled] ?: false,
            dayHour = data[dayHour] ?: 13,
            dayMinute = data[dayMinute] ?: 0,
            nightEnabled = data[nightEnabled] ?: false,
            nightHour = data[nightHour] ?: 20,
            nightMinute = data[nightMinute] ?: 0,
        )
    }

    suspend fun set(day: Boolean, enabled: Boolean, hour: Int, minute: Int) {
        require(hour in 0..23 && minute in 0..59)
        context.reminderDataStore.edit { data ->
            if (day) {
                data[dayEnabled] = enabled
                data[dayHour] = hour
                data[dayMinute] = minute
            } else {
                data[nightEnabled] = enabled
                data[nightHour] = hour
                data[nightMinute] = minute
            }
        }
    }
}

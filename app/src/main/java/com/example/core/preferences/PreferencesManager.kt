package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "jobtrack_prefs")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val reminderLeadDays: Set<Int> = setOf(2),
    val remindOnEventDay: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REMINDER_LEAD_DAYS = stringPreferencesKey("reminder_lead_days")
        val REMIND_ON_EVENT_DAY = booleanPreferencesKey("remind_on_event_day")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val leadDaysRaw = prefs[Keys.REMINDER_LEAD_DAYS] ?: "2"
        val leadDays = leadDaysRaw
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in setOf(1, 2, 3, 7) }
            .toSet()
            .ifEmpty { setOf(2) }

        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            reminderLeadDays = leadDays,
            remindOnEventDay = prefs[Keys.REMIND_ON_EVENT_DAY] ?: true,
            reminderHour = (prefs[Keys.REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59)
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun toggleLeadDay(day: Int) {
        if (day !in setOf(1, 2, 3, 7)) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.REMINDER_LEAD_DAYS] ?: "2")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in setOf(1, 2, 3, 7) }
                .toMutableSet()
            if (current.contains(day)) {
                if (current.size > 1) current.remove(day)
            } else {
                current.add(day)
            }
            prefs[Keys.REMINDER_LEAD_DAYS] = current.sorted().joinToString(",")
        }
    }

    suspend fun setRemindOnEventDay(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMIND_ON_EVENT_DAY] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }
}

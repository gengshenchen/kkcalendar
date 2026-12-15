package com.karl.kkcalendar.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.karl.kkcalendar.domain.model.AccentPreset
import com.karl.kkcalendar.domain.model.ThemeMode
import com.karl.kkcalendar.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kk_calendar_prefs")

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val START_MONDAY = booleanPreferencesKey("start_monday")
        val SHOW_WEEK_NUMBERS = booleanPreferencesKey("show_week_numbers")
        val SHOW_ALMANAC = booleanPreferencesKey("show_almanac")
        val AUTO_SYNC_HOLIDAYS = booleanPreferencesKey("auto_sync_holidays")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
        val LAST_SYNC_MESSAGE = stringPreferencesKey("last_sync_message")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            startMonday = prefs[Keys.START_MONDAY] ?: true,
            showWeekNumbers = prefs[Keys.SHOW_WEEK_NUMBERS] ?: false,
            showAlmanac = prefs[Keys.SHOW_ALMANAC] ?: true,
            autoSyncHolidays = prefs[Keys.AUTO_SYNC_HOLIDAYS] ?: true,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            accentPreset = prefs[Keys.ACCENT_PRESET]?.let {
                runCatching { AccentPreset.valueOf(it) }.getOrNull()
            } ?: AccentPreset.MORANDI
        )
    }

    val syncStatusFlow: Flow<Pair<Long, String>> = context.dataStore.data.map { prefs ->
        (prefs[Keys.LAST_SYNC_MILLIS] ?: 0L) to (prefs[Keys.LAST_SYNC_MESSAGE] ?: "")
    }

    suspend fun getPreferencesOnce(): UserPreferences = preferencesFlow.first()

    suspend fun getLastSyncMillis(): Long = context.dataStore.data.first()[Keys.LAST_SYNC_MILLIS] ?: 0L

    suspend fun setStartMonday(value: Boolean) {
        context.dataStore.edit { it[Keys.START_MONDAY] = value }
    }

    suspend fun setShowWeekNumbers(value: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_WEEK_NUMBERS] = value }
    }

    suspend fun setShowAlmanac(value: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ALMANAC] = value }
    }

    suspend fun setAutoSyncHolidays(value: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SYNC_HOLIDAYS] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.dataStore.edit { it[Keys.ACCENT_PRESET] = preset.name }
    }

    suspend fun recordSyncResult(millis: Long, message: String) {
        context.dataStore.edit {
            it[Keys.LAST_SYNC_MILLIS] = millis
            it[Keys.LAST_SYNC_MESSAGE] = message
        }
    }
}

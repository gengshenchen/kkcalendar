package com.karl.kkcalendar.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "statutory_holidays",
    indices = [Index(value = ["year"])]
)
data class StatutoryHolidayEntity(
    @PrimaryKey val dateIso: String,
    val year: Int,
    val name: String,
    val isOffDay: Boolean
)

@Entity(tableName = "custom_holiday_overrides")
data class CustomHolidayOverrideEntity(
    @PrimaryKey val dateIso: String,
    val markCode: String, // "REST", "WORK", "NONE"
    val note: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "holiday_sync_years")
data class HolidaySyncYearEntity(
    @PrimaryKey val year: Int,
    val source: String, // "BUILTIN" or "REMOTE"
    val syncedAtMillis: Long
)

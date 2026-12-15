package com.karl.kkcalendar.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderItem
import com.karl.kkcalendar.domain.reminder.ReminderType

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val type: String,
    val isLunar: Boolean,
    val year: Int,
    val monthValue: Int,
    val day: Int,
    val repeatYearly: Boolean,
    val advanceDays: Int,
    val advanceDaysCsv: String = "0",
    val notifyHour: Int,
    val notifyMinute: Int,
    val notifyEnabled: Boolean,
    val isAlarmMode: Boolean = false,
    val note: String,
    val createdAtMillis: Long
) {
    fun toDomain(): ReminderItem = ReminderItem(
        id = id,
        title = title,
        type = runCatching { ReminderType.valueOf(type) }.getOrDefault(ReminderType.BIRTHDAY),
        isLunar = isLunar,
        year = year,
        monthValue = monthValue,
        day = day,
        repeatYearly = repeatYearly,
        advanceDaysList = ReminderCalculator.parseAdvanceDaysCsv(advanceDaysCsv, advanceDays),
        notifyHour = notifyHour,
        notifyMinute = notifyMinute,
        notifyEnabled = notifyEnabled,
        isAlarmMode = isAlarmMode,
        note = note
    )

    companion object {
        fun fromDomain(item: ReminderItem, createdAtMillis: Long = System.currentTimeMillis()): ReminderEntity {
            val norm = item.normalizedAdvanceDays()
            return ReminderEntity(
                id = item.id,
                title = item.title.trim(),
                type = item.type.name,
                isLunar = item.isLunar,
                year = item.year,
                monthValue = item.monthValue,
                day = item.day,
                repeatYearly = item.repeatYearly,
                advanceDays = norm.firstOrNull() ?: 0,
                advanceDaysCsv = ReminderCalculator.encodeAdvanceDaysCsv(norm),
                notifyHour = item.notifyHour.coerceIn(0, 23),
                notifyMinute = item.notifyMinute.coerceIn(0, 59),
                notifyEnabled = item.notifyEnabled,
                isAlarmMode = item.isAlarmMode,
                note = item.note.trim(),
                createdAtMillis = createdAtMillis
            )
        }
    }
}

package com.karl.kkcalendar.domain.reminder

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.LocalDateTime

enum class ReminderType(val displayName: String) {
    BIRTHDAY("生日"),
    ANNIVERSARY("纪念日"),
    COUNTDOWN("倒数日")
}

@Immutable
data class ReminderItem(
    val id: Long = 0L,
    val title: String,
    val type: ReminderType = ReminderType.BIRTHDAY,
    val isLunar: Boolean = true,
    val year: Int = 0, // 0 表示不记录起始/出生年份（每年重复）
    val monthValue: Int = 1, // 1..12，农历闰月为负数 -1..-12
    val day: Int = 1,
    val repeatYearly: Boolean = true,
    /**
     * 支持多选 + 自定义任意提前天数（0=当天，1=提前1天，14=提前14天...，范围 0..365）。
     */
    val advanceDaysList: List<Int> = listOf(0),
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    val notifyEnabled: Boolean = true,
    /**
     * true = 闹钟强提醒模式（setAlarmClock 准点唤醒 + 持续响铃震动 + 全屏闹钟页 + 稍后10分钟）；
     * false = 标准通知栏单次提醒。
     */
    val isAlarmMode: Boolean = false,
    val note: String = ""
) {
    fun normalizedAdvanceDays(): List<Int> {
        return advanceDaysList
            .map { it.coerceIn(0, 365) }
            .distinct()
            .sortedDescending()
            .ifEmpty { listOf(0) }
    }
}

@Immutable
data class ReminderOccurrence(
    val reminder: ReminderItem,
    val nextDate: LocalDate,
    val daysUntil: Long,
    val dateRuleDisplay: String,
    val milestoneText: String?,
    val usedSmallMonthFallback: Boolean = false
)

@Immutable
data class ScheduledTrigger(
    val triggerDateTime: LocalDateTime,
    val occurrenceDate: LocalDate,
    val advanceDays: Int
)

package com.karl.kkcalendar.domain.calculator

import androidx.compose.runtime.Immutable
import com.karl.kkcalendar.domain.holiday.HolidayAnalytics
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Immutable
data class DateIntervalResult(
    val startDate: LocalDate,
    val endDate: LocalDate,
    val isReversed: Boolean,
    val diffDays: Long,
    val totalDays: Long,
    val weeks: Long,
    val remainingDays: Long,
    val workingDays: Int,
    val nonWorkingDays: Int,
    val statutoryRestDays: Int,
    val makeupWorkdays: Int,
    val regularWeekendDays: Int
)

/**
 * 日期间隔与真实工作日计算器（纯 Kotlin，自动结合法定节假日、调休补班与用户手动微调）。
 */
object DateIntervalCalculator {

    /**
     * 计算 start 到 end 之间的自然日与真实工作日明细。
     * @param inclusive true 表示统计闭区间 [start, end]；false 表示统计半开区间 (start, end]（不含起始当天）。
     */
    fun calculateInterval(
        start: LocalDate,
        end: LocalDate,
        holidays: Map<LocalDate, HolidayDayInfo>,
        inclusive: Boolean = true
    ): DateIntervalResult {
        val reversed = start.isAfter(end)
        val from = if (reversed) end else start
        val to = if (reversed) start else end

        val diffDays = ChronoUnit.DAYS.between(from, to)
        val totalDays = if (inclusive) diffDays + 1 else diffDays
        val weeks = totalDays / 7L
        val remainingDays = totalDays % 7L

        var workingDays = 0
        var nonWorkingDays = 0
        var statutoryRestDays = 0
        var makeupWorkdays = 0
        var regularWeekendDays = 0

        if (totalDays > 0L) {
            var cursor = if (inclusive) from else from.plusDays(1)
            while (!cursor.isAfter(to)) {
                val info = holidays[cursor]
                val isWeekend = cursor.dayOfWeek == DayOfWeek.SATURDAY || cursor.dayOfWeek == DayOfWeek.SUNDAY
                when (info?.mark) {
                    HolidayMark.REST -> {
                        nonWorkingDays++
                        statutoryRestDays++
                    }
                    HolidayMark.WORK -> {
                        workingDays++
                        if (isWeekend) makeupWorkdays++
                    }
                    else -> {
                        if (isWeekend) {
                            nonWorkingDays++
                            regularWeekendDays++
                        } else {
                            workingDays++
                        }
                    }
                }
                cursor = cursor.plusDays(1)
            }
        }

        return DateIntervalResult(
            startDate = from,
            endDate = to,
            isReversed = reversed,
            diffDays = diffDays,
            totalDays = totalDays,
            weeks = weeks,
            remainingDays = remainingDays,
            workingDays = workingDays,
            nonWorkingDays = nonWorkingDays,
            statutoryRestDays = statutoryRestDays,
            makeupWorkdays = makeupWorkdays,
            regularWeekendDays = regularWeekendDays
        )
    }

    /**
     * 从 baseDate 向前或向后推算 N 个真实工作日（跳过周末与法定放假，计入调休补班）。
     */
    fun offsetByWorkingDays(
        baseDate: LocalDate,
        offsetWorkdays: Int,
        holidays: Map<LocalDate, HolidayDayInfo>
    ): LocalDate {
        if (offsetWorkdays == 0) return baseDate
        val step = if (offsetWorkdays > 0) 1L else -1L
        var remaining = kotlin.math.abs(offsetWorkdays)
        var cursor = baseDate
        var guard = 0
        val maxGuard = remaining * 5 + 366
        while (remaining > 0 && guard < maxGuard) {
            cursor = cursor.plusDays(step)
            if (!HolidayAnalytics.isNonWorkingDay(cursor, holidays)) {
                remaining--
            }
            guard++
        }
        return cursor
    }
}

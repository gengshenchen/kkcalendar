package com.karl.kkcalendar.domain.reminder

import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.tyme.lunar.LunarDay
import com.tyme.lunar.LunarMonth
import com.tyme.lunar.LunarYear
import com.tyme.solar.SolarDay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * 农历生日 / 纪念日 / 倒数日计算引擎（纯 Kotlin，100% 离线可单测）。
 *
 * 关键边界兼容：
 * 1. 农历三十在 29 天小月自动顺应为廿九（例如腊月三十除夕）；
 * 2. 农历闰月生日在无该闰月的年份自动回退至对应正序月份；
 * 3. 公历 2 月 29 日在平年自动回退至 2 月 28 日；
 * 4. 自动跨农历年边界检索，杜绝腊月/正月跨公历年算错一年；
 * 5. 多档提前提醒（如提前 7 天 + 提前 1 天 + 当天）精确按时间顺序逐次触发。
 */
object ReminderCalculator {

    private val lunarMonthNames = mapOf(
        1 to "正月", 2 to "二月", 3 to "三月", 4 to "四月",
        5 to "五月", 6 to "六月", 7 to "七月", 8 to "八月",
        9 to "九月", 10 to "十月", 11 to "冬月", 12 to "腊月"
    )

    private val lunarDayNames = listOf(
        "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
        "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
        "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
    )

    fun computeOccurrence(
        reminder: ReminderItem,
        today: LocalDate
    ): ReminderOccurrence {
        val ruleText = formatRuleDisplay(reminder)

        if (!reminder.repeatYearly) {
            val targetYear = if (reminder.year > 0) reminder.year else today.year
            val (targetSolar, fallback) = resolveDateForYear(
                isLunar = reminder.isLunar,
                targetYear = targetYear,
                monthValue = reminder.monthValue,
                day = reminder.day
            )
            val diff = ChronoUnit.DAYS.between(today, targetSolar)
            return ReminderOccurrence(
                reminder = reminder,
                nextDate = targetSolar,
                daysUntil = diff,
                dateRuleDisplay = ruleText,
                milestoneText = null,
                usedSmallMonthFallback = fallback
            )
        }

        // 每年重复：搜索距离 today 最近且 >= today 的发生日
        val candidateYears = if (reminder.isLunar) {
            val todayLunarYear = SolarDay.fromYmd(today.year, today.monthValue, today.dayOfMonth)
                .lunarDay.lunarMonth.lunarYear.year
            listOf(todayLunarYear - 1, todayLunarYear, todayLunarYear + 1, todayLunarYear + 2)
        } else {
            listOf(today.year, today.year + 1)
        }

        var chosenDate: LocalDate? = null
        var chosenOccurYear = today.year
        var chosenFallback = false

        for (yr in candidateYears) {
            if (yr < TymeCalendarEngine.MIN_YEAR || yr > TymeCalendarEngine.MAX_YEAR) continue
            val (solar, fallback) = resolveDateForYear(
                isLunar = reminder.isLunar,
                targetYear = yr,
                monthValue = reminder.monthValue,
                day = reminder.day
            )
            if (!solar.isBefore(today)) {
                chosenDate = solar
                chosenOccurYear = yr
                chosenFallback = fallback
                break
            }
        }

        val finalDate = chosenDate ?: today
        val daysUntil = ChronoUnit.DAYS.between(today, finalDate)
        val milestone = if (reminder.year > 0 && chosenOccurYear >= reminder.year) {
            val span = chosenOccurYear - reminder.year
            when {
                span <= 0 -> null
                reminder.type == ReminderType.BIRTHDAY -> "${span} 岁生日"
                reminder.type == ReminderType.ANNIVERSARY -> "第 ${span} 周年"
                else -> "第 ${span} 年"
            }
        } else {
            null
        }

        return ReminderOccurrence(
            reminder = reminder,
            nextDate = finalDate,
            daysUntil = daysUntil,
            dateRuleDisplay = ruleText,
            milestoneText = milestone,
            usedSmallMonthFallback = chosenFallback
        )
    }

    /**
     * 精确计算下一次应当触发提醒的完整时刻（支持多档提前天数 + 精确时分 + 跨周期自动衔接）。
     * 返回严格大于 now 的最早一次 ScheduledTrigger；若一次性事件全部触发时刻均已过期则返回 null。
     */
    fun computeNextTrigger(
        reminder: ReminderItem,
        now: LocalDateTime
    ): ScheduledTrigger? {
        if (!reminder.notifyEnabled) return null

        val today = now.toLocalDate()
        val notifyTime = LocalTime.of(
            reminder.notifyHour.coerceIn(0, 23),
            reminder.notifyMinute.coerceIn(0, 59)
        )
        val advanceDays = reminder.normalizedAdvanceDays()

        val occurrenceDates = buildList {
            val firstOcc = computeOccurrence(reminder, today)
            add(firstOcc.nextDate)
            if (reminder.repeatYearly) {
                // 加入下一个周期的发生日，确保当前周期所有提醒均已过时无缝衔接明年
                val nextCycleOcc = computeOccurrence(reminder, firstOcc.nextDate.plusDays(1))
                if (nextCycleOcc.nextDate != firstOcc.nextDate) {
                    add(nextCycleOcc.nextDate)
                }
            }
        }

        val candidates = mutableListOf<ScheduledTrigger>()
        for (occDate in occurrenceDates) {
            for (adv in advanceDays) {
                val triggerDate = occDate.minusDays(adv.toLong())
                val triggerDt = LocalDateTime.of(triggerDate, notifyTime)
                if (triggerDt.isAfter(now)) {
                    candidates.add(
                        ScheduledTrigger(
                            triggerDateTime = triggerDt,
                            occurrenceDate = occDate,
                            advanceDays = adv
                        )
                    )
                }
            }
        }

        return candidates.minByOrNull { it.triggerDateTime }
    }

    /**
     * 判断某天是否命中某条提醒（用于月历标点 & 当日详情卡展示）。
     */
    fun matchesDate(reminder: ReminderItem, date: LocalDate): Boolean {
        if (!reminder.repeatYearly) {
            val targetYear = if (reminder.year > 0) reminder.year else date.year
            val (resolved, _) = resolveDateForYear(
                isLunar = reminder.isLunar,
                targetYear = targetYear,
                monthValue = reminder.monthValue,
                day = reminder.day
            )
            return resolved == date
        }

        return if (!reminder.isLunar) {
            val (resolved, _) = resolveDateForYear(
                isLunar = false,
                targetYear = date.year,
                monthValue = reminder.monthValue,
                day = reminder.day
            )
            resolved == date
        } else {
            val lunar = SolarDay.fromYmd(date.year, date.monthValue, date.dayOfMonth).lunarDay
            val lunarYear = lunar.lunarMonth.lunarYear.year
            val (resolved, _) = resolveDateForYear(
                isLunar = true,
                targetYear = lunarYear,
                monthValue = reminder.monthValue,
                day = reminder.day
            )
            resolved == date
        }
    }

    fun findDatesWithReminders(
        reminders: List<ReminderItem>,
        dates: List<LocalDate>
    ): Set<LocalDate> {
        if (reminders.isEmpty() || dates.isEmpty()) return emptySet()
        val result = HashSet<LocalDate>()
        for (d in dates) {
            if (reminders.any { matchesDate(it, d) }) {
                result.add(d)
            }
        }
        return result
    }

    fun formatRuleDisplay(reminder: ReminderItem): String {
        val prefix = when {
            reminder.repeatYearly && reminder.isLunar -> "每年农历 "
            reminder.repeatYearly && !reminder.isLunar -> "每年公历 "
            !reminder.repeatYearly && reminder.isLunar -> {
                if (reminder.year > 0) "农历 ${reminder.year}年" else "农历 "
            }
            else -> {
                if (reminder.year > 0) "${reminder.year}年" else ""
            }
        }
        return if (reminder.isLunar) {
            val isLeap = reminder.monthValue < 0
            val absM = kotlin.math.abs(reminder.monthValue).coerceIn(1, 12)
            val mText = (if (isLeap) "闰" else "") + (lunarMonthNames[absM] ?: "${absM}月")
            val dText = lunarDayNames.getOrElse(reminder.day - 1) { "${reminder.day}日" }
            "$prefix$mText$dText"
        } else {
            "$prefix${reminder.monthValue}月${reminder.day}日"
        }
    }

    fun formatAdvanceDaysSummary(advanceDays: List<Int>): String {
        val sorted = advanceDays.map { it.coerceIn(0, 365) }.distinct().sortedDescending()
            .ifEmpty { listOf(0) }
        return sorted.joinToString("、") { d ->
            if (d == 0) "当天" else "提前${d}天"
        }
    }

    fun parseAdvanceDaysCsv(csv: String, legacyAdvanceDays: Int = 0): List<Int> {
        val parsed = csv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..365 }
            .distinct()
            .sortedDescending()
        if (parsed.isNotEmpty()) return parsed
        return if (legacyAdvanceDays > 0) listOf(legacyAdvanceDays, 0) else listOf(0)
    }

    fun encodeAdvanceDaysCsv(days: List<Int>): String {
        return days.map { it.coerceIn(0, 365) }
            .distinct()
            .sortedDescending()
            .ifEmpty { listOf(0) }
            .joinToString(",")
    }

    private fun resolveDateForYear(
        isLunar: Boolean,
        targetYear: Int,
        monthValue: Int,
        day: Int
    ): Pair<LocalDate, Boolean> {
        val safeYear = targetYear.coerceIn(TymeCalendarEngine.MIN_YEAR, TymeCalendarEngine.MAX_YEAR)
        if (!isLunar) {
            val m = monthValue.coerceIn(1, 12)
            val maxDay = YearMonth.of(safeYear, m).lengthOfMonth()
            val clampedDay = day.coerceIn(1, maxDay)
            return LocalDate.of(safeYear, m, clampedDay) to (clampedDay != day)
        }

        val ly = LunarYear.fromYear(safeYear)
        val absMonth = kotlin.math.abs(monthValue).coerceIn(1, 12)
        val effectiveMonthValue = if (monthValue < 0 && ly.leapMonth == absMonth) {
            monthValue
        } else {
            absMonth
        }
        val lunarMonth = LunarMonth.fromYm(safeYear, effectiveMonthValue)
        val maxDay = lunarMonth.dayCount
        val clampedDay = day.coerceIn(1, maxDay)
        val solar = LunarDay.fromYmd(safeYear, effectiveMonthValue, clampedDay).solarDay
        return LocalDate.of(solar.year, solar.month, solar.day) to (clampedDay != day)
    }
}

package com.karl.kkcalendar.domain.holiday

import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayGroupModel
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.LeaveSuggestion
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * 法定节假日分组、下个假期倒计时与自动「拼假攻略」算法（纯 Kotlin，可完整单测）。
 */
object HolidayAnalytics {

    /**
     * 将原始按天的节假日表聚合为年度「假期卡片列表」（如 元旦、春节、清明节...），
     * 并自动计算补班日、倒计时和拼假攻略。
     */
    fun buildHolidayGroupsForYear(
        year: Int,
        allHolidays: Map<LocalDate, HolidayDayInfo>,
        today: LocalDate
    ): List<HolidayGroupModel> {
        // 仅聚焦法定节假日（跳过纯自定义标注，但在判断工作日/休息日时使用全量 map）
        val yearEntries = allHolidays.values
            .filter { !it.isCustom }
            .filter {
                it.date.year == year ||
                    // 跨年元旦/除夕处理：归属目标年的元旦（如前一年 12/31 放元旦）或春节
                    (it.date.year == year - 1 && it.date.monthValue == 12 && it.name == "元旦") ||
                    (it.date.year == year + 1 && it.date.monthValue == 1 && it.date.dayOfMonth <= 3 && it.name == "元旦" &&
                        allHolidays[LocalDate.of(year, 12, 31)]?.name == "元旦")
            }
            .sortedBy { it.date }

        // 按节日名称分组，但注意同一年若出现两个「元旦」段（年初与年末），按日期间隔 > 15 天拆段
        val rawGroups = mutableListOf<Pair<String, MutableList<HolidayDayInfo>>>()
        for (entry in yearEntries) {
            val matching = rawGroups.lastOrNull { (gName, list) ->
                gName == entry.name &&
                    ChronoUnit.DAYS.between(list.last().date, entry.date) <= 20
            }
            if (matching != null) {
                matching.second.add(entry)
            } else {
                rawGroups.add(entry.name to mutableListOf(entry))
            }
        }

        return rawGroups.mapNotNull { (name, items) ->
            val offDays = items.filter { it.mark == HolidayMark.REST }.map { it.date }.sorted()
            if (offDays.isEmpty()) return@mapNotNull null

            // 如果跨年元旦主假期属于下一年（例如 12 月 30-31 归下一年元旦），归在主假期所在年
            val primaryStart = offDays.first()
            val primaryEnd = offDays.last()
            if (primaryStart.year != year && primaryEnd.year != year) return@mapNotNull null
            // 若 12/31 是次年元旦的第一天且 1/1~1/2 在次年，避免在当年重复显示为「元旦」
            if (primaryStart.year == year && primaryEnd.year == year + 1 && name == "元旦") {
                return@mapNotNull null
            }

            val makeupWorkdays = items
                .filter { it.mark == HolidayMark.WORK }
                .map { it.date }
                .sorted()

            val totalOffDays = (ChronoUnit.DAYS.between(primaryStart, primaryEnd) + 1).toInt()
            val isOngoing = !today.isBefore(primaryStart) && !today.isAfter(primaryEnd)
            val ongoingDayIndex = if (isOngoing) {
                (ChronoUnit.DAYS.between(primaryStart, today) + 1).toInt()
            } else {
                0
            }
            val daysUntil = when {
                isOngoing -> 0L
                today.isBefore(primaryStart) -> ChronoUnit.DAYS.between(today, primaryStart)
                else -> null
            }

            val leaveSuggestion = computeLeaveSuggestion(
                holidayStart = primaryStart,
                holidayEnd = primaryEnd,
                allHolidays = allHolidays
            )

            HolidayGroupModel(
                name = name,
                startDate = primaryStart,
                endDate = primaryEnd,
                totalOffDays = totalOffDays,
                makeupWorkdays = makeupWorkdays,
                daysUntil = daysUntil,
                isOngoing = isOngoing,
                ongoingDayIndex = ongoingDayIndex,
                leaveSuggestion = leaveSuggestion
            )
        }.sortedBy { it.startDate }
    }

    /**
     * 获取距离 today 最近的「正在进行中」或「即将到来」的法定节假日（自动跨年查找次年元旦/春节）。
     */
    fun findNextHoliday(
        allHolidays: Map<LocalDate, HolidayDayInfo>,
        today: LocalDate
    ): HolidayGroupModel? {
        val candidates = buildHolidayGroupsForYear(today.year, allHolidays, today) +
            buildHolidayGroupsForYear(today.year + 1, allHolidays, today)
        return candidates
            .filter { it.isOngoing || (it.daysUntil != null && it.daysUntil > 0L) }
            .minByOrNull { it.daysUntil ?: Long.MAX_VALUE }
    }

    /**
     * 判断某天是否为「非工作日」（法定休假 或 未被调休补班的周末）。
     */
    fun isNonWorkingDay(date: LocalDate, allHolidays: Map<LocalDate, HolidayDayInfo>): Boolean {
        val info = allHolidays[date]
        return when (info?.mark) {
            HolidayMark.REST -> true
            HolidayMark.WORK -> false
            else -> date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
        }
    }

    /**
     * 自动推算「拼假攻略」：
     * 尝试在假期前或假期后请 1~4 天年假，以桥接邻近周末或假期。
     * 仅当请假能真正「桥接」至少 2 天额外免费休息日（即总连休 >= 原连休 + 请假天数 + 2）时推荐。
     */
    fun computeLeaveSuggestion(
        holidayStart: LocalDate,
        holidayEnd: LocalDate,
        allHolidays: Map<LocalDate, HolidayDayInfo>,
        maxLeaveDays: Int = 4
    ): LeaveSuggestion? {
        // 先把原假期向前后扩展覆盖紧邻的自然非工作日（以防数据未包含紧邻周末）
        var baseStart = holidayStart
        while (isNonWorkingDay(baseStart.minusDays(1), allHolidays)) {
            baseStart = baseStart.minusDays(1)
        }
        var baseEnd = holidayEnd
        while (isNonWorkingDay(baseEnd.plusDays(1), allHolidays)) {
            baseEnd = baseEnd.plusDays(1)
        }
        val baseTotal = (ChronoUnit.DAYS.between(baseStart, baseEnd) + 1).toInt()

        val options = mutableListOf<LeaveSuggestion>()

        // 方向 1：节前请假（向前吃掉工作日直到碰到下一个非工作日块）
        evaluateDirection(
            baseStart = baseStart,
            baseEnd = baseEnd,
            baseTotal = baseTotal,
            forward = false,
            allHolidays = allHolidays,
            maxLeaveDays = maxLeaveDays
        )?.let { options.add(it) }

        // 方向 2：节后请假（向后吃掉工作日直到碰到下一个非工作日块）
        evaluateDirection(
            baseStart = baseStart,
            baseEnd = baseEnd,
            baseTotal = baseTotal,
            forward = true,
            allHolidays = allHolidays,
            maxLeaveDays = maxLeaveDays
        )?.let { options.add(it) }

        if (options.isEmpty()) return null

        // 优先杠杆率最高（额外赚得休息天数 / 请假天数），相同时优先请假天数更少的方案
        return options.sortedWith(
            compareByDescending<LeaveSuggestion> {
                val extraFree = it.combinedTotalDays - baseTotal - it.takeLeaveDates.size
                extraFree.toDouble() / it.takeLeaveDates.size.toDouble()
            }.thenBy { it.takeLeaveDates.size }
                .thenByDescending { it.combinedTotalDays }
        ).first()
    }

    private fun evaluateDirection(
        baseStart: LocalDate,
        baseEnd: LocalDate,
        baseTotal: Int,
        forward: Boolean,
        allHolidays: Map<LocalDate, HolidayDayInfo>,
        maxLeaveDays: Int
    ): LeaveSuggestion? {
        val leaveDates = mutableListOf<LocalDate>()
        var cursor = if (forward) baseEnd.plusDays(1) else baseStart.minusDays(1)

        // 收集连续的工作日
        while (!isNonWorkingDay(cursor, allHolidays) && leaveDates.size <= maxLeaveDays) {
            leaveDates.add(cursor)
            cursor = if (forward) cursor.plusDays(1) else cursor.minusDays(1)
        }

        if (leaveDates.isEmpty() || leaveDates.size > maxLeaveDays) return null

        // 继续走完紧接着连接的非工作日块（例如周末）
        var extraFreeCount = 0
        while (isNonWorkingDay(cursor, allHolidays) && extraFreeCount < 14) {
            extraFreeCount++
            cursor = if (forward) cursor.plusDays(1) else cursor.minusDays(1)
        }

        // 必须至少桥接到 2 天免费休息日才值得拼假
        if (extraFreeCount < 2) return null

        val sortedLeaves = leaveDates.sorted()
        val combinedStart = if (forward) baseStart else cursor.plusDays(1)
        val combinedEnd = if (forward) cursor.minusDays(1) else baseEnd
        val combinedTotal = (ChronoUnit.DAYS.between(combinedStart, combinedEnd) + 1).toInt()
        if (combinedTotal < baseTotal + sortedLeaves.size + 2) return null

        val leaveRangeText = if (sortedLeaves.size == 1) {
            formatShortDate(sortedLeaves.first())
        } else {
            "${formatShortDate(sortedLeaves.first())}-${formatShortDate(sortedLeaves.last())}"
        }
        val summary = "请 ${sortedLeaves.size} 天年假（$leaveRangeText），可连休 $combinedTotal 天"

        return LeaveSuggestion(
            takeLeaveDates = sortedLeaves,
            combinedStart = combinedStart,
            combinedEnd = combinedEnd,
            combinedTotalDays = combinedTotal,
            summaryText = summary
        )
    }

    private fun formatShortDate(date: LocalDate): String = "${date.monthValue}/${date.dayOfMonth}"
}

package com.karl.kkcalendar.domain.engine

import com.karl.kkcalendar.domain.model.AlmanacDetailModel
import com.karl.kkcalendar.domain.model.AlmanacHourModel
import com.karl.kkcalendar.domain.model.AlmanacSummary
import com.karl.kkcalendar.domain.model.DayCellModel
import com.karl.kkcalendar.domain.model.DayDetailModel
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.LunarLabelType
import com.karl.kkcalendar.domain.model.MonthGridModel
import com.karl.kkcalendar.domain.model.WeekRowModel
import com.tyme.lunar.LunarDay
import com.tyme.lunar.LunarMonth
import com.tyme.lunar.LunarYear
import com.tyme.sixtycycle.SixtyCycleHour
import com.tyme.solar.SolarDay
import com.tyme.solar.SolarTime
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.WeekFields

/**
 * 纯离线中国历法与老黄历计算引擎（基于 MIT 开源 tyme4j 1.5.5）。
 * 无任何 Android 框架依赖，线程安全，便于单元测试与高性能缓存。
 */
class TymeCalendarEngine {

    private val weekDayNames = mapOf(
        DayOfWeek.MONDAY to "星期一",
        DayOfWeek.TUESDAY to "星期二",
        DayOfWeek.WEDNESDAY to "星期三",
        DayOfWeek.THURSDAY to "星期四",
        DayOfWeek.FRIDAY to "星期五",
        DayOfWeek.SATURDAY to "星期六",
        DayOfWeek.SUNDAY to "星期日"
    )

    private val extraSolarFestivals = mapOf(
        (1 to 1) to "元旦",
        (2 to 14) to "情人节",
        (3 to 8) to "妇女节",
        (3 to 12) to "植树节",
        (3 to 15) to "消费者日",
        (4 to 1) to "愚人节",
        (5 to 1) to "劳动节",
        (5 to 4) to "青年节",
        (5 to 12) to "护士节",
        (6 to 1) to "儿童节",
        (7 to 1) to "建党节",
        (8 to 1) to "建军节",
        (9 to 10) to "教师节",
        (10 to 1) to "国庆节",
        (10 to 31) to "万圣夜",
        (12 to 13) to "国家公祭日",
        (12 to 24) to "平安夜",
        (12 to 25) to "圣诞节"
    )

    private val extraLunarFestivals = mapOf(
        (1 to 1) to "春节",
        (1 to 15) to "元宵节",
        (2 to 2) to "龙抬头",
        (5 to 5) to "端午节",
        (7 to 7) to "七夕节",
        (7 to 15) to "中元节",
        (8 to 15) to "中秋节",
        (9 to 9) to "重阳节",
        (10 to 1) to "寒衣节",
        (10 to 15) to "下元节",
        (12 to 8) to "腊八节",
        (12 to 23) to "北方小年",
        (12 to 24) to "南方小年"
    )

    private val shichenRanges = listOf(
        0 to "23:00-00:59",
        2 to "01:00-02:59",
        4 to "03:00-04:59",
        6 to "05:00-06:59",
        8 to "07:00-08:59",
        10 to "09:00-10:59",
        12 to "11:00-12:59",
        14 to "13:00-14:59",
        16 to "15:00-16:59",
        18 to "17:00-18:59",
        20 to "19:00-20:59",
        22 to "21:00-22:59"
    )

    fun buildMonthGrid(
        yearMonth: YearMonth,
        firstDayOfWeek: DayOfWeek,
        today: LocalDate,
        holidays: Map<LocalDate, HolidayDayInfo>,
        reminderDates: Set<LocalDate> = emptySet()
    ): MonthGridModel {
        val firstOfMonth = yearMonth.atDay(1)
        val shift = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val gridStart = firstOfMonth.minusDays(shift.toLong())
        val weekFields = WeekFields.of(firstDayOfWeek, 4)

        val weeks = List(6) { rowIndex ->
            val rowStart = gridStart.plusDays((rowIndex * 7).toLong())
            val weekNum = rowStart.get(weekFields.weekOfWeekBasedYear())
            val days = List(7) { colIndex ->
                val date = rowStart.plusDays(colIndex.toLong())
                buildDayCell(
                    date = date,
                    inCurrentMonth = YearMonth.from(date) == yearMonth,
                    today = today,
                    holidayInfo = holidays[date],
                    hasReminder = date in reminderDates
                )
            }
            WeekRowModel(weekOfYear = weekNum, days = days)
        }
        return MonthGridModel(
            yearMonth = yearMonth,
            firstDayOfWeek = firstDayOfWeek,
            weeks = weeks
        )
    }

    fun buildDayCell(
        date: LocalDate,
        inCurrentMonth: Boolean,
        today: LocalDate,
        holidayInfo: HolidayDayInfo?,
        hasReminder: Boolean = false
    ): DayCellModel {
        val solar = SolarDay.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val lunar = solar.lunarDay
        val lunarMonth = lunar.lunarMonth

        val (label, labelType) = resolvePrimaryCellLabel(date, solar, lunar, lunarMonth)

        return DayCellModel(
            date = date,
            inCurrentMonth = inCurrentMonth,
            isToday = date == today,
            isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY,
            lunarLabel = label,
            lunarLabelType = labelType,
            holidayMark = holidayInfo?.mark ?: HolidayMark.NONE,
            isCustomHolidayMark = holidayInfo?.isCustom == true,
            hasReminder = hasReminder
        )
    }

    fun buildDayDetail(
        date: LocalDate,
        today: LocalDate,
        firstDayOfWeek: DayOfWeek,
        holidayInfo: HolidayDayInfo?
    ): DayDetailModel {
        val solar = SolarDay.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val lunar = solar.lunarDay
        val lunarMonth = lunar.lunarMonth
        val lunarYear = lunarMonth.lunarYear
        val sixtyCycleDay = solar.sixtyCycleDay

        val weekFields = WeekFields.of(firstDayOfWeek, 4)
        val weekOfYear = date.get(weekFields.weekOfWeekBasedYear())

        val lunarYearGanZhi = lunarYear.sixtyCycle.name
        val zodiac = lunarYear.sixtyCycle.earthBranch.zodiac.name
        val lunarMonthName = lunarMonth.name
        val lunarDayName = lunar.name

        val festivals = collectAllFestivals(date, solar, lunar, lunarMonth, holidayInfo)

        val termDay = solar.termDay
        val isExactTerm = termDay.dayIndex == 0
        val solarTermText = if (isExactTerm) {
            termDay.solarTerm.name
        } else {
            "${termDay.solarTerm.name} 第${termDay.dayIndex + 1}天"
        }

        val seasonTags = buildList {
            solar.nineDay?.let { add(it.toString()) }
            solar.dogDay?.let { add(it.toString()) }
            solar.plumRainDay?.let { add(it.toString()) }
            val phenology = solar.phenologyDay
            add("物候 · ${phenology.name}")
        }

        val recommends = lunar.recommends.map { it.name }.ifEmpty { listOf("无") }
        val avoids = lunar.avoids.map { it.name }.ifEmpty { listOf("无") }
        val twelveStar = lunar.twelveStar

        val almanacSummary = AlmanacSummary(
            recommends = recommends,
            avoids = avoids,
            duty = lunar.duty.name,
            twelveStar = twelveStar.name,
            twelveStarEcliptic = twelveStar.ecliptic.name,
            twelveStarLuck = twelveStar.ecliptic.luck.name
        )

        return DayDetailModel(
            date = date,
            dayOfWeekText = weekDayNames[date.dayOfWeek].orEmpty(),
            weekOfYear = weekOfYear,
            relativeToTodayText = formatRelativeDays(date, today),
            lunarYearName = "${lunarYearGanZhi}年",
            zodiac = zodiac,
            lunarMonthName = lunarMonthName,
            lunarDayName = lunarDayName,
            lunarFullText = "${lunarYearGanZhi}年（$zodiac）$lunarMonthName$lunarDayName",
            ganZhiFullText = "${sixtyCycleDay.year.name}年 ${sixtyCycleDay.month.name}月 ${sixtyCycleDay.sixtyCycle.name}日",
            constellation = "${solar.constellation.name}座",
            festivals = festivals,
            solarTermText = solarTermText,
            isExactSolarTerm = isExactTerm,
            seasonTags = seasonTags,
            holidayInfo = holidayInfo,
            almanacSummary = almanacSummary
        )
    }

    fun buildAlmanacDetail(date: LocalDate): AlmanacDetailModel {
        val solar = SolarDay.fromYmd(date.year, date.monthValue, date.dayOfMonth)
        val lunar = solar.lunarDay
        val lunarMonth = lunar.lunarMonth
        val lunarYear = lunarMonth.lunarYear
        val sixtyCycleDay = solar.sixtyCycleDay
        val dayCycle = sixtyCycleDay.sixtyCycle
        val dayStem = dayCycle.heavenStem
        val dayBranch = dayCycle.earthBranch

        val twelveStar = lunar.twelveStar
        val twentyEightStar = lunar.twentyEightStar
        val gods = lunar.gods
        val auspiciousGods = gods.filter { it.luck.name == "吉" }.map { it.name }.ifEmpty { listOf("无") }
        val inauspiciousGods = gods.filter { it.luck.name != "吉" }.map { it.name }.ifEmpty { listOf("无") }

        val oppositeZodiac = dayBranch.opposite.zodiac.name
        val ominousDir = dayBranch.ominous.name

        val hours = shichenRanges.mapIndexed { idx, (sampleHour, rangeLabel) ->
            val st = SolarTime.fromYmdHms(date.year, date.monthValue, date.dayOfMonth, sampleHour, 30, 0)
            val scHour = SixtyCycleHour.fromSolarTime(st)
            val hourCycle = scHour.sixtyCycle
            val hourStar = scHour.twelveStar
            val isLuck = hourStar.ecliptic.luck.name == "吉"
            AlmanacHourModel(
                index = idx,
                branchName = "${hourCycle.earthBranch.name}时",
                ganZhi = hourCycle.name,
                timeRange = rangeLabel,
                twelveStar = hourStar.name,
                isAuspicious = isLuck,
                recommends = scHour.recommends.map { it.name }.ifEmpty { listOf("无") },
                avoids = scHour.avoids.map { it.name }.ifEmpty { listOf("无") }
            )
        }

        val lunarYearGanZhi = lunarYear.sixtyCycle.name
        val zodiac = lunarYear.sixtyCycle.earthBranch.zodiac.name

        return AlmanacDetailModel(
            date = date,
            lunarFullText = "${lunarYearGanZhi}年（$zodiac）${lunarMonth.name}${lunar.name}",
            ganZhiYear = "${sixtyCycleDay.year.name}年",
            ganZhiMonth = "${sixtyCycleDay.month.name}月",
            ganZhiDay = "${dayCycle.name}日",
            zodiac = zodiac,
            dayNaYin = dayCycle.sound.name,
            duty = "${lunar.duty.name}日",
            twelveStar = twelveStar.name,
            twelveStarEcliptic = twelveStar.ecliptic.name,
            twelveStarLuck = twelveStar.ecliptic.luck.name,
            twentyEightStar = "${twentyEightStar.name}${twentyEightStar.sevenStar.name}${twentyEightStar.animal.name} · ${twentyEightStar.luck.name}",
            clashSummary = "冲$oppositeZodiac 煞$ominousDir",
            pengZu = dayCycle.pengZu.name,
            fetusPosition = lunar.fetusDay.name,
            moonPhase = lunar.phase.name,
            joyDirection = dayStem.joyDirection.name,
            wealthDirection = dayStem.wealthDirection.name,
            mascotDirection = dayStem.mascotDirection.name,
            yangNobleDirection = dayStem.yangDirection.name,
            yinNobleDirection = dayStem.yinDirection.name,
            recommends = lunar.recommends.map { it.name }.ifEmpty { listOf("诸事不宜") },
            avoids = lunar.avoids.map { it.name }.ifEmpty { listOf("无") },
            auspiciousGods = auspiciousGods,
            inauspiciousGods = inauspiciousGods,
            hours = hours
        )
    }

    /**
     * 获取某农历年的月份列表（含闰月），用于公/农历跳转选择器。
     * 返回 Pair(monthWithLeap, displayName)，例如 (-6, "闰六月")。
     */
    fun getLunarMonthsOfYear(lunarYear: Int): List<Pair<Int, String>> {
        val year = LunarYear.fromYear(lunarYear)
        return year.months.map { it.monthValue to it.name }
    }

    fun getLunarMonthDayCount(lunarYear: Int, monthWithLeap: Int): Int {
        return LunarMonth.fromYm(lunarYear, monthWithLeap).dayCount
    }

    /**
     * 农历转公历，自动钳位日期以防大/小月切换越界。
     */
    fun lunarToSolar(lunarYear: Int, monthWithLeap: Int, lunarDay: Int): LocalDate {
        val maxDay = getLunarMonthDayCount(lunarYear, monthWithLeap)
        val safeDay = lunarDay.coerceIn(1, maxDay)
        val solar = LunarDay.fromYmd(lunarYear, monthWithLeap, safeDay).solarDay
        return LocalDate.of(solar.year, solar.month, solar.day)
    }

    /**
     * 公历转农历三元组 (lunarYear, monthWithLeap, lunarDay)
     */
    fun solarToLunar(date: LocalDate): Triple<Int, Int, Int> {
        val lunar = SolarDay.fromYmd(date.year, date.monthValue, date.dayOfMonth).lunarDay
        val month = lunar.lunarMonth
        return Triple(month.lunarYear.year, month.monthValue, lunar.day)
    }

    private fun resolvePrimaryCellLabel(
        date: LocalDate,
        solar: SolarDay,
        lunar: LunarDay,
        lunarMonth: LunarMonth
    ): Pair<String, LunarLabelType> {
        // 1. 除夕单独精准判定（兼容腊月廿九与腊月三十）
        if (isChineseNewYearEve(lunar)) {
            return "除夕" to LunarLabelType.FESTIVAL
        }
        // 2. 传统农历节日
        val lunarFest = resolveLunarFestivalName(lunar, lunarMonth)
        if (lunarFest != null) {
            return shortenCellLabel(lunarFest) to LunarLabelType.FESTIVAL
        }
        // 3. 二十四节气（当天）
        val termDay = solar.termDay
        if (termDay.dayIndex == 0) {
            return termDay.solarTerm.name to LunarLabelType.SOLAR_TERM
        }
        // 4. 重要公历节日（含母亲节/父亲节）
        val solarFest = resolveSolarFestivalName(date, solar)
        if (solarFest != null) {
            return shortenCellLabel(solarFest) to LunarLabelType.FESTIVAL
        }
        // 5. 农历初一显示农历月份名
        if (lunar.day == 1) {
            return lunarMonth.name to LunarLabelType.LUNAR_FIRST
        }
        // 6. 普通农历日
        return lunar.name to LunarLabelType.NORMAL
    }

    private fun collectAllFestivals(
        date: LocalDate,
        solar: SolarDay,
        lunar: LunarDay,
        lunarMonth: LunarMonth,
        holidayInfo: HolidayDayInfo?
    ): List<String> {
        val set = LinkedHashSet<String>()
        if (isChineseNewYearEve(lunar)) set.add("除夕")
        resolveLunarFestivalName(lunar, lunarMonth)?.let { set.add(it) }
        resolveSolarFestivalName(date, solar)?.let { set.add(it) }
        if (holidayInfo != null && holidayInfo.mark == HolidayMark.REST && !holidayInfo.isCustom) {
            if (holidayInfo.name.isNotBlank() && set.none { it.contains(holidayInfo.name) }) {
                set.add("${holidayInfo.name}假期")
            }
        }
        return set.toList()
    }

    private fun isChineseNewYearEve(lunar: LunarDay): Boolean {
        val next = lunar.next(1)
        return next.lunarMonth.monthValue == 1 && next.day == 1
    }

    private fun resolveLunarFestivalName(lunar: LunarDay, lunarMonth: LunarMonth): String? {
        if (!lunarMonth.isLeap) {
            extraLunarFestivals[lunarMonth.month to lunar.day]?.let { return it }
        }
        val builtIn = lunar.festival?.name
        // 「冬至」在月历格子中按节气样式展示（两字简洁），「清明节」保留节日样式
        return if (builtIn == "冬至节") null else builtIn
    }

    private fun resolveSolarFestivalName(date: LocalDate, solar: SolarDay): String? {
        extraSolarFestivals[date.monthValue to date.dayOfMonth]?.let { return it }
        // 母亲节：5 月第 2 个星期日
        if (date.monthValue == 5 && date.dayOfWeek == DayOfWeek.SUNDAY && date.dayOfMonth in 8..14) {
            return "母亲节"
        }
        // 父亲节：6 月第 3 个星期日
        if (date.monthValue == 6 && date.dayOfWeek == DayOfWeek.SUNDAY && date.dayOfMonth in 15..21) {
            return "父亲节"
        }
        return solar.festival?.name
    }

    private fun shortenCellLabel(name: String): String {
        return when {
            name == "北方小年" -> "小年"
            name == "南方小年" -> "南小年"
            name == "国家公祭日" -> "公祭日"
            name.length > 4 -> name.take(4)
            else -> name
        }
    }

    private fun formatRelativeDays(target: LocalDate, today: LocalDate): String {
        val diff = ChronoUnit.DAYS.between(today, target)
        return when {
            diff == 0L -> "今天"
            diff == 1L -> "明天"
            diff == 2L -> "后天"
            diff == -1L -> "昨天"
            diff == -2L -> "前天"
            diff > 0L -> "${diff}天后"
            else -> "${-diff}天前"
        }
    }

    companion object {
        val MIN_YEAR = 1901
        val MAX_YEAR = 2100
    }
}

package com.karl.kkcalendar.domain.model

import androidx.compose.runtime.Immutable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

enum class HolidayMark {
    NONE,
    REST, // 休
    WORK  // 班
}

enum class LunarLabelType {
    NORMAL,
    LUNAR_FIRST, // 农历初一显示月份名
    SOLAR_TERM,  // 二十四节气
    FESTIVAL     // 传统/公历/法定节日
}

@Immutable
data class HolidayDayInfo(
    val date: LocalDate,
    val name: String,
    val mark: HolidayMark,
    val isCustom: Boolean = false
)

@Immutable
data class DayCellModel(
    val date: LocalDate,
    val inCurrentMonth: Boolean,
    val isToday: Boolean,
    val isWeekend: Boolean,
    val lunarLabel: String,
    val lunarLabelType: LunarLabelType,
    val holidayMark: HolidayMark,
    val isCustomHolidayMark: Boolean = false,
    val hasReminder: Boolean = false
)

@Immutable
data class WeekRowModel(
    val weekOfYear: Int,
    val days: List<DayCellModel>
)

@Immutable
data class MonthGridModel(
    val yearMonth: YearMonth,
    val firstDayOfWeek: DayOfWeek,
    val weeks: List<WeekRowModel>
)

@Immutable
data class AlmanacSummary(
    val recommends: List<String>,
    val avoids: List<String>,
    val duty: String,
    val twelveStar: String,
    val twelveStarEcliptic: String,
    val twelveStarLuck: String
)

@Immutable
data class DayDetailModel(
    val date: LocalDate,
    val dayOfWeekText: String,
    val weekOfYear: Int,
    val relativeToTodayText: String,
    val lunarYearName: String,
    val zodiac: String,
    val lunarMonthName: String,
    val lunarDayName: String,
    val lunarFullText: String,
    val ganZhiFullText: String,
    val constellation: String,
    val festivals: List<String>,
    val solarTermText: String?,
    val isExactSolarTerm: Boolean,
    val seasonTags: List<String>,
    val holidayInfo: HolidayDayInfo?,
    val almanacSummary: AlmanacSummary
)

@Immutable
data class AlmanacHourModel(
    val index: Int,
    val branchName: String,
    val ganZhi: String,
    val timeRange: String,
    val twelveStar: String,
    val isAuspicious: Boolean,
    val recommends: List<String>,
    val avoids: List<String>
)

@Immutable
data class AlmanacDetailModel(
    val date: LocalDate,
    val lunarFullText: String,
    val ganZhiYear: String,
    val ganZhiMonth: String,
    val ganZhiDay: String,
    val zodiac: String,
    val dayNaYin: String,
    val duty: String,
    val twelveStar: String,
    val twelveStarEcliptic: String,
    val twelveStarLuck: String,
    val twentyEightStar: String,
    val clashSummary: String,
    val pengZu: String,
    val fetusPosition: String,
    val moonPhase: String,
    val joyDirection: String,
    val wealthDirection: String,
    val mascotDirection: String,
    val yangNobleDirection: String,
    val yinNobleDirection: String,
    val recommends: List<String>,
    val avoids: List<String>,
    val auspiciousGods: List<String>,
    val inauspiciousGods: List<String>,
    val hours: List<AlmanacHourModel>
)

@Immutable
data class LeaveSuggestion(
    val takeLeaveDates: List<LocalDate>,
    val combinedStart: LocalDate,
    val combinedEnd: LocalDate,
    val combinedTotalDays: Int,
    val summaryText: String
)

@Immutable
data class HolidayGroupModel(
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalOffDays: Int,
    val makeupWorkdays: List<LocalDate>,
    val daysUntil: Long?,
    val isOngoing: Boolean,
    val ongoingDayIndex: Int = 0,
    val leaveSuggestion: LeaveSuggestion?
)

@Immutable
data class HolidaySyncMeta(
    val syncedYears: List<Int> = emptyList(),
    val lastSyncEpochMillis: Long = 0L,
    val lastSyncMessage: String = ""
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AccentPreset(val displayName: String) {
    MORANDI("莫兰迪 · 鼠尾草"),
    WU_GUANZHONG("吴冠中 · 水墨朱砂"),
    SONG_RUYAO("宋画 · 汝窑天青"),
    KENYA_HARA("原研哉 · 素白极简"),
    DYNAMIC("跟随系统")
}

@Immutable
data class UserPreferences(
    val startMonday: Boolean = true,
    val showWeekNumbers: Boolean = false,
    val showAlmanac: Boolean = true,
    val autoSyncHolidays: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentPreset: AccentPreset = AccentPreset.MORANDI
)

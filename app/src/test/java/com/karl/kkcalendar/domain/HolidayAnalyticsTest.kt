package com.karl.kkcalendar.domain

import com.karl.kkcalendar.data.remote.HolidayCnYearDto
import com.karl.kkcalendar.domain.holiday.HolidayAnalytics
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class HolidayAnalyticsTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun loadBundledHolidays(years: List<Int>): Map<LocalDate, HolidayDayInfo> {
        val map = LinkedHashMap<LocalDate, HolidayDayInfo>()
        for (year in years) {
            val file = listOf(
                File("src/main/assets/holidays/$year.json"),
                File("app/src/main/assets/holidays/$year.json")
            ).first { it.exists() }
            val dto = json.decodeFromString<HolidayCnYearDto>(file.readText())
            for (d in dto.days) {
                val date = LocalDate.parse(d.date)
                map[date] = HolidayDayInfo(
                    date = date,
                    name = d.name,
                    mark = if (d.isOffDay) HolidayMark.REST else HolidayMark.WORK,
                    isCustom = false
                )
            }
        }
        return map
    }

    @Test
    fun `parses bundled 2026 and 2027 holiday schedules accurately`() {
        val all = loadBundledHolidays(listOf(2026, 2027))
        val groups2026 = HolidayAnalytics.buildHolidayGroupsForYear(
            year = 2026,
            allHolidays = all,
            today = LocalDate.of(2026, 1, 10)
        )
        assertTrue(groups2026.size >= 7)

        val spring2026 = groups2026.first { it.name == "春节" }
        assertEquals(LocalDate.of(2026, 2, 15), spring2026.startDate)
        assertEquals(LocalDate.of(2026, 2, 23), spring2026.endDate)
        assertEquals(9, spring2026.totalOffDays)
        assertEquals(
            listOf(LocalDate.of(2026, 2, 14), LocalDate.of(2026, 2, 28)),
            spring2026.makeupWorkdays
        )
    }

    @Test
    fun `finds cross-year next holiday in December`() {
        val all = loadBundledHolidays(listOf(2026, 2027))
        val today = LocalDate.of(2026, 12, 15)
        val next = HolidayAnalytics.findNextHoliday(all, today)
        assertNotNull(next)
        assertEquals("元旦", next!!.name)
        assertEquals(LocalDate.of(2027, 1, 1), next.startDate)
        assertEquals(17L, next.daysUntil)
    }

    @Test
    fun `computes practical leave strategy bridging weekend`() {
        // 构造经典场景：劳动节 2026-05-01(五) ~ 2026-05-05(二) 休 5 天，5/9(六) 补班
        // 节前 4/27(一)~4/30(四) 4 天工作日可衔接 4/25-4/26 周末 -> 请 4 休 11！
        val all = loadBundledHolidays(listOf(2026))
        val groups = HolidayAnalytics.buildHolidayGroupsForYear(2026, all, LocalDate.of(2026, 4, 1))
        val labor = groups.first { it.name == "劳动节" }
        val suggestion = labor.leaveSuggestion
        assertNotNull(suggestion)
        assertTrue(suggestion!!.combinedTotalDays >= labor.totalOffDays + suggestion.takeLeaveDates.size + 2)
        assertTrue(suggestion.summaryText.contains("连休"))
    }
}

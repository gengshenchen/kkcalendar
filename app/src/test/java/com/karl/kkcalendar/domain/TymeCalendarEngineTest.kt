package com.karl.kkcalendar.domain

import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.karl.kkcalendar.domain.model.LunarLabelType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class TymeCalendarEngineTest {

    private val engine = TymeCalendarEngine()

    @Test
    fun `chinese new year eve is detected on both 29-day and 30-day twelfth lunar months`() {
        // 2024-02-09 是腊月三十除夕
        val eve2024 = engine.buildDayCell(
            date = LocalDate.of(2024, 2, 9),
            inCurrentMonth = true,
            today = LocalDate.of(2024, 2, 9),
            holidayInfo = null
        )
        assertEquals("除夕", eve2024.lunarLabel)
        assertEquals(LunarLabelType.FESTIVAL, eve2024.lunarLabelType)

        // 2025-01-28 是腊月廿九除夕（小月无三十）
        val eve2025 = engine.buildDayCell(
            date = LocalDate.of(2025, 1, 28),
            inCurrentMonth = true,
            today = LocalDate.of(2025, 1, 28),
            holidayInfo = null
        )
        assertEquals("除夕", eve2025.lunarLabel)
        assertEquals(LunarLabelType.FESTIVAL, eve2025.lunarLabelType)

        // 2026-02-16 也是腊月廿九除夕，次日 2026-02-17 春节
        val eve2026 = engine.buildDayCell(
            date = LocalDate.of(2026, 2, 16),
            inCurrentMonth = true,
            today = LocalDate.of(2026, 2, 16),
            holidayInfo = null
        )
        assertEquals("除夕", eve2026.lunarLabel)

        val spring2026 = engine.buildDayCell(
            date = LocalDate.of(2026, 2, 17),
            inCurrentMonth = true,
            today = LocalDate.of(2026, 2, 17),
            holidayInfo = null
        )
        assertEquals("春节", spring2026.lunarLabel)
    }

    @Test
    fun `leap lunar month conversion round trips accurately`() {
        // 2025 年有闰六月，闰六月初一为公历 2025-07-25
        val months2025 = engine.getLunarMonthsOfYear(2025)
        assertEquals(13, months2025.size)
        assertTrue(months2025.any { it.first == -6 && it.second.contains("闰") })

        val leapSolar = engine.lunarToSolar(2025, -6, 1)
        assertEquals(LocalDate.of(2025, 7, 25), leapSolar)

        val (ly, lm, ld) = engine.solarToLunar(leapSolar)
        assertEquals(2025, ly)
        assertEquals(-6, lm)
        assertEquals(1, ld)
    }

    @Test
    fun `solar terms are detected on exact dates`() {
        // 2026-02-04 为立春（纯节气），2026-12-22 为冬至（纯节气）
        val lichun = engine.buildDayCell(
            date = LocalDate.of(2026, 2, 4),
            inCurrentMonth = true,
            today = LocalDate.of(2026, 2, 1),
            holidayInfo = null
        )
        assertEquals("立春", lichun.lunarLabel)
        assertEquals(LunarLabelType.SOLAR_TERM, lichun.lunarLabelType)

        val dongzhi = engine.buildDayCell(
            date = LocalDate.of(2026, 12, 22),
            inCurrentMonth = true,
            today = LocalDate.of(2026, 12, 15),
            holidayInfo = null
        )
        assertEquals("冬至", dongzhi.lunarLabel)
        assertEquals(LunarLabelType.SOLAR_TERM, dongzhi.lunarLabelType)

        // 2026-04-05 既是传统节日「清明节」又是节气「清明」
        val qingmingCell = engine.buildDayCell(
            date = LocalDate.of(2026, 4, 5),
            inCurrentMonth = true,
            today = LocalDate.of(2026, 4, 1),
            holidayInfo = null
        )
        assertEquals("清明节", qingmingCell.lunarLabel)
        assertEquals(LunarLabelType.FESTIVAL, qingmingCell.lunarLabelType)

        val qingmingDetail = engine.buildDayDetail(
            date = LocalDate.of(2026, 4, 5),
            today = LocalDate.of(2026, 4, 1),
            firstDayOfWeek = DayOfWeek.MONDAY,
            holidayInfo = null
        )
        assertTrue(qingmingDetail.isExactSolarTerm)
        assertEquals("清明", qingmingDetail.solarTermText)
    }

    @Test
    fun `month grid aligns to both Monday and Sunday start with 42 consecutive days`() {
        val ym = YearMonth.of(2026, 12)
        val mondayGrid = engine.buildMonthGrid(ym, DayOfWeek.MONDAY, LocalDate.of(2026, 12, 15), emptyMap())
        assertEquals(6, mondayGrid.weeks.size)
        val monCells = mondayGrid.weeks.flatMap { it.days }
        assertEquals(42, monCells.size)
        assertEquals(DayOfWeek.MONDAY, monCells.first().date.dayOfWeek)
        for (i in 1 until monCells.size) {
            assertEquals(monCells[i - 1].date.plusDays(1), monCells[i].date)
        }

        val sundayGrid = engine.buildMonthGrid(ym, DayOfWeek.SUNDAY, LocalDate.of(2026, 12, 15), emptyMap())
        val sunCells = sundayGrid.weeks.flatMap { it.days }
        assertEquals(42, sunCells.size)
        assertEquals(DayOfWeek.SUNDAY, sunCells.first().date.dayOfWeek)
    }

    @Test
    fun `almanac detail contains full data and 12 consecutive traditional hours`() {
        val almanac = engine.buildAlmanacDetail(LocalDate.of(2026, 12, 15))
        assertTrue(almanac.recommends.isNotEmpty())
        assertTrue(almanac.avoids.isNotEmpty())
        assertTrue(almanac.pengZu.isNotBlank())
        assertTrue(almanac.fetusPosition.isNotBlank())
        assertTrue(almanac.clashSummary.startsWith("冲"))
        assertEquals(12, almanac.hours.size)

        val expectedBranches = listOf("子时", "丑时", "寅时", "卯时", "辰时", "巳时", "午时", "未时", "申时", "酉时", "戌时", "亥时")
        assertEquals(expectedBranches, almanac.hours.map { it.branchName })
        assertFalse(almanac.joyDirection.isBlank())
        assertFalse(almanac.wealthDirection.isBlank())
    }
}

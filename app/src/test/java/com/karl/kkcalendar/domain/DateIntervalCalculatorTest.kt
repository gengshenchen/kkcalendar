package com.karl.kkcalendar.domain

import com.karl.kkcalendar.data.remote.HolidayCnYearDto
import com.karl.kkcalendar.domain.calculator.DateIntervalCalculator
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import java.time.LocalDate

class DateIntervalCalculatorTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun load2026Holidays(): Map<LocalDate, HolidayDayInfo> {
        val file = listOf(
            File("src/main/assets/holidays/2026.json"),
            File("app/src/main/assets/holidays/2026.json")
        ).first { it.exists() }
        val dto = json.decodeFromString<HolidayCnYearDto>(file.readText())
        return dto.days.associate { d ->
            val date = LocalDate.parse(d.date)
            date to HolidayDayInfo(
                date = date,
                name = d.name,
                mark = if (d.isOffDay) HolidayMark.REST else HolidayMark.WORK,
                isCustom = false
            )
        }
    }

    @Test
    fun `interval calculator excludes statutory holidays and counts makeup workdays`() {
        val holidays = load2026Holidays()
        // 2026-04-30(四,班) ~ 2026-05-10(日,休) 共 11 天：
        // 4/30 工作日(1), 5/1-5/5 法定休假(5), 5/6-5/8 工作日(3), 5/9(六) 调休补班(1), 5/10(日) 周末(1)
        val res = DateIntervalCalculator.calculateInterval(
            start = LocalDate.of(2026, 4, 30),
            end = LocalDate.of(2026, 5, 10),
            holidays = holidays,
            inclusive = true
        )
        assertEquals(11L, res.totalDays)
        assertEquals(5, res.workingDays)
        assertEquals(6, res.nonWorkingDays)
        assertEquals(5, res.statutoryRestDays)
        assertEquals(1, res.makeupWorkdays)
        assertEquals(1, res.regularWeekendDays)
    }

    @Test
    fun `offset by working days skips statutory holiday and lands on makeup Saturday`() {
        val holidays = load2026Holidays()
        // 2026-04-30 + 1 个真实工作日 -> 跳过 5/1~5/5 劳动节 -> 落在 2026-05-06
        val nextWorkday = DateIntervalCalculator.offsetByWorkingDays(
            baseDate = LocalDate.of(2026, 4, 30),
            offsetWorkdays = 1,
            holidays = holidays
        )
        assertEquals(LocalDate.of(2026, 5, 6), nextWorkday)

        // 2026-05-08(五) + 1 个真实工作日 -> 5/9(六) 是法定调休补班 -> 落在 2026-05-09
        val makeupSat = DateIntervalCalculator.offsetByWorkingDays(
            baseDate = LocalDate.of(2026, 5, 8),
            offsetWorkdays = 1,
            holidays = holidays
        )
        assertEquals(LocalDate.of(2026, 5, 9), makeupSat)

        // 往回推 1 个工作日：2026-05-06 - 1 -> 2026-04-30
        val prevWorkday = DateIntervalCalculator.offsetByWorkingDays(
            baseDate = LocalDate.of(2026, 5, 6),
            offsetWorkdays = -1,
            holidays = holidays
        )
        assertEquals(LocalDate.of(2026, 4, 30), prevWorkday)
    }
}

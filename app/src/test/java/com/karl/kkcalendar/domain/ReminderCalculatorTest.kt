package com.karl.kkcalendar.domain

import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderItem
import com.karl.kkcalendar.domain.reminder.ReminderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderCalculatorTest {

    @Test
    fun `lunar birthday crosses solar year boundary accurately`() {
        // 农历腊月十五，在公历 2026-12-15 查询下次发生日 -> 应为 2027-01-22（丙午年腊月十五）
        val item = ReminderItem(
            id = 1,
            title = "妈妈生日",
            type = ReminderType.BIRTHDAY,
            isLunar = true,
            year = 1966,
            monthValue = 12,
            day = 15,
            repeatYearly = true
        )
        val occ = ReminderCalculator.computeOccurrence(item, LocalDate.of(2026, 12, 15))
        assertEquals(LocalDate.of(2027, 1, 22), occ.nextDate)
        assertEquals(38L, occ.daysUntil)
        assertEquals("60 岁生日", occ.milestoneText)
        assertTrue(ReminderCalculator.matchesDate(item, LocalDate.of(2027, 1, 22)))
    }

    @Test
    fun `lunar 30th day gracefully falls back to 29th in small month`() {
        val item = ReminderItem(
            id = 2,
            title = "除夕家宴",
            type = ReminderType.ANNIVERSARY,
            isLunar = true,
            year = 0,
            monthValue = 12,
            day = 30,
            repeatYearly = true
        )
        val occ = ReminderCalculator.computeOccurrence(item, LocalDate.of(2026, 2, 1))
        assertEquals(LocalDate.of(2026, 2, 16), occ.nextDate)
        assertTrue(occ.usedSmallMonthFallback)
        assertTrue(ReminderCalculator.matchesDate(item, LocalDate.of(2026, 2, 16)))
    }

    @Test
    fun `lunar leap month birthday matches leap month when present and falls back when absent`() {
        val item = ReminderItem(
            id = 3,
            title = "闰六月生日",
            type = ReminderType.BIRTHDAY,
            isLunar = true,
            year = 0,
            monthValue = -6,
            day = 1,
            repeatYearly = true
        )
        val occ2025 = ReminderCalculator.computeOccurrence(item, LocalDate.of(2025, 7, 1))
        assertEquals(LocalDate.of(2025, 7, 25), occ2025.nextDate)

        val occ2026 = ReminderCalculator.computeOccurrence(item, LocalDate.of(2026, 7, 1))
        assertEquals(LocalDate.of(2026, 7, 14), occ2026.nextDate)
    }

    @Test
    fun `solar feb 29 repeats on feb 28 in non leap year and computes multi-stage triggers`() {
        val item = ReminderItem(
            id = 4,
            title = "闰日纪念",
            type = ReminderType.ANNIVERSARY,
            isLunar = false,
            year = 2020,
            monthValue = 2,
            day = 29,
            repeatYearly = true,
            advanceDaysList = listOf(14, 3, 0),
            notifyHour = 7,
            notifyMinute = 35,
            notifyEnabled = true,
            isAlarmMode = true
        )
        val occ = ReminderCalculator.computeOccurrence(item, LocalDate.of(2026, 2, 1))
        assertEquals(LocalDate.of(2026, 2, 28), occ.nextDate)
        assertEquals("第 6 周年", occ.milestoneText)

        // 阶段 1：提前 14 天 -> 2026-02-14 07:35
        val t1 = ReminderCalculator.computeNextTrigger(item, LocalDateTime.of(2026, 2, 1, 9, 0))
        assertNotNull(t1)
        assertEquals(LocalDateTime.of(2026, 2, 14, 7, 35), t1!!.triggerDateTime)
        assertEquals(14, t1.advanceDays)

        // 阶段 2：刚过 02-14 07:35 -> 顺接提前 3 天 2026-02-25 07:35
        val t2 = ReminderCalculator.computeNextTrigger(item, LocalDateTime.of(2026, 2, 14, 7, 36))
        assertNotNull(t2)
        assertEquals(LocalDateTime.of(2026, 2, 25, 7, 35), t2!!.triggerDateTime)
        assertEquals(3, t2.advanceDays)

        // 阶段 3：刚过 02-25 07:35 -> 顺接当天 2026-02-28 07:35
        val t3 = ReminderCalculator.computeNextTrigger(item, LocalDateTime.of(2026, 2, 25, 7, 36))
        assertNotNull(t3)
        assertEquals(LocalDateTime.of(2026, 2, 28, 7, 35), t3!!.triggerDateTime)
        assertEquals(0, t3.advanceDays)

        // 阶段 4：刚过今年正日 02-28 07:35 -> 自动顺接明年 2027-02-14 07:35（提前 14 天）
        val t4 = ReminderCalculator.computeNextTrigger(item, LocalDateTime.of(2026, 2, 28, 7, 36))
        assertNotNull(t4)
        assertEquals(LocalDateTime.of(2027, 2, 14, 7, 35), t4!!.triggerDateTime)
        assertEquals(14, t4.advanceDays)
    }

    @Test
    fun `one-time countdown stops scheduling after final trigger passes`() {
        val countdown = ReminderItem(
            id = 5,
            title = "续签合同",
            type = ReminderType.COUNTDOWN,
            isLunar = false,
            year = 2026,
            monthValue = 12,
            day = 20,
            repeatYearly = false,
            advanceDaysList = listOf(5, 1, 0),
            notifyHour = 18,
            notifyMinute = 45,
            notifyEnabled = true,
            isAlarmMode = true
        )

        val beforeAll = ReminderCalculator.computeNextTrigger(countdown, LocalDateTime.of(2026, 12, 15, 13, 0))
        assertEquals(LocalDateTime.of(2026, 12, 15, 18, 45), beforeAll!!.triggerDateTime)
        assertEquals(5, beforeAll.advanceDays)

        val afterFinal = ReminderCalculator.computeNextTrigger(countdown, LocalDateTime.of(2026, 12, 20, 18, 46))
        assertNull(afterFinal)
    }

    @Test
    fun `csv parsing and formatting deduplicate and sort descending`() {
        assertEquals(listOf(15, 3, 0), ReminderCalculator.parseAdvanceDaysCsv("3, 0, 15, 3"))
        assertEquals("提前15天、提前3天、当天", ReminderCalculator.formatAdvanceDaysSummary(listOf(0, 15, 3)))
        assertEquals(listOf(7, 0), ReminderCalculator.parseAdvanceDaysCsv("", legacyAdvanceDays = 7))
    }
}

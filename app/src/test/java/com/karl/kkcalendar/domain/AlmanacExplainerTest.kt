package com.karl.kkcalendar.domain

import com.karl.kkcalendar.domain.almanac.AlmanacExplainer
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.tyme.culture.Duty
import com.tyme.culture.Taboo
import com.tyme.culture.star.twelve.TwelveStar
import com.tyme.culture.star.twentyeight.TwentyEightStar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AlmanacExplainerTest {

    @Test
    fun allTymeTabooNamesAreCovered() {
        val missing = Taboo.NAMES.filterNot { AlmanacExplainer.hasTaboo(it) }
        assertTrue("未覆盖的 Taboo 词条: $missing", missing.isEmpty())

        Taboo.NAMES.forEach { term ->
            val exp = AlmanacExplainer.explainTaboo(term)
            assertFalse("$term 缺少白话短词", exp.plainLabel.isNullOrBlank())
            assertTrue("$term 缺少解释内容", exp.detail.isNotBlank())
        }
    }

    @Test
    fun allDutyTwelveStarAndTwentyEightStarCovered() {
        val missingDuty = Duty.NAMES.filterNot { AlmanacExplainer.hasDuty(it) }
        assertTrue("未覆盖的 Duty: $missingDuty", missingDuty.isEmpty())

        val missingTwelve = TwelveStar.NAMES.filterNot { AlmanacExplainer.hasTwelveStar(it) }
        assertTrue("未覆盖的 TwelveStar: $missingTwelve", missingTwelve.isEmpty())

        val missingMansion = TwentyEightStar.NAMES.filterNot { AlmanacExplainer.hasTwentyEightStar(it) }
        assertTrue("未覆盖的 TwentyEightStar: $missingMansion", missingMansion.isEmpty())
    }

    @Test
    fun clashParsingHandlesBothWithAndWithoutSpace() {
        val withSpace = AlmanacExplainer.explainClash("冲兔 煞东")
        assertEquals("冲属兔 · 避东方", withSpace.plainLabel)
        assertTrue(withSpace.summary.contains("属兔"))
        assertTrue(withSpace.summary.contains("东"))

        val withoutSpace = AlmanacExplainer.explainClash("冲兔煞东")
        assertEquals("冲属兔 · 避东方", withoutSpace.plainLabel)
        assertTrue(withoutSpace.summary.contains("属兔"))
        assertTrue(withoutSpace.summary.contains("东"))
    }

    @Test
    fun commonlyConfusedTermsHaveTips() {
        val confused = listOf("破土", "动土", "入宅", "移徙", "出火", "解除", "纳采", "订盟", "嫁娶", "诸事不宜", "馀事勿取")
        confused.forEach { term ->
            val exp = AlmanacExplainer.explainTaboo(term)
            assertNotNull("$term 应该包含易混提醒", exp.tip)
            assertTrue("$term 的易混提醒不能为空", exp.tip!!.isNotBlank())
        }
    }

    @Test
    fun buildPlainSummaryAcross30DaysHasValidContent() {
        val engine = TymeCalendarEngine()
        val start = LocalDate.of(2026, 1, 1)
        for (offset in 0L until 30L) {
            val date = start.plusDays(offset)
            val detail = engine.buildAlmanacDetail(date)
            val summary = AlmanacExplainer.buildPlainSummary(detail)

            assertTrue("$date headline 为空", summary.headline.isNotBlank())
            assertTrue("$date points 过少: ${summary.points}", summary.points.size >= 2)
            assertFalse("$date headline 包含 null: ${summary.headline}", summary.headline.contains("null"))
            summary.points.forEach { p ->
                assertFalse("$date point 包含 null: $p", p.contains("null"))
            }
        }
    }
}

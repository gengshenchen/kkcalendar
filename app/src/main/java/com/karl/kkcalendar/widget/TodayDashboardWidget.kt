package com.karl.kkcalendar.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.karl.kkcalendar.KkCalendarApp
import com.karl.kkcalendar.MainActivity
import com.karl.kkcalendar.domain.holiday.HolidayAnalytics
import com.karl.kkcalendar.domain.model.DayCellModel
import com.karl.kkcalendar.domain.model.DayDetailModel
import com.karl.kkcalendar.domain.model.HolidayGroupModel
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderOccurrence
import com.karl.kkcalendar.reminder.ReminderNotificationScheduler
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class TodayDashboardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayDashboardWidget()
}

class TodayDashboardWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as KkCalendarApp
        val today = LocalDate.now()
        val initialPrefs = app.preferencesStore.getPreferencesOnce()
        val holidays = app.holidayRepository.getEffectiveHolidaysOnce()
        val reminders = app.reminderRepository.getAllOnce()
        val nextHoliday = HolidayAnalytics.findNextHoliday(holidays, today)
        val nearestReminder = reminders
            .map { ReminderCalculator.computeOccurrence(it, today) }
            .filter { it.daysUntil >= 0L }
            .minByOrNull { it.daysUntil }

        provideContent {
            val prefs by app.preferencesStore.preferencesFlow.collectAsState(initial = initialPrefs)
            val firstDow = if (prefs.startMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
            val dayDetail = app.calendarEngine.buildDayDetail(
                date = today,
                today = today,
                firstDayOfWeek = firstDow,
                holidayInfo = holidays[today]
            )
            val ym = YearMonth.from(today)
            val shift = (today.dayOfWeek.value - firstDow.value + 7) % 7
            val weekStart = today.minusDays(shift.toLong())
            val weekDates = List(7) { weekStart.plusDays(it.toLong()) }
            val reminderDateSet = ReminderCalculator.findDatesWithReminders(reminders, weekDates)
            val weekCells = weekDates.map { d ->
                app.calendarEngine.buildDayCell(
                    date = d,
                    inCurrentMonth = YearMonth.from(d) == ym,
                    today = today,
                    holidayInfo = holidays[d],
                    hasReminder = d in reminderDateSet
                )
            }

            CalendarGlanceTheme(
                context = context,
                useDynamicColor = prefs.dynamicColor,
                themeMode = prefs.themeMode
            ) {
                TodayDashboardContent(
                    context = context,
                    detail = dayDetail,
                    nextHoliday = nextHoliday,
                    nearestReminder = nearestReminder,
                    weekCells = weekCells,
                    firstDow = firstDow,
                    showAlmanac = prefs.showAlmanac
                )
            }
        }
    }
}

@Composable
private fun TodayDashboardContent(
    context: Context,
    detail: DayDetailModel,
    nextHoliday: HolidayGroupModel?,
    nearestReminder: ReminderOccurrence?,
    weekCells: List<DayCellModel>,
    firstDow: DayOfWeek,
    showAlmanac: Boolean
) {
    val bg = GlanceTheme.colors.widgetBackground
    val cardBg = GlanceTheme.colors.secondaryContainer
    val onCardPrimary = GlanceTheme.colors.onSecondaryContainer
    val textPrimary = GlanceTheme.colors.onSurface
    val textSecondary = GlanceTheme.colors.onSurfaceVariant
    val accentPrimary = GlanceTheme.colors.primary
    val accentTertiary = GlanceTheme.colors.tertiary
    val todayBg = GlanceTheme.colors.primary
    val onToday = GlanceTheme.colors.onPrimary

    val openTodayIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE, detail.date.toString())
    }

    val weekHeaders = if (firstDow == DayOfWeek.MONDAY) {
        listOf("一", "二", "三", "四", "五", "六", "日")
    } else {
        listOf("日", "一", "二", "三", "四", "五", "六")
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(bg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clickable(actionStartActivity(openTodayIntent))
    ) {
        // 上半区：左侧今日大字 + 农历，右侧假期与提醒倒计时
        Row(
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = detail.date.dayOfMonth.toString(),
                        style = TextStyle(
                            color = accentPrimary,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Column(modifier = GlanceModifier.padding(bottom = 3.dp)) {
                        Text(
                            text = "${detail.date.monthValue}月 · ${detail.dayOfWeekText}",
                            style = TextStyle(color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                        Text(
                            text = "农历 ${detail.lunarMonthName}${detail.lunarDayName}",
                            style = TextStyle(color = textSecondary, fontSize = 11.sp),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(2.dp))
                val subInfo = if (showAlmanac) {
                    "宜 ${detail.almanacSummary.recommends.take(3).joinToString(" ")}"
                } else {
                    "${detail.lunarYearName} · 第${detail.weekOfYear}周"
                }
                Text(
                    text = subInfo,
                    style = TextStyle(color = accentTertiary, fontSize = 10.sp),
                    maxLines = 1
                )
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            // 右侧两张信息胶囊
            Column(
                modifier = GlanceModifier.width(126.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                nextHoliday?.let { hol ->
                    val label = if (hol.isOngoing) {
                        "${hol.name} 第${hol.ongoingDayIndex}天"
                    } else {
                        "距${hol.name} ${hol.daysUntil}天"
                    }
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(10.dp)
                            .background(cardBg)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = label,
                            style = TextStyle(color = accentPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "${hol.startDate.monthValue}/${hol.startDate.dayOfMonth} 休${hol.totalOffDays}天",
                            style = TextStyle(color = onCardPrimary, fontSize = 9.sp),
                            maxLines = 1
                        )
                    }
                }

                if (nearestReminder != null) {
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    val rDays = if (nearestReminder.daysUntil == 0L) "今天" else "${nearestReminder.daysUntil}天"
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(10.dp)
                            .background(cardBg)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${nearestReminder.reminder.title} · $rDays",
                            style = TextStyle(color = onCardPrimary, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(6.dp))

        // 下半区：本周 7 天紧凑条
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(12.dp)
                .background(cardBg)
                .padding(horizontal = 4.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekCells.forEachIndexed { idx, cell ->
                val isToday = cell.isToday
                val mod = if (isToday) {
                    GlanceModifier.defaultWeight().cornerRadius(8.dp).background(todayBg).padding(vertical = 2.dp)
                } else {
                    GlanceModifier.defaultWeight().padding(vertical = 2.dp)
                }
                Column(
                    modifier = mod,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = weekHeaders.getOrElse(idx) { "" },
                        style = TextStyle(
                            color = if (isToday) onToday else onCardPrimary,
                            fontSize = 8.sp,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                    val markSuffix = when (cell.holidayMark) {
                        HolidayMark.REST -> "休"
                        HolidayMark.WORK -> "班"
                        HolidayMark.NONE -> ""
                    }
                    Text(
                        text = "${cell.date.dayOfMonth}$markSuffix",
                        style = TextStyle(
                            color = when {
                                isToday -> onToday
                                cell.holidayMark == HolidayMark.REST -> accentPrimary
                                else -> onCardPrimary
                            },
                            fontSize = 11.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

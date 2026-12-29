package com.karl.kkcalendar.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.karl.kkcalendar.KkCalendarApp
import com.karl.kkcalendar.MainActivity
import com.karl.kkcalendar.domain.model.DayCellModel
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.LunarLabelType
import com.karl.kkcalendar.domain.model.MonthGridModel
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.reminder.ReminderNotificationScheduler
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val KEY_MONTH_OFFSET = intPreferencesKey("month_offset")
private val PARAM_DELTA = ActionParameters.Key<Int>("delta")

class MonthCalendarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthCalendarWidget()
}

class MonthOffsetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val delta = parameters[PARAM_DELTA] ?: 0
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                if (delta == 0) {
                    this[KEY_MONTH_OFFSET] = 0
                } else {
                    val cur = this[KEY_MONTH_OFFSET] ?: 0
                    this[KEY_MONTH_OFFSET] = (cur + delta).coerceIn(-120, 120)
                }
            }
        }
        MonthCalendarWidget().update(context, glanceId)
    }
}

class MonthCalendarWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as KkCalendarApp
        val today = LocalDate.now()
        val initialPrefs = app.preferencesStore.getPreferencesOnce()
        val holidays = app.holidayRepository.getEffectiveHolidaysOnce()
        val reminders = app.reminderRepository.getAllOnce()

        provideContent {
            val userPrefs by app.preferencesStore.preferencesFlow.collectAsState(initial = initialPrefs)
            val firstDow = if (userPrefs.startMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
            val state = currentState<Preferences>()
            val offset = state[KEY_MONTH_OFFSET] ?: 0
            val targetYm = YearMonth.from(today).plusMonths(offset.toLong())

            val firstOfMonth = targetYm.atDay(1)
            val shift = (firstOfMonth.dayOfWeek.value - firstDow.value + 7) % 7
            val gridStart = firstOfMonth.minusDays(shift.toLong())
            val allDates = List(42) { gridStart.plusDays(it.toLong()) }
            val reminderDates = ReminderCalculator.findDatesWithReminders(reminders, allDates)

            val grid = app.calendarEngine.buildMonthGrid(
                yearMonth = targetYm,
                firstDayOfWeek = firstDow,
                today = today,
                holidays = holidays,
                reminderDates = reminderDates
            )

            CalendarGlanceTheme(
                context = context,
                useDynamicColor = userPrefs.dynamicColor,
                themeMode = userPrefs.themeMode
            ) {
                MonthWidgetContent(
                    context = context,
                    grid = grid,
                    monthOffset = offset,
                    firstDow = firstDow
                )
            }
        }
    }
}

@Composable
private fun MonthWidgetContent(
    context: Context,
    grid: MonthGridModel,
    monthOffset: Int,
    firstDow: DayOfWeek
) {
    val bg = GlanceTheme.colors.widgetBackground
    val textPrimary = GlanceTheme.colors.onSurface
    val textSecondary = GlanceTheme.colors.onSurfaceVariant
    val textMuted = GlanceTheme.colors.outline
    val accentPrimary = GlanceTheme.colors.primary
    val accentTertiary = GlanceTheme.colors.tertiary
    val pillBg = GlanceTheme.colors.secondaryContainer
    val onPill = GlanceTheme.colors.onSecondaryContainer
    val todayBg = GlanceTheme.colors.primaryContainer
    val onToday = GlanceTheme.colors.onPrimaryContainer
    val workSlate = GlanceTheme.colors.onSurfaceVariant

    val weekLabels = if (firstDow == DayOfWeek.MONDAY) {
        listOf("一" to false, "二" to false, "三" to false, "四" to false, "五" to false, "六" to true, "日" to true)
    } else {
        listOf("日" to true, "一" to false, "二" to false, "三" to false, "四" to false, "五" to false, "六" to true)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        // 顶部栏：年月 + 翻月按钮
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val openMonthIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE, grid.yearMonth.atDay(1).toString())
            }
            Text(
                text = "${grid.yearMonth.year}年${grid.yearMonth.monthValue}月",
                style = TextStyle(
                    color = textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openMonthIntent))
            )

            if (monthOffset != 0) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(8.dp)
                        .background(todayBg)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                        .clickable(actionRunCallback<MonthOffsetAction>(actionParametersOf(PARAM_DELTA to 0))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "今",
                        style = TextStyle(color = onToday, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(modifier = GlanceModifier.width(6.dp))
            }

            Box(
                modifier = GlanceModifier
                    .cornerRadius(8.dp)
                    .background(pillBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .clickable(actionRunCallback<MonthOffsetAction>(actionParametersOf(PARAM_DELTA to -1))),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "‹", style = TextStyle(color = onPill, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(8.dp)
                    .background(pillBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .clickable(actionRunCallback<MonthOffsetAction>(actionParametersOf(PARAM_DELTA to 1))),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "›", style = TextStyle(color = onPill, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }

        // 星期头
        Row(
            modifier = GlanceModifier.fillMaxWidth().padding(bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekLabels.forEach { (label, isWknd) ->
                Text(
                    text = label,
                    style = TextStyle(
                        color = if (isWknd) accentPrimary else textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }

        // 6 行月历网格
        grid.weeks.forEach { week ->
            Row(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                week.days.forEach { cell ->
                    WidgetDayCell(
                        context = context,
                        cell = cell,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        textMuted = textMuted,
                        accentRed = accentPrimary,
                        accentGreen = accentTertiary,
                        workSlate = workSlate,
                        todayBg = todayBg,
                        onToday = onToday,
                        modifier = GlanceModifier.defaultWeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetDayCell(
    context: Context,
    cell: DayCellModel,
    textPrimary: ColorProvider,
    textSecondary: ColorProvider,
    textMuted: ColorProvider,
    accentRed: ColorProvider,
    accentGreen: ColorProvider,
    workSlate: ColorProvider,
    todayBg: ColorProvider,
    onToday: ColorProvider,
    modifier: GlanceModifier
) {
    val openDayIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE, cell.date.toString())
    }

    val solarColor = when {
        cell.isToday -> onToday
        !cell.inCurrentMonth -> textMuted
        cell.isWeekend && cell.holidayMark != HolidayMark.WORK -> accentRed
        else -> textPrimary
    }

    // 在小组件有限空间内，优先以简洁角标字符展示「休 / 班」或农历/节日
    val subText = when (cell.holidayMark) {
        HolidayMark.REST -> "休"
        HolidayMark.WORK -> "班"
        HolidayMark.NONE -> if (cell.hasReminder) "•${cell.lunarLabel.take(2)}" else cell.lunarLabel.take(3)
    }

    val subColor = when {
        cell.isToday -> onToday
        !cell.inCurrentMonth -> textMuted
        cell.holidayMark == HolidayMark.REST -> accentRed
        cell.holidayMark == HolidayMark.WORK -> workSlate
        cell.lunarLabelType == LunarLabelType.FESTIVAL -> accentRed
        cell.lunarLabelType == LunarLabelType.SOLAR_TERM -> accentGreen
        cell.lunarLabelType == LunarLabelType.LUNAR_FIRST -> accentRed
        else -> textSecondary
    }

    val cellMod = if (cell.isToday) {
        modifier
            .cornerRadius(8.dp)
            .background(todayBg)
            .padding(vertical = 2.dp)
            .clickable(actionStartActivity(openDayIntent))
    } else {
        modifier
            .cornerRadius(8.dp)
            .padding(vertical = 2.dp)
            .clickable(actionStartActivity(openDayIntent))
    }

    Column(
        modifier = cellMod,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = cell.date.dayOfMonth.toString(),
            style = TextStyle(
                color = solarColor,
                fontSize = 12.sp,
                fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
        Text(
            text = subText,
            style = TextStyle(
                color = subColor,
                fontSize = 8.sp,
                fontWeight = if (cell.holidayMark != HolidayMark.NONE || cell.lunarLabelType != LunarLabelType.NORMAL) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                textAlign = TextAlign.Center
            ),
            maxLines = 1
        )
    }
}

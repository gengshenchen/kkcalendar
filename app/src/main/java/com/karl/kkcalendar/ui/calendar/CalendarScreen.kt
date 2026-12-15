package com.karl.kkcalendar.ui.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.karl.kkcalendar.domain.model.DayCellModel
import com.karl.kkcalendar.domain.model.DayDetailModel
import com.karl.kkcalendar.domain.model.HolidayGroupModel
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.LunarLabelType
import com.karl.kkcalendar.domain.model.MonthGridModel
import com.karl.kkcalendar.domain.reminder.ReminderOccurrence
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.components.CustomHolidayDialog
import com.karl.kkcalendar.ui.components.DateJumpDialog
import com.karl.kkcalendar.ui.components.ReminderEditorDialog
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private val BASE_YEAR_MONTH = YearMonth.of(TymeCalendarEngine.MIN_YEAR, 1)
private val TOTAL_MONTHS = (TymeCalendarEngine.MAX_YEAR - TymeCalendarEngine.MIN_YEAR + 1) * 12

private fun yearMonthToPage(ym: YearMonth): Int {
    return ChronoUnit.MONTHS.between(BASE_YEAR_MONTH, ym).toInt().coerceIn(0, TOTAL_MONTHS - 1)
}

private fun pageToYearMonth(page: Int): YearMonth {
    return BASE_YEAR_MONTH.plusMonths(page.toLong())
}

@Composable
fun CalendarScreen(
    viewModel: MainViewModel,
    onOpenAlmanac: () -> Unit,
    onOpenHolidayTab: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val holidays by viewModel.holidays.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val remindersForDay by viewModel.remindersForSelectedDate.collectAsStateWithLifecycle()
    val dayDetail by viewModel.selectedDayDetail.collectAsStateWithLifecycle()
    val nextHoliday by viewModel.nextHoliday.collectAsStateWithLifecycle()
    val isWeekMode by viewModel.isWeekMode.collectAsStateWithLifecycle()
    val calColors = LocalCalendarColors.current

    val firstDayOfWeek = if (prefs.startMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(
        initialPage = yearMonthToPage(YearMonth.from(selectedDate)),
        pageCount = { TOTAL_MONTHS }
    )

    var showJumpDialog by remember { mutableStateOf(false) }
    var showCustomHolidayDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    LaunchedEffect(selectedDate) {
        val targetPage = yearMonthToPage(YearMonth.from(selectedDate))
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val ym = pageToYearMonth(settled)
                val currentSel = viewModel.selectedDate.value
                if (YearMonth.from(currentSel) != ym) {
                    val now = viewModel.today.value
                    val nextDate = if (YearMonth.from(now) == ym) {
                        now
                    } else {
                        ym.atDay(currentSel.dayOfMonth.coerceAtMost(ym.lengthOfMonth()))
                    }
                    viewModel.selectDate(nextDate)
                }
            }
    }

    val displayedYm = pageToYearMonth(pagerState.currentPage)
    val monthGanZhiSub = remember(displayedYm) {
        val mid = displayedYm.atDay(15)
        val detail = viewModel.engine.buildDayDetail(mid, today, firstDayOfWeek, null)
        val parts = detail.ganZhiFullText.split(" ")
        if (parts.size >= 2) "${parts[0]} · ${parts[1]}" else detail.lunarYearName
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 留白清秀顶部栏
        CalendarTopBar(
            displayedYm = displayedYm,
            subTitle = monthGanZhiSub,
            showTodayButton = selectedDate != today || displayedYm != YearMonth.from(today),
            isWeekMode = isWeekMode,
            onTitleClick = { showJumpDialog = true },
            onTodayClick = { viewModel.goToToday() },
            onToggleWeekMode = { viewModel.toggleWeekMode() },
            onSettingsClick = onOpenSettings
        )

        // 星期头（宽留白、轻字重）
        WeekdayHeaderRow(
            firstDayOfWeek = firstDayOfWeek,
            showWeekNumbers = prefs.showWeekNumbers
        )

        // 月视图或周视图主体（自然融入画布底色，零生硬色块）
        if (!isWeekMode) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            ) { page ->
                val ym = pageToYearMonth(page)
                val grid = remember(ym, firstDayOfWeek, today, holidays, reminders) {
                    viewModel.getMonthGrid(ym, firstDayOfWeek, today, holidays, reminders)
                }
                MonthGridView(
                    grid = grid,
                    selectedDate = selectedDate,
                    showWeekNumbers = prefs.showWeekNumbers,
                    onDayClick = { date ->
                        viewModel.selectDate(date)
                        val targetPage = yearMonthToPage(YearMonth.from(date))
                        if (targetPage != pagerState.currentPage) {
                            scope.launch { pagerState.animateScrollToPage(targetPage) }
                        }
                    }
                )
            }
        } else {
            val ym = YearMonth.from(selectedDate)
            val grid = remember(ym, firstDayOfWeek, today, holidays, reminders) {
                viewModel.getMonthGrid(ym, firstDayOfWeek, today, holidays, reminders)
            }
            val weekRow = grid.weeks.firstOrNull { row ->
                row.days.any { it.date == selectedDate }
            } ?: grid.weeks.first()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.shiftSelectedDate(-7) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上一周",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(modifier = Modifier.weight(1f)) {
                    WeekRowView(
                        weekOfYear = weekRow.weekOfYear,
                        days = weekRow.days,
                        selectedDate = selectedDate,
                        showWeekNumbers = prefs.showWeekNumbers,
                        highlightOutsideMonth = false,
                        onDayClick = { viewModel.selectDate(it) }
                    )
                }
                IconButton(
                    onClick = { viewModel.shiftSelectedDate(7) },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下一周",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 内缩极细丝线，制造杂志式留白边界
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 22.dp),
            color = calColors.hairline,
            thickness = 0.6.dp
        )

        // 下半区：留白呼吸卡片区
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectedDayDetailCard(
                detail = dayDetail,
                remindersForDay = remindersForDay,
                onEditHolidayClick = { showCustomHolidayDialog = true },
                onAddReminderClick = { showAddReminderDialog = true }
            )

            nextHoliday?.let { upcoming ->
                NextHolidayWhisperCard(
                    holiday = upcoming,
                    onClick = onOpenHolidayTab
                )
            }

            AnimatedVisibility(visible = prefs.showAlmanac) {
                DelicateAlmanacCard(
                    detail = dayDetail,
                    onClick = onOpenAlmanac
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showJumpDialog) {
        DateJumpDialog(
            initialDate = selectedDate,
            engine = viewModel.engine,
            onDismiss = { showJumpDialog = false },
            onConfirm = { picked ->
                showJumpDialog = false
                viewModel.selectDate(picked)
            }
        )
    }

    if (showCustomHolidayDialog) {
        CustomHolidayDialog(
            date = selectedDate,
            currentInfo = holidays[selectedDate],
            onDismiss = { showCustomHolidayDialog = false },
            onSave = { mark, note ->
                showCustomHolidayDialog = false
                viewModel.setCustomOverride(selectedDate, mark, note)
            }
        )
    }

    if (showAddReminderDialog) {
        ReminderEditorDialog(
            initialItem = null,
            defaultSolarDate = selectedDate,
            engine = viewModel.engine,
            onDismiss = { showAddReminderDialog = false },
            onSave = { item ->
                showAddReminderDialog = false
                viewModel.saveReminder(item)
            }
        )
    }
}

@Composable
private fun CalendarTopBar(
    displayedYm: YearMonth,
    subTitle: String,
    showTodayButton: Boolean,
    isWeekMode: Boolean,
    onTitleClick: () -> Unit,
    onTodayClick: () -> Unit,
    onToggleWeekMode: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 18.dp, top = 14.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onTitleClick)
                .padding(end = 6.dp, top = 2.dp, bottom = 2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${displayedYm.year}年 ${displayedYm.monthValue}月",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "▾",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subTitle,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 清秀轻量纯文字操作（告别笨重灰胶囊）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 3.dp)
        ) {
            if (showTodayButton) {
                Text(
                    text = "今",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onTodayClick)
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }

            Text(
                text = if (isWeekMode) "月视图" else "周视图",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleWeekMode)
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            )

            Text(
                text = "·",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            )

            Text(
                text = "设置",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSettingsClick)
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun WeekdayHeaderRow(
    firstDayOfWeek: DayOfWeek,
    showWeekNumbers: Boolean
) {
    val calColors = LocalCalendarColors.current
    val labels = if (firstDayOfWeek == DayOfWeek.MONDAY) {
        listOf("一" to false, "二" to false, "三" to false, "四" to false, "五" to false, "六" to true, "日" to true)
    } else {
        listOf("日" to true, "一" to false, "二" to false, "三" to false, "四" to false, "五" to false, "六" to true)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showWeekNumbers) {
            Text(
                text = "周",
                style = MaterialTheme.typography.labelSmall,
                color = calColors.mutedDayText,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(22.dp)
            )
        }
        labels.forEach { (text, isWeekend) ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.sp,
                color = if (isWeekend) calColors.weekendText else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MonthGridView(
    grid: MonthGridModel,
    selectedDate: LocalDate,
    showWeekNumbers: Boolean,
    onDayClick: (LocalDate) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        grid.weeks.forEach { week ->
            WeekRowView(
                weekOfYear = week.weekOfYear,
                days = week.days,
                selectedDate = selectedDate,
                showWeekNumbers = showWeekNumbers,
                highlightOutsideMonth = true,
                onDayClick = onDayClick
            )
        }
    }
}

@Composable
private fun WeekRowView(
    weekOfYear: Int,
    days: List<DayCellModel>,
    selectedDate: LocalDate,
    showWeekNumbers: Boolean,
    highlightOutsideMonth: Boolean,
    onDayClick: (LocalDate) -> Unit
) {
    val calColors = LocalCalendarColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showWeekNumbers) {
            Text(
                text = weekOfYear.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = calColors.mutedDayText,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(22.dp)
            )
        }
        days.forEach { cell ->
            DayCellItem(
                cell = cell,
                isSelected = cell.date == selectedDate,
                dimIfOutsideMonth = highlightOutsideMonth && !cell.inCurrentMonth,
                onClick = { onDayClick(cell.date) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DayCellItem(
    cell: DayCellModel,
    isSelected: Boolean,
    dimIfOutsideMonth: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val calColors = LocalCalendarColors.current
    val primary = MaterialTheme.colorScheme.primary

    val solarTextColor = when {
        isSelected -> primary
        dimIfOutsideMonth -> calColors.mutedDayText
        cell.isToday -> primary
        cell.isWeekend && cell.holidayMark != HolidayMark.WORK -> calColors.weekendText
        else -> MaterialTheme.colorScheme.onBackground
    }

    val lunarTextColor = when {
        isSelected -> primary
        dimIfOutsideMonth -> calColors.mutedDayText.copy(alpha = 0.8f)
        cell.lunarLabelType == LunarLabelType.FESTIVAL -> calColors.festivalText
        cell.lunarLabelType == LunarLabelType.SOLAR_TERM -> calColors.solarTermText
        cell.lunarLabelType == LunarLabelType.LUNAR_FIRST -> primary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val circleBg = if (isSelected) calColors.selectionFill else Color.Transparent
    val circleBorderColor = when {
        isSelected && calColors.selectionBorder != Color.Transparent -> calColors.selectionBorder
        cell.isToday && !isSelected -> calColors.todayRing.copy(alpha = 0.55f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(circleBg)
                .then(
                    if (circleBorderColor != Color.Transparent) {
                        Modifier.border(0.9.dp, circleBorderColor, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = cell.date.dayOfMonth.toString(),
                    fontSize = 15.5.sp,
                    fontWeight = if (isSelected || cell.isToday) FontWeight.Medium else FontWeight.Light,
                    color = solarTextColor,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = cell.lunarLabel,
                    fontSize = 9.5.sp,
                    fontWeight = if (cell.lunarLabelType != LunarLabelType.NORMAL || isSelected) {
                        FontWeight.Medium
                    } else {
                        FontWeight.Normal
                    },
                    color = lunarTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    lineHeight = 11.5.sp
                )
            }

            // 底部柔和提醒圆点
            if (cell.hasReminder) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(primary)
                )
            }
        }

        // 右上角清秀微标「休 / 班」（无笨重实心方框）
        if (cell.holidayMark != HolidayMark.NONE) {
            val markColor = if (cell.holidayMark == HolidayMark.REST) {
                calColors.restBadgeText.copy(alpha = if (dimIfOutsideMonth) 0.5f else 0.95f)
            } else {
                calColors.workBadgeText.copy(alpha = if (dimIfOutsideMonth) 0.5f else 0.9f)
            }
            Text(
                text = if (cell.holidayMark == HolidayMark.REST) "休" else "班",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Medium,
                color = markColor,
                lineHeight = 9.sp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayDetailCard(
    detail: DayDetailModel,
    remindersForDay: List<ReminderOccurrence>,
    onEditHolidayClick: () -> Unit,
    onAddReminderClick: () -> Unit
) {
    val calColors = LocalCalendarColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.6.dp, calColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${detail.lunarMonthName}${detail.lunarDayName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "· ${detail.relativeToTodayText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${detail.date.monthValue}月${detail.date.dayOfMonth}日 ${detail.dayOfWeekText} · 第${detail.weekOfYear}周 · ${detail.constellation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 轻盈文字快捷操作
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = "+ 提醒",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onAddReminderClick)
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    )
                    Text(
                        text = "｜",
                        style = MaterialTheme.typography.labelSmall,
                        color = calColors.hairline
                    )
                    Text(
                        text = "休/班",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onEditHolidayClick)
                            .padding(horizontal = 5.dp, vertical = 3.dp)
                    )
                }
            }

            // 仅在存在节日、法定休班或个人提醒时，展示清雅微标签
            val hasTags = remindersForDay.isNotEmpty() || detail.holidayInfo != null || detail.festivals.isNotEmpty()
            if (hasTags) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    remindersForDay.forEach { occ ->
                        val label = buildString {
                            append("${occ.reminder.type.displayName} · ${occ.reminder.title}")
                            occ.milestoneText?.let { append(" ($it)") }
                        }
                        WhisperTag(
                            text = label,
                            bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            fg = MaterialTheme.colorScheme.primary
                        )
                    }
                    detail.holidayInfo?.let { h ->
                        val isRest = h.mark == HolidayMark.REST
                        val prefix = if (h.isCustom) "自定义 · " else ""
                        val suffix = if (isRest) " · 休" else " · 调班"
                        WhisperTag(
                            text = "$prefix${h.name}$suffix",
                            bg = if (isRest) calColors.jiBadgeBg else MaterialTheme.colorScheme.surfaceVariant,
                            fg = if (isRest) calColors.jiBadgeText else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    detail.festivals.forEach { fest ->
                        WhisperTag(
                            text = fest,
                            bg = calColors.jiBadgeBg,
                            fg = calColors.festivalText
                        )
                    }
                }
            }

            // 杂志式底栏：干支 + 节气物候
            HorizontalDivider(color = calColors.hairline, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = detail.ganZhiFullText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val seasonSummary = buildString {
                    detail.solarTermText?.let { append(it) }
                    val pheno = detail.seasonTags.firstOrNull()?.removePrefix("物候 · ")
                    if (pheno != null) {
                        if (isNotEmpty()) append(" · ")
                        append(pheno)
                    }
                }
                if (seasonSummary.isNotBlank()) {
                    Text(
                        text = seasonSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = calColors.solarTermText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun NextHolidayWhisperCard(
    holiday: HolidayGroupModel,
    onClick: () -> Unit
) {
    val calColors = LocalCalendarColors.current
    val primary = MaterialTheme.colorScheme.primary

    val headline = buildAnnotatedString {
        if (holiday.isOngoing) {
            append("正在放假 · ")
            withStyle(SpanStyle(color = primary, fontWeight = FontWeight.Medium)) {
                append("${holiday.name} 第 ${holiday.ongoingDayIndex} 天")
            }
        } else {
            append("距 ")
            withStyle(SpanStyle(fontWeight = FontWeight.Medium)) {
                append("${holiday.startDate.year} ${holiday.name}")
            }
            append(" 还有 ")
            withStyle(SpanStyle(color = primary, fontWeight = FontWeight.SemiBold)) {
                append("${holiday.daysUntil}")
            }
            append(" 天")
        }
    }
    val rangeText = "${holiday.startDate.monthValue}/${holiday.startDate.dayOfMonth}–${holiday.endDate.monthValue}/${holiday.endDate.dayOfMonth} 休${holiday.totalOffDays}天 ›"

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.6.dp, calColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = rangeText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DelicateAlmanacCard(
    detail: DayDetailModel,
    onClick: () -> Unit
) {
    val calColors = LocalCalendarColors.current
    val summary = detail.almanacSummary

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.6.dp, calColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "今日宜忌",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${summary.duty}日 · ${summary.twelveStar}(${summary.twelveStarEcliptic}) ›",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 宜：清秀空心细圆环
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HollowBadgeCircle(text = "宜", color = calColors.yiBadgeText)
                Text(
                    text = summary.recommends.take(6).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // 忌：清秀空心细圆环
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HollowBadgeCircle(text = "忌", color = calColors.jiBadgeText)
                Text(
                    text = summary.avoids.take(6).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HollowBadgeCircle(text: String, color: Color) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .border(0.85.dp, color.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Normal,
            color = color,
            lineHeight = 11.sp
        )
    }
}

@Composable
private fun WhisperTag(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

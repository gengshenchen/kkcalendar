package com.karl.kkcalendar.ui.holiday

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.domain.model.HolidayGroupModel
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun HolidayScreen(
    viewModel: MainViewModel,
    onJumpToDate: (LocalDate) -> Unit
) {
    val today by viewModel.today.collectAsStateWithLifecycle()
    val holidays by viewModel.holidays.collectAsStateWithLifecycle()
    val nextHoliday by viewModel.nextHoliday.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    // 若已到年末且今年全部假期已结束，默认展示下一年以便用户查看即将到来的元旦/春节
    var displayYear by remember {
        mutableIntStateOf(nextHoliday?.startDate?.year ?: today.year)
    }

    LaunchedEffect(displayYear) {
        viewModel.maybeSyncYearOnDemand(displayYear)
    }

    val yearGroups = remember(displayYear, holidays, today) {
        viewModel.buildHolidayGroupsForYear(displayYear, holidays, today)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部年份切换与刷新（轻量化留白）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "放假安排",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (displayYear > 2010) displayYear-- }
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上一年", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "${displayYear}年",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = { if (displayYear < today.year + 2) displayYear++ }
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下一年", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                IconButton(
                    onClick = { viewModel.manualSyncHolidays() },
                    enabled = !isSyncing
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 1.6.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "同步最新放假表",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 下一个假期倒计时主卡片
            nextHoliday?.let { upcoming ->
                item(key = "hero_countdown") {
                    NextHolidayHeroCard(
                        holiday = upcoming,
                        onClick = { onJumpToDate(upcoming.startDate) }
                    )
                }
            }

            if (yearGroups.isEmpty()) {
                item(key = "empty_year") {
                    EmptyHolidayYearCard(
                        year = displayYear,
                        onSyncClick = { viewModel.manualSyncHolidays() }
                    )
                }
            } else {
                items(
                    items = yearGroups,
                    key = { "${it.name}_${it.startDate}" }
                ) { group ->
                    HolidayGroupCard(
                        group = group,
                        onClick = { onJumpToDate(group.startDate) }
                    )
                }
            }

            item(key = "footer_source") {
                Text(
                    text = "数据依据国务院办公厅法定节假日公告（开源 holiday-cn），可在日历或设置中手动微调「休/班」。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun NextHolidayHeroCard(
    holiday: HolidayGroupModel,
    onClick: () -> Unit
) {
    val calColors = LocalCalendarColors.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (holiday.isOngoing) "假期进行中" else "下一个法定节假日",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "${holiday.startDate.year}年 ${holiday.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (holiday.isOngoing) {
                        "第 ${holiday.ongoingDayIndex} 天"
                    } else {
                        "还有 ${holiday.daysUntil} 天"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "${formatMonthDay(holiday.startDate)} 至 ${formatMonthDay(holiday.endDate)} · 共连休 ${holiday.totalOffDays} 天 ›",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HolidayGroupCard(
    group: HolidayGroupModel,
    onClick: () -> Unit
) {
    val calColors = LocalCalendarColors.current
    val isPast = !group.isOngoing && group.daysUntil == null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, calColors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isPast) MaterialTheme.colorScheme.surfaceVariant else calColors.jiBadgeBg
                    ) {
                        Text(
                            text = "休 ${group.totalOffDays} 天",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else calColors.jiBadgeText,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                val statusText = when {
                    group.isOngoing -> "进行中"
                    group.daysUntil != null -> "${group.daysUntil}天后"
                    else -> "已过"
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        group.isOngoing -> MaterialTheme.colorScheme.primary
                        group.daysUntil != null -> calColors.solarTermText
                        else -> calColors.mutedDayText
                    },
                    fontWeight = FontWeight.Medium
                )
            }

            // 放假区间
            Text(
                text = "放假：${formatDateWithWeek(group.startDate)} — ${formatDateWithWeek(group.endDate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // 调休补班
            if (group.makeupWorkdays.isNotEmpty()) {
                val workText = group.makeupWorkdays.joinToString("、") { formatDateWithWeek(it) }
                Text(
                    text = "补班：$workText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "补班：无调休补班",
                    style = MaterialTheme.typography.bodySmall,
                    color = calColors.solarTermText
                )
            }

            // 拼假攻略
            group.leaveSuggestion?.let { suggestion ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = calColors.yiBadgeBg.copy(alpha = if (isPast) 0.45f else 0.9f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        ) {
                            Text(
                                text = "拼假",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = suggestion.summaryText,
                            style = MaterialTheme.typography.bodySmall,
                            color = calColors.yiBadgeText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHolidayYearCard(
    year: Int,
    onSyncClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, LocalCalendarColors.current.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "暂无 ${year}年 法定放假数据",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "国务院办公厅通常在每年 10–12 月公布次年放假安排。如果已公布，可点击右上角刷新同步。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onSyncClick)
            ) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        text = "立即检查更新",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

private fun formatMonthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

private fun formatDateWithWeek(date: LocalDate): String {
    val dow = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }
    return "${date.monthValue}月${date.dayOfMonth}日($dow)"
}

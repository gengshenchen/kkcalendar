package com.karl.kkcalendar.ui.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.domain.calculator.DateIntervalCalculator
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderItem
import com.karl.kkcalendar.domain.reminder.ReminderOccurrence
import com.karl.kkcalendar.domain.reminder.ReminderType
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.components.DateJumpDialog
import com.karl.kkcalendar.ui.components.ReminderEditorDialog
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private enum class ToolSubTab(val label: String) {
    REMINDERS("生日倒数"),
    CALCULATOR("工作日计算"),
    CONVERTER("公农历互转")
}

private val TOOL_LUNAR_DAY_NAMES = listOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
)

@Composable
fun ToolsScreen(
    viewModel: MainViewModel,
    onJumpToDate: (LocalDate) -> Unit
) {
    var subTab by rememberSaveable { mutableStateOf(ToolSubTab.REMINDERS) }
    val today by viewModel.today.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val holidays by viewModel.holidays.collectAsStateWithLifecycle()
    val reminders by viewModel.reminderOccurrences.collectAsStateWithLifecycle()

    var editingReminder by remember { mutableStateOf<ReminderItem?>(null) }
    var showNewReminderDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部栏 + 轻量化子标签切换
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 18.dp, top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "实用工具",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (subTab == ToolSubTab.REMINDERS) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showNewReminderDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "新增提醒",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "新增",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface
                        else Color.Transparent,
                        border = if (selected) BorderStroke(0.6.dp, LocalCalendarColors.current.hairline) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { subTab = tab }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 22.dp),
            color = LocalCalendarColors.current.hairline,
            thickness = 0.5.dp
        )

        when (subTab) {
            ToolSubTab.REMINDERS -> RemindersTabContent(
                reminders = reminders,
                onAddClick = { showNewReminderDialog = true },
                onEditClick = { editingReminder = it },
                onDeleteClick = { viewModel.deleteReminder(it.id) },
                onJumpToDate = onJumpToDate
            )
            ToolSubTab.CALCULATOR -> WorkdayCalculatorTabContent(
                today = today,
                holidays = holidays,
                engine = viewModel.engine,
                onJumpToDate = onJumpToDate
            )
            ToolSubTab.CONVERTER -> LunarConverterTabContent(
                initialDate = selectedDate,
                holidays = holidays,
                engine = viewModel.engine,
                onJumpToDate = onJumpToDate
            )
        }
    }

    if (showNewReminderDialog) {
        ReminderEditorDialog(
            initialItem = null,
            defaultSolarDate = selectedDate,
            engine = viewModel.engine,
            onDismiss = { showNewReminderDialog = false },
            onSave = { item ->
                showNewReminderDialog = false
                viewModel.saveReminder(item)
            }
        )
    }

    editingReminder?.let { target ->
        ReminderEditorDialog(
            initialItem = target,
            defaultSolarDate = selectedDate,
            engine = viewModel.engine,
            onDismiss = { editingReminder = null },
            onSave = { updated ->
                editingReminder = null
                viewModel.saveReminder(updated)
            }
        )
    }
}

@Composable
private fun RemindersTabContent(
    reminders: List<ReminderOccurrence>,
    onAddClick: () -> Unit,
    onEditClick: (ReminderItem) -> Unit,
    onDeleteClick: (ReminderItem) -> Unit,
    onJumpToDate: (LocalDate) -> Unit
) {
    val calColors = LocalCalendarColors.current

    if (reminders.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, calColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "还没有生日或倒数日",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "原生支持农历每年重复提醒（自动兼容腊月大小月与闰月），也可添加重要纪念日与倒数日，并同步标点到月历和桌面小组件。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(onClick = onAddClick) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("添加第一个提醒")
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items = reminders, key = { it.reminder.id }) { occ ->
            val rem = occ.reminder
            val isToday = occ.daysUntil == 0L
            val isPast = occ.daysUntil < 0L
            val badgeBg = when {
                isToday -> MaterialTheme.colorScheme.primary
                isPast -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.primaryContainer
            }
            val badgeFg = when {
                isToday -> MaterialTheme.colorScheme.onPrimary
                isPast -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onPrimaryContainer
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, calColors.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onEditClick(rem) }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when (rem.type) {
                                    ReminderType.BIRTHDAY -> calColors.jiBadgeBg
                                    ReminderType.ANNIVERSARY -> calColors.yiBadgeBg
                                    ReminderType.COUNTDOWN -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    text = rem.type.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (rem.type) {
                                        ReminderType.BIRTHDAY -> calColors.jiBadgeText
                                        ReminderType.ANNIVERSARY -> calColors.yiBadgeText
                                        ReminderType.COUNTDOWN -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = rem.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg
                        ) {
                            val countText = when {
                                isToday -> "就是今天"
                                occ.daysUntil > 0L -> "还有 ${occ.daysUntil} 天"
                                else -> "已过 ${-occ.daysUntil} 天"
                            }
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = badgeFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = buildString {
                            append(occ.dateRuleDisplay)
                            append(" · 下次 ")
                            append("${occ.nextDate.year}/${occ.nextDate.monthValue}/${occ.nextDate.dayOfMonth}")
                            occ.milestoneText?.let { append(" · $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (rem.note.isNotBlank()) {
                        Text(
                            text = rem.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val notifText = if (rem.notifyEnabled) {
                            val advText = ReminderCalculator.formatAdvanceDaysSummary(rem.normalizedAdvanceDays())
                            val modePrefix = if (rem.isAlarmMode) "闹钟强提醒：" else "通知："
                            "$modePrefix$advText %02d:%02d".format(rem.notifyHour, rem.notifyMinute)
                        } else {
                            "提醒已关闭"
                        }
                        Text(
                            text = notifText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rem.notifyEnabled && rem.isAlarmMode) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.weight(1f)
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onJumpToDate(occ.nextDate) }
                            ) {
                                Text(
                                    text = "看日历",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = { onDeleteClick(rem) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "删除提醒",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkdayCalculatorTabContent(
    today: LocalDate,
    holidays: Map<LocalDate, HolidayDayInfo>,
    engine: TymeCalendarEngine,
    onJumpToDate: (LocalDate) -> Unit
) {
    val calColors = LocalCalendarColors.current

    // 卡片1：日期间隔与真实工作日计算
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today.plusDays(30)) }
    var inclusive by remember { mutableStateOf(true) }
    var pickingStart by remember { mutableStateOf(false) }
    var pickingEnd by remember { mutableStateOf(false) }

    val intervalResult = remember(startDate, endDate, holidays, inclusive) {
        DateIntervalCalculator.calculateInterval(startDate, endDate, holidays, inclusive)
    }

    // 卡片2：日期推算（自然日 / 真实工作日）
    var baseDate by remember { mutableStateOf(today) }
    var offsetText by remember { mutableStateOf("10") }
    var isForward by remember { mutableStateOf(true) }
    var byWorkdays by remember { mutableStateOf(true) }
    var pickingBase by remember { mutableStateOf(false) }

    val parsedOffset = (offsetText.toIntOrNull() ?: 0).coerceIn(0, 3650)
    val signedOffset = if (isForward) parsedOffset else -parsedOffset
    val targetDate = remember(baseDate, signedOffset, byWorkdays, holidays) {
        if (byWorkdays) {
            DateIntervalCalculator.offsetByWorkingDays(baseDate, signedOffset, holidays)
        } else {
            baseDate.plusDays(signedOffset.toLong())
        }
    }
    val targetDetail = remember(targetDate, today, holidays) {
        engine.buildDayDetail(targetDate, today, DayOfWeek.MONDAY, holidays[targetDate])
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 卡片 1：日期间隔 & 真实工作日
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, calColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "日期间隔与真实工作日",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DateSelectBox(
                        label = "开始日期",
                        date = startDate,
                        onClick = { pickingStart = true },
                        modifier = Modifier.weight(1f)
                    )
                    DateSelectBox(
                        label = "结束日期",
                        date = endDate,
                        onClick = { pickingEnd = true },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "包含起始与结束当天（闭区间）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(checked = inclusive, onCheckedChange = { inclusive = it })
                }

                // 核心结果面板
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatMetric(
                            title = if (inclusive) "共自然日" else "相隔自然日",
                            value = "${intervalResult.totalDays} 天",
                            accent = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        StatMetric(
                            title = "真实工作日",
                            value = "${intervalResult.workingDays} 天",
                            accent = MaterialTheme.colorScheme.primary
                        )
                        StatMetric(
                            title = "休息日",
                            value = "${intervalResult.nonWorkingDays} 天",
                            accent = calColors.solarTermText
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MiniStatChip("约 ${intervalResult.weeks} 周零 ${intervalResult.remainingDays} 天")
                    MiniStatChip("法定休假 ${intervalResult.statutoryRestDays} 天")
                    MiniStatChip("调休补班 ${intervalResult.makeupWorkdays} 天")
                    MiniStatChip("普通周末 ${intervalResult.regularWeekendDays} 天")
                }
            }
        }

        // 卡片 2：前/后推算 N 天或 N 个工作日
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, calColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "日期推算（支持跳过法定节假日）",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                DateSelectBox(
                    label = "基准日期",
                    date = baseDate,
                    onClick = { pickingBase = true },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = isForward,
                        onClick = { isForward = true },
                        label = { Text("往后") }
                    )
                    FilterChip(
                        selected = !isForward,
                        onClick = { isForward = false },
                        label = { Text("往前") }
                    )
                    OutlinedTextField(
                        value = offsetText,
                        onValueChange = { txt ->
                            val clean = txt.filter { it.isDigit() }.take(4)
                            offsetText = clean
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        label = { Text("天数") },
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = byWorkdays,
                        onClick = { byWorkdays = true },
                        label = { Text("按真实工作日") }
                    )
                    FilterChip(
                        selected = !byWorkdays,
                        onClick = { byWorkdays = false },
                        label = { Text("按自然日") }
                    )
                    listOf(7, 15, 30, 100).forEach { preset ->
                        FilterChip(
                            selected = parsedOffset == preset,
                            onClick = { offsetText = preset.toString() },
                            label = { Text("${preset}天") }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${targetDate.year}年${targetDate.monthValue}月${targetDate.dayOfMonth}日 ${targetDetail.dayOfWeekText}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "农历 ${targetDetail.lunarFullText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            targetDetail.holidayInfo?.let { hi ->
                                val tag = if (hi.mark == HolidayMark.REST) "休假" else "调休补班"
                                Text(
                                    text = "${hi.name}（$tag）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        OutlinedButton(onClick = { onJumpToDate(targetDate) }) {
                            Text("看日历")
                        }
                    }
                }
            }
        }
    }

    if (pickingStart) {
        DateJumpDialog(
            initialDate = startDate,
            engine = engine,
            onDismiss = { pickingStart = false },
            onConfirm = { startDate = it; pickingStart = false }
        )
    }
    if (pickingEnd) {
        DateJumpDialog(
            initialDate = endDate,
            engine = engine,
            onDismiss = { pickingEnd = false },
            onConfirm = { endDate = it; pickingEnd = false }
        )
    }
    if (pickingBase) {
        DateJumpDialog(
            initialDate = baseDate,
            engine = engine,
            onDismiss = { pickingBase = false },
            onConfirm = { baseDate = it; pickingBase = false }
        )
    }
}

@Composable
private fun LunarConverterTabContent(
    initialDate: LocalDate,
    holidays: Map<LocalDate, HolidayDayInfo>,
    engine: TymeCalendarEngine,
    onJumpToDate: (LocalDate) -> Unit
) {
    val calColors = LocalCalendarColors.current
    var solarToLunarMode by rememberSaveable { mutableStateOf(true) }

    var sYear by remember { mutableIntStateOf(initialDate.year) }
    var sMonth by remember { mutableIntStateOf(initialDate.monthValue) }
    var sDay by remember { mutableIntStateOf(initialDate.dayOfMonth) }

    val initLunar = remember(initialDate) { engine.solarToLunar(initialDate) }
    var lYear by remember { mutableIntStateOf(initLunar.first) }
    var lMonthValue by remember { mutableIntStateOf(initLunar.second) }
    var lDay by remember { mutableIntStateOf(initLunar.third) }

    val sMaxDay = YearMonth.of(sYear, sMonth).lengthOfMonth()
    val safeSDay = sDay.coerceIn(1, sMaxDay)

    val lMonths = remember(lYear) { engine.getLunarMonthsOfYear(lYear) }
    val validLMonth = if (lMonths.any { it.first == lMonthValue }) {
        lMonthValue
    } else {
        lMonths.firstOrNull { it.first == kotlin.math.abs(lMonthValue) }?.first ?: lMonths.first().first
    }
    val lMaxDay = remember(lYear, validLMonth) { engine.getLunarMonthDayCount(lYear, validLMonth) }
    val safeLDay = lDay.coerceIn(1, lMaxDay)

    val resolvedSolar = remember(solarToLunarMode, sYear, sMonth, safeSDay, lYear, validLMonth, safeLDay) {
        if (solarToLunarMode) {
            LocalDate.of(sYear, sMonth, safeSDay)
        } else {
            engine.lunarToSolar(lYear, validLMonth, safeLDay)
        }
    }
    val detail = remember(resolvedSolar, holidays) {
        engine.buildDayDetail(resolvedSolar, LocalDate.now(), DayOfWeek.MONDAY, holidays[resolvedSolar])
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, calColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = solarToLunarMode,
                        onClick = {
                            if (!solarToLunarMode) {
                                val cur = engine.lunarToSolar(lYear, validLMonth, safeLDay)
                                sYear = cur.year; sMonth = cur.monthValue; sDay = cur.dayOfMonth
                                solarToLunarMode = true
                            }
                        },
                        label = { Text("公历 → 农历") }
                    )
                    FilterChip(
                        selected = !solarToLunarMode,
                        onClick = {
                            if (solarToLunarMode) {
                                val cur = LocalDate.of(sYear, sMonth, safeSDay)
                                val (ly, lm, ld) = engine.solarToLunar(cur)
                                lYear = ly; lMonthValue = lm; lDay = ld
                                solarToLunarMode = false
                            }
                        },
                        label = { Text("农历 → 公历（含闰月）") }
                    )
                }

                if (solarToLunarMode) {
                    ConverterStepper("公历年", "${sYear}年",
                        onPrev = { if (sYear > TymeCalendarEngine.MIN_YEAR) sYear-- },
                        onNext = { if (sYear < TymeCalendarEngine.MAX_YEAR) sYear++ }
                    )
                    ConverterStepper("公历月", "${sMonth}月",
                        onPrev = { sMonth = if (sMonth == 1) 12 else sMonth - 1 },
                        onNext = { sMonth = if (sMonth == 12) 1 else sMonth + 1 }
                    )
                    ConverterStepper("公历日", "${safeSDay}日",
                        onPrev = { sDay = if (safeSDay == 1) sMaxDay else safeSDay - 1 },
                        onNext = { sDay = if (safeSDay == sMaxDay) 1 else safeSDay + 1 }
                    )
                } else {
                    ConverterStepper("农历年", "${lYear}年",
                        onPrev = { if (lYear > TymeCalendarEngine.MIN_YEAR) lYear-- },
                        onNext = { if (lYear < TymeCalendarEngine.MAX_YEAR) lYear++ }
                    )
                    val lMonthName = lMonths.firstOrNull { it.first == validLMonth }?.second ?: "正月"
                    ConverterStepper("农历月", lMonthName,
                        onPrev = {
                            val idx = lMonths.indexOfFirst { it.first == validLMonth }.coerceAtLeast(0)
                            lMonthValue = lMonths[if (idx == 0) lMonths.lastIndex else idx - 1].first
                        },
                        onNext = {
                            val idx = lMonths.indexOfFirst { it.first == validLMonth }.coerceAtLeast(0)
                            lMonthValue = lMonths[if (idx == lMonths.lastIndex) 0 else idx + 1].first
                        }
                    )
                    ConverterStepper("农历日", TOOL_LUNAR_DAY_NAMES.getOrElse(safeLDay - 1) { "${safeLDay}日" },
                        onPrev = { lDay = if (safeLDay == 1) lMaxDay else safeLDay - 1 },
                        onNext = { lDay = if (safeLDay == lMaxDay) 1 else safeLDay + 1 }
                    )
                }
            }
        }

        // 转换结果卡
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, calColors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "转换结果",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${resolvedSolar.year}年${resolvedSolar.monthValue}月${resolvedSolar.dayOfMonth}日 ${detail.dayOfWeekText}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "农历 ${detail.lunarFullText}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${detail.ganZhiFullText} · ${detail.constellation} · 第${detail.weekOfYear}周（${detail.relativeToTodayText}）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                detail.solarTermText?.let {
                    Text(
                        text = "节气：$it",
                        style = MaterialTheme.typography.bodySmall,
                        color = calColors.solarTermText
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { onJumpToDate(resolvedSolar) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("在日历中查看这一天")
                }
            }
        }
    }
}

@Composable
private fun DateSelectBox(
    label: String,
    date: LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${date.year}-${"%02d".format(date.monthValue)}-${"%02d".format(date.dayOfMonth)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StatMetric(title: String, value: String, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun MiniStatChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ConverterStepper(
    label: String,
    valueText: String,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "减少$label")
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 10.dp)
            )
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "增加$label")
            }
        }
    }
}

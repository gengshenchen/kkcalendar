package com.karl.kkcalendar.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderItem
import com.karl.kkcalendar.domain.reminder.ReminderType
import com.karl.kkcalendar.reminder.ReminderNotificationScheduler
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val EDIT_LUNAR_DAY_NAMES = listOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
)

private val PRESET_ADVANCE_DAYS = listOf(0, 1, 3, 7, 15, 30)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorDialog(
    initialItem: ReminderItem?,
    defaultSolarDate: LocalDate,
    engine: TymeCalendarEngine,
    onDismiss: () -> Unit,
    onSave: (ReminderItem) -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val defaultLunar = remember(defaultSolarDate) { engine.solarToLunar(defaultSolarDate) }

    // 新增且默认日期是今天时，默认提醒时刻取「当前时间 + 5 分钟」，避免默认 09:00 已过期不响铃
    val defaultNotifyTime = remember(initialItem, defaultSolarDate) {
        if (initialItem != null) {
            LocalTime.of(initialItem.notifyHour, initialItem.notifyMinute)
        } else if (defaultSolarDate == today) {
            val nowPlus5 = LocalTime.now().plusMinutes(5)
            if (nowPlus5.isBefore(LocalTime.now())) LocalTime.of(23, 59) else nowPlus5
        } else {
            LocalTime.of(9, 0)
        }
    }

    var title by remember { mutableStateOf(initialItem?.title.orEmpty()) }
    var type by remember { mutableStateOf(initialItem?.type ?: ReminderType.BIRTHDAY) }
    var isLunar by remember { mutableStateOf(initialItem?.isLunar ?: true) }
    var repeatYearly by remember {
        mutableStateOf(initialItem?.repeatYearly ?: (type != ReminderType.COUNTDOWN))
    }
    var trackYear by remember {
        mutableStateOf(
            if (initialItem != null) initialItem.year > 0 else !repeatYearly
        )
    }

    var year by remember {
        mutableIntStateOf(
            when {
                initialItem != null && initialItem.year > 0 -> initialItem.year
                isLunar -> defaultLunar.first
                else -> defaultSolarDate.year
            }
        )
    }
    var monthValue by remember {
        mutableIntStateOf(
            initialItem?.monthValue ?: if (isLunar) defaultLunar.second else defaultSolarDate.monthValue
        )
    }
    var day by remember {
        mutableIntStateOf(
            initialItem?.day ?: if (isLunar) defaultLunar.third else defaultSolarDate.dayOfMonth
        )
    }

    var notifyEnabled by remember { mutableStateOf(initialItem?.notifyEnabled ?: true) }
    var selectedAdvanceDays by remember {
        mutableStateOf(
            initialItem?.normalizedAdvanceDays()?.toSet() ?: setOf(0)
        )
    }
    var customAdvanceInput by remember { mutableStateOf("") }

    var notifyHour by remember { mutableIntStateOf(defaultNotifyTime.hour) }
    var notifyMinute by remember { mutableIntStateOf(defaultNotifyTime.minute) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var showYearInputDialog by remember { mutableStateOf(false) }

    var isAlarmMode by remember { mutableStateOf(initialItem?.isAlarmMode ?: false) }
    var note by remember { mutableStateOf(initialItem?.note.orEmpty()) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // 倒数日目标年份允许从今年起步或任意 1901..2100（默认今年）
    val effectiveYearForLookup = year.coerceIn(TymeCalendarEngine.MIN_YEAR, TymeCalendarEngine.MAX_YEAR)
    val lunarMonths = remember(effectiveYearForLookup) {
        engine.getLunarMonthsOfYear(effectiveYearForLookup)
    }
    val validMonthValue = if (isLunar) {
        if (lunarMonths.any { it.first == monthValue }) monthValue
        else lunarMonths.firstOrNull { it.first == kotlin.math.abs(monthValue) }?.first
            ?: lunarMonths.first().first
    } else {
        monthValue.coerceIn(1, 12)
    }
    val maxDay = if (isLunar) {
        engine.getLunarMonthDayCount(effectiveYearForLookup, validMonthValue)
    } else {
        YearMonth.of(effectiveYearForLookup, validMonthValue).lengthOfMonth()
    }
    val safeDay = day.coerceIn(1, maxDay)

    // 先算出不依赖提前天数的目标发生日，以确定当前允许选择的提前天数上限
    val baseItem = ReminderItem(
        id = initialItem?.id ?: 0L,
        title = title.ifBlank { type.displayName },
        type = type,
        isLunar = isLunar,
        year = if (!repeatYearly || trackYear) effectiveYearForLookup else 0,
        monthValue = validMonthValue,
        day = safeDay,
        repeatYearly = repeatYearly,
        advanceDaysList = listOf(0),
        notifyHour = notifyHour,
        notifyMinute = notifyMinute,
        notifyEnabled = notifyEnabled,
        isAlarmMode = isAlarmMode,
        note = note
    )
    val previewOcc = remember(baseItem, today) {
        ReminderCalculator.computeOccurrence(baseItem, today)
    }

    // 针对一次性事件（不每年重复）：
    // - 若目标就是今天或已过（daysUntil <= 0），禁止选择任何「提前 X 天」，强制仅保留当天 (0)；
    // - 若距目标还有 N 天（N > 0），最多只允许提前 N 天（超过 N 天的提前日已经过去，不可选）。
    val daysUntilTarget = previewOcc.daysUntil
    val maxAllowedAdvanceDays: Int = when {
        repeatYearly -> 365
        daysUntilTarget <= 0L -> 0
        else -> daysUntilTarget.coerceAtMost(365L).toInt()
    }
    val canChooseAdvanceDays = maxAllowedAdvanceDays > 0

    val effectiveAdvanceDays = remember(selectedAdvanceDays, maxAllowedAdvanceDays) {
        if (maxAllowedAdvanceDays <= 0) {
            listOf(0)
        } else {
            selectedAdvanceDays
                .filter { it in 0..maxAllowedAdvanceDays }
                .sortedDescending()
                .ifEmpty { listOf(0) }
        }
    }

    val previewItem = baseItem.copy(advanceDaysList = effectiveAdvanceDays)
    val nowDateTime = LocalDateTime.now()
    val previewNextTrigger = remember(previewItem, nowDateTime.minute, nowDateTime.hour) {
        ReminderCalculator.computeNextTrigger(previewItem, nowDateTime)
    }
    val isOneTimePastTimeWarning = notifyEnabled && !repeatYearly && previewNextTrigger == null

    AlertDialog(
        onDismissRequest = onDismiss,
        // 禁止点击弹窗外部空白误触退出，防止编辑内容意外丢失
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = true
        ),
        title = {
            Text(
                text = if (initialItem == null) "新增生日 / 倒数日" else "编辑提醒",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 类型选择
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReminderType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                val oldType = type
                                type = t
                                if (initialItem == null && oldType != t) {
                                    when (t) {
                                        ReminderType.COUNTDOWN -> {
                                            repeatYearly = false
                                            trackYear = true
                                            // 倒数日默认切公历，年份默认为目标年（至少从今年起）
                                            if (isLunar) {
                                                val solar = engine.lunarToSolar(effectiveYearForLookup, validMonthValue, safeDay)
                                                year = maxOf(solar.year, today.year)
                                                monthValue = solar.monthValue
                                                day = solar.dayOfMonth
                                                isLunar = false
                                            } else if (year < today.year) {
                                                year = today.year
                                            }
                                            // 如果目标是今天且当前设定时间已过，自动调到当前+5分钟
                                            val candidateDate = LocalDate.of(
                                                year,
                                                monthValue.coerceIn(1, 12),
                                                day.coerceIn(1, YearMonth.of(year, monthValue.coerceIn(1, 12)).lengthOfMonth())
                                            )
                                            if (candidateDate == today) {
                                                val curT = LocalTime.of(notifyHour, notifyMinute)
                                                if (!curT.isAfter(LocalTime.now())) {
                                                    val nextT = LocalTime.now().plusMinutes(5)
                                                    notifyHour = nextT.hour
                                                    notifyMinute = nextT.minute
                                                }
                                            }
                                        }
                                        ReminderType.BIRTHDAY -> {
                                            repeatYearly = true
                                            if (!isLunar) {
                                                val solar = LocalDate.of(effectiveYearForLookup, validMonthValue, safeDay)
                                                val (ly, lm, ld) = engine.solarToLunar(solar)
                                                year = ly; monthValue = lm; day = ld
                                                isLunar = true
                                            }
                                        }
                                        ReminderType.ANNIVERSARY -> {
                                            repeatYearly = true
                                        }
                                    }
                                }
                            },
                            label = { Text(t.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 24) title = it },
                    label = {
                        Text(
                            when (type) {
                                ReminderType.BIRTHDAY -> "名称（如：妈妈生日）"
                                ReminderType.ANNIVERSARY -> "名称（如：结婚纪念日）"
                                ReminderType.COUNTDOWN -> "要做的事（如：交房租 / 续签合同）"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // 历法 & 每年重复
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = isLunar,
                            onClick = {
                                if (!isLunar) {
                                    val solar = LocalDate.of(effectiveYearForLookup, validMonthValue, safeDay)
                                    val (ly, lm, ld) = engine.solarToLunar(solar)
                                    year = ly; monthValue = lm; day = ld
                                    isLunar = true
                                }
                            },
                            label = { Text("农历") }
                        )
                        FilterChip(
                            selected = !isLunar,
                            onClick = {
                                if (isLunar) {
                                    val solar = engine.lunarToSolar(effectiveYearForLookup, validMonthValue, safeDay)
                                    year = solar.year; monthValue = solar.monthValue; day = solar.dayOfMonth
                                    isLunar = false
                                }
                            },
                            label = { Text("公历") }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("每年重复", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = repeatYearly,
                            onCheckedChange = {
                                repeatYearly = it
                                if (!it) trackYear = true
                            },
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }

                if (repeatYearly) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (type == ReminderType.BIRTHDAY) "记录出生年份（计算岁数）" else "记录起始年份（计算周年）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(checked = trackYear, onCheckedChange = { trackYear = it })
                    }
                }

                // 年份步进器（清晰语义 + 快捷年份 + 点击直输）
                if (!repeatYearly || trackYear) {
                    val yearLabel = when {
                        !repeatYearly -> if (isLunar) "目标农历年" else "目标年份"
                        type == ReminderType.BIRTHDAY -> if (isLunar) "出生农历年" else "出生年份"
                        else -> if (isLunar) "起始农历年" else "起始年份"
                    }
                    CompactStepperRow(
                        label = yearLabel,
                        valueText = "${effectiveYearForLookup}年 ▾",
                        onPrev = { if (year > TymeCalendarEngine.MIN_YEAR) year-- },
                        onNext = { if (year < TymeCalendarEngine.MAX_YEAR) year++ },
                        onValueClick = { showYearInputDialog = true }
                    )

                    // 快捷年份切换：倒数日提供「今年/明年/后年」，生日/纪念日提供「-10年/+10年/今年」
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!repeatYearly) {
                            listOf(
                                today.year to "今年(${today.year})",
                                (today.year + 1) to "明年(${today.year + 1})",
                                (today.year + 2) to "后年(${today.year + 2})"
                            ).forEach { (y, lbl) ->
                                FilterChip(
                                    selected = effectiveYearForLookup == y,
                                    onClick = { year = y },
                                    label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { year = (year - 10).coerceAtLeast(TymeCalendarEngine.MIN_YEAR) }
                            ) {
                                Text("-10年", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { year = (year + 10).coerceAtMost(TymeCalendarEngine.MAX_YEAR) }
                            ) {
                                Text("+10年", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(onClick = { showYearInputDialog = true }) {
                                Text("输入年份", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }

                val monthText = if (isLunar) {
                    lunarMonths.firstOrNull { it.first == validMonthValue }?.second ?: "正月"
                } else {
                    "${validMonthValue}月"
                }
                CompactStepperRow(
                    label = if (isLunar) "农历月" else "月份",
                    valueText = monthText,
                    onPrev = {
                        if (isLunar) {
                            val idx = lunarMonths.indexOfFirst { it.first == validMonthValue }.coerceAtLeast(0)
                            val prev = if (idx == 0) lunarMonths.lastIndex else idx - 1
                            monthValue = lunarMonths[prev].first
                        } else {
                            monthValue = if (validMonthValue == 1) 12 else validMonthValue - 1
                        }
                    },
                    onNext = {
                        if (isLunar) {
                            val idx = lunarMonths.indexOfFirst { it.first == validMonthValue }.coerceAtLeast(0)
                            val next = if (idx == lunarMonths.lastIndex) 0 else idx + 1
                            monthValue = lunarMonths[next].first
                        } else {
                            monthValue = if (validMonthValue == 12) 1 else validMonthValue + 1
                        }
                    }
                )

                val dayText = if (isLunar) {
                    EDIT_LUNAR_DAY_NAMES.getOrElse(safeDay - 1) { "${safeDay}日" }
                } else {
                    "${safeDay}日"
                }
                CompactStepperRow(
                    label = if (isLunar) "农历日" else "日期",
                    valueText = dayText,
                    onPrev = { day = if (safeDay == 1) maxDay else safeDay - 1 },
                    onNext = { day = if (safeDay == maxDay) 1 else safeDay + 1 }
                )

                // 下次发生与触发时刻预览
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val daysDesc = when {
                            previewOcc.daysUntil == 0L -> "就在今天"
                            previewOcc.daysUntil > 0L -> "还有 ${previewOcc.daysUntil} 天"
                            else -> "已过 ${-previewOcc.daysUntil} 天"
                        }
                        Text(
                            text = "正日：${previewOcc.nextDate.year}年${previewOcc.nextDate.monthValue}月${previewOcc.nextDate.dayOfMonth}日（$daysDesc）",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        previewOcc.milestoneText?.let { ms ->
                            Text(
                                text = ms,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (notifyEnabled) {
                            if (previewNextTrigger != null) {
                                val triggerFmt = previewNextTrigger.triggerDateTime.format(
                                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
                                )
                                val advTag = if (previewNextTrigger.advanceDays == 0) "当天" else "提前${previewNextTrigger.advanceDays}天"
                                Text(
                                    text = "下次触发：$triggerFmt（$advTag）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            } else {
                                Text(
                                    text = "⚠ 提醒时刻已过，不会响铃，请把日期或时间调到未来",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // 提醒开关
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("开启定时提醒", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = notifyEnabled,
                        onCheckedChange = { enabled ->
                            notifyEnabled = enabled
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !ReminderNotificationScheduler.hasNotificationPermission(context)
                            ) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }

                if (notifyEnabled) {
                    // 1. 提前天数（根据目标日期智能隐藏不可选的过期提前天数）
                    if (!canChooseAdvanceDays) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (daysUntilTarget == 0L) {
                                    "提醒日期：仅当天（目标日期就是今天，已隐藏不可选的提前天数）"
                                } else {
                                    "提醒日期：目标日期已过，请调整目标日期后再设置提前提醒"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        val advHeader = if (repeatYearly) {
                            if (daysUntilTarget == 0L) {
                                "提前天数（今年正日在今天，所选提前天数将于明年周期生效）"
                            } else {
                                "提前天数（支持多选组合）"
                            }
                        } else {
                            "提前天数（支持多选，距目标 ${daysUntilTarget} 天，最多提前 ${maxAllowedAdvanceDays} 天）"
                        }
                        Text(
                            text = advHeader,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val availableChips = remember(selectedAdvanceDays, maxAllowedAdvanceDays) {
                            (PRESET_ADVANCE_DAYS + selectedAdvanceDays)
                                .filter { it in 0..maxAllowedAdvanceDays }
                                .distinct()
                                .sorted()
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            availableChips.forEach { d ->
                                val isSelected = d in effectiveAdvanceDays
                                val isCustom = d !in PRESET_ADVANCE_DAYS
                                val label = when {
                                    d == 0 -> "当天"
                                    isCustom -> "提前${d}天 ×"
                                    else -> "提前${d}天"
                                }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        val curSet = effectiveAdvanceDays.toSet()
                                        selectedAdvanceDays = if (isSelected) {
                                            (curSet - d).ifEmpty { setOf(0) }
                                        } else {
                                            curSet + d
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        // 自定义提前天数输入行（自动校验不超过 maxAllowedAdvanceDays）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = customAdvanceInput,
                                onValueChange = { txt -> customAdvanceInput = txt.filter { it.isDigit() }.take(3) },
                                label = { Text("自定义提前天数 (1-$maxAllowedAdvanceDays)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val v = customAdvanceInput.toIntOrNull()?.coerceIn(0, maxAllowedAdvanceDays)
                                    if (v != null) {
                                        selectedAdvanceDays = effectiveAdvanceDays.toSet() + v
                                        customAdvanceInput = ""
                                    }
                                },
                                enabled = customAdvanceInput.toIntOrNull()?.let { it in 0..maxAllowedAdvanceDays } == true
                            ) {
                                Text("添加")
                            }
                        }
                    }

                    // 2. 自定义精确时分选择
                    Text(
                        text = "提醒时间（精确到分钟）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOneTimePastTimeWarning) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showTimePickerDialog = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "%02d:%02d".format(notifyHour, notifyMinute),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isOneTimePastTimeWarning) {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                            Text(
                                text = "点击自定义时分 ›",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isOneTimePastTimeWarning) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            (7 to 30) to "07:30",
                            (9 to 0) to "09:00",
                            (12 to 0) to "12:00",
                            (20 to 0) to "20:00"
                        ).forEach { (hm, lbl) ->
                            FilterChip(
                                selected = notifyHour == hm.first && notifyMinute == hm.second,
                                onClick = { notifyHour = hm.first; notifyMinute = hm.second },
                                label = { Text(lbl) }
                            )
                        }
                    }

                    // 3. 闹钟强提醒模式切换
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(
                                        text = "闹钟强提醒模式",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "准点持续响铃/震动 + 锁屏全屏弹窗 + 稍后 10 分钟",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = isAlarmMode,
                                    onCheckedChange = { isAlarmMode = it }
                                )
                            }

                            if (isAlarmMode) {
                                val exactGranted = ReminderNotificationScheduler.canScheduleExactAlarms(context)
                                val fullScreenGranted = ReminderNotificationScheduler.canUseFullScreenIntent(context)
                                if (!exactGranted || !fullScreenGranted) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (!exactGranted) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            ReminderNotificationScheduler.buildExactAlarmSettingsIntent(context)
                                                        )
                                                    }
                                                }
                                            ) {
                                                Text("开启精确闹钟权限", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        if (!fullScreenGranted) {
                                            OutlinedButton(
                                                onClick = {
                                                    runCatching {
                                                        context.startActivity(
                                                            ReminderNotificationScheduler.buildFullScreenSettingsIntent(context)
                                                        )
                                                    }
                                                }
                                            ) {
                                                Text("开启锁屏全屏弹窗", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 60) note = it },
                    label = { Text("备注（具体要做的事，可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (notifyEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderNotificationScheduler.hasNotificationPermission(context)
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    onSave(
                        previewItem.copy(
                            title = title.trim().ifBlank {
                                when (type) {
                                    ReminderType.BIRTHDAY -> "重要生日"
                                    ReminderType.ANNIVERSARY -> "纪念日"
                                    ReminderType.COUNTDOWN -> "待办倒数日"
                                }
                            }
                        )
                    )
                }
            ) {
                Text("保存", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )

    if (showTimePickerDialog) {
        ExactTimePickerDialog(
            initialHour = notifyHour,
            initialMinute = notifyMinute,
            onDismiss = { showTimePickerDialog = false },
            onConfirm = { h, m ->
                notifyHour = h
                notifyMinute = m
                showTimePickerDialog = false
            }
        )
    }

    if (showYearInputDialog) {
        DirectYearInputDialog(
            initialYear = effectiveYearForLookup,
            onDismiss = { showYearInputDialog = false },
            onConfirm = { picked ->
                year = picked
                showYearInputDialog = false
            }
        )
    }
}

@Composable
private fun DirectYearInputDialog(
    initialYear: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var input by remember { mutableStateOf(initialYear.toString()) }
    val parsed = input.toIntOrNull()
    val valid = parsed != null && parsed in TymeCalendarEngine.MIN_YEAR..TymeCalendarEngine.MAX_YEAR

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text("输入年份", style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { txt -> input = txt.filter { it.isDigit() }.take(4) },
                label = { Text("年份（${TymeCalendarEngine.MIN_YEAR}-${TymeCalendarEngine.MAX_YEAR}）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = input.isNotEmpty() && !valid,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (valid) onConfirm(parsed!!) },
                enabled = valid
            ) {
                Text("确定", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExactTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    var useKeyboardInput by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("选择提醒时间", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                    Text(if (useKeyboardInput) "表盘选择" else "键盘输入")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (useKeyboardInput) {
                    TimeInput(state = state)
                } else {
                    TimePicker(state = state)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("确定", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun CompactStepperRow(
    label: String,
    valueText: String,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onValueClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "减少$label")
            }
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (onValueClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .then(if (onValueClick != null) Modifier.clickable(onClick = onValueClick) else Modifier)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.width(2.dp))
            IconButton(onClick = onNext) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "增加$label")
            }
        }
    }
}

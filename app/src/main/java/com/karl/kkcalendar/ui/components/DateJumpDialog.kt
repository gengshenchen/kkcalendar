package com.karl.kkcalendar.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import java.time.LocalDate
import java.time.YearMonth

private val LUNAR_DAY_NAMES = listOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十"
)

/**
 * 公历 / 农历双模式快速日期跳转弹窗。
 */
@Composable
fun DateJumpDialog(
    initialDate: LocalDate,
    engine: TymeCalendarEngine,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit
) {
    var isLunarMode by remember { mutableStateOf(false) }

    // 公历状态
    var solarYear by remember { mutableIntStateOf(initialDate.year) }
    var solarMonth by remember { mutableIntStateOf(initialDate.monthValue) }
    var solarDay by remember { mutableIntStateOf(initialDate.dayOfMonth) }

    // 农历状态
    val initLunar = remember(initialDate) { engine.solarToLunar(initialDate) }
    var lunarYear by remember { mutableIntStateOf(initLunar.first) }
    var lunarMonthWithLeap by remember { mutableIntStateOf(initLunar.second) }
    var lunarDay by remember { mutableIntStateOf(initLunar.third) }

    val solarMaxDay = YearMonth.of(solarYear, solarMonth).lengthOfMonth()
    val safeSolarDay = solarDay.coerceIn(1, solarMaxDay)

    val lunarMonths = remember(lunarYear) { engine.getLunarMonthsOfYear(lunarYear) }
    val validLunarMonth = if (lunarMonths.any { it.first == lunarMonthWithLeap }) {
        lunarMonthWithLeap
    } else {
        lunarMonths.firstOrNull { it.first == kotlin.math.abs(lunarMonthWithLeap) }?.first
            ?: lunarMonths.first().first
    }
    val lunarMonthName = lunarMonths.firstOrNull { it.first == validLunarMonth }?.second ?: "正月"
    val lunarMaxDay = remember(lunarYear, validLunarMonth) {
        engine.getLunarMonthDayCount(lunarYear, validLunarMonth)
    }
    val safeLunarDay = lunarDay.coerceIn(1, lunarMaxDay)

    val previewDate = remember(isLunarMode, solarYear, solarMonth, safeSolarDay, lunarYear, validLunarMonth, safeLunarDay) {
        if (isLunarMode) {
            engine.lunarToSolar(lunarYear, validLunarMonth, safeLunarDay)
        } else {
            LocalDate.of(solarYear, solarMonth, safeSolarDay)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "跳转日期", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isLunarMode,
                        onClick = {
                            if (isLunarMode) {
                                val current = engine.lunarToSolar(lunarYear, validLunarMonth, safeLunarDay)
                                solarYear = current.year
                                solarMonth = current.monthValue
                                solarDay = current.dayOfMonth
                                isLunarMode = false
                            }
                        },
                        label = { Text("公历") }
                    )
                    FilterChip(
                        selected = isLunarMode,
                        onClick = {
                            if (!isLunarMode) {
                                val current = LocalDate.of(solarYear, solarMonth, safeSolarDay)
                                val (ly, lm, ld) = engine.solarToLunar(current)
                                lunarYear = ly
                                lunarMonthWithLeap = lm
                                lunarDay = ld
                                isLunarMode = true
                            }
                        },
                        label = { Text("农历") }
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!isLunarMode) {
                    StepperRow(
                        label = "年份",
                        valueText = "${solarYear}年",
                        onPrev = { if (solarYear > TymeCalendarEngine.MIN_YEAR) solarYear-- },
                        onNext = { if (solarYear < TymeCalendarEngine.MAX_YEAR) solarYear++ }
                    )
                    StepperRow(
                        label = "月份",
                        valueText = "${solarMonth}月",
                        onPrev = { solarMonth = if (solarMonth == 1) 12 else solarMonth - 1 },
                        onNext = { solarMonth = if (solarMonth == 12) 1 else solarMonth + 1 }
                    )
                    StepperRow(
                        label = "日期",
                        valueText = "${safeSolarDay}日",
                        onPrev = { solarDay = if (safeSolarDay == 1) solarMaxDay else safeSolarDay - 1 },
                        onNext = { solarDay = if (safeSolarDay == solarMaxDay) 1 else safeSolarDay + 1 }
                    )
                } else {
                    StepperRow(
                        label = "农历年",
                        valueText = "${lunarYear}年",
                        onPrev = { if (lunarYear > TymeCalendarEngine.MIN_YEAR) lunarYear-- },
                        onNext = { if (lunarYear < TymeCalendarEngine.MAX_YEAR) lunarYear++ }
                    )
                    StepperRow(
                        label = "农历月",
                        valueText = lunarMonthName,
                        onPrev = {
                            val idx = lunarMonths.indexOfFirst { it.first == validLunarMonth }.coerceAtLeast(0)
                            val prevIdx = if (idx == 0) lunarMonths.lastIndex else idx - 1
                            lunarMonthWithLeap = lunarMonths[prevIdx].first
                        },
                        onNext = {
                            val idx = lunarMonths.indexOfFirst { it.first == validLunarMonth }.coerceAtLeast(0)
                            val nextIdx = if (idx == lunarMonths.lastIndex) 0 else idx + 1
                            lunarMonthWithLeap = lunarMonths[nextIdx].first
                        }
                    )
                    StepperRow(
                        label = "农历日",
                        valueText = LUNAR_DAY_NAMES.getOrElse(safeLunarDay - 1) { "${safeLunarDay}日" },
                        onPrev = { lunarDay = if (safeLunarDay == 1) lunarMaxDay else safeLunarDay - 1 },
                        onNext = { lunarDay = if (safeLunarDay == lunarMaxDay) 1 else safeLunarDay + 1 }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val previewLunar = remember(previewDate) {
                        val (ly, lm, ld) = engine.solarToLunar(previewDate)
                        val mName = engine.getLunarMonthsOfYear(ly).firstOrNull { it.first == lm }?.second.orEmpty()
                        val dName = LUNAR_DAY_NAMES.getOrElse(ld - 1) { "" }
                        "${ly}年$mName$dName"
                    }
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "对应公历：${previewDate.year}年${previewDate.monthValue}月${previewDate.dayOfMonth}日",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "对应农历：$previewLunar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(previewDate) }) {
                Text("跳转", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onConfirm(LocalDate.now()) }) {
                    Text("回今天")
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onDismiss) {
                    Text("取消")
                }
            }
        }
    )
}

@Composable
private fun StepperRow(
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
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "减少$label"
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "增加$label"
                )
            }
        }
    }
}

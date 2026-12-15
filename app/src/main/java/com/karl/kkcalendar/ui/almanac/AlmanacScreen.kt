package com.karl.kkcalendar.ui.almanac

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.domain.model.AlmanacDetailModel
import com.karl.kkcalendar.domain.model.AlmanacHourModel
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import java.time.LocalTime

@Composable
fun AlmanacScreen(
    viewModel: MainViewModel
) {
    val almanac by viewModel.selectedAlmanacDetail.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val calColors = LocalCalendarColors.current

    // 默认选中当前时辰（若查看今天）或辰时
    val defaultHourIndex = remember(almanac.date) {
        if (almanac.date == today) {
            val h = LocalTime.now().hour
            ((h + 1) / 2) % 12
        } else {
            4 // 辰时
        }
    }
    var selectedHourIndex by remember(almanac.date) { mutableIntStateOf(defaultHourIndex) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 顶部日期切换栏（融入画布，清秀留白）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { viewModel.shiftSelectedDate(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "前一天", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${almanac.date.year}年 ${almanac.date.monthValue}月${almanac.date.dayOfMonth}日",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = almanac.lunarFullText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (almanac.date != today) {
                    Text(
                        text = "今",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { viewModel.goToToday() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                IconButton(onClick = { viewModel.shiftSelectedDate(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "后一天", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 22.dp),
            color = calColors.hairline,
            thickness = 0.5.dp
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. 干支、纳音、值神、冲煞概览卡
            AlmanacHeaderCard(almanac = almanac)

            // 2. 完整宜忌卡
            AlmanacYiJiCard(almanac = almanac)

            // 3. 十二时辰吉凶宜忌
            AlmanacHoursCard(
                hours = almanac.hours,
                selectedIndex = selectedHourIndex.coerceIn(0, (almanac.hours.size - 1).coerceAtLeast(0)),
                onSelectHour = { selectedHourIndex = it }
            )

            // 4. 吉神方位（喜神/财神/福神/阳贵/阴贵）
            AlmanacDirectionsCard(almanac = almanac)

            // 5. 神煞、彭祖百忌与胎神
            AlmanacGodsAndPengZuCard(almanac = almanac)

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AlmanacHeaderCard(almanac: AlmanacDetailModel) {
    val calColors = LocalCalendarColors.current
    val isLuckyDay = almanac.twelveStarLuck == "吉"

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${almanac.ganZhiYear} · ${almanac.ganZhiMonth} · ${almanac.ganZhiDay}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLuckyDay) calColors.yiBadgeBg else calColors.jiBadgeBg
                ) {
                    Text(
                        text = "${almanac.twelveStar} · ${almanac.twelveStarEcliptic}${almanac.twelveStarLuck}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isLuckyDay) calColors.yiBadgeText else calColors.jiBadgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = calColors.cardBorder, thickness = 0.6.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KeyValueMini(label = "建除", value = almanac.duty, modifier = Modifier.weight(1f))
                KeyValueMini(label = "纳音", value = almanac.dayNaYin, modifier = Modifier.weight(1f))
                KeyValueMini(label = "冲煞", value = almanac.clashSummary, modifier = Modifier.weight(1.2f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KeyValueMini(label = "星宿", value = almanac.twentyEightStar, modifier = Modifier.weight(1.4f))
                KeyValueMini(label = "月相", value = almanac.moonPhase, modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlmanacYiJiCard(almanac: AlmanacDetailModel) {
    val calColors = LocalCalendarColors.current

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
            // 宜：清秀空心细环
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(0.9.dp, calColors.yiBadgeText.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "宜",
                        style = MaterialTheme.typography.labelMedium,
                        color = calColors.yiBadgeText
                    )
                }
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    almanac.recommends.forEach { item ->
                        TagPill(text = item, bg = calColors.yiBadgeBg, fg = calColors.yiBadgeText)
                    }
                }
            }

            HorizontalDivider(color = calColors.hairline, thickness = 0.5.dp)

            // 忌：清秀空心细环
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(0.9.dp, calColors.jiBadgeText.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "忌",
                        style = MaterialTheme.typography.labelMedium,
                        color = calColors.jiBadgeText
                    )
                }
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    almanac.avoids.forEach { item ->
                        TagPill(text = item, bg = calColors.jiBadgeBg, fg = calColors.jiBadgeText)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlmanacHoursCard(
    hours: List<AlmanacHourModel>,
    selectedIndex: Int,
    onSelectHour: (Int) -> Unit
) {
    val calColors = LocalCalendarColors.current
    val currentHour = hours.getOrNull(selectedIndex) ?: return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, calColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "时辰吉凶",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${currentHour.ganZhi} · ${currentHour.branchName}（${currentHour.timeRange}）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(hours) { idx, hour ->
                    val selected = idx == selectedIndex
                    val border = if (selected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(0.8.dp, calColors.cardBorder)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = border,
                        modifier = Modifier
                            .width(62.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectHour(idx) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = hour.branchName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = hour.ganZhi,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (hour.isAuspicious) calColors.yiBadgeBg else calColors.jiBadgeBg
                            ) {
                                Text(
                                    text = if (hour.isAuspicious) "吉" else "凶",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hour.isAuspicious) calColors.yiBadgeText else calColors.jiBadgeText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 当前选中时辰详情
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "值神：${currentHour.twelveStar}（${if (currentHour.isAuspicious) "黄道吉时" else "黑道凶时"}）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "时宜：${currentHour.recommends.joinToString("  ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = calColors.yiBadgeText
                )
                Text(
                    text = "时忌：${currentHour.avoids.joinToString("  ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = calColors.jiBadgeText
                )
            }
        }
    }
}

@Composable
private fun AlmanacDirectionsCard(almanac: AlmanacDetailModel) {
    val calColors = LocalCalendarColors.current
    val items = listOf(
        "喜神" to almanac.joyDirection,
        "财神" to almanac.wealthDirection,
        "福神" to almanac.mascotDirection,
        "阳贵" to almanac.yangNobleDirection,
        "阴贵" to almanac.yinNobleDirection
    )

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
                text = "吉神方位",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                items.forEach { (title, dir) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dir,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlmanacGodsAndPengZuCard(almanac: AlmanacDetailModel) {
    val calColors = LocalCalendarColors.current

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
            DetailLine(label = "彭祖百忌", value = almanac.pengZu)
            DetailLine(label = "胎神占方", value = almanac.fetusPosition)
            HorizontalDivider(color = calColors.cardBorder, thickness = 0.6.dp)
            DetailLine(label = "吉神宜趋", value = almanac.auspiciousGods.joinToString("  "))
            DetailLine(label = "凶煞宜忌", value = almanac.inauspiciousGods.joinToString("  "))
        }
    }
}

@Composable
private fun KeyValueMini(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(62.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TagPill(text: String, bg: Color, fg: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

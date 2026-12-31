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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.domain.almanac.AlmanacExplainer
import com.karl.kkcalendar.domain.almanac.AlmanacPlainSummary
import com.karl.kkcalendar.domain.almanac.AlmanacTermExplanation
import com.karl.kkcalendar.domain.model.AlmanacDetailModel
import com.karl.kkcalendar.domain.model.AlmanacHourModel
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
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
    var usePlainLanguage by rememberSaveable { mutableStateOf(false) }
    var activeExplanation by remember { mutableStateOf<AlmanacTermExplanation?>(null) }
    var showReadingGuide by remember { mutableStateOf(false) }

    val plainSummary = remember(almanac) {
        AlmanacExplainer.buildPlainSummary(almanac)
    }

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
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "前一天",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "后一天",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // 仅使用 material-icons-core，手绘 22dp 空心圆问号按钮避免额外依赖
                IconButton(onClick = { showReadingGuide = true }) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .border(
                                width = 1.2.dp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "?",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 13.sp
                        )
                    }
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
            // 0. 顶部白话速览卡
            AlmanacPlainSummaryCard(
                summary = plainSummary,
                onOpenGuide = { showReadingGuide = true }
            )

            // 1. 干支、纳音、值神、冲煞概览卡（每项均可点击查看白话解释）
            AlmanacHeaderCard(
                almanac = almanac,
                onExplain = { activeExplanation = it }
            )

            // 2. 完整宜忌卡（支持「传统 / 白话」切换 + 点词条弹窗）
            AlmanacYiJiCard(
                almanac = almanac,
                usePlainLanguage = usePlainLanguage,
                onTogglePlainLanguage = { usePlainLanguage = it },
                onClickTerm = { raw -> activeExplanation = AlmanacExplainer.explainTaboo(raw) }
            )

            // 3. 十二时辰吉凶宜忌
            AlmanacHoursCard(
                hours = almanac.hours,
                selectedIndex = selectedHourIndex.coerceIn(0, (almanac.hours.size - 1).coerceAtLeast(0)),
                usePlainLanguage = usePlainLanguage,
                onSelectHour = { selectedHourIndex = it },
                onExplain = { activeExplanation = it }
            )

            // 4. 吉神方位（喜神/财神/福神/阳贵/阴贵）
            AlmanacDirectionsCard(
                almanac = almanac,
                onExplain = { activeExplanation = it }
            )

            // 5. 神煞、彭祖百忌与胎神
            AlmanacGodsAndPengZuCard(
                almanac = almanac,
                onExplain = { activeExplanation = it }
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    activeExplanation?.let { explanation ->
        TermExplanationSheet(
            explanation = explanation,
            onDismiss = { activeExplanation = null }
        )
    }

    if (showReadingGuide) {
        AlmanacReadingGuideSheet(
            onDismiss = { showReadingGuide = false }
        )
    }
}

@Composable
private fun AlmanacPlainSummaryCard(
    summary: AlmanacPlainSummary,
    onOpenGuide: () -> Unit
) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (summary.isPositive) calColors.yiBadgeBg else calColors.jiBadgeBg
                ) {
                    Text(
                        text = summary.moodBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (summary.isPositive) calColors.yiBadgeText else calColors.jiBadgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = summary.headline,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                summary.points.forEach { point ->
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 19.sp
                    )
                }
            }

            HorizontalDivider(color = calColors.hairline, thickness = 0.5.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "点任意词条看白话解释",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "怎么看黄历 ›",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenGuide() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun AlmanacHeaderCard(
    almanac: AlmanacDetailModel,
    onExplain: (AlmanacTermExplanation) -> Unit
) {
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
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isLuckyDay) calColors.yiBadgeBg else calColors.jiBadgeBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onExplain(
                                AlmanacExplainer.explainTwelveStar(
                                    almanac.twelveStar,
                                    almanac.twelveStarEcliptic,
                                    almanac.twelveStarLuck
                                )
                            )
                        }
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyValueMini(
                    label = "建除",
                    value = almanac.duty,
                    onClick = { onExplain(AlmanacExplainer.explainDuty(almanac.duty)) },
                    modifier = Modifier.weight(1f)
                )
                KeyValueMini(
                    label = "纳音",
                    value = almanac.dayNaYin,
                    onClick = { onExplain(AlmanacExplainer.explainNaYin(almanac.dayNaYin)) },
                    modifier = Modifier.weight(1f)
                )
                KeyValueMini(
                    label = "冲煞",
                    value = almanac.clashSummary,
                    onClick = { onExplain(AlmanacExplainer.explainClash(almanac.clashSummary)) },
                    modifier = Modifier.weight(1.2f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                KeyValueMini(
                    label = "星宿",
                    value = almanac.twentyEightStar,
                    onClick = { onExplain(AlmanacExplainer.explainTwentyEightStar(almanac.twentyEightStar)) },
                    modifier = Modifier.weight(1.4f)
                )
                KeyValueMini(
                    label = "月相",
                    value = almanac.moonPhase,
                    onClick = { onExplain(AlmanacExplainer.explainMoonPhase(almanac.moonPhase)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlmanacYiJiCard(
    almanac: AlmanacDetailModel,
    usePlainLanguage: Boolean,
    onTogglePlainLanguage: (Boolean) -> Unit,
    onClickTerm: (String) -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "今日宜忌",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                PlainModeToggle(
                    usePlainLanguage = usePlainLanguage,
                    onToggle = onTogglePlainLanguage
                )
            }

            // 宜：清秀空心细环
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .border(0.9.dp, calColors.yiAccent.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "宜",
                        style = MaterialTheme.typography.labelMedium,
                        color = calColors.yiAccent
                    )
                }
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    almanac.recommends.forEach { rawItem ->
                        val display = if (usePlainLanguage) AlmanacExplainer.plainLabelForTaboo(rawItem) else rawItem
                        TagPill(
                            text = display,
                            bg = calColors.yiBadgeBg,
                            fg = calColors.yiBadgeText,
                            onClick = { onClickTerm(rawItem) }
                        )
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
                        .border(0.9.dp, calColors.jiAccent.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "忌",
                        style = MaterialTheme.typography.labelMedium,
                        color = calColors.jiAccent
                    )
                }
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    almanac.avoids.forEach { rawItem ->
                        val display = if (usePlainLanguage) AlmanacExplainer.plainLabelForTaboo(rawItem) else rawItem
                        TagPill(
                            text = display,
                            bg = calColors.jiBadgeBg,
                            fg = calColors.jiBadgeText,
                            onClick = { onClickTerm(rawItem) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainModeToggle(
    usePlainLanguage: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val calColors = LocalCalendarColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(0.6.dp, calColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToggleSegment(
                label = "传统",
                selected = !usePlainLanguage,
                onClick = { onToggle(false) }
            )
            ToggleSegment(
                label = "白话",
                selected = usePlainLanguage,
                onClick = { onToggle(true) }
            )
        }
    }
}

@Composable
private fun ToggleSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlmanacHoursCard(
    hours: List<AlmanacHourModel>,
    selectedIndex: Int,
    usePlainLanguage: Boolean,
    onSelectHour: (Int) -> Unit,
    onExplain: (AlmanacTermExplanation) -> Unit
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
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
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
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = hour.ganZhi,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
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

            // 当前选中时辰详情（值神与时宜/时忌均可点击）
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "值神：${currentHour.twelveStar}（${if (currentHour.isAuspicious) "黄道吉时" else "黑道凶时"}）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            onExplain(
                                AlmanacExplainer.explainTwelveStar(
                                    currentHour.twelveStar,
                                    if (currentHour.isAuspicious) "黄道" else "黑道",
                                    if (currentHour.isAuspicious) "吉" else "凶"
                                )
                            )
                        }
                        .padding(vertical = 2.dp)
                )
                HourTabooRow(
                    prefix = "时宜：",
                    items = currentHour.recommends,
                    accent = calColors.yiAccent,
                    usePlainLanguage = usePlainLanguage,
                    onClickTerm = { onExplain(AlmanacExplainer.explainTaboo(it)) }
                )
                HourTabooRow(
                    prefix = "时忌：",
                    items = currentHour.avoids,
                    accent = calColors.jiAccent,
                    usePlainLanguage = usePlainLanguage,
                    onClickTerm = { onExplain(AlmanacExplainer.explainTaboo(it)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HourTabooRow(
    prefix: String,
    items: List<String>,
    accent: Color,
    usePlainLanguage: Boolean,
    onClickTerm: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = prefix,
            style = MaterialTheme.typography.bodySmall,
            color = accent,
            modifier = Modifier.padding(top = 1.dp)
        )
        FlowRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items.forEach { rawItem ->
                val display = if (usePlainLanguage) AlmanacExplainer.plainLabelForTaboo(rawItem) else rawItem
                Text(
                    text = display,
                    style = MaterialTheme.typography.bodySmall,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable { onClickTerm(rawItem) }
                        .padding(horizontal = 2.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun AlmanacDirectionsCard(
    almanac: AlmanacDetailModel,
    onExplain: (AlmanacTermExplanation) -> Unit
) {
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
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                items.forEach { (title, dir) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onExplain(AlmanacExplainer.explainDirection(title, dir)) }
                            .padding(vertical = 4.dp)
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
private fun AlmanacGodsAndPengZuCard(
    almanac: AlmanacDetailModel,
    onExplain: (AlmanacTermExplanation) -> Unit
) {
    val calColors = LocalCalendarColors.current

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
            DetailLine(
                label = "彭祖百忌",
                value = almanac.pengZu,
                onClick = { onExplain(AlmanacExplainer.explainPengZu(almanac.pengZu)) }
            )
            DetailLine(
                label = "胎神占方",
                value = almanac.fetusPosition,
                onClick = { onExplain(AlmanacExplainer.explainFetusPosition(almanac.fetusPosition)) }
            )
            HorizontalDivider(color = calColors.cardBorder, thickness = 0.6.dp)
            DetailLine(
                label = "吉神宜趋",
                value = almanac.auspiciousGods.joinToString("  "),
                onClick = { onExplain(AlmanacExplainer.explainGods(true, almanac.auspiciousGods)) }
            )
            DetailLine(
                label = "凶煞宜忌",
                value = almanac.inauspiciousGods.joinToString("  "),
                onClick = { onExplain(AlmanacExplainer.explainGods(false, almanac.inauspiciousGods)) }
            )
        }
    }
}

@Composable
private fun KeyValueMini(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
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
private fun DetailLine(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 3.dp, horizontal = 2.dp),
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
private fun TagPill(
    text: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TermExplanationSheet(
    explanation: AlmanacTermExplanation,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = explanation.category,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = explanation.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val plain = explanation.plainLabel
                if (!plain.isNullOrBlank() && plain != explanation.title) {
                    Text(
                        text = plain,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }

            if (explanation.summary.isNotBlank() && explanation.summary != explanation.plainLabel) {
                Text(
                    text = explanation.summary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = explanation.detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 22.sp
            )

            explanation.tip?.let { tip ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "易混提醒",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlmanacReadingGuideSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "怎么看黄历",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            AlmanacExplainer.READING_GUIDE_STEPS.forEach { step ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = step.step.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = AlmanacExplainer.READING_GUIDE_NOTE,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

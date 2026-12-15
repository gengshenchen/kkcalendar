package com.karl.kkcalendar.ui.settings

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.BuildConfig
import com.karl.kkcalendar.domain.model.AccentPreset
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.ThemeMode
import com.karl.kkcalendar.reminder.ReminderNotificationScheduler
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.components.CustomHolidayDialog
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val syncMeta by viewModel.syncMeta.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val customOverrides by viewModel.customOverrides.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val holidays by viewModel.holidays.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var editingDate by remember { mutableStateOf<LocalDate?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderNotificationScheduler.scheduleTestAlarm(context, delaySeconds = 5)
            Toast.makeText(context, "将在 5 秒后响铃测试（锁屏可测全屏闹钟）", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("设置", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 日历显示偏好
            SettingsSectionCard(title = "日历与黄历显示") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("每周起始日", style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = prefs.startMonday,
                            onClick = { viewModel.setStartMonday(true) },
                            label = { Text("周一") }
                        )
                        FilterChip(
                            selected = !prefs.startMonday,
                            onClick = { viewModel.setStartMonday(false) },
                            label = { Text("周日") }
                        )
                    }
                }

                HorizontalDivider(color = LocalCalendarColors.current.cardBorder, thickness = 0.6.dp)

                SwitchSettingRow(
                    title = "显示老黄历与宜忌",
                    subtitle = "关闭后将一键隐藏首页「今日宜忌」卡片及底部黄历页",
                    checked = prefs.showAlmanac,
                    onCheckedChange = { viewModel.setShowAlmanac(it) }
                )

                HorizontalDivider(color = LocalCalendarColors.current.cardBorder, thickness = 0.6.dp)

                SwitchSettingRow(
                    title = "显示全年周数",
                    subtitle = "在月视图左侧显示当前为本年第几周",
                    checked = prefs.showWeekNumbers,
                    onCheckedChange = { viewModel.setShowWeekNumbers(it) }
                )
            }

            // 2. 外观主题
            SettingsSectionCard(title = "外观与主题") {
                Text(
                    text = "深浅模式",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "跟随系统",
                        ThemeMode.LIGHT to "素雅浅色",
                        ThemeMode.DARK to "墨韵深色"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "艺术风格主题（均含亮色与暗夜专属配色）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccentPreset.entries.forEach { preset ->
                        if (preset == AccentPreset.DYNAMIC && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                            return@forEach
                        }
                        val swatchColor = when (preset) {
                            AccentPreset.MORANDI -> Color(0xFF6D8276)
                            AccentPreset.WU_GUANZHONG -> Color(0xFFC2493A)
                            AccentPreset.SONG_RUYAO -> Color(0xFF557D82)
                            AccentPreset.KENYA_HARA -> Color(0xFFB84A3E)
                            AccentPreset.DYNAMIC -> MaterialTheme.colorScheme.primary
                        }
                        FilterChip(
                            selected = prefs.accentPreset == preset,
                            onClick = { viewModel.setAccentPreset(preset) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                )
                            },
                            label = { Text(preset.displayName) }
                        )
                    }
                }
            }

            // 3. 法定节假日后台同步与手动微调
            SettingsSectionCard(title = "节假日数据与后台同步") {
                SwitchSettingRow(
                    title = "后台自动静默同步节假日",
                    subtitle = "默认开启：每 7 天按需拉取开源 holiday-cn 年度 JSON（约 4KB），关闭即彻底离线",
                    checked = prefs.autoSyncHolidays,
                    onCheckedChange = { viewModel.setAutoSyncHolidays(it) }
                )

                HorizontalDivider(color = LocalCalendarColors.current.cardBorder, thickness = 0.6.dp)

                val yearsText = if (syncMeta.syncedYears.isEmpty()) {
                    "加载中..."
                } else {
                    syncMeta.syncedYears.joinToString("、") { "${it}年" }
                }
                Text(
                    text = "本地已缓存年份：$yearsText",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (syncMeta.lastSyncEpochMillis > 0L) {
                    val timeStr = remember(syncMeta.lastSyncEpochMillis) {
                        Instant.ofEpochMilli(syncMeta.lastSyncEpochMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                    }
                    Text(
                        text = "上次同步：$timeStr · ${syncMeta.lastSyncMessage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.manualSyncHolidays() },
                        enabled = !isSyncing,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("立即同步")
                    }

                    OutlinedButton(
                        onClick = { editingDate = selectedDate },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("微调 ${selectedDate.monthValue}/${selectedDate.dayOfMonth} 休班")
                    }
                }

                // 手动微调记录管理
                if (customOverrides.isNotEmpty()) {
                    HorizontalDivider(color = LocalCalendarColors.current.cardBorder, thickness = 0.6.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "已手动微调日期（${customOverrides.size}）",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        TextButton(
                            onClick = { viewModel.clearAllCustomOverrides() },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text("清空全部")
                        }
                    }

                    customOverrides.forEach { ov ->
                        val markLabel = when (ov.markCode) {
                            HolidayMark.REST.name -> "休"
                            HolidayMark.WORK.name -> "班"
                            else -> "已清除"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ov.dateIso} · $markLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                if (ov.note.isNotBlank()) {
                                    Text(
                                        text = ov.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    runCatching { LocalDate.parse(ov.dateIso) }.getOrNull()?.let { d ->
                                        viewModel.setCustomOverride(d, null, "")
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "删除微调",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 4. 闹钟强提醒权限与测试
            SettingsSectionCard(title = "闹钟强提醒与权限") {
                val notifOk = ReminderNotificationScheduler.hasNotificationPermission(context)
                val exactOk = ReminderNotificationScheduler.canScheduleExactAlarms(context)
                val fullScreenOk = ReminderNotificationScheduler.canUseFullScreenIntent(context)

                Text(
                    text = "通知权限：${if (notifOk) "已开启" else "未开启"}  ·  " +
                        "精确闹钟：${if (exactOk) "已开启" else "未开启"}  ·  " +
                        "锁屏弹窗：${if (fullScreenOk) "已开启" else "未开启"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifOk) {
                                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                ReminderNotificationScheduler.scheduleTestAlarm(context, delaySeconds = 5)
                                Toast.makeText(
                                    context,
                                    "将在 5 秒后响铃测试（可立即锁屏体验全屏闹钟）",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    ) {
                        Text("5 秒后测试响铃闹钟")
                    }

                    if (!exactOk) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        ReminderNotificationScheduler.buildExactAlarmSettingsIntent(context)
                                    )
                                }
                            }
                        ) {
                            Text("授权精确闹钟")
                        }
                    }

                    if (!fullScreenOk) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        ReminderNotificationScheduler.buildFullScreenSettingsIntent(context)
                                    )
                                }
                            }
                        ) {
                            Text("授权锁屏弹窗")
                        }
                    }
                }
            }

            // 5. 关于与纯净承诺
            SettingsSectionCard(title = "关于 KK Calendar") {
                Text(
                    text = "KK Calendar v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "0 广告 · 0 追踪统计 · 0 后台保活 · 0 敏感权限。\n" +
                        "历法与老黄历由开源 tyme4j 引擎纯本地离线计算；法定节假日与调休内置基准数据并支持同步开源 holiday-cn（国务院办公厅公告）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    editingDate?.let { target ->
        CustomHolidayDialog(
            date = target,
            currentInfo = holidays[target],
            onDismiss = { editingDate = null },
            onSave = { mark, note ->
                editingDate = null
                viewModel.setCustomOverride(target, mark, note)
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, LocalCalendarColors.current.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

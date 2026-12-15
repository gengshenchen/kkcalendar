package com.karl.kkcalendar

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karl.kkcalendar.domain.model.ThemeMode
import com.karl.kkcalendar.reminder.ReminderNotificationScheduler
import com.karl.kkcalendar.ui.MainViewModel
import com.karl.kkcalendar.ui.almanac.AlmanacScreen
import com.karl.kkcalendar.ui.calendar.CalendarScreen
import com.karl.kkcalendar.ui.holiday.HolidayScreen
import com.karl.kkcalendar.ui.settings.SettingsScreen
import com.karl.kkcalendar.ui.theme.KkCalendarTheme
import com.karl.kkcalendar.ui.theme.LocalCalendarColors
import com.karl.kkcalendar.ui.tools.ToolsScreen
import java.time.LocalDate

private enum class MainTab(val label: String) {
    CALENDAR("日历"),
    HOLIDAY("放假"),
    ALMANAC("黄历"),
    TOOLS("工具")
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleTargetDateIntent(intent)
        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val isDark = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }
            KkCalendarTheme(
                themeMode = prefs.themeMode,
                accentPreset = prefs.accentPreset
            ) {
                KkCalendarRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTargetDateIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshTodayIfNeeded()
    }

    private fun handleTargetDateIntent(intent: Intent?) {
        val rawDate = intent?.getStringExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE) ?: return
        runCatching { LocalDate.parse(rawDate) }.getOrNull()?.let { target ->
            viewModel.selectDate(target)
        }
    }
}

@Composable
private fun KkCalendarRoot(viewModel: MainViewModel) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by rememberSaveable { mutableStateOf(MainTab.CALENDAR) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    LaunchedEffect(prefs.showAlmanac) {
        if (!prefs.showAlmanac && currentTab == MainTab.ALMANAC) {
            currentTab = MainTab.CALENDAR
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusBanner()
        }
    }

    if (showSettings) {
        SettingsScreen(
            viewModel = viewModel,
            onBack = { showSettings = false }
        )
        return
    }

    val visibleTabs = remember(prefs.showAlmanac) {
        if (prefs.showAlmanac) {
            listOf(MainTab.CALENDAR, MainTab.HOLIDAY, MainTab.ALMANAC, MainTab.TOOLS)
        } else {
            listOf(MainTab.CALENDAR, MainTab.HOLIDAY, MainTab.TOOLS)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            EditorialBottomBar(
                tabs = visibleTabs,
                currentTab = currentTab,
                onSelect = { currentTab = it }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.CALENDAR -> CalendarScreen(
                    viewModel = viewModel,
                    onOpenAlmanac = {
                        if (prefs.showAlmanac) currentTab = MainTab.ALMANAC
                    },
                    onOpenHolidayTab = { currentTab = MainTab.HOLIDAY },
                    onOpenSettings = { showSettings = true }
                )
                MainTab.HOLIDAY -> HolidayScreen(
                    viewModel = viewModel,
                    onJumpToDate = { date ->
                        viewModel.selectDate(date)
                        currentTab = MainTab.CALENDAR
                    }
                )
                MainTab.ALMANAC -> AlmanacScreen(
                    viewModel = viewModel
                )
                MainTab.TOOLS -> ToolsScreen(
                    viewModel = viewModel,
                    onJumpToDate = { date ->
                        viewModel.selectDate(date)
                        currentTab = MainTab.CALENDAR
                    }
                )
            }
        }
    }
}

/**
 * 极简清秀底部导航栏：极细 0.5dp 顶线 + 悬浮微圆点提示 + 优雅留白字距，彻底告别粗重胶囊。
 */
@Composable
private fun EditorialBottomBar(
    tabs: List<MainTab>,
    currentTab: MainTab,
    onSelect: (MainTab) -> Unit
) {
    val calColors = LocalCalendarColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(calColors.navBg)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = calColors.hairline, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelect(tab) }
                        )
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else ComposeColor.Transparent
                            )
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = tab.label,
                        fontSize = 12.sp,
                        letterSpacing = 1.2.sp,
                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

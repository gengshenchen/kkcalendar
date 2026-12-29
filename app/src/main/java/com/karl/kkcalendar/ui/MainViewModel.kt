package com.karl.kkcalendar.ui

import android.app.Application
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.karl.kkcalendar.KkCalendarApp
import com.karl.kkcalendar.data.local.CustomHolidayOverrideEntity
import com.karl.kkcalendar.data.sync.HolidaySyncWorker
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.karl.kkcalendar.domain.holiday.HolidayAnalytics
import com.karl.kkcalendar.domain.model.AlmanacDetailModel
import com.karl.kkcalendar.domain.model.DayDetailModel
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayGroupModel
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.HolidaySyncMeta
import com.karl.kkcalendar.domain.model.MonthGridModel
import com.karl.kkcalendar.domain.model.ThemeMode
import com.karl.kkcalendar.domain.model.UserPreferences
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderItem
import com.karl.kkcalendar.domain.reminder.ReminderOccurrence
import com.karl.kkcalendar.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as KkCalendarApp
    val engine: TymeCalendarEngine = app.calendarEngine
    private val holidayRepo = app.holidayRepository
    private val reminderRepo = app.reminderRepository
    private val prefsStore = app.preferencesStore

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _isWeekMode = MutableStateFlow(false)
    val isWeekMode: StateFlow<Boolean> = _isWeekMode.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val holidays: StateFlow<Map<LocalDate, HolidayDayInfo>> = holidayRepo.observeEffectiveHolidays()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val customOverrides: StateFlow<List<CustomHolidayOverrideEntity>> =
        holidayRepo.observeCustomOverrides()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val syncMeta: StateFlow<HolidaySyncMeta> = holidayRepo.observeSyncMeta()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HolidaySyncMeta())

    val reminders: StateFlow<List<ReminderItem>> = reminderRepo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminderOccurrences: StateFlow<List<ReminderOccurrence>> = combine(
        reminders,
        today
    ) { list, now ->
        list.map { ReminderCalculator.computeOccurrence(it, now) }
            .sortedWith(
                compareBy<ReminderOccurrence> { it.daysUntil < 0L }
                    .thenBy { if (it.daysUntil >= 0L) it.daysUntil else -it.daysUntil }
            )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val remindersForSelectedDate: StateFlow<List<ReminderOccurrence>> = combine(
        reminders,
        selectedDate,
        today
    ) { list, selDate, _ ->
        list.filter { ReminderCalculator.matchesDate(it, selDate) }
            .map { ReminderCalculator.computeOccurrence(it, selDate) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedDayDetail: StateFlow<DayDetailModel> = combine(
        selectedDate,
        today,
        preferences,
        holidays
    ) { date, now, prefs, holMap ->
        val firstDow = if (prefs.startMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        engine.buildDayDetail(
            date = date,
            today = now,
            firstDayOfWeek = firstDow,
            holidayInfo = holMap[date]
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        engine.buildDayDetail(
            date = LocalDate.now(),
            today = LocalDate.now(),
            firstDayOfWeek = DayOfWeek.MONDAY,
            holidayInfo = null
        )
    )

    val selectedAlmanacDetail: StateFlow<AlmanacDetailModel> = combine(
        selectedDate,
        today
    ) { date, _ ->
        engine.buildAlmanacDetail(date)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        engine.buildAlmanacDetail(LocalDate.now())
    )

    val nextHoliday: StateFlow<HolidayGroupModel?> = combine(
        holidays,
        today
    ) { holMap, now ->
        HolidayAnalytics.findNextHoliday(holMap, now)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // 月视图网格 LRU 缓存
    private val monthGridCache = LruCache<String, MonthGridModel>(24)
    private var dataVersion = 0

    init {
        viewModelScope.launch(Dispatchers.IO) {
            holidayRepo.ensureBuiltinSeeded()
        }
        viewModelScope.launch {
            combine(holidays, reminders) { _, _ -> Unit }.collect {
                dataVersion++
                monthGridCache.evictAll()
            }
        }
    }

    fun getMonthGrid(
        yearMonth: YearMonth,
        firstDayOfWeek: DayOfWeek,
        todayDate: LocalDate,
        holidaysMap: Map<LocalDate, HolidayDayInfo>,
        reminderList: List<ReminderItem>
    ): MonthGridModel {
        val key = "${yearMonth}_${firstDayOfWeek}_${todayDate}_$dataVersion"
        return monthGridCache.get(key) ?: run {
            val firstOfMonth = yearMonth.atDay(1)
            val shift = (firstOfMonth.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
            val gridStart = firstOfMonth.minusDays(shift.toLong())
            val gridDates = List(42) { gridStart.plusDays(it.toLong()) }
            val reminderDates = ReminderCalculator.findDatesWithReminders(reminderList, gridDates)
            engine.buildMonthGrid(
                yearMonth = yearMonth,
                firstDayOfWeek = firstDayOfWeek,
                today = todayDate,
                holidays = holidaysMap,
                reminderDates = reminderDates
            ).also { monthGridCache.put(key, it) }
        }
    }

    fun refreshTodayIfNeeded() {
        val now = LocalDate.now()
        if (now != _today.value) {
            _today.value = now
            viewModelScope.launch { WidgetUpdater.refreshAll(app) }
        }
    }

    fun selectDate(date: LocalDate) {
        val clamped = clampDate(date)
        _selectedDate.value = clamped
        maybeSyncYearOnDemand(clamped.year)
    }

    fun goToToday() {
        val now = LocalDate.now()
        _today.value = now
        _selectedDate.value = now
    }

    fun shiftSelectedDate(days: Long) {
        selectDate(_selectedDate.value.plusDays(days))
    }

    fun toggleWeekMode() {
        _isWeekMode.value = !_isWeekMode.value
    }

    fun buildHolidayGroupsForYear(
        year: Int,
        holidaysMap: Map<LocalDate, HolidayDayInfo>,
        todayDate: LocalDate
    ): List<HolidayGroupModel> {
        return HolidayAnalytics.buildHolidayGroupsForYear(year, holidaysMap, todayDate)
    }

    fun maybeSyncYearOnDemand(year: Int) {
        val nowYear = LocalDate.now().year
        if (year !in 2007..(nowYear + 1)) return
        if (!preferences.value.autoSyncHolidays) return
        if (year in syncMeta.value.syncedYears) return
        viewModelScope.launch {
            val outcome = holidayRepo.syncYears(listOf(year), force = false)
            if (outcome.updatedYears.isNotEmpty()) {
                WidgetUpdater.refreshAll(app)
            }
        }
    }

    fun manualSyncHolidays() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val nowYear = LocalDate.now().year
                val years = listOf(nowYear - 1, nowYear, nowYear + 1)
                val outcome = holidayRepo.syncYears(years = years, force = true)
                _statusBanner.value = outcome.message
                if (outcome.updatedYears.isNotEmpty()) {
                    WidgetUpdater.refreshAll(app)
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun consumeStatusBanner() {
        _statusBanner.value = null
    }

    fun setCustomOverride(date: LocalDate, mark: HolidayMark?, note: String) {
        viewModelScope.launch {
            holidayRepo.setCustomOverride(date, mark, note)
            WidgetUpdater.refreshAll(app)
            _statusBanner.value = when (mark) {
                null -> "已恢复 $date 官方默认"
                HolidayMark.REST -> "已将 $date 标注为「休」"
                HolidayMark.WORK -> "已将 $date 标注为「班」"
                HolidayMark.NONE -> "已清除 $date 休/班标注"
            }
        }
    }

    fun clearAllCustomOverrides() {
        viewModelScope.launch {
            holidayRepo.clearAllCustomOverrides()
            WidgetUpdater.refreshAll(app)
            _statusBanner.value = "已清空所有手动微调"
        }
    }

    fun saveReminder(item: ReminderItem) {
        viewModelScope.launch {
            reminderRepo.save(item)
            WidgetUpdater.refreshAll(app)
            val trigger = ReminderCalculator.computeNextTrigger(item, java.time.LocalDateTime.now())
            _statusBanner.value = when {
                !item.notifyEnabled -> "已保存「${item.title}」"
                trigger != null -> {
                    val fmt = trigger.triggerDateTime.format(
                        java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")
                    )
                    val mode = if (item.isAlarmMode) "闹钟" else "通知"
                    "已保存「${item.title}」，将于 $fmt $mode 提醒"
                }
                else -> "已保存「${item.title}」（设定时刻已过，未挂载提醒）"
            }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            reminderRepo.delete(id)
            WidgetUpdater.refreshAll(app)
            _statusBanner.value = "已删除提醒"
        }
    }

    fun setStartMonday(value: Boolean) {
        viewModelScope.launch {
            prefsStore.setStartMonday(value)
            WidgetUpdater.refreshAll(app)
        }
    }

    fun setShowWeekNumbers(value: Boolean) {
        viewModelScope.launch { prefsStore.setShowWeekNumbers(value) }
    }

    fun setShowAlmanac(value: Boolean) {
        viewModelScope.launch {
            prefsStore.setShowAlmanac(value)
            WidgetUpdater.refreshAll(app)
        }
    }

    fun setAutoSyncHolidays(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setAutoSyncHolidays(enabled)
            if (enabled) {
                HolidaySyncWorker.scheduleAutoSync(app)
            } else {
                HolidaySyncWorker.cancelAutoSync(app)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
            WidgetUpdater.refreshAll(app)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setDynamicColor(enabled)
            WidgetUpdater.refreshAll(app)
        }
    }

    private fun clampDate(date: LocalDate): LocalDate {
        val min = LocalDate.of(TymeCalendarEngine.MIN_YEAR, 1, 1)
        val max = LocalDate.of(TymeCalendarEngine.MAX_YEAR, 12, 31)
        return when {
            date.isBefore(min) -> min
            date.isAfter(max) -> max
            else -> date
        }
    }
}

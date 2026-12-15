package com.karl.kkcalendar

import android.app.Application
import com.karl.kkcalendar.data.local.KkCalendarDatabase
import com.karl.kkcalendar.data.local.UserPreferencesStore
import com.karl.kkcalendar.data.remote.HolidayCnDataSource
import com.karl.kkcalendar.data.repository.HolidayRepository
import com.karl.kkcalendar.data.repository.ReminderRepository
import com.karl.kkcalendar.data.sync.HolidaySyncWorker
import com.karl.kkcalendar.domain.engine.TymeCalendarEngine
import com.karl.kkcalendar.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KkCalendarApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val calendarEngine: TymeCalendarEngine by lazy { TymeCalendarEngine() }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(this) }
    val database: KkCalendarDatabase by lazy { KkCalendarDatabase.getInstance(this) }
    val holidayDataSource: HolidayCnDataSource by lazy { HolidayCnDataSource(this) }
    val holidayRepository: HolidayRepository by lazy {
        HolidayRepository(
            dao = database.holidayDao(),
            dataSource = holidayDataSource,
            prefsStore = preferencesStore
        )
    }
    val reminderRepository: ReminderRepository by lazy {
        ReminderRepository(
            appContext = this,
            dao = database.reminderDao()
        )
    }

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            holidayRepository.ensureBuiltinSeeded()
            reminderRepository.rescheduleAll()
            val prefs = preferencesStore.getPreferencesOnce()
            if (prefs.autoSyncHolidays) {
                HolidaySyncWorker.scheduleAutoSync(this@KkCalendarApp)
            } else {
                HolidaySyncWorker.cancelAutoSync(this@KkCalendarApp)
            }
            WidgetUpdater.refreshAll(this@KkCalendarApp)
        }
    }
}

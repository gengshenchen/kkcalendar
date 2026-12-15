package com.karl.kkcalendar.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WidgetUpdater {
    suspend fun refreshAll(context: Context) = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        runCatching { MonthCalendarWidget().updateAll(appCtx) }
        runCatching { TodayDashboardWidget().updateAll(appCtx) }
    }
}

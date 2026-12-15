package com.karl.kkcalendar.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.karl.kkcalendar.KkCalendarApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 零保活系统事件接收器：
 * 在设备重启、跨零点日期变化、系统时间/时区变化时自动刷新桌面小组件并重新挂载提醒。
 */
class AppSystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? KkCalendarApp ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.holidayRepository.ensureBuiltinSeeded()
                app.reminderRepository.rescheduleAll()
                WidgetUpdater.refreshAll(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}

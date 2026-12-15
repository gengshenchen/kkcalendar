package com.karl.kkcalendar.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.karl.kkcalendar.KkCalendarApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ReminderNotificationScheduler.ACTION_DISMISS_ALARM -> {
                val notifId = intent.getIntExtra(ReminderNotificationScheduler.EXTRA_NOTIF_ID, -1)
                if (notifId > 0) {
                    ReminderNotificationScheduler.dismissAlarmNotification(context, notifId)
                }
                return
            }

            ReminderNotificationScheduler.ACTION_SNOOZE_ALARM -> {
                val notifId = intent.getIntExtra(ReminderNotificationScheduler.EXTRA_NOTIF_ID, -1)
                val reminderId = intent.getLongExtra(ReminderNotificationScheduler.EXTRA_REMINDER_ID, -1L)
                val title = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_TITLE).orEmpty()
                val body = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_BODY).orEmpty()
                val targetDate = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE)
                    ?: LocalDate.now().toString()
                if (notifId > 0) {
                    ReminderNotificationScheduler.dismissAlarmNotification(context, notifId)
                }
                if (title.isNotBlank()) {
                    ReminderNotificationScheduler.scheduleSnooze(
                        context = context,
                        reminderId = reminderId,
                        title = title,
                        body = body,
                        targetDateIso = targetDate,
                        delayMinutes = 10
                    )
                }
                return
            }

            ReminderNotificationScheduler.ACTION_SNOOZE_RING -> {
                val reminderId = intent.getLongExtra(ReminderNotificationScheduler.EXTRA_REMINDER_ID, -1L)
                val title = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_TITLE)
                    ?: "KK Calendar 提醒"
                val body = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_BODY).orEmpty()
                val targetDate = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE)
                    ?: LocalDate.now().toString()
                ReminderNotificationScheduler.showAlarmNotification(
                    context = context,
                    reminderId = reminderId,
                    title = title,
                    body = body,
                    targetDateIso = targetDate
                )
                return
            }

            else -> handlePrimaryReminder(context, intent)
        }
    }

    private fun handlePrimaryReminder(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderNotificationScheduler.EXTRA_REMINDER_ID, -1L)
        val isTest = intent.getBooleanExtra(ReminderNotificationScheduler.EXTRA_IS_TEST_ALARM, false)

        if (isTest || reminderId == ReminderNotificationScheduler.TEST_ALARM_ID) {
            val title = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_TITLE)
                ?: "KK Calendar 闹钟测试"
            val body = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_BODY)
                ?: "闹钟强提醒工作正常"
            val targetDate = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE)
                ?: LocalDate.now().toString()
            ReminderNotificationScheduler.showAlarmNotification(
                context = context,
                reminderId = ReminderNotificationScheduler.TEST_ALARM_ID,
                title = title,
                body = body,
                targetDateIso = targetDate
            )
            return
        }

        if (reminderId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? KkCalendarApp ?: run {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminder = app.reminderRepository.getById(reminderId)
                if (reminder != null && reminder.notifyEnabled) {
                    val today = LocalDate.now()
                    val (title, body, targetDateIso) =
                        ReminderNotificationScheduler.buildReminderMessage(reminder, today)
                    if (reminder.isAlarmMode) {
                        ReminderNotificationScheduler.showAlarmNotification(
                            context = context,
                            reminderId = reminder.id,
                            title = title,
                            body = body,
                            targetDateIso = targetDateIso
                        )
                    } else {
                        ReminderNotificationScheduler.showStandardNotification(
                            context = context,
                            reminderId = reminder.id,
                            title = title,
                            body = body,
                            targetDateIso = targetDateIso
                        )
                    }
                    // 自动挂载下一档提前提醒、正日提醒或下一年度循环（+30s 防止系统提前几百毫秒唤醒导致重复触发）
                    ReminderNotificationScheduler.scheduleReminder(
                        context = context,
                        reminder = reminder,
                        fromNow = java.time.LocalDateTime.now().plusSeconds(30)
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

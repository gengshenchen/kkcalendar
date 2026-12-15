package com.karl.kkcalendar.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.karl.kkcalendar.MainActivity
import com.karl.kkcalendar.R
import com.karl.kkcalendar.domain.reminder.ReminderCalculator
import com.karl.kkcalendar.domain.reminder.ReminderItem
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ReminderNotificationScheduler {

    const val CHANNEL_ID = "kk_calendar_reminders"
    const val ALARM_CHANNEL_ID = "kk_calendar_alarm_ring_v1"

    const val ACTION_REMINDER_ALARM = "com.karl.kkcalendar.ACTION_REMINDER_ALARM"
    const val ACTION_SNOOZE_RING = "com.karl.kkcalendar.ACTION_SNOOZE_RING"
    const val ACTION_DISMISS_ALARM = "com.karl.kkcalendar.ACTION_DISMISS_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.karl.kkcalendar.ACTION_SNOOZE_ALARM"

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_TARGET_DATE = "extra_target_date"
    const val EXTRA_NOTIF_ID = "extra_notif_id"
    const val EXTRA_ALARM_TITLE = "extra_alarm_title"
    const val EXTRA_ALARM_BODY = "extra_alarm_body"
    const val EXTRA_IS_TEST_ALARM = "extra_is_test_alarm"

    const val TEST_ALARM_ID = -999L
    private const val SNOOZE_REQ_OFFSET = 500_000

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val normal = NotificationChannel(
                CHANNEL_ID,
                "生日与倒数日通知",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "农历/公历生日、纪念日与倒数日普通通知提醒"
            }
            nm.createNotificationChannel(normal)
        }

        if (nm.getNotificationChannel(ALARM_CHANNEL_ID) == null) {
            val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                "闹钟强提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "高优先级响铃与锁屏全屏闹钟提醒"
                setSound(alarmUri, audioAttrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 350, 600, 350)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(alarmChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return am.canScheduleExactAlarms()
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return nm.canUseFullScreenIntent()
    }

    fun buildExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun buildFullScreenSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }

    fun scheduleReminder(
        context: Context,
        reminder: ReminderItem,
        fromNow: LocalDateTime = LocalDateTime.now()
    ) {
        if (reminder.id <= 0L) return
        if (!reminder.notifyEnabled) {
            cancelReminder(context, reminder.id)
            return
        }

        val trigger = ReminderCalculator.computeNextTrigger(reminder, fromNow) ?: run {
            // 仅取消未来闹钟调度，绝不撤销当前可能正在响铃或展示的通知
            cancelAlarmOnly(context, reminder.id)
            return
        }

        val triggerMillis = trigger.triggerDateTime
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val pi = buildAlarmPendingIntent(context, reminder.id)
        scheduleTriggerAt(
            context = context,
            triggerMillis = triggerMillis,
            operation = pi,
            useAlarmClock = reminder.isAlarmMode,
            targetDateIso = trigger.occurrenceDate.toString()
        )
    }

    fun scheduleSnooze(
        context: Context,
        reminderId: Long,
        title: String,
        body: String,
        targetDateIso: String,
        delayMinutes: Int = 10
    ) {
        val triggerMillis = System.currentTimeMillis() + delayMinutes * 60_000L
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE_RING
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_BODY, body)
            putExtra(EXTRA_TARGET_DATE, targetDateIso)
        }
        val reqCode = (reminderId.toInt() and 0x3FFFF) + SNOOZE_REQ_OFFSET
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleTriggerAt(
            context = context,
            triggerMillis = triggerMillis,
            operation = pi,
            useAlarmClock = true,
            targetDateIso = targetDateIso
        )
    }

    fun scheduleTestAlarm(context: Context, delaySeconds: Int = 5) {
        val triggerMillis = System.currentTimeMillis() + delaySeconds * 1000L
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_REMINDER_ALARM
            putExtra(EXTRA_REMINDER_ID, TEST_ALARM_ID)
            putExtra(EXTRA_IS_TEST_ALARM, true)
            putExtra(EXTRA_ALARM_TITLE, "KK Calendar 闹钟测试")
            putExtra(EXTRA_ALARM_BODY, "闹钟强提醒工作正常！可体验持续响铃、稍后 10 分钟或点击关闭。")
            putExtra(EXTRA_TARGET_DATE, LocalDate.now().toString())
        }
        val pi = PendingIntent.getBroadcast(
            context,
            999_999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleTriggerAt(
            context = context,
            triggerMillis = triggerMillis,
            operation = pi,
            useAlarmClock = true,
            targetDateIso = LocalDate.now().toString()
        )
    }

    fun cancelAlarmOnly(context: Context, reminderId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildAlarmPendingIntent(context, reminderId))
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        cancelAlarmOnly(context, reminderId)
        dismissAlarmNotification(context, notificationIdFor(reminderId))
    }

    fun rescheduleAll(context: Context, reminders: List<ReminderItem>) {
        reminders.forEach { scheduleReminder(context, it) }
    }

    fun notificationIdFor(reminderId: Long): Int {
        return if (reminderId == TEST_ALARM_ID) 99_999 else (reminderId.toInt() + 10_000)
    }

    fun dismissAlarmNotification(context: Context, notifId: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(notifId)
    }

    fun buildReminderMessage(reminder: ReminderItem, today: LocalDate): Triple<String, String, String> {
        val occ = ReminderCalculator.computeOccurrence(reminder, today)
        val dayLead = when {
            occ.daysUntil == 0L -> "就在今天"
            occ.daysUntil == 1L -> "就在明天"
            occ.daysUntil > 1L -> "还有 ${occ.daysUntil} 天"
            else -> "已到达"
        }
        val milestone = occ.milestoneText?.let { " · $it" }.orEmpty()
        val title = "${reminder.type.displayName}提醒：${reminder.title}"
        val body = buildString {
            append(dayLead)
            append("（${occ.nextDate.monthValue}月${occ.nextDate.dayOfMonth}日")
            if (reminder.isLunar) append(" · ${occ.dateRuleDisplay}")
            append("）")
            append(milestone)
            if (reminder.note.isNotBlank()) {
                append("\n${reminder.note}")
            }
        }
        return Triple(title, body, occ.nextDate.toString())
    }

    fun showStandardNotification(
        context: Context,
        reminderId: Long,
        title: String,
        body: String,
        targetDateIso: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_DATE, targetDateIso)
        }
        val notifId = notificationIdFor(reminderId)
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notification)
    }

    /**
     * 闹钟强提醒：
     * 使用 IMPORTANCE_HIGH + USAGE_ALARM 渠道 + FLAG_INSISTENT 让系统持续循环响铃/震动，
     * 配合 fullScreenIntent 在锁屏唤醒全屏闹钟页，并直接在通知横幅提供「稍后 10 分钟」「关闭闹钟」按钮。
     */
    fun showAlarmNotification(
        context: Context,
        reminderId: Long,
        title: String,
        body: String,
        targetDateIso: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val notifId = notificationIdFor(reminderId)

        val fullScreenIntent = Intent(context, ReminderAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_NOTIF_ID, notifId)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_BODY, body)
            putExtra(EXTRA_TARGET_DATE, targetDateIso)
        }
        val fullScreenPi = PendingIntent.getActivity(
            context,
            notifId + 100_000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_DISMISS_ALARM
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val dismissPi = PendingIntent.getBroadcast(
            context,
            notifId + 200_000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_SNOOZE_ALARM
            putExtra(EXTRA_NOTIF_ID, notifId)
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_ALARM_TITLE, title)
            putExtra(EXTRA_ALARM_BODY, body)
            putExtra(EXTRA_TARGET_DATE, targetDateIso)
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            notifId + 300_000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "稍后 10 分钟", snoozePi)
            .addAction(0, "关闭闹钟", dismissPi)
            .build()

        // 系统级循环响铃与震动，直到用户点击关闭或稍后提醒
        notification.flags = notification.flags or Notification.FLAG_INSISTENT

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(notifId, notification)
    }

    private fun scheduleTriggerAt(
        context: Context,
        triggerMillis: Long,
        operation: PendingIntent,
        useAlarmClock: Boolean,
        targetDateIso: String
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val canExact = canScheduleExactAlarms(context)
        try {
            when {
                useAlarmClock && canExact -> {
                    val showIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_TARGET_DATE, targetDateIso)
                    }
                    val showPi = PendingIntent.getActivity(
                        context,
                        targetDateIso.hashCode(),
                        showIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerMillis, showPi), operation)
                }
                canExact -> {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
                }
                else -> {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
                }
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, operation)
        }
    }

    private fun buildAlarmPendingIntent(context: Context, reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_REMINDER_ALARM
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

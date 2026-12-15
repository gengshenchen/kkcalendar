package com.karl.kkcalendar.reminder

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karl.kkcalendar.MainActivity
import com.karl.kkcalendar.domain.model.ThemeMode
import com.karl.kkcalendar.ui.theme.KkCalendarTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * 锁屏全屏闹钟强提醒页面。
 * 配合 FLAG_INSISTENT 系统闹钟通知：用户点击「关闭闹钟」或「稍后 10 分钟」即刻停止响铃与震动。
 */
class ReminderAlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()

        val reminderId = intent.getLongExtra(ReminderNotificationScheduler.EXTRA_REMINDER_ID, -1L)
        val notifId = intent.getIntExtra(
            ReminderNotificationScheduler.EXTRA_NOTIF_ID,
            ReminderNotificationScheduler.notificationIdFor(reminderId)
        )
        val title = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_TITLE)
            ?: "KK Calendar 闹钟提醒"
        val body = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_ALARM_BODY).orEmpty()
        val targetDateIso = intent.getStringExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE)
            ?: LocalDate.now().toString()

        setContent {
            KkCalendarTheme(themeMode = ThemeMode.DARK) {
                AlarmRingFullScreen(
                    title = title,
                    body = body,
                    onSnooze = {
                        ReminderNotificationScheduler.dismissAlarmNotification(this, notifId)
                        ReminderNotificationScheduler.scheduleSnooze(
                            context = this,
                            reminderId = reminderId,
                            title = title,
                            body = body,
                            targetDateIso = targetDateIso,
                            delayMinutes = 10
                        )
                        Toast.makeText(this, "将在 10 分钟后再次提醒", Toast.LENGTH_SHORT).show()
                        finish()
                    },
                    onDismiss = {
                        ReminderNotificationScheduler.dismissAlarmNotification(this, notifId)
                        finish()
                    },
                    onOpenCalendar = {
                        ReminderNotificationScheduler.dismissAlarmNotification(this, notifId)
                        startActivity(
                            Intent(this, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(ReminderNotificationScheduler.EXTRA_TARGET_DATE, targetDateIso)
                            }
                        )
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
private fun AlarmRingFullScreen(
    title: String,
    body: String,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val timeText = remember {
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    val todayText = remember {
        val d = LocalDate.now()
        "${d.year}年${d.monthValue}月${d.dayOfMonth}日"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF171513))
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(24.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF25302A)
            ) {
                Text(
                    text = "KK Calendar · 闹钟提醒",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF93AE9E),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = timeText,
                fontSize = 68.sp,
                fontWeight = FontWeight.Light,
                color = Color(0xFFF5F1EB),
                letterSpacing = 2.sp
            )
            Text(
                text = todayText,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFA7A096)
            )
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF201D1A),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF5F1EB),
                    textAlign = TextAlign.Center
                )
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFC9C2B8),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFCF8D81),
                    contentColor = Color(0xFF1E1412)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(
                    text = "关闭闹钟",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onSnooze,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = "稍后 10 分钟再响",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFF1EDE6)
                )
            }

            TextButton(onClick = onOpenCalendar) {
                Text(
                    text = "关闭并前往日历查看",
                    color = Color(0xFFA7A096)
                )
            }
        }
    }
}

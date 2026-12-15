package com.karl.kkcalendar.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.karl.kkcalendar.KkCalendarApp
import com.karl.kkcalendar.widget.WidgetUpdater
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 轻量后台静默同步 Worker：
 * 仅在联网且用户未关闭自动同步时，低频拉取当前年与次年的开源法定节假日 JSON（~4KB）。
 * 无前台常驻服务、无保活耗电。
 */
class HolidaySyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? KkCalendarApp ?: return Result.success()
        val nowYear = LocalDate.now().year
        val targetYears = listOf(nowYear, nowYear + 1)
        return try {
            val outcome = app.holidayRepository.syncYears(years = targetYears, force = false)
            if (outcome.updatedYears.isNotEmpty()) {
                WidgetUpdater.refreshAll(applicationContext)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "kk_holiday_periodic_sync"
        private const val ONETIME_WORK_NAME = "kk_holiday_startup_sync"

        fun scheduleAutoSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val wm = WorkManager.getInstance(context)

            // 每 7 天静默检查一次当年与次年放假安排（国务院公布次年通知后自动无感更新）
            val periodic = PeriodicWorkRequestBuilder<HolidaySyncWorker>(7, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic
            )

            // 启动时按需检查一次（内部自带 7 天冷却与缺失检测，不会重复浪费流量）
            val oneTime = OneTimeWorkRequestBuilder<HolidaySyncWorker>()
                .setConstraints(constraints)
                .build()
            wm.enqueueUniqueWork(
                ONETIME_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                oneTime
            )
        }

        fun cancelAutoSync(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            wm.cancelUniqueWork(ONETIME_WORK_NAME)
        }
    }
}

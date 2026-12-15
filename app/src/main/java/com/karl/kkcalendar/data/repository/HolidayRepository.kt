package com.karl.kkcalendar.data.repository

import com.karl.kkcalendar.data.local.CustomHolidayOverrideEntity
import com.karl.kkcalendar.data.local.HolidayDao
import com.karl.kkcalendar.data.local.StatutoryHolidayEntity
import com.karl.kkcalendar.data.local.UserPreferencesStore
import com.karl.kkcalendar.data.remote.HolidayCnDataSource
import com.karl.kkcalendar.data.remote.HolidayFetchResult
import com.karl.kkcalendar.domain.model.HolidayDayInfo
import com.karl.kkcalendar.domain.model.HolidayMark
import com.karl.kkcalendar.domain.model.HolidaySyncMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

class HolidayRepository(
    private val dao: HolidayDao,
    private val dataSource: HolidayCnDataSource,
    private val prefsStore: UserPreferencesStore
) {
    private val seedMutex = Mutex()
    private val syncMutex = Mutex()
    @Volatile
    private var seeded = false

    /**
     * 响应式输出最终生效的「休/班」映射：
     * 层级优先级：用户手动微调 > 远端同步/内置法定节假日。
     */
    fun observeEffectiveHolidays(): Flow<Map<LocalDate, HolidayDayInfo>> {
        return combine(
            dao.observeAllStatutory(),
            dao.observeAllCustomOverrides()
        ) { statutoryList, overrideList ->
            val result = HashMap<LocalDate, HolidayDayInfo>(statutoryList.size + overrideList.size)
            for (item in statutoryList) {
                val date = runCatching { LocalDate.parse(item.dateIso) }.getOrNull() ?: continue
                result[date] = HolidayDayInfo(
                    date = date,
                    name = item.name,
                    mark = if (item.isOffDay) HolidayMark.REST else HolidayMark.WORK,
                    isCustom = false
                )
            }
            for (ov in overrideList) {
                val date = runCatching { LocalDate.parse(ov.dateIso) }.getOrNull() ?: continue
                val mark = runCatching { HolidayMark.valueOf(ov.markCode) }.getOrNull() ?: continue
                if (mark == HolidayMark.NONE) {
                    result.remove(date)
                } else {
                    val label = ov.note.ifBlank {
                        if (mark == HolidayMark.REST) "自定义休假" else "自定义调班"
                    }
                    result[date] = HolidayDayInfo(
                        date = date,
                        name = label,
                        mark = mark,
                        isCustom = true
                    )
                }
            }
            result
        }
    }

    suspend fun getEffectiveHolidaysOnce(): Map<LocalDate, HolidayDayInfo> = withContext(Dispatchers.IO) {
        ensureBuiltinSeeded()
        observeEffectiveHolidays().first()
    }

    fun observeCustomOverrides(): Flow<List<CustomHolidayOverrideEntity>> {
        return dao.observeAllCustomOverrides()
    }

    fun observeSyncMeta(): Flow<HolidaySyncMeta> {
        return combine(
            dao.observeSyncYears(),
            prefsStore.syncStatusFlow
        ) { years, (lastMillis, lastMsg) ->
            HolidaySyncMeta(
                syncedYears = years.map { it.year }.sorted(),
                lastSyncEpochMillis = lastMillis,
                lastSyncMessage = lastMsg
            )
        }
    }

    /**
     * 首次启动时将 assets 内置的 2024~2027 基准放假表无痛写入本地 Room（若尚未存在），
     * 确保完全离线环境下立即可用。
     */
    suspend fun ensureBuiltinSeeded() = withContext(Dispatchers.IO) {
        if (seeded) return@withContext
        seedMutex.withLock {
            if (seeded) return@withLock
            val existingYears = dao.getSyncYearsOnce().associateBy { it.year }
            val bundled = dataSource.loadBundledYears()
            val now = System.currentTimeMillis()
            for (dto in bundled) {
                if (dto.year !in existingYears) {
                    val entities = dto.days.map { day ->
                        StatutoryHolidayEntity(
                            dateIso = day.date,
                            year = dto.year,
                            name = day.name,
                            isOffDay = day.isOffDay
                        )
                    }
                    dao.replaceStatutoryYear(
                        year = dto.year,
                        items = entities,
                        source = "BUILTIN",
                        syncedAtMillis = now
                    )
                }
            }
            seeded = true
        }
    }

    /**
     * 按需静默或手动从 holiday-cn 同步指定年份列表。
     * @param force true 表示用户手动点击刷新（忽略 autoSyncHolidays 开关与时间冷却）
     */
    suspend fun syncYears(
        years: List<Int>,
        force: Boolean = false
    ): SyncOutcome = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            ensureBuiltinSeeded()
            val prefs = prefsStore.getPreferencesOnce()
            if (!force && !prefs.autoSyncHolidays) {
                return@withLock SyncOutcome(emptyList(), "已开启纯离线模式")
            }

            val now = System.currentTimeMillis()
            val existing = dao.getSyncYearsOnce().associateBy { it.year }
            val sevenDaysMs = 7L * 24 * 60 * 60 * 1000

            val targets = if (force) {
                years.distinct().sorted()
            } else {
                years.distinct().sorted().filter { y ->
                    val rec = existing[y]
                    rec == null || rec.source != "REMOTE" || (now - rec.syncedAtMillis) > sevenDaysMs
                }
            }

            if (targets.isEmpty()) {
                return@withLock SyncOutcome(emptyList(), "本地节假日数据已是最新")
            }

            val updatedYears = mutableListOf<Int>()
            val notPublishedYears = mutableListOf<Int>()
            var lastFailure: String? = null

            for (year in targets) {
                when (val res = dataSource.fetchYearFromRemote(year)) {
                    is HolidayFetchResult.Success -> {
                        val entities = res.data.days.map { d ->
                            StatutoryHolidayEntity(
                                dateIso = d.date,
                                year = year,
                                name = d.name,
                                isOffDay = d.isOffDay
                            )
                        }
                        dao.replaceStatutoryYear(
                            year = year,
                            items = entities,
                            source = "REMOTE",
                            syncedAtMillis = now
                        )
                        updatedYears.add(year)
                    }
                    is HolidayFetchResult.NotPublished -> {
                        notPublishedYears.add(year)
                    }
                    is HolidayFetchResult.Failure -> {
                        lastFailure = res.reason
                    }
                }
            }

            val message = when {
                updatedYears.isNotEmpty() -> {
                    val yText = updatedYears.joinToString("、") { "${it}年" }
                    "已同步 $yText 放假安排"
                }
                lastFailure != null -> "同步未完成（$lastFailure），继续使用本地离线数据"
                notPublishedYears.isNotEmpty() -> "最新年度尚未公布，已使用本地数据"
                else -> "本地节假日数据已是最新"
            }

            if (updatedYears.isNotEmpty() || force) {
                prefsStore.recordSyncResult(now, message)
            }
            SyncOutcome(updatedYears = updatedYears, message = message)
        }
    }

    /**
     * 手动微调某日的「休/班/取消标注」，或传 null 恢复为官方默认。
     */
    suspend fun setCustomOverride(
        date: LocalDate,
        mark: HolidayMark?,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        val iso = date.toString()
        if (mark == null) {
            dao.deleteCustomOverride(iso)
        } else {
            dao.upsertCustomOverride(
                CustomHolidayOverrideEntity(
                    dateIso = iso,
                    markCode = mark.name,
                    note = note.trim(),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearAllCustomOverrides() = withContext(Dispatchers.IO) {
        dao.clearAllCustomOverrides()
    }
}

data class SyncOutcome(
    val updatedYears: List<Int>,
    val message: String
)

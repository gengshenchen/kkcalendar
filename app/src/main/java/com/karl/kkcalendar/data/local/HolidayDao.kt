package com.karl.kkcalendar.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HolidayDao {

    @Query("SELECT * FROM statutory_holidays ORDER BY dateIso ASC")
    fun observeAllStatutory(): Flow<List<StatutoryHolidayEntity>>

    @Query("SELECT * FROM custom_holiday_overrides ORDER BY dateIso DESC")
    fun observeAllCustomOverrides(): Flow<List<CustomHolidayOverrideEntity>>

    @Query("SELECT * FROM holiday_sync_years ORDER BY year ASC")
    fun observeSyncYears(): Flow<List<HolidaySyncYearEntity>>

    @Query("SELECT * FROM holiday_sync_years")
    suspend fun getSyncYearsOnce(): List<HolidaySyncYearEntity>

    @Query("DELETE FROM statutory_holidays WHERE year = :year")
    suspend fun deleteStatutoryByYear(year: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStatutory(items: List<StatutoryHolidayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncYear(entity: HolidaySyncYearEntity)

    @Transaction
    suspend fun replaceStatutoryYear(
        year: Int,
        items: List<StatutoryHolidayEntity>,
        source: String,
        syncedAtMillis: Long
    ) {
        deleteStatutoryByYear(year)
        if (items.isNotEmpty()) {
            insertStatutory(items)
        }
        upsertSyncYear(
            HolidaySyncYearEntity(
                year = year,
                source = source,
                syncedAtMillis = syncedAtMillis
            )
        )
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomOverride(entity: CustomHolidayOverrideEntity)

    @Query("DELETE FROM custom_holiday_overrides WHERE dateIso = :dateIso")
    suspend fun deleteCustomOverride(dateIso: String)

    @Query("DELETE FROM custom_holiday_overrides")
    suspend fun clearAllCustomOverrides()
}

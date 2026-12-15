package com.karl.kkcalendar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StatutoryHolidayEntity::class,
        CustomHolidayOverrideEntity::class,
        HolidaySyncYearEntity::class,
        ReminderEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class KkCalendarDatabase : RoomDatabase() {
    abstract fun holidayDao(): HolidayDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var instance: KkCalendarDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `isLunar` INTEGER NOT NULL,
                        `year` INTEGER NOT NULL,
                        `monthValue` INTEGER NOT NULL,
                        `day` INTEGER NOT NULL,
                        `repeatYearly` INTEGER NOT NULL,
                        `advanceDays` INTEGER NOT NULL,
                        `notifyHour` INTEGER NOT NULL,
                        `notifyMinute` INTEGER NOT NULL,
                        `notifyEnabled` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `reminders` ADD COLUMN `advanceDaysCsv` TEXT NOT NULL DEFAULT '0'"
                )
                db.execSQL(
                    "ALTER TABLE `reminders` ADD COLUMN `isAlarmMode` INTEGER NOT NULL DEFAULT 0"
                )
                // 保留旧版提前天数语义：advanceDays > 0 时同时保留提前日与当天
                db.execSQL(
                    """
                    UPDATE `reminders`
                    SET `advanceDaysCsv` = CASE
                        WHEN `advanceDays` > 0 THEN `advanceDays` || ',0'
                        ELSE '0'
                    END
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KkCalendarDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KkCalendarDatabase::class.java,
                    "kk_calendar.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

package com.karl.kkcalendar.data.repository

import android.content.Context
import com.karl.kkcalendar.data.local.ReminderDao
import com.karl.kkcalendar.data.local.ReminderEntity
import com.karl.kkcalendar.domain.reminder.ReminderItem
import com.karl.kkcalendar.reminder.ReminderNotificationScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ReminderRepository(
    private val appContext: Context,
    private val dao: ReminderDao
) {
    fun observeAll(): Flow<List<ReminderItem>> {
        return dao.observeAll().map { list -> list.map { it.toDomain() } }
    }

    suspend fun getAllOnce(): List<ReminderItem> = withContext(Dispatchers.IO) {
        dao.getAllOnce().map { it.toDomain() }
    }

    suspend fun getById(id: Long): ReminderItem? = withContext(Dispatchers.IO) {
        dao.getById(id)?.toDomain()
    }

    suspend fun save(item: ReminderItem): Long = withContext(Dispatchers.IO) {
        val existingCreated = if (item.id > 0L) {
            dao.getById(item.id)?.createdAtMillis ?: System.currentTimeMillis()
        } else {
            System.currentTimeMillis()
        }
        val savedId = dao.upsert(ReminderEntity.fromDomain(item, existingCreated))
        val finalItem = item.copy(id = savedId)
        if (finalItem.notifyEnabled) {
            ReminderNotificationScheduler.scheduleReminder(appContext, finalItem)
        } else {
            ReminderNotificationScheduler.cancelReminder(appContext, savedId)
        }
        savedId
    }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
        ReminderNotificationScheduler.cancelReminder(appContext, id)
    }

    suspend fun rescheduleAll() = withContext(Dispatchers.IO) {
        val all = getAllOnce()
        ReminderNotificationScheduler.rescheduleAll(appContext, all)
    }
}

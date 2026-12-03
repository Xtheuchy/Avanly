package com.theuchy.avanly.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.theuchy.avanly.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminders ORDER BY is_enabled DESC, reminder_date_time ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query(
        """
        SELECT * FROM reminders
        WHERE is_enabled = 1 AND reminder_date_time >= :fromMillis
        ORDER BY reminder_date_time ASC
        LIMIT :limit
        """
    )
    fun observeUpcomingEnabledReminders(fromMillis: Long, limit: Int = 10): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :reminderId LIMIT 1")
    suspend fun getReminderById(reminderId: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE is_enabled = 1 ORDER BY reminder_date_time ASC")
    suspend fun getEnabledRemindersSnapshot(): List<ReminderEntity>

    @Query("SELECT * FROM reminders ORDER BY reminder_date_time ASC")
    suspend fun getAllRemindersSnapshot(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("UPDATE reminders SET is_enabled = :enabled WHERE id = :reminderId")
    suspend fun setReminderEnabled(reminderId: Long, enabled: Boolean)

    @Query("UPDATE reminders SET reminder_date_time = :newDateTimeMillis, is_enabled = 1 WHERE id = :reminderId")
    suspend fun snoozeReminder(reminderId: Long, newDateTimeMillis: Long)

    @Query("DELETE FROM reminders WHERE id = :reminderId")
    suspend fun deleteReminderById(reminderId: Long)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()
}

package com.theuchy.avanly.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.theuchy.avanly.data.local.entity.AgendaEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AgendaEventDao {

    @Query("SELECT * FROM agenda_events ORDER BY start_date_time ASC")
    fun observeAllEvents(): Flow<List<AgendaEventEntity>>

    @Query(
        """
        SELECT * FROM agenda_events
        WHERE start_date_time BETWEEN :startMillis AND :endMillis
        ORDER BY start_date_time ASC
        """
    )
    fun observeEventsInRange(startMillis: Long, endMillis: Long): Flow<List<AgendaEventEntity>>

    @Query("SELECT * FROM agenda_events WHERE id = :eventId LIMIT 1")
    suspend fun getEventById(eventId: Long): AgendaEventEntity?

    @Query("SELECT * FROM agenda_events ORDER BY start_date_time ASC")
    suspend fun getAllEventsSnapshot(): List<AgendaEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: AgendaEventEntity): Long

    @Update
    suspend fun updateEvent(event: AgendaEventEntity)

    @Query("DELETE FROM agenda_events WHERE id = :eventId")
    suspend fun deleteEventById(eventId: Long)

    @Query("DELETE FROM agenda_events")
    suspend fun deleteAllEvents()
}

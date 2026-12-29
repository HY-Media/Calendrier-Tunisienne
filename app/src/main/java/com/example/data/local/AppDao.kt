package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateIso ASC, startTime ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY dateIso ASC, startTime ASC")
    suspend fun getAllOnce(): List<CalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: CalendarEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(events: List<CalendarEventEntity>)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM calendar_events")
    suspend fun deleteAll()
}

@Dao
interface LeaveDao {
    @Query("SELECT * FROM hr_leaves ORDER BY startDateIso DESC")
    fun observeAll(): Flow<List<LeaveEntity>>

    @Query("SELECT * FROM hr_leaves ORDER BY startDateIso DESC")
    suspend fun getAllOnce(): List<LeaveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(leave: LeaveEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(leaves: List<LeaveEntity>)

    @Query("DELETE FROM hr_leaves WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM hr_leaves")
    suspend fun deleteAll()
}

@Dao
interface AbsenceDao {
    @Query("SELECT * FROM hr_absences ORDER BY startDateIso DESC")
    fun observeAll(): Flow<List<AbsenceEntity>>

    @Query("SELECT * FROM hr_absences ORDER BY startDateIso DESC")
    suspend fun getAllOnce(): List<AbsenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(absence: AbsenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(absences: List<AbsenceEntity>)

    @Query("DELETE FROM hr_absences WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM hr_absences")
    suspend fun deleteAll()
}

@Dao
interface HolidayOverrideDao {
    @Query("SELECT * FROM holiday_overrides ORDER BY year ASC, baseKey ASC")
    fun observeAll(): Flow<List<HolidayOverrideEntity>>

    @Query("SELECT * FROM holiday_overrides ORDER BY year ASC, baseKey ASC")
    suspend fun getAllOnce(): List<HolidayOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(override: HolidayOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(overrides: List<HolidayOverrideEntity>)

    @Query("DELETE FROM holiday_overrides WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM holiday_overrides")
    suspend fun deleteAll()
}

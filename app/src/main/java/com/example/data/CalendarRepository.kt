package com.example.data

import com.example.core.date.GregorianDate
import com.example.data.local.AbsenceEntity
import com.example.data.local.AppDatabase
import com.example.data.local.CalendarEventEntity
import com.example.data.local.HolidayOverrideEntity
import com.example.data.local.LeaveEntity
import kotlinx.coroutines.flow.Flow

class CalendarRepository(private val db: AppDatabase) {

    val events: Flow<List<CalendarEventEntity>> = db.eventDao().observeAll()
    val leaves: Flow<List<LeaveEntity>> = db.leaveDao().observeAll()
    val absences: Flow<List<AbsenceEntity>> = db.absenceDao().observeAll()
    val holidayOverrides: Flow<List<HolidayOverrideEntity>> = db.holidayOverrideDao().observeAll()

    suspend fun saveEvent(event: CalendarEventEntity) {
        db.eventDao().upsert(event.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteEvent(id: String) = db.eventDao().deleteById(id)

    suspend fun saveLeave(leave: LeaveEntity) = db.leaveDao().upsert(leave)

    suspend fun deleteLeave(id: String) = db.leaveDao().deleteById(id)

    suspend fun saveAbsence(absence: AbsenceEntity) = db.absenceDao().upsert(absence)

    suspend fun deleteAbsence(id: String) = db.absenceDao().deleteById(id)

    suspend fun saveHolidayOverride(override: HolidayOverrideEntity) =
        db.holidayOverrideDao().upsert(override)

    suspend fun deleteHolidayOverride(id: String) = db.holidayOverrideDao().deleteById(id)

    suspend fun getAllEventsOnce(): List<CalendarEventEntity> = db.eventDao().getAllOnce()
    suspend fun getAllLeavesOnce(): List<LeaveEntity> = db.leaveDao().getAllOnce()
    suspend fun getAllAbsencesOnce(): List<AbsenceEntity> = db.absenceDao().getAllOnce()
    suspend fun getAllHolidayOverridesOnce(): List<HolidayOverrideEntity> =
        db.holidayOverrideDao().getAllOnce()

    suspend fun replaceAllData(
        events: List<CalendarEventEntity>,
        leaves: List<LeaveEntity>,
        absences: List<AbsenceEntity>,
        overrides: List<HolidayOverrideEntity>
    ) {
        db.eventDao().deleteAll()
        db.leaveDao().deleteAll()
        db.absenceDao().deleteAll()
        db.holidayOverrideDao().deleteAll()
        if (events.isNotEmpty()) db.eventDao().upsertAll(events)
        if (leaves.isNotEmpty()) db.leaveDao().upsertAll(leaves)
        if (absences.isNotEmpty()) db.absenceDao().upsertAll(absences)
        if (overrides.isNotEmpty()) db.holidayOverrideDao().upsertAll(overrides)
    }

    suspend fun clearAllLocalData() {
        db.eventDao().deleteAll()
        db.leaveDao().deleteAll()
        db.absenceDao().deleteAll()
        db.holidayOverrideDao().deleteAll()
    }

    companion object {
        fun calculateLeaveDays(
            start: GregorianDate,
            end: GregorianDate,
            workingDays: Set<Int>,
            workingDaysOnly: Boolean
        ): Int {
            if (end < start) return 0
            val totalSpan = start.daysUntil(end) + 1
            if (!workingDaysOnly) return totalSpan
            var count = 0
            var cursor = start
            while (cursor <= end) {
                if (cursor.dayOfWeek in workingDays) count++
                cursor = cursor.plusDays(1)
            }
            return count
        }
    }
}

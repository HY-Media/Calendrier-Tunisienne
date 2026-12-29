package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.core.date.GregorianDate
import java.util.UUID

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val domain: String = EventDomain.PERSONAL.name,
    val category: String = EventCategory.PERSONAL.name,
    val dateIso: String,
    val startTime: String = "",
    val endTime: String = "",
    val isAllDay: Boolean = true,
    val location: String = "",
    val notes: String = "",
    val reminderType: String = ReminderType.NONE.name,
    val customReminderMinutes: Int = 60,
    val recurrence: String = RecurrenceType.NONE.name,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val date: GregorianDate?
        get() = GregorianDate.parseIso(dateIso)

    val domainEnum: EventDomain
        get() = runCatching { EventDomain.valueOf(domain) }.getOrDefault(EventDomain.PERSONAL)

    val categoryEnum: EventCategory
        get() = runCatching { EventCategory.valueOf(category) }.getOrDefault(EventCategory.PERSONAL)

    val reminderEnum: ReminderType
        get() = runCatching { ReminderType.valueOf(reminderType) }.getOrDefault(ReminderType.NONE)

    val recurrenceEnum: RecurrenceType
        get() = runCatching { RecurrenceType.valueOf(recurrence) }.getOrDefault(RecurrenceType.NONE)

    fun occursOn(target: GregorianDate): Boolean {
        val base = date ?: return false
        if (target < base) return false
        return when (recurrenceEnum) {
            RecurrenceType.NONE -> target == base
            RecurrenceType.DAILY -> true
            RecurrenceType.WEEKLY -> base.daysUntil(target) % 7 == 0
            RecurrenceType.MONTHLY -> {
                val maxDay = GregorianDate.daysInMonth(target.year, target.month)
                target.day == base.day.coerceAtMost(maxDay)
            }
            RecurrenceType.YEARLY -> {
                val maxDay = GregorianDate.daysInMonth(target.year, base.month)
                target.month == base.month && target.day == base.day.coerceAtMost(maxDay)
            }
        }
    }
}

@Entity(tableName = "hr_leaves")
data class LeaveEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val type: String = LeaveType.ANNUAL.name,
    val startDateIso: String,
    val endDateIso: String,
    val dayCount: Int = 1,
    val countWorkingDaysOnly: Boolean = true,
    val comments: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val startDate: GregorianDate?
        get() = GregorianDate.parseIso(startDateIso)

    val endDate: GregorianDate?
        get() = GregorianDate.parseIso(endDateIso)

    val typeEnum: LeaveType
        get() = runCatching { LeaveType.valueOf(type) }.getOrDefault(LeaveType.ANNUAL)

    fun covers(date: GregorianDate): Boolean {
        val s = startDate ?: return false
        val e = endDate ?: s
        return date >= s && date <= e
    }
}

@Entity(tableName = "hr_absences")
data class AbsenceEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val startDateIso: String,
    val endDateIso: String,
    val reason: String,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val startDate: GregorianDate?
        get() = GregorianDate.parseIso(startDateIso)

    val endDate: GregorianDate?
        get() = GregorianDate.parseIso(endDateIso)

    fun covers(date: GregorianDate): Boolean {
        val s = startDate ?: return false
        val e = endDate ?: s
        return date >= s && date <= e
    }
}

@Entity(tableName = "holiday_overrides")
data class HolidayOverrideEntity(
    @PrimaryKey val id: String,
    val baseKey: String,
    val year: Int,
    val overrideDateIso: String? = null,
    val durationDays: Int = 1,
    val nameFr: String = "",
    val nameAr: String = "",
    val descriptionFr: String = "",
    val descriptionAr: String = "",
    val isConfirmed: Boolean = false,
    val isCustom: Boolean = false,
    val sourceNote: String = ""
)

enum class EventDomain { PERSONAL, PROFESSIONAL }

enum class EventCategory(val domain: EventDomain) {
    // Personal
    PERSONAL(EventDomain.PERSONAL),
    FAMILY(EventDomain.PERSONAL),
    BIRTHDAY(EventDomain.PERSONAL),
    APPOINTMENT(EventDomain.PERSONAL),
    HEALTH(EventDomain.PERSONAL),
    EDUCATION(EventDomain.PERSONAL),
    REMINDER(EventDomain.PERSONAL),
    OTHER(EventDomain.PERSONAL),
    // Professional
    MEETING(EventDomain.PROFESSIONAL),
    TRAINING(EventDomain.PROFESSIONAL),
    MISSION(EventDomain.PROFESSIONAL),
    COMPANY_EVENT(EventDomain.PROFESSIONAL),
    DEADLINE(EventDomain.PROFESSIONAL),
    IMPORTANT(EventDomain.PROFESSIONAL);

    companion object {
        val personalCategories = entries.filter { it.domain == EventDomain.PERSONAL }
        val professionalCategories = entries.filter { it.domain == EventDomain.PROFESSIONAL }
    }
}

enum class LeaveType { ANNUAL, EXCEPTIONAL, SICK, RECOVERY, OTHER }

enum class ReminderType { NONE, SAME_DAY, ONE_DAY_BEFORE, ONE_WEEK_BEFORE, CUSTOM_MINUTES }

enum class RecurrenceType { NONE, DAILY, WEEKLY, MONTHLY, YEARLY }

enum class AppLanguage { FR, AR }

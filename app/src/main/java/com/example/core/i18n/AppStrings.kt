package com.example.core.i18n

import com.example.core.date.GregorianDate
import com.example.core.date.HijriCalculationMethod
import com.example.core.date.HijriConverter
import com.example.core.date.HijriDate
import com.example.core.holidays.HolidayType
import com.example.data.local.EventCategory
import com.example.data.local.EventDomain
import com.example.data.local.LeaveType
import com.example.data.local.RecurrenceType
import com.example.data.local.ReminderType

object AppStrings {

    fun t(isArabic: Boolean, fr: String, ar: String): String = if (isArabic) ar else fr

    fun formatGregorianFull(date: GregorianDate, isArabic: Boolean): String {
        val dow = weekdayFull(date.dayOfWeek, isArabic)
        val month = monthName(date.month, isArabic)
        return "$dow ${date.day} $month ${date.year}"
    }

    fun formatGregorianMedium(date: GregorianDate, isArabic: Boolean): String {
        val month = monthName(date.month, isArabic)
        return "${date.day} $month ${date.year}"
    }

    fun formatHijriFull(hijri: HijriDate, isArabic: Boolean): String {
        val month = hijriMonthName(hijri.month, isArabic)
        val suffix = if (isArabic) "هـ" else "H"
        return "${hijri.day} $month ${hijri.year} $suffix"
    }

    fun monthName(month: Int, isArabic: Boolean): String {
        val idx = (month - 1).coerceIn(0, 11)
        return if (isArabic) HijriConverter.GREGORIAN_MONTHS_AR[idx] else HijriConverter.GREGORIAN_MONTHS_FR[idx]
    }

    fun hijriMonthName(month: Int, isArabic: Boolean): String {
        val idx = (month - 1).coerceIn(0, 11)
        return if (isArabic) HijriConverter.HIJRI_MONTHS_AR[idx] else HijriConverter.HIJRI_MONTHS_FR[idx]
    }

    fun weekdayShort(dayOfWeek: Int, isArabic: Boolean): String {
        val idx = (dayOfWeek - 1).coerceIn(0, 6)
        return if (isArabic) HijriConverter.WEEKDAYS_SHORT_AR[idx] else HijriConverter.WEEKDAYS_SHORT_FR[idx]
    }

    fun weekdayFull(dayOfWeek: Int, isArabic: Boolean): String {
        val idx = (dayOfWeek - 1).coerceIn(0, 6)
        return if (isArabic) HijriConverter.WEEKDAYS_FULL_AR[idx] else HijriConverter.WEEKDAYS_FULL_FR[idx]
    }

    fun categoryLabel(category: EventCategory, isArabic: Boolean): String = when (category) {
        EventCategory.PERSONAL -> t(isArabic, "Personnel", "شخصي")
        EventCategory.FAMILY -> t(isArabic, "Famille", "عائلة")
        EventCategory.BIRTHDAY -> t(isArabic, "Anniversaire", "عيد ميلاد")
        EventCategory.APPOINTMENT -> t(isArabic, "Rendez-vous", "موعد")
        EventCategory.HEALTH -> t(isArabic, "Santé", "صحة")
        EventCategory.EDUCATION -> t(isArabic, "Éducation", "تعليم")
        EventCategory.REMINDER -> t(isArabic, "Rappel", "تذكير")
        EventCategory.OTHER -> t(isArabic, "Autre", "أخرى")
        EventCategory.MEETING -> t(isArabic, "Réunion", "اجتماع")
        EventCategory.TRAINING -> t(isArabic, "Formation", "تكوين")
        EventCategory.MISSION -> t(isArabic, "Mission", "مهمة")
        EventCategory.COMPANY_EVENT -> t(isArabic, "Événement pro", "فعالية مهنية")
        EventCategory.DEADLINE -> t(isArabic, "Échéance admin.", "أجل إداري")
        EventCategory.IMPORTANT -> t(isArabic, "Date importante", "تاريخ مهم")
    }

    fun domainLabel(domain: EventDomain, isArabic: Boolean): String = when (domain) {
        EventDomain.PERSONAL -> t(isArabic, "Personnel", "شخصي")
        EventDomain.PROFESSIONAL -> t(isArabic, "Professionnel", "مهني")
    }

    fun leaveTypeLabel(type: LeaveType, isArabic: Boolean): String = when (type) {
        LeaveType.ANNUAL -> t(isArabic, "Congé annuel", "عطلة سنوية")
        LeaveType.EXCEPTIONAL -> t(isArabic, "Congé exceptionnel", "عطلة استثنائية")
        LeaveType.SICK -> t(isArabic, "Congé maladie", "عطلة مرضية")
        LeaveType.RECOVERY -> t(isArabic, "Récupération", "استراحة تعويضية")
        LeaveType.OTHER -> t(isArabic, "Autre", "أخرى")
    }

    fun reminderLabel(type: ReminderType, isArabic: Boolean): String = when (type) {
        ReminderType.NONE -> t(isArabic, "Aucun rappel", "بدون تذكير")
        ReminderType.SAME_DAY -> t(isArabic, "Le jour même", "في نفس اليوم")
        ReminderType.ONE_DAY_BEFORE -> t(isArabic, "1 jour avant", "قبل يوم واحد")
        ReminderType.ONE_WEEK_BEFORE -> t(isArabic, "1 semaine avant", "قبل أسبوع")
        ReminderType.CUSTOM_MINUTES -> t(isArabic, "Personnalisé", "مخصص")
    }

    fun recurrenceLabel(type: RecurrenceType, isArabic: Boolean): String = when (type) {
        RecurrenceType.NONE -> t(isArabic, "Une seule fois", "مرة واحدة")
        RecurrenceType.DAILY -> t(isArabic, "Quotidien", "يومي")
        RecurrenceType.WEEKLY -> t(isArabic, "Hebdomadaire", "أسبوعي")
        RecurrenceType.MONTHLY -> t(isArabic, "Mensuel", "شهري")
        RecurrenceType.YEARLY -> t(isArabic, "Annuel", "سنوي")
    }

    fun holidayTypeLabel(type: HolidayType, isArabic: Boolean): String = when (type) {
        HolidayType.NATIONAL -> t(isArabic, "Fête nationale", "عيد وطني")
        HolidayType.RELIGIOUS -> t(isArabic, "Fête religieuse", "عيد ديني")
        HolidayType.EXCEPTIONAL -> t(isArabic, "Journée exceptionnelle", "يوم استثنائي")
    }

    fun hijriMethodLabel(method: HijriCalculationMethod, isArabic: Boolean): String = when (method) {
        HijriCalculationMethod.TUNISIA_VISIBILITY -> t(
            isArabic,
            "Tunisie (prévisionnel)",
            "تونس (تقديري)"
        )
        HijriCalculationMethod.UMM_AL_QURA -> t(
            isArabic,
            "Umm al-Qura",
            "أم القرى"
        )
        HijriCalculationMethod.TABULAR_CIVIL -> t(
            isArabic,
            "Tabulaire civil",
            "الجدول المدني"
        )
        HijriCalculationMethod.ASTRONOMICAL -> t(
            isArabic,
            "Astronomique",
            "فلكي"
        )
    }

    fun hijriMethodDesc(method: HijriCalculationMethod, isArabic: Boolean): String = when (method) {
        HijriCalculationMethod.TUNISIA_VISIBILITY -> t(
            isArabic,
            "Base prévisionnelle adaptée à la Tunisie. Les fêtes religieuses restent modifiables et à confirmer officiellement.",
            "قاعدة تقديرية مخصصة لتونس. تبقى الأعياد الدينية قابلة للتعديل والتأكيد الرسمي."
        )
        HijriCalculationMethod.UMM_AL_QURA -> t(
            isArabic,
            "Calendrier officiel Umm al-Qura (ICU hors ligne).",
            "تقويم أم القرى الرسمي (يعمل دون إنترنت)."
        )
        HijriCalculationMethod.TABULAR_CIVIL -> t(
            isArabic,
            "Cycle arithmétique standard de 30 ans (civil).",
            "الدورة الحسابية القياسية 30 سنة (مدني)."
        )
        HijriCalculationMethod.ASTRONOMICAL -> t(
            isArabic,
            "Cycle tabulaire astronomique (époque 15 juil. 622).",
            "الدورة الحسابية الفلكية (بداية 15 جويلية 622)."
        )
    }

    fun countdownText(days: Int, isArabic: Boolean): String = when {
        days < 0 -> t(isArabic, "Passé", "منقضي")
        days == 0 -> t(isArabic, "Aujourd'hui", "اليوم")
        days == 1 -> t(isArabic, "Demain", "غداً")
        else -> t(isArabic, "Dans $days jours", "بعد $days يوم")
    }
}

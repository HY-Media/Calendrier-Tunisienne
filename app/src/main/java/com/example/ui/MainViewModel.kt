package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.date.GregorianDate
import com.example.core.date.HijriCalculationMethod
import com.example.core.date.HijriConverter
import com.example.core.export.ExportManager
import com.example.core.holidays.ResolvedHoliday
import com.example.core.holidays.TunisiaHolidayEngine
import com.example.core.i18n.AppStrings
import com.example.core.prayer.PrayerType
import com.example.data.CalendarRepository
import com.example.data.local.AbsenceEntity
import com.example.data.local.AppDatabase
import com.example.data.local.AppLanguage
import com.example.data.local.CalendarEventEntity
import com.example.data.local.EventCategory
import com.example.data.local.EventDomain
import com.example.data.local.HolidayOverrideEntity
import com.example.data.local.LeaveEntity
import com.example.data.local.ReminderType
import com.example.data.prefs.AppSettings
import com.example.data.prefs.PreferencesRepository
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab { DASHBOARD, CALENDAR, EVENTS, HR, SEARCH }
enum class CalendarViewMode { MONTH, WEEK, YEAR }
enum class SearchFilter { ALL, PERSONAL, PROFESSIONAL, LEAVES, ABSENCES, HOLIDAYS, BIRTHDAYS, REMINDERS }

data class MainUiState(
    val settings: AppSettings = AppSettings(),
    val today: GregorianDate = GregorianDate.todayInTunis(),
    val selectedDate: GregorianDate = GregorianDate.todayInTunis(),
    val displayedYear: Int = GregorianDate.todayInTunis().year,
    val displayedMonth: Int = GregorianDate.todayInTunis().month,
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val currentTab: AppTab = AppTab.DASHBOARD,
    val showSettings: Boolean = false,
    val showAdmin: Boolean = false,
    val adminUnlocked: Boolean = false,
    val events: List<CalendarEventEntity> = emptyList(),
    val leaves: List<LeaveEntity> = emptyList(),
    val absences: List<AbsenceEntity> = emptyList(),
    val holidayOverrides: List<HolidayOverrideEntity> = emptyList(),
    val searchQuery: String = "",
    val searchFilter: SearchFilter = SearchFilter.ALL
) {
    val holidaysForDisplayedYear: List<ResolvedHoliday>
        get() = TunisiaHolidayEngine.holidaysForYear(
            displayedYear, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides
        )

    val holidaysAroundToday: List<ResolvedHoliday>
        get() = TunisiaHolidayEngine.holidaysAround(
            today, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides
        )

    val holidaysAroundSelected: List<ResolvedHoliday>
        get() = TunisiaHolidayEngine.holidaysAround(
            selectedDate, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides
        )

    val nextHoliday: ResolvedHoliday?
        get() = TunisiaHolidayEngine.nextHoliday(
            today, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides
        )

    val upcomingEvents: List<CalendarEventEntity>
        get() = events.filter {
            val d = it.date ?: return@filter false
            d >= today || it.recurrenceEnum != com.example.data.local.RecurrenceType.NONE
        }.sortedBy { nextOccurrenceFrom(it, today) }

    val activeReminders: List<CalendarEventEntity>
        get() = upcomingEvents.filter { it.reminderEnum != ReminderType.NONE }

    fun nextOccurrenceFrom(event: CalendarEventEntity, from: GregorianDate): GregorianDate {
        val base = event.date ?: return from.plusDays(9999)
        if (base >= from) return base
        var cursor = from
        for (i in 0..366) {
            if (event.occursOn(cursor)) return cursor
            cursor = cursor.plusDays(1)
        }
        return base
    }
}

private data class NavState(
    val selectedDate: GregorianDate = GregorianDate.todayInTunis(),
    val displayedYear: Int = GregorianDate.todayInTunis().year,
    val displayedMonth: Int = GregorianDate.todayInTunis().month,
    val calendarViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val currentTab: AppTab = AppTab.DASHBOARD,
    val showSettings: Boolean = false,
    val showAdmin: Boolean = false,
    val adminUnlocked: Boolean = false,
    val searchQuery: String = "",
    val searchFilter: SearchFilter = SearchFilter.ALL
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val repository = CalendarRepository(db)
    private val prefsRepo = PreferencesRepository(application)

    private val navState = MutableStateFlow(NavState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        prefsRepo.settingsFlow,
        navState,
        repository.events,
        repository.leaves,
        repository.absences,
        repository.holidayOverrides
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val settings = values[0] as AppSettings
        val nav = values[1] as NavState
        @Suppress("UNCHECKED_CAST")
        val events = values[2] as List<CalendarEventEntity>
        @Suppress("UNCHECKED_CAST")
        val leaves = values[3] as List<LeaveEntity>
        @Suppress("UNCHECKED_CAST")
        val absences = values[4] as List<AbsenceEntity>
        @Suppress("UNCHECKED_CAST")
        val overrides = values[5] as List<HolidayOverrideEntity>

        MainUiState(
            settings = settings,
            today = GregorianDate.todayInTunis(),
            selectedDate = nav.selectedDate,
            displayedYear = nav.displayedYear,
            displayedMonth = nav.displayedMonth,
            calendarViewMode = nav.calendarViewMode,
            currentTab = nav.currentTab,
            showSettings = nav.showSettings,
            showAdmin = nav.showAdmin,
            adminUnlocked = nav.adminUnlocked,
            events = events,
            leaves = leaves,
            absences = absences,
            holidayOverrides = overrides,
            searchQuery = nav.searchQuery,
            searchFilter = nav.searchFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            rescheduleAllFromStorage()
        }
    }

    fun handleNotificationIntent(targetTab: String?, targetDateIso: String?) {
        if (targetTab.isNullOrBlank() && targetDateIso.isNullOrBlank()) return
        val tab = runCatching {
            if (targetTab != null) AppTab.valueOf(targetTab) else navState.value.currentTab
        }.getOrDefault(navState.value.currentTab)
        val date = targetDateIso?.let { GregorianDate.parseIso(it) }
        navState.value = navState.value.copy(
            currentTab = tab,
            showSettings = false,
            showAdmin = false,
            selectedDate = date ?: navState.value.selectedDate,
            displayedYear = date?.year ?: navState.value.displayedYear,
            displayedMonth = date?.month ?: navState.value.displayedMonth
        )
    }

    private fun emitMessage(fr: String, ar: String) {
        val isAr = uiState.value.settings.isArabic
        _messages.tryEmit(AppStrings.t(isAr, fr, ar))
    }

    fun selectTab(tab: AppTab) {
        navState.value = navState.value.copy(
            currentTab = tab,
            showSettings = false,
            showAdmin = false
        )
    }

    fun openSettings() {
        navState.value = navState.value.copy(showSettings = true, showAdmin = false)
    }

    fun closeSettings() {
        navState.value = navState.value.copy(showSettings = false, showAdmin = false, adminUnlocked = false)
    }

    fun openAdmin() {
        navState.value = navState.value.copy(showAdmin = true)
    }

    fun closeAdmin() {
        navState.value = navState.value.copy(showAdmin = false, adminUnlocked = false)
    }

    fun unlockAdmin() {
        navState.value = navState.value.copy(adminUnlocked = true)
    }

    fun setCalendarViewMode(mode: CalendarViewMode) {
        navState.value = navState.value.copy(calendarViewMode = mode)
    }

    fun selectDate(date: GregorianDate) {
        navState.value = navState.value.copy(
            selectedDate = date,
            displayedYear = date.year,
            displayedMonth = date.month
        )
    }

    fun goToToday() {
        val today = GregorianDate.todayInTunis()
        navState.value = navState.value.copy(
            selectedDate = today,
            displayedYear = today.year,
            displayedMonth = today.month
        )
    }

    fun previousMonth() {
        val cur = GregorianDate(navState.value.displayedYear, navState.value.displayedMonth, 1)
        val prev = cur.plusMonths(-1)
        navState.value = navState.value.copy(displayedYear = prev.year, displayedMonth = prev.month)
    }

    fun nextMonth() {
        val cur = GregorianDate(navState.value.displayedYear, navState.value.displayedMonth, 1)
        val next = cur.plusMonths(1)
        navState.value = navState.value.copy(displayedYear = next.year, displayedMonth = next.month)
    }

    fun previousYear() {
        val ny = (navState.value.displayedYear - 1).coerceAtLeast(1950)
        navState.value = navState.value.copy(displayedYear = ny)
    }

    fun nextYear() {
        val ny = (navState.value.displayedYear + 1).coerceAtMost(2100)
        navState.value = navState.value.copy(displayedYear = ny)
    }

    fun previousWeek() {
        val prev = navState.value.selectedDate.plusDays(-7)
        selectDate(prev)
    }

    fun nextWeek() {
        val next = navState.value.selectedDate.plusDays(7)
        selectDate(next)
    }

    fun jumpToMonth(year: Int, month: Int) {
        navState.value = navState.value.copy(
            displayedYear = year,
            displayedMonth = month.coerceIn(1, 12),
            selectedDate = GregorianDate(year, month.coerceIn(1, 12), 1),
            calendarViewMode = CalendarViewMode.MONTH
        )
    }

    fun updateSearchQuery(query: String) {
        navState.value = navState.value.copy(searchQuery = query)
    }

    fun updateSearchFilter(filter: SearchFilter) {
        navState.value = navState.value.copy(searchFilter = filter)
    }

    // Settings
    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (uiState.value.settings.language == AppLanguage.FR) AppLanguage.AR else AppLanguage.FR
            prefsRepo.setLanguage(next)
            rescheduleAllFromStorage()
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            prefsRepo.setLanguage(lang)
            rescheduleAllFromStorage()
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch { prefsRepo.setDarkMode(!uiState.value.settings.darkMode) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkMode(enabled) }
    }

    fun setHijriMethod(method: HijriCalculationMethod) {
        viewModelScope.launch {
            prefsRepo.setHijriMethod(method)
            rescheduleAllFromStorage()
        }
    }

    fun setHijriOffset(offset: Int) {
        viewModelScope.launch {
            prefsRepo.setHijriOffset(offset)
            rescheduleAllFromStorage()
        }
    }

    fun setPrayerRegion(regionId: String) {
        viewModelScope.launch {
            prefsRepo.setPrayerRegionId(regionId)
            rescheduleAllFromStorage()
            val region = com.example.core.prayer.PrayerTimesEngine.regionById(regionId)
            emitMessage(
                "Région de prière : ${region.nameFr}",
                "الولاية المختارة: ${region.nameAr}"
            )
        }
    }

    fun setPrayerMethod(method: com.example.core.prayer.PrayerCalculationMethod) {
        viewModelScope.launch {
            prefsRepo.setPrayerMethod(method)
            rescheduleAllFromStorage()
        }
    }

    fun toggleWorkingDay(isoDay: Int) {
        viewModelScope.launch {
            val current = uiState.value.settings.workingDays.toMutableSet()
            if (isoDay in current) {
                if (current.size > 1) current.remove(isoDay)
            } else {
                current.add(isoDay)
            }
            prefsRepo.setWorkingDays(current)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationsEnabled(enabled)
            if (enabled) {
                rescheduleAllFromStorage()
            } else {
                ReminderScheduler.cancelAllNotifications(getApplication())
            }
        }
    }

    fun setPrayerNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setPrayerNotificationsEnabled(enabled)
            if (enabled) {
                val settings = prefsRepo.settingsFlow.first()
                ReminderScheduler.schedulePrayerNotifications(getApplication(), settings)
                emitMessage(
                    "Notifications de prière activées.",
                    "تم تفعيل إشعارات أوقات الصلاة."
                )
            } else {
                ReminderScheduler.cancelAllPrayerNotifications(getApplication())
                emitMessage(
                    "Notifications de prière désactivées.",
                    "تم إيقاف إشعارات أوقات الصلاة."
                )
            }
        }
    }

    fun togglePrayerNotificationType(type: PrayerType) {
        if (type !in AppSettings.OBLIGATORY_PRAYERS) return
        viewModelScope.launch {
            val current = uiState.value.settings.enabledPrayerTypes.toMutableSet()
            if (type in current) {
                current.remove(type)
            } else {
                current.add(type)
            }
            prefsRepo.setEnabledPrayerTypes(current)
            val settings = prefsRepo.settingsFlow.first()
            ReminderScheduler.schedulePrayerNotifications(getApplication(), settings)
        }
    }

    fun setPrayerNotifyMinutesBefore(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setPrayerNotifyMinutesBefore(minutes)
            val settings = prefsRepo.settingsFlow.first()
            ReminderScheduler.schedulePrayerNotifications(getApplication(), settings)
        }
    }

    fun setHolidayNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setHolidayNotificationsEnabled(enabled)
            if (enabled) {
                rescheduleAllFromStorage()
            } else {
                ReminderScheduler.cancelAllHolidayNotifications(getApplication())
            }
        }
    }

    fun setHolidayNotifyDaysBefore(days: Int) {
        viewModelScope.launch {
            prefsRepo.setHolidayNotifyDaysBefore(days)
            rescheduleAllFromStorage()
        }
    }

    fun setLeaveNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setLeaveNotificationsEnabled(enabled)
            if (enabled) {
                val settings = prefsRepo.settingsFlow.first()
                val leaves = withContext(Dispatchers.IO) { repository.getAllLeavesOnce() }
                ReminderScheduler.scheduleUpcomingLeaves(getApplication(), leaves, settings)
            } else {
                ReminderScheduler.cancelAllLeaveNotifications(getApplication())
            }
        }
    }

    fun sendTestNotification(isPrayer: Boolean) {
        val sent = ReminderScheduler.sendTestNotification(
            context = getApplication(),
            settings = uiState.value.settings,
            isPrayer = isPrayer
        )
        if (sent) {
            emitMessage("Notification test envoyée.", "تم إرسال إشعار تجريبي.")
        } else {
            emitMessage(
                "Autorisez d'abord les notifications système.",
                "يرجى السماح بإشعارات النظام أولاً."
            )
        }
    }

    fun setAdminPin(pin: String) {
        viewModelScope.launch {
            prefsRepo.setAdminPin(pin)
            if (pin.isEmpty()) {
                emitMessage("Code PIN supprimé.", "تم حذف رمز PIN.")
            } else {
                emitMessage("Code PIN local enregistré.", "تم حفظ رمز PIN المحلي.")
            }
        }
    }

    // Events CRUD
    fun saveEvent(event: CalendarEventEntity) {
        viewModelScope.launch {
            repository.saveEvent(event)
            val settings = prefsRepo.settingsFlow.first()
            ReminderScheduler.scheduleEventReminder(getApplication(), event, settings)
            emitMessage("Événement enregistré.", "تم حفظ الحدث.")
        }
    }

    fun deleteEvent(id: String) {
        viewModelScope.launch {
            repository.deleteEvent(id)
            ReminderScheduler.cancelEventReminder(getApplication(), id)
            emitMessage("Événement supprimé.", "تم حذف الحدث.")
        }
    }

    // Leaves CRUD
    fun saveLeave(leave: LeaveEntity) {
        viewModelScope.launch {
            val s = leave.startDate
            val e = leave.endDate
            val count = if (s != null && e != null) {
                CalendarRepository.calculateLeaveDays(
                    s, e, uiState.value.settings.workingDays, leave.countWorkingDaysOnly
                )
            } else leave.dayCount
            repository.saveLeave(leave.copy(dayCount = count.coerceAtLeast(1)))
            val settings = prefsRepo.settingsFlow.first()
            val leaves = withContext(Dispatchers.IO) { repository.getAllLeavesOnce() }
            ReminderScheduler.scheduleUpcomingLeaves(getApplication(), leaves, settings)
            emitMessage("Congé enregistré.", "تم حفظ العطلة.")
        }
    }

    fun deleteLeave(id: String) {
        viewModelScope.launch {
            repository.deleteLeave(id)
            val settings = prefsRepo.settingsFlow.first()
            val leaves = withContext(Dispatchers.IO) { repository.getAllLeavesOnce() }
            ReminderScheduler.scheduleUpcomingLeaves(getApplication(), leaves, settings)
            emitMessage("Congé supprimé.", "تم حذف العطلة.")
        }
    }

    // Absences CRUD
    fun saveAbsence(absence: AbsenceEntity) {
        viewModelScope.launch {
            repository.saveAbsence(absence)
            emitMessage("Absence enregistrée.", "تم تسجيل الغياب.")
        }
    }

    fun deleteAbsence(id: String) {
        viewModelScope.launch {
            repository.deleteAbsence(id)
            emitMessage("Absence supprimée.", "تم حذف الغياب.")
        }
    }

    // Holiday overrides & custom holidays (Local Admin)
    fun saveHolidayOverride(override: HolidayOverrideEntity) {
        viewModelScope.launch {
            repository.saveHolidayOverride(override)
            rescheduleAllFromStorage()
            emitMessage("Jour férié mis à jour.", "تم تحديث العطلة الرسمية.")
        }
    }

    fun deleteHolidayOverride(id: String) {
        viewModelScope.launch {
            repository.deleteHolidayOverride(id)
            rescheduleAllFromStorage()
            emitMessage("Modification supprimée.", "تم حذف التعديل.")
        }
    }

    private suspend fun rescheduleAllFromStorage() {
        val ctx = getApplication<Application>()
        val settings = prefsRepo.settingsFlow.first()
        val (events, leaves, overrides) = withContext(Dispatchers.IO) {
            Triple(
                repository.getAllEventsOnce(),
                repository.getAllLeavesOnce(),
                repository.getAllHolidayOverridesOnce()
            )
        }
        val today = GregorianDate.todayInTunis()
        val holidays = TunisiaHolidayEngine.holidaysAround(
            today, settings.hijriMethod, settings.hijriOffsetDays, overrides
        )
        ReminderScheduler.rescheduleAll(ctx, settings, events, holidays, leaves)
    }

    // Export / Import (zero-permission SAF URIs)
    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = ExportManager.buildJsonBackup(
                        settings = uiState.value.settings,
                        events = repository.getAllEventsOnce(),
                        leaves = repository.getAllLeavesOnce(),
                        absences = repository.getAllAbsencesOnce(),
                        overrides = repository.getAllHolidayOverridesOnce()
                    )
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }
            }
            if (result.isSuccess) {
                emitMessage("Sauvegarde JSON exportée.", "تم تصدير نسخة JSON بنجاح.")
            } else {
                emitMessage("Échec de l'export JSON.", "فشل تصدير ملف JSON.")
            }
        }
    }

    fun importJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Input stream unavailable")
                    val bundle = ExportManager.parseJsonBackup(text)
                    repository.replaceAllData(
                        events = bundle.events,
                        leaves = bundle.leaves,
                        absences = bundle.absences,
                        overrides = bundle.holidayOverrides
                    )
                    bundle.settings?.let { prefsRepo.applyImportedSettings(it) }
                    bundle
                }
            }
            if (result.isSuccess) {
                val b = result.getOrNull()
                emitMessage(
                    "Restauré : ${b?.events?.size ?: 0} événements, ${b?.leaves?.size ?: 0} congés.",
                    "تمت الاستعادة: ${b?.events?.size ?: 0} حدث، ${b?.leaves?.size ?: 0} عطلة."
                )
            } else {
                emitMessage("Fichier JSON invalide.", "ملف JSON غير صالح.")
            }
        }
    }

    fun exportIcsToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val state = uiState.value
                    val ics = ExportManager.buildIcsExport(
                        events = repository.getAllEventsOnce(),
                        holidays = state.holidaysForDisplayedYear,
                        leaves = repository.getAllLeavesOnce(),
                        isArabic = state.settings.isArabic
                    )
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use {
                        it.write(ics.toByteArray(Charsets.UTF_8))
                    } ?: error("Output stream unavailable")
                }
            }
            if (result.isSuccess) {
                emitMessage("Calendrier ICS exporté.", "تم تصدير ملف ICS بنجاح.")
            } else {
                emitMessage("Échec de l'export ICS.", "فشل تصدير ملف ICS.")
            }
        }
    }

    fun exportMonthlyPdfToUri(uri: Uri, year: Int, month: Int) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val state = uiState.value
                    val holidays = TunisiaHolidayEngine.holidaysForYear(
                        year, state.settings.hijriMethod, state.settings.hijriOffsetDays, state.holidayOverrides
                    )
                    val events = repository.getAllEventsOnce()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        ExportManager.writeMonthlyPdf(out, year, month, state.settings, events, holidays)
                    } ?: error("Output stream unavailable")
                }
            }
            if (result.isSuccess) {
                emitMessage("PDF mensuel exporté.", "تم تصدير ملف PDF الشهري.")
            } else {
                emitMessage("Échec de l'export PDF.", "فشل تصدير ملف PDF.")
            }
        }
    }

    fun printCalendar(activityContext: Context, year: Int, month: Int?) {
        val state = uiState.value
        val jobTitle = if (month == null) {
            "Calendrier_Tunisie_$year"
        } else {
            "Calendrier_Tunisie_${year}_${month.toString().padStart(2, '0')}"
        }
        ExportManager.printCalendar(
            context = activityContext,
            jobName = jobTitle,
            year = year,
            month = month,
            settings = state.settings,
            events = state.events,
            overrides = state.holidayOverrides
        )
    }

    fun clearAllLocalData() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            ReminderScheduler.cancelAllNotifications(ctx)
            repository.clearAllLocalData()
            prefsRepo.clearAll()
            navState.value = NavState()
            emitMessage("Toutes les données locales ont été supprimées.", "تم مسح جميع البيانات المحلية.")
        }
    }

    fun filterHolidaysForSearch(query: String): List<ResolvedHoliday> {
        val state = uiState.value
        val q = query.trim().lowercase()
        val yearHolidays = state.holidaysAroundToday
        if (q.isEmpty()) return yearHolidays.filter { it.startDate.year == state.displayedYear }
        return yearHolidays.filter { h ->
            val hijri = HijriConverter.gregorianToHijri(h.startDate, state.settings.hijriMethod, state.settings.hijriOffsetDays)
            val hMonthFr = HijriConverter.HIJRI_MONTHS_FR[hijri.month - 1].lowercase()
            val hMonthAr = HijriConverter.HIJRI_MONTHS_AR[hijri.month - 1].lowercase()
            val gMonthFr = HijriConverter.GREGORIAN_MONTHS_FR[h.startDate.month - 1].lowercase()
            val gMonthAr = HijriConverter.GREGORIAN_MONTHS_AR[h.startDate.month - 1].lowercase()
            h.nameFr.lowercase().contains(q) ||
                h.nameAr.lowercase().contains(q) ||
                h.descriptionFr.lowercase().contains(q) ||
                h.descriptionAr.lowercase().contains(q) ||
                h.startDate.formatIso().contains(q) ||
                h.startDate.formatCompact().contains(q) ||
                hijri.formatNumeric().contains(q) ||
                hMonthFr.contains(q) || hMonthAr.contains(q) ||
                gMonthFr.contains(q) || gMonthAr.contains(q)
        }
    }

    fun filterEventsForSearch(query: String, domain: EventDomain? = null, category: EventCategory? = null, remindersOnly: Boolean = false): List<CalendarEventEntity> {
        val state = uiState.value
        val q = query.trim().lowercase()
        return state.events.filter { e ->
            if (domain != null && e.domainEnum != domain) return@filter false
            if (category != null && e.categoryEnum != category) return@filter false
            if (remindersOnly && e.reminderEnum == ReminderType.NONE) return@filter false
            if (q.isEmpty()) return@filter true
            val d = e.date
            val hijri = d?.let { HijriConverter.gregorianToHijri(it, state.settings.hijriMethod, state.settings.hijriOffsetDays) }
            val hMonthFr = hijri?.let { HijriConverter.HIJRI_MONTHS_FR[it.month - 1].lowercase() }.orEmpty()
            val hMonthAr = hijri?.let { HijriConverter.HIJRI_MONTHS_AR[it.month - 1].lowercase() }.orEmpty()
            e.title.lowercase().contains(q) ||
                e.description.lowercase().contains(q) ||
                e.location.lowercase().contains(q) ||
                e.notes.lowercase().contains(q) ||
                e.dateIso.contains(q) ||
                (d?.formatCompact()?.contains(q) == true) ||
                (hijri?.formatNumeric()?.contains(q) == true) ||
                hMonthFr.contains(q) || hMonthAr.contains(q)
        }
    }
}

package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.date.GregorianDate
import com.example.core.holidays.ResolvedHoliday
import com.example.core.i18n.AppStrings
import com.example.data.local.AbsenceEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.EventDomain
import com.example.data.local.LeaveEntity
import com.example.data.local.ReminderType
import com.example.notifications.ReminderScheduler
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EventsScreen
import com.example.ui.screens.HrScreen
import com.example.ui.screens.LocalAdminScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.sheets.AbsenceEditorSheet
import com.example.ui.sheets.EventEditorSheet
import com.example.ui.sheets.HolidayOverrideSheet
import com.example.ui.sheets.LeaveEditorSheet
import com.example.ui.theme.CalendrierTunisieTheme

class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        handleIntentDeepLink(intent)
        setContent {
            TunisiaCalendarApp(viewModel = mainViewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentDeepLink(intent)
    }

    private fun handleIntentDeepLink(intent: Intent?) {
        if (intent == null) return
        val tab = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_TAB)
        val dateIso = intent.getStringExtra(ReminderScheduler.EXTRA_TARGET_DATE_ISO)
        if (!tab.isNullOrBlank() || !dateIso.isNullOrBlank()) {
            mainViewModel.handleNotificationIntent(tab, dateIso)
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelFr: String,
    val labelAr: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(AppTab.DASHBOARD, "Accueil", "الرئيسية", Icons.Outlined.Home, Icons.Filled.Home),
    NavDestination(AppTab.CALENDAR, "Calendrier", "التقويم", Icons.Outlined.CalendarMonth, Icons.Filled.CalendarMonth),
    NavDestination(AppTab.EVENTS, "Événements", "الأحداث", Icons.Outlined.EventNote, Icons.Filled.EventNote),
    NavDestination(AppTab.HR, "RH / Congés", "الإجازات", Icons.Outlined.BeachAccess, Icons.Filled.BeachAccess),
    NavDestination(AppTab.SEARCH, "Recherche", "بحث", Icons.Outlined.Search, Icons.Filled.Search)
)

@Composable
fun TunisiaCalendarApp(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isArabic = state.settings.isArabic
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Modal editors state
    var showEventSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<CalendarEventEntity?>(null) }
    var eventInitialDate by remember { mutableStateOf(state.selectedDate) }
    var eventInitialDomain by remember { mutableStateOf(EventDomain.PERSONAL) }

    var showLeaveSheet by remember { mutableStateOf(false) }
    var editingLeave by remember { mutableStateOf<LeaveEntity?>(null) }

    var showAbsenceSheet by remember { mutableStateOf(false) }
    var editingAbsence by remember { mutableStateOf<AbsenceEntity?>(null) }

    var showHolidaySheet by remember { mutableStateOf(false) }
    var editingHoliday by remember { mutableStateOf<ResolvedHoliday?>(null) }

    var showRegionPicker by remember { mutableStateOf(false) }

    var pendingEnablePrayerAlerts by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingEnablePrayerAlerts) {
            viewModel.setNotificationsEnabled(true)
            viewModel.setPrayerNotificationsEnabled(true)
        }
        pendingEnablePrayerAlerts = false
    }

    // Zero-permission SAF launchers for Backup / Export / Import
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportJsonToUri(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importJsonFromUri(uri) }

    val exportIcsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/calendar")
    ) { uri -> if (uri != null) viewModel.exportIcsToUri(uri) }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportMonthlyPdfToUri(uri, state.displayedYear, state.displayedMonth)
    }

    fun openNewEvent(date: GregorianDate = state.selectedDate, domain: EventDomain = EventDomain.PERSONAL) {
        editingEvent = null
        eventInitialDate = date
        eventInitialDomain = domain
        showEventSheet = true
    }

    fun openEditEvent(event: CalendarEventEntity) {
        editingEvent = event
        eventInitialDate = event.date ?: state.selectedDate
        eventInitialDomain = event.domainEnum
        showEventSheet = true
    }

    CalendrierTunisieTheme(
        darkTheme = state.settings.darkMode,
        isArabic = isArabic
    ) {
        if (state.showAdmin) {
            LocalAdminScreen(
                state = state,
                onBack = viewModel::closeAdmin,
                onUnlock = viewModel::unlockAdmin,
                onSetPin = viewModel::setAdminPin,
                onEditHoliday = { h ->
                    editingHoliday = h
                    showHolidaySheet = true
                },
                onAddCustomHoliday = {
                    editingHoliday = null
                    showHolidaySheet = true
                },
                onDeleteOverride = viewModel::deleteHolidayOverride
            )
        } else if (state.showSettings) {
            SettingsScreen(
                state = state,
                onBack = viewModel::closeSettings,
                onSetLanguage = viewModel::setLanguage,
                onSetDarkMode = viewModel::setDarkMode,
                onSetHijriMethod = viewModel::setHijriMethod,
                onSetHijriOffset = viewModel::setHijriOffset,
                onOpenRegionPicker = { showRegionPicker = true },
                onSetPrayerMethod = viewModel::setPrayerMethod,
                onSetNotificationsEnabled = viewModel::setNotificationsEnabled,
                onSetPrayerNotificationsEnabled = viewModel::setPrayerNotificationsEnabled,
                onTogglePrayerNotificationType = viewModel::togglePrayerNotificationType,
                onSetPrayerNotifyMinutesBefore = viewModel::setPrayerNotifyMinutesBefore,
                onSetHolidayNotificationsEnabled = viewModel::setHolidayNotificationsEnabled,
                onSetHolidayNotifyDays = viewModel::setHolidayNotifyDaysBefore,
                onSetLeaveNotificationsEnabled = viewModel::setLeaveNotificationsEnabled,
                onSendTestNotification = viewModel::sendTestNotification,
                onExportJson = {
                    exportJsonLauncher.launch("calendrier_tunisie_backup_${state.today.formatIso()}.json")
                },
                onImportJson = {
                    importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                onExportIcs = {
                    exportIcsLauncher.launch("calendrier_tunisie_${state.displayedYear}.ics")
                },
                onExportPdf = {
                    exportPdfLauncher.launch(
                        "calendrier_tunisie_${state.displayedYear}_${state.displayedMonth.toString().padStart(2, '0')}.pdf"
                    )
                },
                onPrintMonthly = {
                    viewModel.printCalendar(context, state.displayedYear, state.displayedMonth)
                },
                onPrintAnnual = {
                    viewModel.printCalendar(context, state.displayedYear, null)
                },
                onOpenAdmin = viewModel::openAdmin,
                onClearAllData = viewModel::clearAllLocalData
            )
        } else {
            // Return to Dashboard on system back when browsing secondary tabs
            if (state.currentTab != AppTab.DASHBOARD) {
                BackHandler { viewModel.selectTab(AppTab.DASHBOARD) }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        if (state.currentTab in setOf(AppTab.DASHBOARD, AppTab.CALENDAR, AppTab.EVENTS)) {
                            FloatingActionButton(
                                onClick = { openNewEvent() },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("main_fab_add_event")
                            ) {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = AppStrings.t(isArabic, "Ajouter un événement", "إضافة حدث")
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar {
                                NAV_DESTINATIONS.forEach { dest ->
                                    val selected = state.currentTab == dest.tab
                                    val label = AppStrings.t(isArabic, dest.labelFr, dest.labelAr)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.icon,
                                                contentDescription = label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail {
                                Spacer(Modifier.weight(0.2f))
                                NAV_DESTINATIONS.forEach { dest ->
                                    val selected = state.currentTab == dest.tab
                                    val label = AppStrings.t(isArabic, dest.labelFr, dest.labelAr)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.icon,
                                                contentDescription = label
                                            )
                                        },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}")
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            when (state.currentTab) {
                                AppTab.DASHBOARD -> DashboardScreen(
                                    state = state,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onToggleDarkMode = viewModel::toggleDarkMode,
                                    onOpenSettings = viewModel::openSettings,
                                    onSelectDate = viewModel::selectDate,
                                    onPrevMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onToday = viewModel::goToToday,
                                    onNavigateTab = viewModel::selectTab,
                                    onEditEvent = ::openEditEvent,
                                    onOpenRegionPicker = { showRegionPicker = true },
                                    onTogglePrayerNotifications = {
                                        val currentlyOn = state.settings.notificationsEnabled &&
                                            state.settings.prayerNotificationsEnabled
                                        if (!currentlyOn &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !ReminderScheduler.hasNotificationPermission(context)
                                        ) {
                                            pendingEnablePrayerAlerts = true
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else if (!currentlyOn) {
                                            viewModel.setNotificationsEnabled(true)
                                            viewModel.setPrayerNotificationsEnabled(true)
                                        } else {
                                            viewModel.setPrayerNotificationsEnabled(false)
                                        }
                                    }
                                )
                                AppTab.CALENDAR -> CalendarScreen(
                                    state = state,
                                    onSetViewMode = viewModel::setCalendarViewMode,
                                    onSelectDate = viewModel::selectDate,
                                    onPrevMonth = viewModel::previousMonth,
                                    onNextMonth = viewModel::nextMonth,
                                    onPrevWeek = viewModel::previousWeek,
                                    onNextWeek = viewModel::nextWeek,
                                    onPrevYear = viewModel::previousYear,
                                    onNextYear = viewModel::nextYear,
                                    onJumpToMonth = { m -> viewModel.jumpToMonth(state.displayedYear, m) },
                                    onToday = viewModel::goToToday,
                                    onAddEventOnDate = { d -> openNewEvent(date = d) },
                                    onEditEvent = ::openEditEvent,
                                    onDeleteEvent = viewModel::deleteEvent,
                                    onPrint = { y, m -> viewModel.printCalendar(context, y, m) },
                                    onOpenRegionPicker = { showRegionPicker = true }
                                )
                                AppTab.EVENTS -> EventsScreen(
                                    state = state,
                                    onAddEvent = { dom -> openNewEvent(domain = dom) },
                                    onEditEvent = ::openEditEvent,
                                    onDeleteEvent = viewModel::deleteEvent
                                )
                                AppTab.HR -> HrScreen(
                                    state = state,
                                    onAddLeave = {
                                        editingLeave = null
                                        showLeaveSheet = true
                                    },
                                    onEditLeave = { l ->
                                        editingLeave = l
                                        showLeaveSheet = true
                                    },
                                    onDeleteLeave = viewModel::deleteLeave,
                                    onAddAbsence = {
                                        editingAbsence = null
                                        showAbsenceSheet = true
                                    },
                                    onEditAbsence = { a ->
                                        editingAbsence = a
                                        showAbsenceSheet = true
                                    },
                                    onDeleteAbsence = viewModel::deleteAbsence,
                                    onToggleWorkingDay = viewModel::toggleWorkingDay
                                )
                                AppTab.SEARCH -> SearchScreen(
                                    state = state,
                                    onQueryChange = viewModel::updateSearchQuery,
                                    onFilterChange = viewModel::updateSearchFilter,
                                    onSelectDate = { d ->
                                        viewModel.selectDate(d)
                                        viewModel.selectTab(AppTab.CALENDAR)
                                    },
                                    onEditEvent = ::openEditEvent
                                )
                            }
                        }
                    }
                }
            }
        }

        // Modal Sheets
        if (showEventSheet) {
            EventEditorSheet(
                initialEvent = editingEvent,
                initialDate = eventInitialDate,
                initialDomain = eventInitialDomain,
                isArabic = isArabic,
                onDismiss = { showEventSheet = false },
                onSave = { ev ->
                    viewModel.saveEvent(ev)
                    if (ev.reminderEnum != ReminderType.NONE &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !ReminderScheduler.hasNotificationPermission(context)
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    showEventSheet = false
                }
            )
        }
        if (showLeaveSheet) {
            LeaveEditorSheet(
                initialLeave = editingLeave,
                initialDate = state.selectedDate,
                workingDays = state.settings.workingDays,
                isArabic = isArabic,
                onDismiss = { showLeaveSheet = false },
                onSave = { l ->
                    viewModel.saveLeave(l)
                    showLeaveSheet = false
                }
            )
        }
        if (showAbsenceSheet) {
            AbsenceEditorSheet(
                initialAbsence = editingAbsence,
                initialDate = state.selectedDate,
                isArabic = isArabic,
                onDismiss = { showAbsenceSheet = false },
                onSave = { a ->
                    viewModel.saveAbsence(a)
                    showAbsenceSheet = false
                }
            )
        }
        if (showHolidaySheet) {
            HolidayOverrideSheet(
                holiday = editingHoliday,
                targetYear = state.displayedYear,
                isArabic = isArabic,
                onDismiss = { showHolidaySheet = false },
                onSave = { ov ->
                    viewModel.saveHolidayOverride(ov)
                    showHolidaySheet = false
                }
            )
        }
        if (showRegionPicker) {
            com.example.ui.components.RegionPickerSheet(
                selectedRegionId = state.settings.prayerRegionId,
                isArabic = isArabic,
                onDismiss = { showRegionPicker = false },
                onSelectRegion = { region ->
                    viewModel.setPrayerRegion(region.id)
                    showRegionPicker = false
                }
            )
        }
    }
}

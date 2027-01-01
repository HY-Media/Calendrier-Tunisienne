import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Calendar as CalendarIcon,
  ClipboardList,
  Home,
  Languages,
  Moon,
  Search,
  Settings,
  Sun,
  Umbrella,
} from 'lucide-react';
import type {
  AbsenceEntry,
  AppSettings,
  AppTab,
  CalendarEvent,
  CalendarViewMode,
  EventDomain,
  GregorianDate,
  HolidayOverride,
  LeaveEntry,
  ObligatoryPrayerType,
  ResolvedHoliday,
} from './types';
import { DEFAULT_SETTINGS } from './types';
import { formatIso, plusDays, plusMonths, todayInTunis } from './core/date';
import { buildIcsExport, buildJsonBackup, parseJsonBackup, triggerFileDownload } from './core/export';
import { holidaysAround, holidaysForYear } from './core/holidays';
import { t } from './core/i18n';
import {
  checkDueNotifications,
  getNotificationPermission,
  requestNotificationPermission,
  sendTestNotification,
} from './core/notifications';
import { regionById } from './core/prayer';
import {
  clearPersistedState,
  hashPin,
  loadPersistedState,
  savePersistedState,
} from './core/storage';
import {
  AbsenceEditorModal,
  EventEditorModal,
  HolidayOverrideModal,
  LeaveEditorModal,
} from './components/Modals';
import { RegionPickerModal } from './components/PrayerTimesCard';
import { CalendarScreen } from './screens/CalendarScreen';
import { DashboardScreen } from './screens/DashboardScreen';
import { EventsScreen } from './screens/EventsScreen';
import { HrScreen } from './screens/HrScreen';
import { SearchScreen } from './screens/SearchScreen';
import { SettingsScreen } from './screens/SettingsScreen';

export function App() {
  const initial = useMemo(() => loadPersistedState(), []);
  const today = useMemo(() => todayInTunis(), []);

  const [settings, setSettings] = useState<AppSettings>(initial.settings);
  const [events, setEvents] = useState<CalendarEvent[]>(initial.events);
  const [leaves, setLeaves] = useState<LeaveEntry[]>(initial.leaves);
  const [absences, setAbsences] = useState<AbsenceEntry[]>(initial.absences);
  const [holidayOverrides, setHolidayOverrides] = useState<HolidayOverride[]>(initial.holidayOverrides);

  const [activeTab, setActiveTab] = useState<AppTab>('DASHBOARD');
  const [viewMode, setViewMode] = useState<CalendarViewMode>('MONTH');
  const [selectedDate, setSelectedDate] = useState<GregorianDate>(today);
  const [displayedYear, setDisplayedYear] = useState<number>(today.year);
  const [displayedMonth, setDisplayedMonth] = useState<number>(today.month);

  // Modals
  const [regionPickerOpen, setRegionPickerOpen] = useState(false);
  const [eventModal, setEventModal] = useState<{
    event: CalendarEvent | null;
    dateIso: string;
    domain: EventDomain;
  } | null>(null);
  const [leaveModal, setLeaveModal] = useState<{ leave: LeaveEntry | null } | null>(null);
  const [absenceModal, setAbsenceModal] = useState<{ absence: AbsenceEntry | null } | null>(null);
  const [holidayModal, setHolidayModal] = useState<{ holiday: ResolvedHoliday | null } | null>(null);

  const [toast, setToast] = useState<string | null>(null);
  const toastTimerRef = useRef<number | null>(null);
  const firedNotifKeysRef = useRef<Set<string>>(new Set());

  const isArabic = settings.language === 'AR';

  const showToast = (msg: string) => {
    setToast(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToast(null), 3600);
  };

  // Persist to localStorage
  useEffect(() => {
    savePersistedState({ settings, events, leaves, absences, holidayOverrides });
  }, [settings, events, leaves, absences, holidayOverrides]);

  // Apply RTL/LTR & Dark Mode to <html>
  useEffect(() => {
    document.documentElement.lang = isArabic ? 'ar' : 'fr';
    document.documentElement.dir = isArabic ? 'rtl' : 'ltr';
    document.documentElement.dataset.theme = settings.darkMode ? 'dark' : 'light';
  }, [isArabic, settings.darkMode]);

  const holidaysForDisplayedYear = useMemo(
    () =>
      holidaysForYear(
        displayedYear,
        settings.hijriMethod,
        settings.hijriOffsetDays,
        holidayOverrides,
      ),
    [displayedYear, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides],
  );

  const holidaysAroundToday = useMemo(
    () => holidaysAround(today, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides),
    [today, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides],
  );

  const holidaysAroundSelected = useMemo(
    () =>
      holidaysAround(
        selectedDate,
        settings.hijriMethod,
        settings.hijriOffsetDays,
        holidayOverrides,
      ),
    [selectedDate, settings.hijriMethod, settings.hijriOffsetDays, holidayOverrides],
  );

  // Local notification scheduler loop (runs every 30s while app is open)
  useEffect(() => {
    const tick = () => {
      checkDueNotifications(
        settings,
        events,
        holidaysAroundToday,
        leaves,
        firedNotifKeysRef.current,
        showToast,
      );
    };
    tick();
    const id = window.setInterval(tick, 30_000);
    return () => window.clearInterval(id);
  }, [settings, events, holidaysAroundToday, leaves]);

  const updateSettings = (patch: Partial<AppSettings>) => {
    setSettings((prev) => ({ ...prev, ...patch }));
  };

  const handleTogglePrayerNotifications = async () => {
    const currentlyOn = settings.notificationsEnabled && settings.prayerNotificationsEnabled;
    if (!currentlyOn) {
      if (getNotificationPermission() === 'default') {
        await requestNotificationPermission();
      }
      updateSettings({ notificationsEnabled: true, prayerNotificationsEnabled: true });
      showToast(t(isArabic, 'Alertes de prière activées.', 'تم تفعيل تنبيهات الصلاة.'));
    } else {
      updateSettings({ prayerNotificationsEnabled: false });
      showToast(t(isArabic, 'Alertes de prière désactivées.', 'تم إيقاف تنبيهات الصلاة.'));
    }
  };

  const handleTogglePrayerType = (pt: ObligatoryPrayerType) => {
    setSettings((prev) => {
      const exists = prev.enabledPrayerTypes.includes(pt);
      const next = exists
        ? prev.enabledPrayerTypes.filter((x) => x !== pt)
        : [...prev.enabledPrayerTypes, pt];
      return { ...prev, enabledPrayerTypes: next };
    });
  };

  const handleSaveEvent = (ev: CalendarEvent) => {
    setEvents((prev) => {
      const idx = prev.findIndex((x) => x.id === ev.id);
      if (idx >= 0) {
        const copy = [...prev];
        copy[idx] = ev;
        return copy;
      }
      return [...prev, ev];
    });
    setEventModal(null);
    showToast(t(isArabic, 'Événement enregistré.', 'تم حفظ الحدث.'));
  };

  const handleDeleteEvent = (id: string) => {
    setEvents((prev) => prev.filter((x) => x.id !== id));
    showToast(t(isArabic, 'Événement supprimé.', 'تم حذف الحدث.'));
  };

  const handleSaveLeave = (leave: LeaveEntry) => {
    setLeaves((prev) => {
      const idx = prev.findIndex((x) => x.id === leave.id);
      if (idx >= 0) {
        const copy = [...prev];
        copy[idx] = leave;
        return copy;
      }
      return [leave, ...prev];
    });
    setLeaveModal(null);
    showToast(t(isArabic, 'Congé enregistré.', 'تم حفظ العطلة.'));
  };

  const handleDeleteLeave = (id: string) => {
    setLeaves((prev) => prev.filter((x) => x.id !== id));
    showToast(t(isArabic, 'Congé supprimé.', 'تم حذف العطلة.'));
  };

  const handleSaveAbsence = (absence: AbsenceEntry) => {
    setAbsences((prev) => {
      const idx = prev.findIndex((x) => x.id === absence.id);
      if (idx >= 0) {
        const copy = [...prev];
        copy[idx] = absence;
        return copy;
      }
      return [absence, ...prev];
    });
    setAbsenceModal(null);
    showToast(t(isArabic, 'Absence enregistrée.', 'تم تسجيل الغياب.'));
  };

  const handleDeleteAbsence = (id: string) => {
    setAbsences((prev) => prev.filter((x) => x.id !== id));
    showToast(t(isArabic, 'Absence supprimée.', 'تم حذف الغياب.'));
  };

  const handleToggleWorkingDay = (isoDay: number) => {
    setSettings((prev) => {
      const exists = prev.workingDays.includes(isoDay);
      if (exists && prev.workingDays.length <= 1) return prev;
      const next = exists
        ? prev.workingDays.filter((d) => d !== isoDay)
        : [...prev.workingDays, isoDay].sort((a, b) => a - b);
      return { ...prev, workingDays: next };
    });
  };

  const handleSaveHolidayOverride = (ov: HolidayOverride) => {
    setHolidayOverrides((prev) => {
      const idx = prev.findIndex((x) => x.id === ov.id);
      if (idx >= 0) {
        const copy = [...prev];
        copy[idx] = ov;
        return copy;
      }
      return [...prev, ov];
    });
    setHolidayModal(null);
    showToast(t(isArabic, 'Jour férié mis à jour.', 'تم تحديث العطلة الرسمية.'));
  };

  const handleDeleteHolidayOverride = (id: string) => {
    setHolidayOverrides((prev) => prev.filter((x) => x.id !== id));
    showToast(t(isArabic, 'Modification supprimée.', 'تم حذف التعديل.'));
  };

  const handleSetAdminPin = async (pin: string) => {
    const hash = await hashPin(pin);
    updateSettings({ pinHash: hash });
    showToast(
      pin
        ? t(isArabic, 'Code PIN local enregistré.', 'تم حفظ رمز PIN المحلي.')
        : t(isArabic, 'Code PIN supprimé.', 'تم حذف رمز PIN.'),
    );
  };

  const handleExportJson = () => {
    const json = buildJsonBackup(settings, events, leaves, absences, holidayOverrides);
    triggerFileDownload(
      json,
      `calendrier_tunisie_backup_${formatIso(today)}.json`,
      'application/json',
    );
    showToast(t(isArabic, 'Sauvegarde JSON exportée.', 'تم تصدير نسخة JSON بنجاح.'));
  };

  const handleImportJson = (text: string) => {
    try {
      const bundle = parseJsonBackup(text);
      if (bundle.settings) setSettings(bundle.settings);
      setEvents(bundle.events);
      setLeaves(bundle.leaves);
      setAbsences(bundle.absences);
      setHolidayOverrides(bundle.holidayOverrides);
      showToast(
        t(
          isArabic,
          `Restauré : ${bundle.events.length} événements, ${bundle.leaves.length} congés.`,
          `تمت الاستعادة: ${bundle.events.length} حدث، ${bundle.leaves.length} عطلة.`,
        ),
      );
    } catch {
      showToast(t(isArabic, 'Fichier JSON invalide.', 'ملف JSON غير صالح.'));
    }
  };

  const handleExportIcs = () => {
    const ics = buildIcsExport(events, holidaysForDisplayedYear, leaves, isArabic);
    triggerFileDownload(ics, `calendrier_tunisie_${displayedYear}.ics`, 'text/calendar');
    showToast(t(isArabic, 'Calendrier ICS exporté.', 'تم تصدير ملف ICS بنجاح.'));
  };

  const handleClearAll = () => {
    clearPersistedState();
    setSettings(DEFAULT_SETTINGS);
    setEvents([]);
    setLeaves([]);
    setAbsences([]);
    setHolidayOverrides([]);
    setSelectedDate(today);
    setDisplayedYear(today.year);
    setDisplayedMonth(today.month);
    showToast(t(isArabic, 'Toutes les données locales ont été supprimées.', 'تم مسح جميع البيانات المحلية.'));
  };

  const navItems: { tab: AppTab; label: string; icon: React.ReactNode }[] = [
    { tab: 'DASHBOARD', label: t(isArabic, 'Accueil', 'الرئيسية'), icon: <Home size={19} /> },
    { tab: 'CALENDAR', label: t(isArabic, 'Calendrier', 'التقويم'), icon: <CalendarIcon size={19} /> },
    { tab: 'EVENTS', label: t(isArabic, 'Événements', 'الأحداث'), icon: <ClipboardList size={19} /> },
    { tab: 'HR', label: t(isArabic, 'RH / Congés', 'الإجازات'), icon: <Umbrella size={19} /> },
    { tab: 'SEARCH', label: t(isArabic, 'Recherche', 'بحث'), icon: <Search size={19} /> },
    { tab: 'SETTINGS', label: t(isArabic, 'Paramètres', 'الإعدادات'), icon: <Settings size={19} /> },
  ];

  const selectDate = (d: GregorianDate) => {
    setSelectedDate(d);
    setDisplayedYear(d.year);
    setDisplayedMonth(d.month);
  };

  return (
    <div className="app-shell">
      {/* Desktop Sidebar */}
      <aside className="sidebar">
        <div className="brand">
          <img src="/images/app-icon.jpg" alt="Calendrier Tunisie" className="brand-logo" />
          <div>
            <div className="brand-title">{t(isArabic, 'Calendrier Tunisie', 'تقويم تونس')}</div>
            <div className="brand-sub">Africa/Tunis • {t(isArabic, 'Hors ligne', 'دون إنترنت')}</div>
          </div>
        </div>

        <nav className="nav-list" aria-label="Navigation principale">
          {navItems.map((item) => (
            <button
              key={item.tab}
              type="button"
              id={`nav-${item.tab.toLowerCase()}`}
              className={`nav-item ${activeTab === item.tab ? 'active' : ''}`}
              onClick={() => setActiveTab(item.tab)}
            >
              {item.icon}
              <span>{item.label}</span>
            </button>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="quick-actions">
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => updateSettings({ language: isArabic ? 'FR' : 'AR' })}
            >
              <Languages size={14} />
              <span>{isArabic ? 'FR' : 'عربي'}</span>
            </button>
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => updateSettings({ darkMode: !settings.darkMode })}
            >
              {settings.darkMode ? <Sun size={14} /> : <Moon size={14} />}
              <span>{settings.darkMode ? t(isArabic, 'Clair', 'فاتح') : t(isArabic, 'Sombre', 'داكن')}</span>
            </button>
          </div>
        </div>
      </aside>

      {/* Main Content */}
      <main className="main-content">
        {activeTab === 'DASHBOARD' && (
          <DashboardScreen
            settings={settings}
            today={today}
            selectedDate={selectedDate}
            displayedYear={displayedYear}
            displayedMonth={displayedMonth}
            holidaysAroundToday={holidaysAroundToday}
            holidaysForDisplayedYear={holidaysForDisplayedYear}
            events={events}
            leaves={leaves}
            absences={absences}
            onToggleLanguage={() => updateSettings({ language: isArabic ? 'FR' : 'AR' })}
            onToggleDarkMode={() => updateSettings({ darkMode: !settings.darkMode })}
            onOpenSettings={() => setActiveTab('SETTINGS')}
            onNavigateTab={setActiveTab}
            onSelectDate={selectDate}
            onPrevMonth={() => {
              const p = plusMonths({ year: displayedYear, month: displayedMonth, day: 1 }, -1);
              setDisplayedYear(p.year);
              setDisplayedMonth(p.month);
            }}
            onNextMonth={() => {
              const n = plusMonths({ year: displayedYear, month: displayedMonth, day: 1 }, 1);
              setDisplayedYear(n.year);
              setDisplayedMonth(n.month);
            }}
            onToday={() => selectDate(today)}
            onAddEvent={() =>
              setEventModal({ event: null, dateIso: formatIso(selectedDate), domain: 'PERSONAL' })
            }
            onEditEvent={(ev) =>
              setEventModal({ event: ev, dateIso: ev.dateIso, domain: ev.domain })
            }
            onOpenRegionPicker={() => setRegionPickerOpen(true)}
            onTogglePrayerNotifications={handleTogglePrayerNotifications}
          />
        )}

        {activeTab === 'CALENDAR' && (
          <CalendarScreen
            settings={settings}
            today={today}
            selectedDate={selectedDate}
            displayedYear={displayedYear}
            displayedMonth={displayedMonth}
            viewMode={viewMode}
            holidaysForDisplayedYear={holidaysForDisplayedYear}
            holidaysAroundSelected={holidaysAroundSelected}
            events={events}
            leaves={leaves}
            absences={absences}
            onSetViewMode={setViewMode}
            onSelectDate={selectDate}
            onPrevMonth={() => {
              const p = plusMonths({ year: displayedYear, month: displayedMonth, day: 1 }, -1);
              setDisplayedYear(p.year);
              setDisplayedMonth(p.month);
            }}
            onNextMonth={() => {
              const n = plusMonths({ year: displayedYear, month: displayedMonth, day: 1 }, 1);
              setDisplayedYear(n.year);
              setDisplayedMonth(n.month);
            }}
            onPrevWeek={() => selectDate(plusDays(selectedDate, -7))}
            onNextWeek={() => selectDate(plusDays(selectedDate, 7))}
            onPrevYear={() => setDisplayedYear((y) => Math.max(1950, y - 1))}
            onNextYear={() => setDisplayedYear((y) => Math.min(2100, y + 1))}
            onJumpToMonth={(m) => {
              setDisplayedMonth(m);
              setSelectedDate({ year: displayedYear, month: m, day: 1 });
              setViewMode('MONTH');
            }}
            onToday={() => selectDate(today)}
            onAddEventOnDate={(d) =>
              setEventModal({ event: null, dateIso: formatIso(d), domain: 'PERSONAL' })
            }
            onEditEvent={(ev) =>
              setEventModal({ event: ev, dateIso: ev.dateIso, domain: ev.domain })
            }
            onDeleteEvent={handleDeleteEvent}
            onOpenRegionPicker={() => setRegionPickerOpen(true)}
          />
        )}

        {activeTab === 'EVENTS' && (
          <EventsScreen
            events={events}
            isArabic={isArabic}
            onAddEvent={(domain) =>
              setEventModal({ event: null, dateIso: formatIso(selectedDate), domain })
            }
            onEditEvent={(ev) =>
              setEventModal({ event: ev, dateIso: ev.dateIso, domain: ev.domain })
            }
            onDeleteEvent={handleDeleteEvent}
          />
        )}

        {activeTab === 'HR' && (
          <HrScreen
            leaves={leaves}
            absences={absences}
            workingDays={settings.workingDays}
            isArabic={isArabic}
            onAddLeave={() => setLeaveModal({ leave: null })}
            onEditLeave={(l) => setLeaveModal({ leave: l })}
            onDeleteLeave={handleDeleteLeave}
            onAddAbsence={() => setAbsenceModal({ absence: null })}
            onEditAbsence={(a) => setAbsenceModal({ absence: a })}
            onDeleteAbsence={handleDeleteAbsence}
            onToggleWorkingDay={handleToggleWorkingDay}
          />
        )}

        {activeTab === 'SEARCH' && (
          <SearchScreen
            settings={settings}
            holidaysForDisplayedYear={holidaysForDisplayedYear}
            holidaysAroundToday={holidaysAroundToday}
            events={events}
            leaves={leaves}
            absences={absences}
            onSelectDate={(d) => {
              selectDate(d);
              setActiveTab('CALENDAR');
            }}
            onEditEvent={(ev) =>
              setEventModal({ event: ev, dateIso: ev.dateIso, domain: ev.domain })
            }
          />
        )}

        {activeTab === 'SETTINGS' && (
          <SettingsScreen
            settings={settings}
            displayedYear={displayedYear}
            holidaysForDisplayedYear={holidaysForDisplayedYear}
            onUpdateSettings={updateSettings}
            onOpenRegionPicker={() => setRegionPickerOpen(true)}
            onTogglePrayerType={handleTogglePrayerType}
            onSendTestNotification={(isPrayer) => sendTestNotification(settings, isPrayer, showToast)}
            onExportJson={handleExportJson}
            onImportJson={handleImportJson}
            onExportIcs={handleExportIcs}
            onClearAllData={handleClearAll}
            onEditHoliday={(h) => setHolidayModal({ holiday: h })}
            onAddCustomHoliday={() => setHolidayModal({ holiday: null })}
            onDeleteOverride={handleDeleteHolidayOverride}
            onSetAdminPin={handleSetAdminPin}
            onToast={showToast}
          />
        )}
      </main>

      {/* Mobile Bottom Navigation */}
      <nav className="bottom-nav" aria-label="Navigation mobile">
        {navItems.map((item) => (
          <button
            key={item.tab}
            type="button"
            className={`bottom-nav-btn ${activeTab === item.tab ? 'active' : ''}`}
            onClick={() => setActiveTab(item.tab)}
          >
            {item.icon}
            <span>{item.label}</span>
          </button>
        ))}
      </nav>

      {/* Modals */}
      {regionPickerOpen && (
        <RegionPickerModal
          selectedRegionId={settings.prayerRegionId}
          isArabic={isArabic}
          onSelect={(region) => {
            updateSettings({ prayerRegionId: region.id });
            setRegionPickerOpen(false);
            showToast(
              t(
                isArabic,
                `Région de prière : ${region.nameFr}`,
                `الولاية المختارة: ${regionById(region.id).nameAr}`,
              ),
            );
          }}
          onClose={() => setRegionPickerOpen(false)}
        />
      )}

      {eventModal && (
        <EventEditorModal
          initialEvent={eventModal.event}
          initialDateIso={eventModal.dateIso}
          initialDomain={eventModal.domain}
          isArabic={isArabic}
          onSave={handleSaveEvent}
          onClose={() => setEventModal(null)}
        />
      )}

      {leaveModal && (
        <LeaveEditorModal
          initialLeave={leaveModal.leave}
          initialDateIso={formatIso(selectedDate)}
          workingDays={settings.workingDays}
          isArabic={isArabic}
          onSave={handleSaveLeave}
          onClose={() => setLeaveModal(null)}
        />
      )}

      {absenceModal && (
        <AbsenceEditorModal
          initialAbsence={absenceModal.absence}
          initialDateIso={formatIso(selectedDate)}
          isArabic={isArabic}
          onSave={handleSaveAbsence}
          onClose={() => setAbsenceModal(null)}
        />
      )}

      {holidayModal && (
        <HolidayOverrideModal
          holiday={holidayModal.holiday}
          targetYear={displayedYear}
          isArabic={isArabic}
          onSave={handleSaveHolidayOverride}
          onClose={() => setHolidayModal(null)}
        />
      )}

      {toast && (
        <div className="toast" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </div>
  );
}

export default App;

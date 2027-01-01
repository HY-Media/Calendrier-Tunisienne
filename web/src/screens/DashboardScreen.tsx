import {
  Bell,
  Calendar as CalendarIcon,
  Clock,
  Flag,
  Languages,
  Moon,
  Plus,
  Settings,
  Sun,
} from 'lucide-react';
import type {
  AbsenceEntry,
  AppSettings,
  AppTab,
  CalendarEvent,
  GregorianDate,
  LeaveEntry,
  ResolvedHoliday,
} from '../types';
import { compareDates, dayOfWeekIso, daysUntil, nextOccurrenceFrom } from '../core/date';
import { gregorianToHijri } from '../core/hijri';
import { holidayCovers } from '../core/holidays';
import {
  categoryColor,
  categoryLabel,
  countdownText,
  formatGregorianFull,
  formatGregorianMedium,
  hijriMonthName,
  monthName,
  reminderLabel,
  t,
  weekdayFull,
} from '../core/i18n';
import { calculatePrayerTimes, regionById } from '../core/prayer';
import { MonthCalendarCard } from '../components/CalendarGrid';
import { PrayerTimesCard } from '../components/PrayerTimesCard';

interface DashboardProps {
  settings: AppSettings;
  today: GregorianDate;
  selectedDate: GregorianDate;
  displayedYear: number;
  displayedMonth: number;
  holidaysAroundToday: ResolvedHoliday[];
  holidaysForDisplayedYear: ResolvedHoliday[];
  events: CalendarEvent[];
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  onToggleLanguage: () => void;
  onToggleDarkMode: () => void;
  onOpenSettings: () => void;
  onNavigateTab: (tab: AppTab) => void;
  onSelectDate: (d: GregorianDate) => void;
  onPrevMonth: () => void;
  onNextMonth: () => void;
  onToday: () => void;
  onAddEvent: () => void;
  onEditEvent: (ev: CalendarEvent) => void;
  onOpenRegionPicker: () => void;
  onTogglePrayerNotifications: () => void;
}

export function DashboardScreen({
  settings,
  today,
  selectedDate,
  displayedYear,
  displayedMonth,
  holidaysAroundToday,
  holidaysForDisplayedYear,
  events,
  leaves,
  absences,
  onToggleLanguage,
  onToggleDarkMode,
  onOpenSettings,
  onNavigateTab,
  onSelectDate,
  onPrevMonth,
  onNextMonth,
  onToday,
  onAddEvent,
  onEditEvent,
  onOpenRegionPicker,
  onTogglePrayerNotifications,
}: DashboardProps) {
  const isArabic = settings.language === 'AR';
  const todayHijri = gregorianToHijri(today, settings.hijriMethod, settings.hijriOffsetDays);
  const region = regionById(settings.prayerRegionId);
  const todayPrayers = calculatePrayerTimes(today, region, settings.prayerMethod);

  const upcomingHolidays = holidaysAroundToday.filter((h) => compareDates(h.endDate, today) >= 0);
  const nextHoliday = upcomingHolidays[0] ?? null;
  const daysToNext = nextHoliday
    ? holidayCovers(nextHoliday, today)
      ? 0
      : daysUntil(today, nextHoliday.startDate)
    : null;

  const upcomingEvents = [...events]
    .filter((e) => {
      const d = e.dateIso;
      if (!d) return false;
      const nextOcc = nextOccurrenceFrom(e, today);
      return compareDates(nextOcc, today) >= 0 || e.recurrence !== 'NONE';
    })
    .sort((a, b) => compareDates(nextOccurrenceFrom(a, today), nextOccurrenceFrom(b, today)))
    .slice(0, 4);

  const activeReminders = upcomingEvents.filter((e) => e.reminderType !== 'NONE');

  return (
    <div className="page-container">
      {/* Hero Banner */}
      <header className="hero-card">
        <img src="/images/hero.jpg" alt="" className="hero-bg-img" aria-hidden="true" />
        <div className="hero-overlay" />
        <div className="hero-inner">
          <div>
            <h1 className="hero-title">
              {t(isArabic, 'Calendrier Tunisie', 'تقويم تونس')}
            </h1>
            <p className="hero-subtitle">{formatGregorianFull(today, isArabic)}</p>
            <div className="hero-meta">
              <Moon size={14} />
              <span>
                {todayHijri.day} {hijriMonthName(todayHijri.month, isArabic)} {todayHijri.year}{' '}
                {isArabic ? 'هـ' : 'H'} • {isArabic ? region.nameAr : region.nameFr} (Africa/Tunis)
              </span>
            </div>
          </div>

          <div className="hero-actions no-print">
            <button type="button" className="btn btn-hero btn-sm" onClick={onToggleLanguage}>
              <Languages size={15} />
              <span>{isArabic ? 'FR' : 'عربي'}</span>
            </button>
            <button
              type="button"
              className="btn btn-hero btn-sm"
              onClick={onToggleDarkMode}
              aria-label={t(isArabic, 'Changer le thème', 'تبديل المظهر')}
            >
              {settings.darkMode ? <Sun size={15} /> : <Moon size={15} />}
            </button>
            <button
              type="button"
              className="btn btn-hero btn-sm"
              onClick={onOpenSettings}
              aria-label={t(isArabic, 'Paramètres', 'الإعدادات')}
            >
              <Settings size={15} />
            </button>
          </div>
        </div>
      </header>

      {/* 4 KPI Cards */}
      <section className="kpi-grid">
        <div className="kpi-card kpi-primary">
          <div className="kpi-top">
            <span className="kpi-label">{t(isArabic, 'Date grégorienne', 'التاريخ الميلادي')}</span>
            <CalendarIcon size={16} style={{ color: 'var(--primary)' }} />
          </div>
          <div className="kpi-value">
            {today.day} {monthName(today.month, isArabic)}
          </div>
          <div className="kpi-sub">
            {weekdayFull(dayOfWeekIso(today), isArabic)} {today.year}
          </div>
        </div>

        <div className="kpi-card kpi-gold">
          <div className="kpi-top">
            <span className="kpi-label">{t(isArabic, 'Date hégirienne', 'التاريخ الهجري')}</span>
            <Moon size={16} style={{ color: 'var(--gold)' }} />
          </div>
          <div className="kpi-value">
            {todayHijri.day} {hijriMonthName(todayHijri.month, isArabic)}
          </div>
          <div className="kpi-sub">
            {todayHijri.year} {isArabic ? 'هـ' : 'H'} • Africa/Tunis
          </div>
        </div>

        <div className="kpi-card kpi-red">
          <div className="kpi-top">
            <span className="kpi-label">{t(isArabic, 'Prochain jour férié', 'العطلة القادمة')}</span>
            <Flag size={16} style={{ color: 'var(--red)' }} />
          </div>
          <div className="kpi-value">
            {nextHoliday ? (isArabic ? nextHoliday.nameAr : nextHoliday.nameFr) : '—'}
          </div>
          <div className="kpi-sub" style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
            {nextHoliday && (
              <>
                <span>{formatGregorianMedium(nextHoliday.startDate, isArabic)}</span>
                <span className={`pill ${nextHoliday.isConfirmed ? 'pill-confirmed' : 'pill-provisional'}`}>
                  {nextHoliday.isConfirmed
                    ? t(isArabic, 'Officiel', 'رسمي')
                    : t(isArabic, 'Prévisionnel', 'تقديري')}
                </span>
              </>
            )}
          </div>
        </div>

        <div className="kpi-card kpi-neutral">
          <div className="kpi-top">
            <span className="kpi-label">{t(isArabic, 'Compte à rebours', 'العد التنازلي')}</span>
            <Clock size={16} style={{ color: 'var(--royal)' }} />
          </div>
          <div className="kpi-value">
            {daysToNext !== null
              ? daysToNext === 0
                ? t(isArabic, "Auj.", 'اليوم')
                : t(isArabic, `${daysToNext} jours`, `${daysToNext} يوم`)
              : '—'}
          </div>
          <div className="kpi-sub">
            {daysToNext !== null ? countdownText(daysToNext, isArabic) : ''}
          </div>
        </div>
      </section>

      {/* Tunisian Daily Prayer Times Card */}
      <PrayerTimesCard
        prayerTimes={todayPrayers}
        isToday
        isArabic={isArabic}
        notificationsEnabled={settings.notificationsEnabled && settings.prayerNotificationsEnabled}
        onToggleNotifications={onTogglePrayerNotifications}
        onOpenRegionPicker={onOpenRegionPicker}
      />

      {/* Split Layout: Mini Calendar + Upcoming Lists */}
      <div className="dashboard-split">
        <MonthCalendarCard
          year={displayedYear}
          month={displayedMonth}
          today={today}
          selectedDate={selectedDate}
          isArabic={isArabic}
          compact
          hijriMethod={settings.hijriMethod}
          hijriOffsetDays={settings.hijriOffsetDays}
          workingDays={settings.workingDays}
          holidays={holidaysForDisplayedYear}
          events={events}
          leaves={leaves}
          absences={absences}
          onSelectDate={(d) => {
            onSelectDate(d);
            onNavigateTab('CALENDAR');
          }}
          onPrevMonth={onPrevMonth}
          onNextMonth={onNextMonth}
          onToday={onToday}
        />

        <div className="stack" style={{ gap: 16 }}>
          {/* Upcoming Holidays */}
          <section className="card">
            <div className="card-header">
              <h2 className="card-title">{t(isArabic, 'Prochains jours fériés', 'الأعياد والعطل القادمة')}</h2>
              <button type="button" className="btn btn-ghost btn-sm" onClick={() => onNavigateTab('SEARCH')}>
                {t(isArabic, 'Tout voir', 'عرض الكل')}
              </button>
            </div>
            <div className="stack">
              {upcomingHolidays.slice(0, 4).map((h) => (
                <div key={h.id} className="list-item">
                  <div className="list-item-main">
                    <div
                      className="item-icon-badge"
                      style={{
                        background: h.type === 'NATIONAL' ? 'var(--red-bg)' : 'var(--gold-bg)',
                        color: h.type === 'NATIONAL' ? 'var(--red)' : 'var(--gold)',
                      }}
                    >
                      <Flag size={16} />
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <div className="item-title">{isArabic ? h.nameAr : h.nameFr}</div>
                      <div className="item-meta">
                        {formatGregorianMedium(h.startDate, isArabic)} • {h.durationDays}{' '}
                        {t(isArabic, 'j', 'يوم')}
                      </div>
                    </div>
                  </div>
                  <span className={`pill ${h.isConfirmed ? 'pill-confirmed' : 'pill-provisional'}`}>
                    {h.isConfirmed ? t(isArabic, 'Officiel', 'رسمي') : t(isArabic, 'Prév.', 'تقديري')}
                  </span>
                </div>
              ))}
            </div>
          </section>

          {/* Upcoming Events */}
          <section className="card">
            <div className="card-header">
              <h2 className="card-title">{t(isArabic, 'Événements à venir', 'الأحداث القادمة')}</h2>
              <button type="button" className="btn btn-primary btn-sm no-print" onClick={onAddEvent}>
                <Plus size={14} />
                <span>{t(isArabic, 'Ajouter', 'إضافة')}</span>
              </button>
            </div>
            {upcomingEvents.length === 0 ? (
              <div className="empty-state">
                <CalendarIcon size={24} />
                <div className="empty-state-title">
                  {t(isArabic, 'Aucun événement planifié', 'لا توجد أحداث مجدولة')}
                </div>
                <div className="empty-state-desc">
                  {t(isArabic, 'Ajoutez vos rendez-vous personnels ou professionnels.', 'أضف مواعيدك الشخصية أو المهنية.')}
                </div>
              </div>
            ) : (
              <div className="stack">
                {upcomingEvents.map((ev) => (
                  <button
                    key={ev.id}
                    type="button"
                    className="list-item"
                    style={{ width: '100%', textAlign: 'start' }}
                    onClick={() => onEditEvent(ev)}
                  >
                    <div className="list-item-main">
                      <span
                        className="item-icon-badge"
                        style={{
                          background: `${categoryColor(ev.category)}1f`,
                          color: categoryColor(ev.category),
                        }}
                      >
                        <CalendarIcon size={16} />
                      </span>
                      <div style={{ minWidth: 0 }}>
                        <div className="item-title">{ev.title}</div>
                        <div className="item-meta">
                          {ev.dateIso}
                          {!ev.isAllDay && ev.startTime ? ` • ${ev.startTime}` : ''} •{' '}
                          {categoryLabel(ev.category, isArabic)}
                        </div>
                      </div>
                    </div>
                    {ev.reminderType !== 'NONE' && (
                      <Bell size={15} style={{ color: 'var(--gold)', flexShrink: 0 }} />
                    )}
                  </button>
                ))}
              </div>
            )}
          </section>

          {activeReminders.length > 0 && (
            <section className="card">
              <div className="card-header">
                <h2 className="card-title">{t(isArabic, 'Rappels actifs', 'التذكيرات النشطة')}</h2>
              </div>
              <div className="stack">
                {activeReminders.slice(0, 3).map((ev) => (
                  <div key={ev.id} className="list-item">
                    <div>
                      <div className="item-title">{ev.title}</div>
                      <div className="item-meta">
                        {ev.dateIso} • {reminderLabel(ev.reminderType, isArabic)}
                      </div>
                    </div>
                    <Bell size={16} style={{ color: 'var(--gold)' }} />
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>
      </div>
    </div>
  );
}

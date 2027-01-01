import {
  ChevronLeft,
  ChevronRight,
  Edit3,
  Flag,
  Plus,
  Printer,
  Trash2,
} from 'lucide-react';
import type {
  AbsenceEntry,
  AppSettings,
  CalendarEvent,
  CalendarViewMode,
  GregorianDate,
  LeaveEntry,
  ResolvedHoliday,
} from '../types';
import {
  absenceCovers,
  buildMonthGrid,
  datesEqual,
  dayOfWeekIso,
  eventOccursOn,
  formatIso,
  getWeekDates,
  leaveCovers,
} from '../core/date';
import { gregorianToHijri } from '../core/hijri';
import { holidayCovers } from '../core/holidays';
import {
  categoryColor,
  categoryLabel,
  formatGregorianFull,
  formatHijriFull,
  leaveTypeLabel,
  monthName,
  t,
  weekdayShort,
} from '../core/i18n';
import { calculatePrayerTimes, regionById } from '../core/prayer';
import { MonthCalendarCard } from '../components/CalendarGrid';
import { CompactPrayerStrip } from '../components/PrayerTimesCard';

interface CalendarScreenProps {
  settings: AppSettings;
  today: GregorianDate;
  selectedDate: GregorianDate;
  displayedYear: number;
  displayedMonth: number;
  viewMode: CalendarViewMode;
  holidaysForDisplayedYear: ResolvedHoliday[];
  holidaysAroundSelected: ResolvedHoliday[];
  events: CalendarEvent[];
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  onSetViewMode: (mode: CalendarViewMode) => void;
  onSelectDate: (d: GregorianDate) => void;
  onPrevMonth: () => void;
  onNextMonth: () => void;
  onPrevWeek: () => void;
  onNextWeek: () => void;
  onPrevYear: () => void;
  onNextYear: () => void;
  onJumpToMonth: (month: number) => void;
  onToday: () => void;
  onAddEventOnDate: (d: GregorianDate) => void;
  onEditEvent: (ev: CalendarEvent) => void;
  onDeleteEvent: (id: string) => void;
  onOpenRegionPicker: () => void;
}

export function CalendarScreen({
  settings,
  today,
  selectedDate,
  displayedYear,
  displayedMonth,
  viewMode,
  holidaysForDisplayedYear,
  holidaysAroundSelected,
  events,
  leaves,
  absences,
  onSetViewMode,
  onSelectDate,
  onPrevMonth,
  onNextMonth,
  onPrevWeek,
  onNextWeek,
  onPrevYear,
  onNextYear,
  onJumpToMonth,
  onToday,
  onAddEventOnDate,
  onEditEvent,
  onDeleteEvent,
  onOpenRegionPicker,
}: CalendarScreenProps) {
  const isArabic = settings.language === 'AR';
  const selectedHijri = gregorianToHijri(selectedDate, settings.hijriMethod, settings.hijriOffsetDays);
  const selectedPrayers = calculatePrayerTimes(
    selectedDate,
    regionById(settings.prayerRegionId),
    settings.prayerMethod,
  );

  const dayHolidays = holidaysAroundSelected.filter((h) => holidayCovers(h, selectedDate));
  const dayEvents = events.filter((e) => eventOccursOn(e, selectedDate));
  const dayLeaves = leaves.filter((l) => leaveCovers(l, selectedDate));
  const dayAbsences = absences.filter((a) => absenceCovers(a, selectedDate));
  const weekDates = getWeekDates(selectedDate);

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">{t(isArabic, 'Calendrier', 'التقويم')}</h1>
          <p className="page-desc">
            {t(
              isArabic,
              'Double calendrier grégorien & hégirien • Africa/Tunis',
              'تقويم مزدوج ميلادي وهجري • بتوقيت تونس',
            )}
          </p>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }} className="no-print">
          <div className="segmented">
            {(
              [
                ['MONTH', t(isArabic, 'Mois', 'شهر')],
                ['WEEK', t(isArabic, 'Semaine', 'أسبوع')],
                ['YEAR', t(isArabic, 'Année', 'سنة')],
              ] as [CalendarViewMode, string][]
            ).map(([mode, label]) => (
              <button
                key={mode}
                type="button"
                className={`segmented-btn ${viewMode === mode ? 'active' : ''}`}
                onClick={() => onSetViewMode(mode)}
              >
                {label}
              </button>
            ))}
          </div>

          <button type="button" className="btn btn-outline btn-sm" onClick={() => window.print()}>
            <Printer size={15} />
            <span>{t(isArabic, 'Imprimer', 'طباعة')}</span>
          </button>
        </div>
      </div>

      {viewMode === 'MONTH' && (
        <MonthCalendarCard
          year={displayedYear}
          month={displayedMonth}
          today={today}
          selectedDate={selectedDate}
          isArabic={isArabic}
          hijriMethod={settings.hijriMethod}
          hijriOffsetDays={settings.hijriOffsetDays}
          workingDays={settings.workingDays}
          holidays={holidaysForDisplayedYear}
          events={events}
          leaves={leaves}
          absences={absences}
          onSelectDate={onSelectDate}
          onPrevMonth={onPrevMonth}
          onNextMonth={onNextMonth}
          onToday={onToday}
        />
      )}

      {viewMode === 'WEEK' && (
        <section className="card">
          <div className="cal-toolbar">
            <h2 className="card-title">
              {formatIso(weekDates[0])} → {formatIso(weekDates[6])}
            </h2>
            <div className="cal-nav-group no-print">
              <button type="button" className="btn btn-outline btn-sm" onClick={onToday}>
                {t(isArabic, "Aujourd'hui", 'اليوم')}
              </button>
              <button type="button" className="icon-btn" onClick={onPrevWeek}>
                <ChevronLeft size={17} />
              </button>
              <button type="button" className="icon-btn" onClick={onNextWeek}>
                <ChevronRight size={17} />
              </button>
            </div>
          </div>
          <div className="stack">
            {weekDates.map((d) => {
              const h = gregorianToHijri(d, settings.hijriMethod, settings.hijriOffsetDays);
              const hols = holidaysAroundSelected.filter((x) => holidayCovers(x, d));
              const evs = events.filter((x) => eventOccursOn(x, d));
              const isSelected = datesEqual(d, selectedDate);
              return (
                <button
                  key={formatIso(d)}
                  type="button"
                  className="list-item"
                  onClick={() => onSelectDate(d)}
                  style={{
                    width: '100%',
                    textAlign: 'start',
                    borderColor: isSelected ? 'var(--primary)' : undefined,
                    background: isSelected ? 'var(--primary-bg)' : undefined,
                  }}
                >
                  <div>
                    <div className="item-title">
                      {weekdayShort(dayOfWeekIso(d), isArabic)} {d.day} {monthName(d.month, isArabic)}
                    </div>
                    <div className="item-meta">{formatHijriFull(h, isArabic)}</div>
                  </div>
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    {hols.map((x) => (
                      <span
                        key={x.id}
                        className={`pill ${x.type === 'NATIONAL' ? 'pill-national' : 'pill-provisional'}`}
                      >
                        {isArabic ? x.nameAr : x.nameFr}
                      </span>
                    ))}
                    {evs.length > 0 && (
                      <span className="pill pill-primary">
                        {evs.length} {t(isArabic, 'év.', 'حدث')}
                      </span>
                    )}
                  </div>
                </button>
              );
            })}
          </div>
        </section>
      )}

      {viewMode === 'YEAR' && (
        <section className="card">
          <div className="cal-toolbar">
            <h2 className="card-title">{t(isArabic, `Année ${displayedYear}`, `سنة ${displayedYear}`)}</h2>
            <div className="cal-nav-group no-print">
              <button type="button" className="icon-btn" onClick={onPrevYear}>
                <ChevronLeft size={17} />
              </button>
              <button type="button" className="icon-btn" onClick={onNextYear}>
                <ChevronRight size={17} />
              </button>
            </div>
          </div>
          <div className="year-grid">
            {Array.from({ length: 12 }, (_, idx) => idx + 1).map((m) => {
              const cells = buildMonthGrid(displayedYear, m);
              return (
                <div
                  key={m}
                  className="mini-year-card"
                  onClick={() => onJumpToMonth(m)}
                  role="button"
                  tabIndex={0}
                  onKeyDown={(e) => e.key === 'Enter' && onJumpToMonth(m)}
                >
                  <div className="mini-year-title">{monthName(m, isArabic)}</div>
                  <div className="mini-year-grid">
                    {cells.map((c, ci) => {
                      if (!c) return <span key={ci} />;
                      const isToday = datesEqual(c, today);
                      const isNat = holidaysForDisplayedYear.some(
                        (h) => h.type === 'NATIONAL' && holidayCovers(h, c),
                      );
                      const isRel = holidaysForDisplayedYear.some(
                        (h) => h.type !== 'NATIONAL' && holidayCovers(h, c),
                      );
                      return (
                        <span
                          key={ci}
                          className={`mini-year-day ${
                            isToday ? 'today' : isNat ? 'national' : isRel ? 'religious' : ''
                          }`}
                        >
                          {c.day}
                        </span>
                      );
                    })}
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      )}

      {/* Selected Day Detail Card */}
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">{formatGregorianFull(selectedDate, isArabic)}</h2>
            <p className="card-subtitle" style={{ color: 'var(--gold)', fontWeight: 600 }}>
              {formatHijriFull(selectedHijri, isArabic)}
            </p>
          </div>
          <button
            type="button"
            className="btn btn-primary btn-sm no-print"
            onClick={() => onAddEventOnDate(selectedDate)}
          >
            <Plus size={15} />
            <span>{t(isArabic, 'Ajouter un événement', 'إضافة حدث')}</span>
          </button>
        </div>

        <CompactPrayerStrip
          prayerTimes={selectedPrayers}
          isArabic={isArabic}
          onOpenRegionPicker={onOpenRegionPicker}
        />

        <hr className="divider" />

        <div className="stack">
          {dayHolidays.map((h) => (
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
                <div>
                  <div className="item-title">{isArabic ? h.nameAr : h.nameFr}</div>
                  <div className="item-meta">{isArabic ? h.descriptionAr : h.descriptionFr}</div>
                </div>
              </div>
              <span className={`pill ${h.isConfirmed ? 'pill-confirmed' : 'pill-provisional'}`}>
                {h.isConfirmed ? t(isArabic, 'Officiel', 'رسمي') : t(isArabic, 'Prévisionnel', 'تقديري')}
              </span>
            </div>
          ))}

          {dayLeaves.map((l) => (
            <div key={l.id} className="list-item">
              <div>
                <div className="item-title">{l.title || leaveTypeLabel(l.type, isArabic)}</div>
                <div className="item-meta">
                  {l.startDateIso} → {l.endDateIso} ({l.dayCount} {t(isArabic, 'j', 'يوم')})
                </div>
              </div>
              <span className="pill pill-leave">{t(isArabic, 'Congé', 'إجازة')}</span>
            </div>
          ))}

          {dayAbsences.map((a) => (
            <div key={a.id} className="list-item">
              <div>
                <div className="item-title">{a.reason}</div>
                <div className="item-meta">
                  {a.startDateIso} → {a.endDateIso}
                </div>
              </div>
              <span className="pill pill-absence">{t(isArabic, 'Absence', 'غياب')}</span>
            </div>
          ))}

          {dayEvents.map((ev) => (
            <div key={ev.id} className="list-item">
              <div className="list-item-main">
                <span
                  className="cal-dot"
                  style={{ width: 10, height: 10, marginTop: 6, background: categoryColor(ev.category) }}
                />
                <div>
                  <div className="item-title">{ev.title}</div>
                  <div className="item-meta">
                    {categoryLabel(ev.category, isArabic)}
                    {!ev.isAllDay && ev.startTime ? ` • ${ev.startTime}` : ''}
                    {ev.location ? ` • ${ev.location}` : ''}
                  </div>
                </div>
              </div>
              <div className="item-actions no-print">
                <button type="button" className="icon-btn" onClick={() => onEditEvent(ev)} aria-label="Modifier">
                  <Edit3 size={15} />
                </button>
                <button
                  type="button"
                  className="icon-btn"
                  onClick={() => onDeleteEvent(ev.id)}
                  style={{ color: 'var(--red)' }}
                  aria-label="Supprimer"
                >
                  <Trash2 size={15} />
                </button>
              </div>
            </div>
          ))}

          {dayHolidays.length === 0 &&
            dayEvents.length === 0 &&
            dayLeaves.length === 0 &&
            dayAbsences.length === 0 && (
              <div className="empty-state">
                <div className="empty-state-title">
                  {t(isArabic, 'Rien de prévu ce jour', 'لا توجد أحداث في هذا اليوم')}
                </div>
              </div>
            )}
        </div>
      </section>
    </div>
  );
}

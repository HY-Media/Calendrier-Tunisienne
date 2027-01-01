import { ChevronLeft, ChevronRight } from 'lucide-react';
import type {
  AbsenceEntry,
  CalendarEvent,
  GregorianDate,
  HijriCalculationMethod,
  LeaveEntry,
  ResolvedHoliday,
} from '../types';
import {
  absenceCovers,
  buildMonthGrid,
  datesEqual,
  dayOfWeekIso,
  daysInMonth,
  eventOccursOn,
  leaveCovers,
} from '../core/date';
import { gregorianToHijri } from '../core/hijri';
import { holidayCovers } from '../core/holidays';
import { categoryColor, hijriMonthName, monthName, t, weekdayShort } from '../core/i18n';

interface CalendarGridProps {
  year: number;
  month: number;
  today: GregorianDate;
  selectedDate: GregorianDate;
  isArabic: boolean;
  compact?: boolean;
  hijriMethod: HijriCalculationMethod;
  hijriOffsetDays: number;
  workingDays: number[];
  holidays: ResolvedHoliday[];
  events: CalendarEvent[];
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  onSelectDate: (date: GregorianDate) => void;
  onPrevMonth: () => void;
  onNextMonth: () => void;
  onToday: () => void;
}

export function MonthCalendarCard({
  year,
  month,
  today,
  selectedDate,
  isArabic,
  compact = false,
  hijriMethod,
  hijriOffsetDays,
  workingDays,
  holidays,
  events,
  leaves,
  absences,
  onSelectDate,
  onPrevMonth,
  onNextMonth,
  onToday,
}: CalendarGridProps) {
  const cells = buildMonthGrid(year, month);
  const workingSet = new Set(workingDays);
  const startHijri = gregorianToHijri({ year, month, day: 1 }, hijriMethod, hijriOffsetDays);
  const endHijri = gregorianToHijri(
    { year, month, day: daysInMonth(year, month) },
    hijriMethod,
    hijriOffsetDays,
  );
  const hijriSpanLabel =
    startHijri.month === endHijri.month
      ? `${hijriMonthName(startHijri.month, isArabic)} ${startHijri.year} ${isArabic ? 'هـ' : 'H'}`
      : startHijri.year === endHijri.year
        ? `${hijriMonthName(startHijri.month, isArabic)} / ${hijriMonthName(endHijri.month, isArabic)} ${endHijri.year} ${isArabic ? 'هـ' : 'H'}`
        : `${hijriMonthName(startHijri.month, isArabic)} ${startHijri.year} / ${hijriMonthName(endHijri.month, isArabic)} ${endHijri.year} ${isArabic ? 'هـ' : 'H'}`;

  return (
    <div className="card">
      <div className="cal-toolbar">
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
            <h2 className="card-title" style={{ fontSize: '1.08rem' }}>
              {monthName(month, isArabic)} {year}
            </h2>
            <span className="pill pill-provisional">{hijriSpanLabel}</span>
          </div>
        </div>

        <div className="cal-nav-group no-print">
          <button type="button" className="btn btn-outline btn-sm" onClick={onToday}>
            {t(isArabic, "Aujourd'hui", 'اليوم')}
          </button>
          <button
            type="button"
            className="icon-btn"
            onClick={isArabic ? onNextMonth : onPrevMonth}
            aria-label={t(isArabic, 'Mois précédent', 'الشهر السابق')}
          >
            {isArabic ? <ChevronRight size={17} /> : <ChevronLeft size={17} />}
          </button>
          <button
            type="button"
            className="icon-btn"
            onClick={isArabic ? onPrevMonth : onNextMonth}
            aria-label={t(isArabic, 'Mois suivant', 'الشهر القادم')}
          >
            {isArabic ? <ChevronLeft size={17} /> : <ChevronRight size={17} />}
          </button>
        </div>
      </div>

      <div className="cal-weekdays">
        {[1, 2, 3, 4, 5, 6, 7].map((isoDay) => (
          <div
            key={isoDay}
            className={`cal-weekday ${!workingSet.has(isoDay) ? 'non-working' : ''}`}
          >
            {weekdayShort(isoDay, isArabic)}
          </div>
        ))}
      </div>

      <div className="cal-grid">
        {cells.map((cell, idx) => {
          if (!cell) {
            return <div key={`empty_${idx}`} className={`cal-cell empty ${compact ? 'compact' : ''}`} />;
          }
          const isToday = datesEqual(cell, today);
          const isSelected = datesEqual(cell, selectedDate);
          const isWeekend = !workingSet.has(dayOfWeekIso(cell));
          const hijri = gregorianToHijri(cell, hijriMethod, hijriOffsetDays);
          const dayHolidays = holidays.filter((h) => holidayCovers(h, cell));
          const dayEvents = events.filter((e) => eventOccursOn(e, cell));
          const hasLeave = leaves.some((l) => leaveCovers(l, cell));
          const hasAbsence = absences.some((a) => absenceCovers(a, cell));
          const hasNational = dayHolidays.some((h) => h.type === 'NATIONAL');
          const hasReligious = dayHolidays.some((h) => h.type === 'RELIGIOUS' || h.type === 'EXCEPTIONAL');

          const cls = [
            'cal-cell',
            compact ? 'compact' : '',
            hasNational ? 'national' : hasReligious ? 'religious' : isWeekend ? 'weekend' : '',
            isToday ? 'today' : '',
            isSelected ? 'selected' : '',
          ]
            .filter(Boolean)
            .join(' ');

          return (
            <button
              key={`${cell.year}-${cell.month}-${cell.day}`}
              type="button"
              className={cls}
              onClick={() => onSelectDate(cell)}
            >
              <div className="cal-cell-top">
                <span className="cal-greg">{cell.day}</span>
                <span className="cal-hijri">
                  {hijri.day === 1 ? `${hijri.day}/${hijri.month}` : hijri.day}
                </span>
              </div>

              {!compact && dayHolidays.length > 0 && (
                <div
                  className="cal-cell-label"
                  style={{
                    color: isSelected
                      ? '#f5df96'
                      : hasNational
                        ? 'var(--red-ink)'
                        : 'var(--gold-ink)',
                  }}
                >
                  {isArabic ? dayHolidays[0].nameAr : dayHolidays[0].nameFr}
                </div>
              )}

              <div className="cal-dots">
                {dayHolidays.slice(0, 1).map((h) => (
                  <span
                    key={h.id}
                    className="cal-dot"
                    style={{
                      background: isSelected
                        ? '#f5df96'
                        : h.type === 'NATIONAL'
                          ? 'var(--red)'
                          : 'var(--gold)',
                    }}
                  />
                ))}
                {dayEvents.slice(0, 3).map((ev) => (
                  <span
                    key={ev.id}
                    className="cal-dot"
                    style={{ background: isSelected ? '#ffffff' : categoryColor(ev.category) }}
                  />
                ))}
                {hasLeave && (
                  <span
                    className="cal-dot"
                    style={{ background: isSelected ? '#86efac' : 'var(--leave)' }}
                  />
                )}
                {hasAbsence && (
                  <span
                    className="cal-dot"
                    style={{ background: isSelected ? '#fdba74' : 'var(--absence)' }}
                  />
                )}
              </div>
            </button>
          );
        })}
      </div>

      <div className="legend">
        <span className="legend-item">
          <span className="cal-dot" style={{ background: 'var(--red)' }} />
          {t(isArabic, 'Fête nationale', 'عيد وطني')}
        </span>
        <span className="legend-item">
          <span className="cal-dot" style={{ background: 'var(--gold)' }} />
          {t(isArabic, 'Fête religieuse (prév.)', 'عيد ديني (تقديري)')}
        </span>
        <span className="legend-item">
          <span className="cal-dot" style={{ background: '#2563EB' }} />
          {t(isArabic, 'Événement', 'حدث')}
        </span>
        <span className="legend-item">
          <span className="cal-dot" style={{ background: 'var(--leave)' }} />
          {t(isArabic, 'Congé', 'إجازة')}
        </span>
        <span className="legend-item">
          <span className="cal-dot" style={{ background: 'var(--absence)' }} />
          {t(isArabic, 'Absence', 'غياب')}
        </span>
      </div>
    </div>
  );
}

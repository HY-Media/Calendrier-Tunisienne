import { useMemo, useState } from 'react';
import { Calendar as CalendarIcon, Flag, Search, Umbrella, X } from 'lucide-react';
import type {
  AbsenceEntry,
  AppSettings,
  CalendarEvent,
  GregorianDate,
  LeaveEntry,
  ResolvedHoliday,
  SearchFilter,
} from '../types';
import { formatCompact, formatIso, parseIso } from '../core/date';
import {
  formatHijriNumeric,
  GREGORIAN_MONTHS_AR,
  GREGORIAN_MONTHS_FR,
  gregorianToHijri,
  HIJRI_MONTHS_AR,
  HIJRI_MONTHS_FR,
} from '../core/hijri';
import { categoryColor, categoryLabel, formatGregorianMedium, leaveTypeLabel, t } from '../core/i18n';

export function SearchScreen({
  settings,
  holidaysForDisplayedYear,
  holidaysAroundToday,
  events,
  leaves,
  absences,
  onSelectDate,
  onEditEvent,
}: {
  settings: AppSettings;
  holidaysForDisplayedYear: ResolvedHoliday[];
  holidaysAroundToday: ResolvedHoliday[];
  events: CalendarEvent[];
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  onSelectDate: (d: GregorianDate) => void;
  onEditEvent: (ev: CalendarEvent) => void;
}) {
  const isArabic = settings.language === 'AR';
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState<SearchFilter>('ALL');

  const q = query.trim().toLowerCase();

  const matchingHolidays = useMemo(() => {
    if (filter !== 'ALL' && filter !== 'HOLIDAYS') return [];
    const pool = q ? holidaysAroundToday : holidaysForDisplayedYear;
    return pool.filter((h) => {
      if (!q) return true;
      const hijri = gregorianToHijri(h.startDate, settings.hijriMethod, settings.hijriOffsetDays);
      return (
        h.nameFr.toLowerCase().includes(q) ||
        h.nameAr.toLowerCase().includes(q) ||
        h.descriptionFr.toLowerCase().includes(q) ||
        h.descriptionAr.toLowerCase().includes(q) ||
        formatIso(h.startDate).includes(q) ||
        formatCompact(h.startDate).includes(q) ||
        formatHijriNumeric(hijri).includes(q) ||
        HIJRI_MONTHS_FR[hijri.month - 1].toLowerCase().includes(q) ||
        HIJRI_MONTHS_AR[hijri.month - 1].toLowerCase().includes(q) ||
        GREGORIAN_MONTHS_FR[h.startDate.month - 1].toLowerCase().includes(q) ||
        GREGORIAN_MONTHS_AR[h.startDate.month - 1].toLowerCase().includes(q)
      );
    });
  }, [q, filter, holidaysAroundToday, holidaysForDisplayedYear, settings.hijriMethod, settings.hijriOffsetDays]);

  const matchingEvents = useMemo(() => {
    return events.filter((e) => {
      const ok =
        filter === 'ALL' ||
        (filter === 'PERSONAL' && e.domain === 'PERSONAL') ||
        (filter === 'PROFESSIONAL' && e.domain === 'PROFESSIONAL') ||
        (filter === 'BIRTHDAYS' && e.category === 'BIRTHDAY') ||
        (filter === 'REMINDERS' && e.reminderType !== 'NONE');
      if (!ok) return false;
      if (!q) return true;
      const d = parseIso(e.dateIso);
      const hijri = d ? gregorianToHijri(d, settings.hijriMethod, settings.hijriOffsetDays) : null;
      return (
        e.title.toLowerCase().includes(q) ||
        e.description.toLowerCase().includes(q) ||
        e.location.toLowerCase().includes(q) ||
        e.notes.toLowerCase().includes(q) ||
        e.dateIso.includes(q) ||
        (d ? formatCompact(d).includes(q) : false) ||
        (hijri ? formatHijriNumeric(hijri).includes(q) : false) ||
        (hijri ? HIJRI_MONTHS_FR[hijri.month - 1].toLowerCase().includes(q) : false) ||
        (hijri ? HIJRI_MONTHS_AR[hijri.month - 1].toLowerCase().includes(q) : false)
      );
    });
  }, [q, filter, events, settings.hijriMethod, settings.hijriOffsetDays]);

  const matchingLeaves = useMemo(() => {
    if (filter !== 'ALL' && filter !== 'LEAVES') return [];
    return leaves.filter((l) => {
      if (!q) return true;
      return (
        l.title.toLowerCase().includes(q) ||
        l.comments.toLowerCase().includes(q) ||
        leaveTypeLabel(l.type, false).toLowerCase().includes(q) ||
        leaveTypeLabel(l.type, true).toLowerCase().includes(q) ||
        l.startDateIso.includes(q)
      );
    });
  }, [q, filter, leaves]);

  const matchingAbsences = useMemo(() => {
    if (filter !== 'ALL' && filter !== 'ABSENCES') return [];
    return absences.filter((a) => {
      if (!q) return true;
      return (
        a.reason.toLowerCase().includes(q) ||
        a.notes.toLowerCase().includes(q) ||
        a.startDateIso.includes(q)
      );
    });
  }, [q, filter, absences]);

  const filterLabels: [SearchFilter, string][] = [
    ['ALL', t(isArabic, 'Tout', 'الكل')],
    ['HOLIDAYS', t(isArabic, 'Jours fériés', 'الأعياد')],
    ['PERSONAL', t(isArabic, 'Personnel', 'شخصي')],
    ['PROFESSIONAL', t(isArabic, 'Professionnel', 'مهني')],
    ['REMINDERS', t(isArabic, 'Rappels', 'تذكيرات')],
    ['BIRTHDAYS', t(isArabic, 'Anniversaires', 'أعياد ميلاد')],
    ['LEAVES', t(isArabic, 'Congés', 'إجازات')],
    ['ABSENCES', t(isArabic, 'Absences', 'غيابات')],
  ];

  const totalResults =
    matchingHolidays.length + matchingEvents.length + matchingLeaves.length + matchingAbsences.length;

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">{t(isArabic, 'Recherche', 'بحث')}</h1>
          <p className="page-desc">
            {t(
              isArabic,
              'Recherchez par nom, date grégorienne, date hégirienne ou mois (FR / AR).',
              'ابحث بالاسم أو التاريخ الميلادي أو الهجري أو الشهر (عربي / فرنسي).',
            )}
          </p>
        </div>
      </div>

      <div style={{ position: 'relative' }}>
        <Search
          size={18}
          style={{
            position: 'absolute',
            top: '50%',
            transform: 'translateY(-50%)',
            insetInlineStart: 14,
            color: 'var(--ink-subtle)',
          }}
        />
        <input
          id="global-search-input"
          className="input"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder={t(isArabic, 'Ramadan, 20/03/2027, Réunion...', 'رمضان، 20/03/2027، اجتماع...')}
          style={{ paddingInlineStart: 42, paddingInlineEnd: 42, fontSize: '0.96rem', paddingBlock: 13 }}
        />
        {query && (
          <button
            type="button"
            className="icon-btn"
            onClick={() => setQuery('')}
            style={{
              position: 'absolute',
              top: '50%',
              transform: 'translateY(-50%)',
              insetInlineEnd: 8,
              border: 0,
              background: 'transparent',
            }}
            aria-label="Effacer"
          >
            <X size={16} />
          </button>
        )}
      </div>

      <div className="chips-row">
        {filterLabels.map(([f, label]) => (
          <button
            key={f}
            type="button"
            className={`chip ${filter === f ? 'active' : ''}`}
            onClick={() => setFilter(f)}
          >
            {label}
          </button>
        ))}
      </div>

      <section className="card">
        <div className="card-header">
          <h2 className="card-title">
            {totalResults} {t(isArabic, 'résultat(s)', 'نتيجة')}
          </h2>
        </div>

        {totalResults === 0 ? (
          <div className="empty-state">
            <Search size={26} />
            <div className="empty-state-title">{t(isArabic, 'Aucun résultat trouvé', 'لا توجد نتائج')}</div>
          </div>
        ) : (
          <div className="stack">
            {matchingHolidays.map((h) => (
              <button
                key={h.id}
                type="button"
                className="list-item"
                style={{ width: '100%', textAlign: 'start' }}
                onClick={() => onSelectDate(h.startDate)}
              >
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
                    <div className="item-meta">{formatGregorianMedium(h.startDate, isArabic)}</div>
                  </div>
                </div>
                <span className={`pill ${h.isConfirmed ? 'pill-confirmed' : 'pill-provisional'}`}>
                  {h.isConfirmed ? t(isArabic, 'Officiel', 'رسمي') : t(isArabic, 'Prév.', 'تقديري')}
                </span>
              </button>
            ))}

            {matchingEvents.map((ev) => (
              <button
                key={ev.id}
                type="button"
                className="list-item"
                style={{ width: '100%', textAlign: 'start' }}
                onClick={() => onEditEvent(ev)}
              >
                <div className="list-item-main">
                  <div
                    className="item-icon-badge"
                    style={{
                      background: `${categoryColor(ev.category)}1f`,
                      color: categoryColor(ev.category),
                    }}
                  >
                    <CalendarIcon size={16} />
                  </div>
                  <div>
                    <div className="item-title">{ev.title}</div>
                    <div className="item-meta">
                      {ev.dateIso} • {categoryLabel(ev.category, isArabic)}
                    </div>
                  </div>
                </div>
              </button>
            ))}

            {matchingLeaves.map((l) => (
              <div key={l.id} className="list-item">
                <div className="list-item-main">
                  <div className="item-icon-badge" style={{ background: 'var(--leave-bg)', color: 'var(--leave)' }}>
                    <Umbrella size={16} />
                  </div>
                  <div>
                    <div className="item-title">{l.title || leaveTypeLabel(l.type, isArabic)}</div>
                    <div className="item-meta">
                      {l.startDateIso} → {l.endDateIso} ({l.dayCount} {t(isArabic, 'j', 'يوم')})
                    </div>
                  </div>
                </div>
                <span className="pill pill-leave">{t(isArabic, 'Congé', 'إجازة')}</span>
              </div>
            ))}

            {matchingAbsences.map((a) => (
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
          </div>
        )}
      </section>
    </div>
  );
}

import { useState } from 'react';
import { Bell, Calendar as CalendarIcon, Edit3, Plus, Repeat, Trash2 } from 'lucide-react';
import type { CalendarEvent, EventDomain } from '../types';
import { categoryColor, categoryLabel, domainLabel, recurrenceLabel, reminderLabel, t } from '../core/i18n';

export function EventsScreen({
  events,
  isArabic,
  onAddEvent,
  onEditEvent,
  onDeleteEvent,
}: {
  events: CalendarEvent[];
  isArabic: boolean;
  onAddEvent: (domain: EventDomain) => void;
  onEditEvent: (ev: CalendarEvent) => void;
  onDeleteEvent: (id: string) => void;
}) {
  const [filter, setFilter] = useState<'ALL' | EventDomain>('ALL');

  const list = [...events]
    .filter((e) => filter === 'ALL' || e.domain === filter)
    .sort((a, b) => a.dateIso.localeCompare(b.dateIso));

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">{t(isArabic, 'Événements', 'الأحداث')}</h1>
          <p className="page-desc">
            {t(
              isArabic,
              'Gérez vos événements personnels, professionnels et récurrents.',
              'نظّم أحداثك الشخصية والمهنية والمتكررة.',
            )}
          </p>
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button type="button" className="btn btn-primary" onClick={() => onAddEvent(filter === 'PROFESSIONAL' ? 'PROFESSIONAL' : 'PERSONAL')}>
            <Plus size={16} />
            <span>{t(isArabic, 'Nouvel événement', 'حدث جديد')}</span>
          </button>
        </div>
      </div>

      <div className="segmented">
        {(
          [
            ['ALL', t(isArabic, 'Tous', 'الكل')],
            ['PERSONAL', domainLabel('PERSONAL', isArabic)],
            ['PROFESSIONAL', domainLabel('PROFESSIONAL', isArabic)],
          ] as ['ALL' | EventDomain, string][]
        ).map(([val, label]) => (
          <button
            key={val}
            type="button"
            className={`segmented-btn ${filter === val ? 'active' : ''}`}
            onClick={() => setFilter(val)}
          >
            {label}
          </button>
        ))}
      </div>

      <section className="card">
        {list.length === 0 ? (
          <div className="empty-state">
            <CalendarIcon size={28} />
            <div className="empty-state-title">{t(isArabic, 'Aucun événement', 'لا توجد أحداث')}</div>
            <div className="empty-state-desc">
              {t(isArabic, 'Cliquez sur « Nouvel événement » pour commencer.', 'انقر على « حدث جديد » للبدء.')}
            </div>
          </div>
        ) : (
          <div className="stack">
            {list.map((ev) => (
              <div key={ev.id} className="list-item">
                <div className="list-item-main">
                  <div
                    className="item-icon-badge"
                    style={{
                      background: `${categoryColor(ev.category)}1f`,
                      color: categoryColor(ev.category),
                    }}
                  >
                    <CalendarIcon size={17} />
                  </div>
                  <div style={{ minWidth: 0 }}>
                    <div className="item-title">{ev.title}</div>
                    <div className="item-meta">
                      {ev.dateIso}
                      {!ev.isAllDay && ev.startTime ? ` • ${ev.startTime}${ev.endTime ? `–${ev.endTime}` : ''}` : ''}
                      {ev.location ? ` • ${ev.location}` : ''}
                    </div>
                    <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 6 }}>
                      <span className="pill pill-primary">{categoryLabel(ev.category, isArabic)}</span>
                      {ev.recurrence !== 'NONE' && (
                        <span className="pill pill-confirmed">
                          <Repeat size={11} /> {recurrenceLabel(ev.recurrence, isArabic)}
                        </span>
                      )}
                      {ev.reminderType !== 'NONE' && (
                        <span className="pill pill-provisional">
                          <Bell size={11} /> {reminderLabel(ev.reminderType, isArabic)}
                        </span>
                      )}
                    </div>
                  </div>
                </div>
                <div className="item-actions">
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
          </div>
        )}
      </section>
    </div>
  );
}

import { useState } from 'react';
import { Briefcase, Edit3, Plus, Trash2, Umbrella } from 'lucide-react';
import type { AbsenceEntry, LeaveEntry } from '../types';
import { leaveTypeLabel, t, weekdayFull } from '../core/i18n';

export function HrScreen({
  leaves,
  absences,
  workingDays,
  isArabic,
  onAddLeave,
  onEditLeave,
  onDeleteLeave,
  onAddAbsence,
  onEditAbsence,
  onDeleteAbsence,
  onToggleWorkingDay,
}: {
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  workingDays: number[];
  isArabic: boolean;
  onAddLeave: () => void;
  onEditLeave: (l: LeaveEntry) => void;
  onDeleteLeave: (id: string) => void;
  onAddAbsence: () => void;
  onEditAbsence: (a: AbsenceEntry) => void;
  onDeleteAbsence: (id: string) => void;
  onToggleWorkingDay: (isoDay: number) => void;
}) {
  const [subTab, setSubTab] = useState<'LEAVES' | 'ABSENCES' | 'DAYS'>('LEAVES');
  const totalLeaveDays = leaves.reduce((sum, l) => sum + l.dayCount, 0);
  const workingSet = new Set(workingDays);

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">{t(isArabic, 'Espace Pro & RH', 'الفضاء المهني والموارد البشرية')}</h1>
          <p className="page-desc">
            {t(isArabic, 'Congés, absences et jours de travail • Stockage local', 'الإجازات، الغيابات وأيام العمل • تخزين محلي')}
          </p>
        </div>

        <div style={{ display: 'flex', gap: 8 }}>
          {subTab === 'LEAVES' && (
            <button type="button" className="btn btn-primary" onClick={onAddLeave}>
              <Plus size={16} />
              <span>{t(isArabic, 'Ajouter un congé', 'إضافة إجازة')}</span>
            </button>
          )}
          {subTab === 'ABSENCES' && (
            <button type="button" className="btn btn-primary" onClick={onAddAbsence}>
              <Plus size={16} />
              <span>{t(isArabic, 'Déclarer une absence', 'تسجيل غياب')}</span>
            </button>
          )}
        </div>
      </div>

      <section className="kpi-grid-3">
        <div className="kpi-card kpi-green">
          <span className="kpi-label">{t(isArabic, 'Jours de congé', 'أيام العطل')}</span>
          <div className="kpi-value">{totalLeaveDays}</div>
          <div className="kpi-sub">{leaves.length} {t(isArabic, 'demande(s)', 'طلب')}</div>
        </div>
        <div className="kpi-card kpi-neutral" style={{ background: 'var(--absence-bg)' }}>
          <span className="kpi-label">{t(isArabic, 'Absences', 'الغيابات')}</span>
          <div className="kpi-value">{absences.length}</div>
          <div className="kpi-sub">{t(isArabic, 'enregistrée(s)', 'مسجل')}</div>
        </div>
        <div className="kpi-card kpi-primary">
          <span className="kpi-label">{t(isArabic, 'Jours travaillés / sem.', 'أيام العمل / أسبوع')}</span>
          <div className="kpi-value">{workingDays.length}</div>
          <div className="kpi-sub">{7 - workingDays.length} {t(isArabic, 'jour(s) de repos', 'يوم راحة')}</div>
        </div>
      </section>

      <div className="segmented">
        <button
          type="button"
          className={`segmented-btn ${subTab === 'LEAVES' ? 'active' : ''}`}
          onClick={() => setSubTab('LEAVES')}
        >
          {t(isArabic, 'Congés', 'الإجازات')}
        </button>
        <button
          type="button"
          className={`segmented-btn ${subTab === 'ABSENCES' ? 'active' : ''}`}
          onClick={() => setSubTab('ABSENCES')}
        >
          {t(isArabic, 'Absences', 'الغيابات')}
        </button>
        <button
          type="button"
          className={`segmented-btn ${subTab === 'DAYS' ? 'active' : ''}`}
          onClick={() => setSubTab('DAYS')}
        >
          {t(isArabic, 'Semaine de travail', 'أيام العمل')}
        </button>
      </div>

      <section className="card">
        {subTab === 'LEAVES' && (
          leaves.length === 0 ? (
            <div className="empty-state">
              <Umbrella size={28} />
              <div className="empty-state-title">{t(isArabic, 'Aucun congé enregistré', 'لا توجد إجازات مسجلة')}</div>
            </div>
          ) : (
            <div className="stack">
              {leaves.map((l) => (
                <div key={l.id} className="list-item">
                  <div className="list-item-main">
                    <div className="item-icon-badge" style={{ background: 'var(--leave-bg)', color: 'var(--leave)' }}>
                      <Umbrella size={17} />
                    </div>
                    <div>
                      <div className="item-title">{l.title || leaveTypeLabel(l.type, isArabic)}</div>
                      <div className="item-meta">
                        {l.startDateIso} → {l.endDateIso} • {l.dayCount} {t(isArabic, 'j', 'يوم')} •{' '}
                        {leaveTypeLabel(l.type, isArabic)}
                      </div>
                      {l.comments && <div className="item-meta">{l.comments}</div>}
                    </div>
                  </div>
                  <div className="item-actions">
                    <button type="button" className="icon-btn" onClick={() => onEditLeave(l)} aria-label="Modifier">
                      <Edit3 size={15} />
                    </button>
                    <button
                      type="button"
                      className="icon-btn"
                      style={{ color: 'var(--red)' }}
                      onClick={() => onDeleteLeave(l.id)}
                      aria-label="Supprimer"
                    >
                      <Trash2 size={15} />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )
        )}

        {subTab === 'ABSENCES' && (
          absences.length === 0 ? (
            <div className="empty-state">
              <Briefcase size={28} />
              <div className="empty-state-title">{t(isArabic, 'Aucune absence enregistrée', 'لا توجد غيابات مسجلة')}</div>
            </div>
          ) : (
            <div className="stack">
              {absences.map((a) => (
                <div key={a.id} className="list-item">
                  <div className="list-item-main">
                    <div className="item-icon-badge" style={{ background: 'var(--absence-bg)', color: 'var(--absence)' }}>
                      <Briefcase size={17} />
                    </div>
                    <div>
                      <div className="item-title">{a.reason}</div>
                      <div className="item-meta">
                        {a.startDateIso} → {a.endDateIso}
                      </div>
                      {a.notes && <div className="item-meta">{a.notes}</div>}
                    </div>
                  </div>
                  <div className="item-actions">
                    <button type="button" className="icon-btn" onClick={() => onEditAbsence(a)} aria-label="Modifier">
                      <Edit3 size={15} />
                    </button>
                    <button
                      type="button"
                      className="icon-btn"
                      style={{ color: 'var(--red)' }}
                      onClick={() => onDeleteAbsence(a.id)}
                      aria-label="Supprimer"
                    >
                      <Trash2 size={15} />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )
        )}

        {subTab === 'DAYS' && (
          <div className="stack">
            <p className="card-subtitle" style={{ marginBottom: 4 }}>
              {t(
                isArabic,
                'Sélectionnez vos jours ouvrables hebdomadaires (utilisés pour le calcul automatique des congés).',
                'اختر أيام العمل الأسبوعية (تُستعمل لحساب أيام الإجازة تلقائياً).',
              )}
            </p>
            {[1, 2, 3, 4, 5, 6, 7].map((isoDay) => (
              <div key={isoDay} className="list-item">
                <span className="item-title">{weekdayFull(isoDay, isArabic)}</span>
                <label className="switch">
                  <input
                    type="checkbox"
                    checked={workingSet.has(isoDay)}
                    onChange={() => onToggleWorkingDay(isoDay)}
                  />
                  <span className="switch-slider" />
                </label>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}

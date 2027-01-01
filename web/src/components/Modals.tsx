import { useState } from 'react';
import { X } from 'lucide-react';
import type {
  AbsenceEntry,
  CalendarEvent,
  EventCategory,
  EventDomain,
  HolidayOverride,
  LeaveEntry,
  LeaveType,
  RecurrenceType,
  ReminderType,
  ResolvedHoliday,
} from '../types';
import { PERSONAL_CATEGORIES, PROFESSIONAL_CATEGORIES } from '../types';
import { calculateLeaveDays, compareDates, formatIso, parseIso } from '../core/date';
import {
  categoryLabel,
  domainLabel,
  leaveTypeLabel,
  recurrenceLabel,
  reminderLabel,
  t,
} from '../core/i18n';

function newId(): string {
  return typeof crypto !== 'undefined' && crypto.randomUUID
    ? crypto.randomUUID()
    : `id_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`;
}

export function EventEditorModal({
  initialEvent,
  initialDateIso,
  initialDomain,
  isArabic,
  onSave,
  onClose,
}: {
  initialEvent: CalendarEvent | null;
  initialDateIso: string;
  initialDomain: EventDomain;
  isArabic: boolean;
  onSave: (ev: CalendarEvent) => void;
  onClose: () => void;
}) {
  const [title, setTitle] = useState(initialEvent?.title ?? '');
  const [description, setDescription] = useState(initialEvent?.description ?? '');
  const [domain, setDomain] = useState<EventDomain>(initialEvent?.domain ?? initialDomain);
  const [category, setCategory] = useState<EventCategory>(
    initialEvent?.category ?? (initialDomain === 'PROFESSIONAL' ? 'MEETING' : 'PERSONAL'),
  );
  const [dateIso, setDateIso] = useState(initialEvent?.dateIso ?? initialDateIso);
  const [isAllDay, setIsAllDay] = useState(initialEvent?.isAllDay ?? true);
  const [startTime, setStartTime] = useState(initialEvent?.startTime || '09:00');
  const [endTime, setEndTime] = useState(initialEvent?.endTime || '10:00');
  const [location, setLocation] = useState(initialEvent?.location ?? '');
  const [notes, setNotes] = useState(initialEvent?.notes ?? '');
  const [reminderType, setReminderType] = useState<ReminderType>(initialEvent?.reminderType ?? 'NONE');
  const [customMinutes, setCustomMinutes] = useState(String(initialEvent?.customReminderMinutes ?? 60));
  const [recurrence, setRecurrence] = useState<RecurrenceType>(initialEvent?.recurrence ?? 'NONE');

  const categories = domain === 'PERSONAL' ? PERSONAL_CATEGORIES : PROFESSIONAL_CATEGORIES;

  const handleDomainChange = (next: EventDomain) => {
    setDomain(next);
    const list = next === 'PERSONAL' ? PERSONAL_CATEGORIES : PROFESSIONAL_CATEGORIES;
    if (!list.includes(category)) setCategory(list[0]);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !parseIso(dateIso)) return;
    onSave({
      id: initialEvent?.id ?? newId(),
      title: title.trim(),
      description: description.trim(),
      domain,
      category,
      dateIso,
      startTime: isAllDay ? '' : startTime.trim(),
      endTime: isAllDay ? '' : endTime.trim(),
      isAllDay,
      location: location.trim(),
      notes: notes.trim(),
      reminderType,
      customReminderMinutes: Math.max(1, Number.parseInt(customMinutes, 10) || 60),
      recurrence,
      createdAt: initialEvent?.createdAt ?? Date.now(),
      updatedAt: Date.now(),
    });
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form className="modal" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div className="modal-header">
          <h2 className="modal-title">
            {initialEvent
              ? t(isArabic, "Modifier l'événement", 'تعديل الحدث')
              : t(isArabic, 'Nouvel événement', 'حدث جديد')}
          </h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <div className="segmented" style={{ width: '100%' }}>
          {(['PERSONAL', 'PROFESSIONAL'] as EventDomain[]).map((d) => (
            <button
              key={d}
              type="button"
              className={`segmented-btn ${domain === d ? 'active' : ''}`}
              style={{ flex: 1 }}
              onClick={() => handleDomainChange(d)}
            >
              {domainLabel(d, isArabic)}
            </button>
          ))}
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Titre *', 'العنوان *')}</span>
          <input
            id="event-title-input"
            className="input"
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            required
            autoFocus
          />
        </label>

        <div className="field">
          <span className="field-label">{t(isArabic, 'Catégorie', 'الفئة')}</span>
          <div className="chips-row">
            {categories.map((cat) => (
              <button
                key={cat}
                type="button"
                className={`chip ${category === cat ? 'active' : ''}`}
                onClick={() => setCategory(cat)}
              >
                {categoryLabel(cat, isArabic)}
              </button>
            ))}
          </div>
        </div>

        <div className="form-grid-2">
          <label className="field">
            <span className="field-label">{t(isArabic, 'Date', 'التاريخ')}</span>
            <input
              type="date"
              className="input"
              value={dateIso}
              onChange={(e) => setDateIso(e.target.value)}
              required
            />
          </label>
          <div className="field" style={{ justifyContent: 'flex-end' }}>
            <div className="switch-row">
              <span className="field-label">{t(isArabic, 'Journée entière', 'طوال اليوم')}</span>
              <label className="switch">
                <input type="checkbox" checked={isAllDay} onChange={(e) => setIsAllDay(e.target.checked)} />
                <span className="switch-slider" />
              </label>
            </div>
          </div>
        </div>

        {!isAllDay && (
          <div className="form-grid-2">
            <label className="field">
              <span className="field-label">{t(isArabic, 'Début', 'البداية')}</span>
              <input type="time" className="input" value={startTime} onChange={(e) => setStartTime(e.target.value)} />
            </label>
            <label className="field">
              <span className="field-label">{t(isArabic, 'Fin', 'النهاية')}</span>
              <input type="time" className="input" value={endTime} onChange={(e) => setEndTime(e.target.value)} />
            </label>
          </div>
        )}

        <label className="field">
          <span className="field-label">{t(isArabic, 'Lieu', 'المكان')}</span>
          <input className="input" value={location} onChange={(e) => setLocation(e.target.value)} />
        </label>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Description', 'الوصف')}</span>
          <textarea className="textarea" value={description} onChange={(e) => setDescription(e.target.value)} />
        </label>

        <div className="form-grid-2">
          <label className="field">
            <span className="field-label">{t(isArabic, 'Rappel', 'التذكير')}</span>
            <select
              className="select"
              value={reminderType}
              onChange={(e) => setReminderType(e.target.value as ReminderType)}
            >
              {(['NONE', 'SAME_DAY', 'ONE_DAY_BEFORE', 'ONE_WEEK_BEFORE', 'CUSTOM_MINUTES'] as ReminderType[]).map(
                (rt) => (
                  <option key={rt} value={rt}>
                    {reminderLabel(rt, isArabic)}
                  </option>
                ),
              )}
            </select>
          </label>
          <label className="field">
            <span className="field-label">{t(isArabic, 'Récurrence', 'التكرار')}</span>
            <select
              className="select"
              value={recurrence}
              onChange={(e) => setRecurrence(e.target.value as RecurrenceType)}
            >
              {(['NONE', 'DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY'] as RecurrenceType[]).map((rc) => (
                <option key={rc} value={rc}>
                  {recurrenceLabel(rc, isArabic)}
                </option>
              ))}
            </select>
          </label>
        </div>

        {reminderType === 'CUSTOM_MINUTES' && (
          <label className="field">
            <span className="field-label">{t(isArabic, "Minutes avant l'événement", 'دقائق قبل الحدث')}</span>
            <input
              type="number"
              min={1}
              className="input"
              value={customMinutes}
              onChange={(e) => setCustomMinutes(e.target.value)}
            />
          </label>
        )}

        <label className="field">
          <span className="field-label">{t(isArabic, 'Notes', 'ملاحظات')}</span>
          <input className="input" value={notes} onChange={(e) => setNotes(e.target.value)} />
        </label>

        <div className="modal-footer">
          <button type="button" className="btn btn-outline" onClick={onClose}>
            {t(isArabic, 'Annuler', 'إلغاء')}
          </button>
          <button type="submit" id="event-save-btn" className="btn btn-primary" disabled={!title.trim()}>
            {t(isArabic, 'Enregistrer', 'حفظ')}
          </button>
        </div>
      </form>
    </div>
  );
}

export function LeaveEditorModal({
  initialLeave,
  initialDateIso,
  workingDays,
  isArabic,
  onSave,
  onClose,
}: {
  initialLeave: LeaveEntry | null;
  initialDateIso: string;
  workingDays: number[];
  isArabic: boolean;
  onSave: (leave: LeaveEntry) => void;
  onClose: () => void;
}) {
  const [title, setTitle] = useState(initialLeave?.title ?? '');
  const [type, setType] = useState<LeaveType>(initialLeave?.type ?? 'ANNUAL');
  const [startDateIso, setStartDateIso] = useState(initialLeave?.startDateIso ?? initialDateIso);
  const [endDateIso, setEndDateIso] = useState(initialLeave?.endDateIso ?? initialDateIso);
  const [workingOnly, setWorkingOnly] = useState(initialLeave?.countWorkingDaysOnly ?? true);
  const [comments, setComments] = useState(initialLeave?.comments ?? '');

  const start = parseIso(startDateIso);
  const end = parseIso(endDateIso) ?? start;
  const computed =
    start && end && compareDates(end, start) >= 0
      ? calculateLeaveDays(start, end, workingDays, workingOnly)
      : 1;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!start) return;
    const safeEnd = end && compareDates(end, start) >= 0 ? endDateIso : startDateIso;
    onSave({
      id: initialLeave?.id ?? newId(),
      title: title.trim(),
      type,
      startDateIso,
      endDateIso: safeEnd,
      dayCount: Math.max(1, computed),
      countWorkingDaysOnly: workingOnly,
      comments: comments.trim(),
      createdAt: initialLeave?.createdAt ?? Date.now(),
    });
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form className="modal" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div className="modal-header">
          <h2 className="modal-title">{t(isArabic, 'Gestion de congé', 'إضافة / تعديل إجازة')}</h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Libellé (optionnel)', 'العنوان (اختياري)')}</span>
          <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} />
        </label>

        <div className="chips-row">
          {(['ANNUAL', 'EXCEPTIONAL', 'SICK', 'RECOVERY', 'OTHER'] as LeaveType[]).map((lt) => (
            <button
              key={lt}
              type="button"
              className={`chip ${type === lt ? 'active' : ''}`}
              onClick={() => setType(lt)}
            >
              {leaveTypeLabel(lt, isArabic)}
            </button>
          ))}
        </div>

        <div className="form-grid-2">
          <label className="field">
            <span className="field-label">{t(isArabic, 'Du', 'من')}</span>
            <input
              type="date"
              className="input"
              value={startDateIso}
              onChange={(e) => {
                setStartDateIso(e.target.value);
                if (e.target.value > endDateIso) setEndDateIso(e.target.value);
              }}
              required
            />
          </label>
          <label className="field">
            <span className="field-label">{t(isArabic, 'Au', 'إلى')}</span>
            <input
              type="date"
              className="input"
              value={endDateIso}
              min={startDateIso}
              onChange={(e) => setEndDateIso(e.target.value)}
              required
            />
          </label>
        </div>

        <div className="switch-row">
          <span style={{ fontSize: '0.86rem' }}>
            {t(
              isArabic,
              `Compter uniquement les jours travaillés (${computed} j)`,
              `حساب أيام العمل فقط (${computed} يوم)`,
            )}
          </span>
          <label className="switch">
            <input type="checkbox" checked={workingOnly} onChange={(e) => setWorkingOnly(e.target.checked)} />
            <span className="switch-slider" />
          </label>
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Commentaires', 'ملاحظات')}</span>
          <textarea className="textarea" value={comments} onChange={(e) => setComments(e.target.value)} />
        </label>

        <div className="modal-footer">
          <button type="button" className="btn btn-outline" onClick={onClose}>
            {t(isArabic, 'Annuler', 'إلغاء')}
          </button>
          <button type="submit" id="leave-save-btn" className="btn btn-primary">
            {t(isArabic, 'Enregistrer', 'حفظ')}
          </button>
        </div>
      </form>
    </div>
  );
}

export function AbsenceEditorModal({
  initialAbsence,
  initialDateIso,
  isArabic,
  onSave,
  onClose,
}: {
  initialAbsence: AbsenceEntry | null;
  initialDateIso: string;
  isArabic: boolean;
  onSave: (absence: AbsenceEntry) => void;
  onClose: () => void;
}) {
  const [reason, setReason] = useState(initialAbsence?.reason ?? '');
  const [startDateIso, setStartDateIso] = useState(initialAbsence?.startDateIso ?? initialDateIso);
  const [endDateIso, setEndDateIso] = useState(initialAbsence?.endDateIso ?? initialDateIso);
  const [notes, setNotes] = useState(initialAbsence?.notes ?? '');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!reason.trim()) return;
    onSave({
      id: initialAbsence?.id ?? newId(),
      startDateIso,
      endDateIso: endDateIso < startDateIso ? startDateIso : endDateIso,
      reason: reason.trim(),
      notes: notes.trim(),
      createdAt: initialAbsence?.createdAt ?? Date.now(),
    });
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form className="modal" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div className="modal-header">
          <h2 className="modal-title">{t(isArabic, 'Déclarer une absence', 'تسجيل غياب')}</h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Motif *', 'السبب *')}</span>
          <input className="input" value={reason} onChange={(e) => setReason(e.target.value)} required autoFocus />
        </label>

        <div className="form-grid-2">
          <label className="field">
            <span className="field-label">{t(isArabic, 'Du', 'من')}</span>
            <input type="date" className="input" value={startDateIso} onChange={(e) => setStartDateIso(e.target.value)} required />
          </label>
          <label className="field">
            <span className="field-label">{t(isArabic, 'Au', 'إلى')}</span>
            <input type="date" className="input" value={endDateIso} min={startDateIso} onChange={(e) => setEndDateIso(e.target.value)} required />
          </label>
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Notes', 'ملاحظات')}</span>
          <textarea className="textarea" value={notes} onChange={(e) => setNotes(e.target.value)} />
        </label>

        <div className="modal-footer">
          <button type="button" className="btn btn-outline" onClick={onClose}>
            {t(isArabic, 'Annuler', 'إلغاء')}
          </button>
          <button type="submit" className="btn btn-primary" disabled={!reason.trim()}>
            {t(isArabic, 'Enregistrer', 'حفظ')}
          </button>
        </div>
      </form>
    </div>
  );
}

export function HolidayOverrideModal({
  holiday,
  targetYear,
  isArabic,
  onSave,
  onClose,
}: {
  holiday: ResolvedHoliday | null;
  targetYear: number;
  isArabic: boolean;
  onSave: (ov: HolidayOverride) => void;
  onClose: () => void;
}) {
  const [nameFr, setNameFr] = useState(holiday?.nameFr ?? '');
  const [nameAr, setNameAr] = useState(holiday?.nameAr ?? '');
  const [dateIso, setDateIso] = useState(
    holiday ? formatIso(holiday.startDate) : `${targetYear}-01-01`,
  );
  const [durationDays, setDurationDays] = useState(String(holiday?.durationDays ?? 1));
  const [isConfirmed, setIsConfirmed] = useState(holiday?.isConfirmed ?? true);
  const [sourceNote, setSourceNote] = useState(holiday?.sourceNote ?? '');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!nameFr.trim()) return;
    const isCustom = !holiday || holiday.isCustom;
    onSave({
      id: holiday?.id ?? `custom_${targetYear}_${newId()}`,
      baseKey: holiday?.baseKey ?? `custom_${Date.now()}`,
      year: targetYear,
      overrideDateIso: dateIso,
      durationDays: Math.max(1, Number.parseInt(durationDays, 10) || 1),
      nameFr: nameFr.trim(),
      nameAr: nameAr.trim() || nameFr.trim(),
      descriptionFr: holiday?.descriptionFr ?? '',
      descriptionAr: holiday?.descriptionAr ?? '',
      isConfirmed,
      isCustom,
      sourceNote: sourceNote.trim(),
    });
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <form className="modal" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div className="modal-header">
          <h2 className="modal-title">
            {holiday
              ? t(isArabic, 'Modifier le jour férié', 'تعديل العطلة')
              : t(isArabic, 'Ajouter une journée exceptionnelle', 'إضافة يوم استثنائي')}
          </h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Nom (FR) *', 'الاسم بالفرنسية *')}</span>
          <input className="input" value={nameFr} onChange={(e) => setNameFr(e.target.value)} required />
        </label>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Nom (AR)', 'الاسم بالعربية')}</span>
          <input className="input" dir="rtl" value={nameAr} onChange={(e) => setNameAr(e.target.value)} />
        </label>

        <div className="form-grid-2">
          <label className="field">
            <span className="field-label">{t(isArabic, 'Date', 'التاريخ')}</span>
            <input type="date" className="input" value={dateIso} onChange={(e) => setDateIso(e.target.value)} required />
          </label>
          <label className="field">
            <span className="field-label">{t(isArabic, 'Durée (jours)', 'المدة (أيام)')}</span>
            <input
              type="number"
              min={1}
              max={14}
              className="input"
              value={durationDays}
              onChange={(e) => setDurationDays(e.target.value)}
            />
          </label>
        </div>

        <div className="switch-row">
          <span style={{ fontSize: '0.88rem', fontWeight: 600 }}>
            {t(isArabic, 'Date officiellement confirmée', 'تاريخ مؤكد رسمياً')}
          </span>
          <label className="switch">
            <input type="checkbox" checked={isConfirmed} onChange={(e) => setIsConfirmed(e.target.checked)} />
            <span className="switch-slider" />
          </label>
        </div>

        <label className="field">
          <span className="field-label">{t(isArabic, 'Note officielle / source', 'ملاحظة أو مصدر رسمي')}</span>
          <input
            className="input"
            placeholder={t(isArabic, 'Ex: Communiqué officiel du Diwan al-Ifta', 'مثال: بلاغ رسمي لديوان الإفتاء')}
            value={sourceNote}
            onChange={(e) => setSourceNote(e.target.value)}
          />
        </label>

        <div className="modal-footer">
          <button type="button" className="btn btn-outline" onClick={onClose}>
            {t(isArabic, 'Annuler', 'إلغاء')}
          </button>
          <button type="submit" className="btn btn-primary">
            {t(isArabic, 'Enregistrer', 'حفظ')}
          </button>
        </div>
      </form>
    </div>
  );
}

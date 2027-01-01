import type {
  AbsenceEntry,
  AppSettings,
  CalendarEvent,
  HolidayOverride,
  LeaveEntry,
  ObligatoryPrayerType,
  ResolvedHoliday,
} from '../types';
import { DEFAULT_SETTINGS, OBLIGATORY_PRAYERS } from '../types';
import { formatIso, parseIso, plusDays } from './date';

export interface BackupBundle {
  settings: AppSettings | null;
  events: CalendarEvent[];
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  holidayOverrides: HolidayOverride[];
}

export function buildJsonBackup(
  settings: AppSettings,
  events: CalendarEvent[],
  leaves: LeaveEntry[],
  absences: AbsenceEntry[],
  holidayOverrides: HolidayOverride[],
): string {
  const payload = {
    app: 'Calendrier Tunisie',
    version: 1,
    exportedAt: Date.now(),
    settings: {
      language: settings.language,
      darkMode: settings.darkMode,
      hijriMethod: settings.hijriMethod,
      hijriOffsetDays: settings.hijriOffsetDays,
      workingDays: [...settings.workingDays].sort((a, b) => a - b),
      notificationsEnabled: settings.notificationsEnabled,
      prayerNotificationsEnabled: settings.prayerNotificationsEnabled,
      enabledPrayerTypes: settings.enabledPrayerTypes,
      prayerNotifyMinutesBefore: settings.prayerNotifyMinutesBefore,
      holidayNotificationsEnabled: settings.holidayNotificationsEnabled,
      holidayNotifyDaysBefore: settings.holidayNotifyDaysBefore,
      leaveNotificationsEnabled: settings.leaveNotificationsEnabled,
      prayerRegionId: settings.prayerRegionId,
      prayerMethod: settings.prayerMethod,
    },
    events,
    leaves,
    absences,
    holidayOverrides,
  };
  return JSON.stringify(payload, null, 2);
}

export function parseJsonBackup(jsonText: string): BackupBundle {
  const root = JSON.parse(jsonText) as Record<string, unknown>;
  const s = (root.settings && typeof root.settings === 'object'
    ? (root.settings as Record<string, unknown>)
    : null);

  let parsedSettings: AppSettings | null = null;
  if (s) {
    const workingDays = Array.isArray(s.workingDays)
      ? s.workingDays.map(Number).filter((d) => d >= 1 && d <= 7)
      : DEFAULT_SETTINGS.workingDays;
    const enabledPrayers = Array.isArray(s.enabledPrayerTypes)
      ? (s.enabledPrayerTypes.filter((p): p is ObligatoryPrayerType =>
          OBLIGATORY_PRAYERS.includes(p as ObligatoryPrayerType),
        ))
      : [...DEFAULT_SETTINGS.enabledPrayerTypes];

    parsedSettings = {
      ...DEFAULT_SETTINGS,
      language: s.language === 'AR' ? 'AR' : 'FR',
      darkMode: Boolean(s.darkMode),
      hijriMethod:
        s.hijriMethod === 'UMM_AL_QURA' ||
        s.hijriMethod === 'TABULAR_CIVIL' ||
        s.hijriMethod === 'ASTRONOMICAL'
          ? s.hijriMethod
          : 'TUNISIA_VISIBILITY',
      hijriOffsetDays: Math.max(-2, Math.min(2, Number(s.hijriOffsetDays ?? 0) || 0)),
      workingDays: workingDays.length > 0 ? workingDays : [1, 2, 3, 4, 5],
      notificationsEnabled: s.notificationsEnabled !== false,
      prayerNotificationsEnabled: s.prayerNotificationsEnabled !== false,
      enabledPrayerTypes: enabledPrayers,
      prayerNotifyMinutesBefore: Math.max(0, Math.min(60, Number(s.prayerNotifyMinutesBefore ?? 0) || 0)),
      holidayNotificationsEnabled: s.holidayNotificationsEnabled !== false,
      holidayNotifyDaysBefore: Math.max(0, Math.min(14, Number(s.holidayNotifyDaysBefore ?? 1) || 1)),
      leaveNotificationsEnabled: s.leaveNotificationsEnabled !== false,
      prayerRegionId: typeof s.prayerRegionId === 'string' && s.prayerRegionId ? s.prayerRegionId : 'tunis',
      prayerMethod:
        s.prayerMethod === 'MWL' || s.prayerMethod === 'EGYPTIAN'
          ? s.prayerMethod
          : 'TUNISIA_MINISTRY',
    };
  }

  const events = Array.isArray(root.events)
    ? (root.events as CalendarEvent[]).filter((e) => e && typeof e.dateIso === 'string' && parseIso(e.dateIso))
    : [];
  const leaves = Array.isArray(root.leaves)
    ? (root.leaves as LeaveEntry[]).filter((l) => l && typeof l.startDateIso === 'string')
    : [];
  const absences = Array.isArray(root.absences)
    ? (root.absences as AbsenceEntry[]).filter((a) => a && typeof a.startDateIso === 'string')
    : [];
  const holidayOverrides = Array.isArray(root.holidayOverrides)
    ? (root.holidayOverrides as HolidayOverride[])
    : [];

  return { settings: parsedSettings, events, leaves, absences, holidayOverrides };
}

function escapeIcs(text: string): string {
  return text
    .replaceAll('\\', '\\\\')
    .replaceAll(';', '\\;')
    .replaceAll(',', '\\,')
    .replaceAll('\n', '\\n');
}

function compactDate(iso: string): string {
  return iso.replaceAll('-', '');
}

function compactTime(hhmm: string, fallback: string): string {
  const src = hhmm.includes(':') ? hhmm : fallback;
  const [h, m] = src.split(':');
  return `${(h ?? '09').padStart(2, '0')}${(m ?? '00').padStart(2, '0')}00`;
}

export function buildIcsExport(
  events: CalendarEvent[],
  holidays: ResolvedHoliday[],
  leaves: LeaveEntry[],
  isArabic: boolean,
): string {
  const lines: string[] = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//Calendrier Tunisie//Web//FR',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    'X-WR-TIMEZONE:Africa/Tunis',
  ];

  for (const h of holidays) {
    const start = formatIso(h.startDate);
    const endExclusive = formatIso(plusDays(h.endDate, 1));
    lines.push(
      'BEGIN:VEVENT',
      `UID:holiday-${h.id}@calendrier-tunisie`,
      `DTSTART;VALUE=DATE:${compactDate(start)}`,
      `DTEND;VALUE=DATE:${compactDate(endExclusive)}`,
      `SUMMARY:${escapeIcs(isArabic ? h.nameAr : h.nameFr)}`,
      `DESCRIPTION:${escapeIcs(isArabic ? h.descriptionAr : h.descriptionFr)}`,
      'END:VEVENT',
    );
  }

  for (const ev of events) {
    lines.push('BEGIN:VEVENT', `UID:${ev.id}@calendrier-tunisie`);
    if (ev.isAllDay) {
      const parsed = parseIso(ev.dateIso);
      const endExcl = parsed ? formatIso(plusDays(parsed, 1)) : ev.dateIso;
      lines.push(
        `DTSTART;VALUE=DATE:${compactDate(ev.dateIso)}`,
        `DTEND;VALUE=DATE:${compactDate(endExcl)}`,
      );
    } else {
      lines.push(
        `DTSTART;TZID=Africa/Tunis:${compactDate(ev.dateIso)}T${compactTime(ev.startTime, '09:00')}`,
        `DTEND;TZID=Africa/Tunis:${compactDate(ev.dateIso)}T${compactTime(ev.endTime, '10:00')}`,
      );
    }
    if (ev.recurrence !== 'NONE') {
      lines.push(`RRULE:FREQ=${ev.recurrence}`);
    }
    lines.push(`SUMMARY:${escapeIcs(ev.title)}`);
    if (ev.description) lines.push(`DESCRIPTION:${escapeIcs(ev.description)}`);
    if (ev.location) lines.push(`LOCATION:${escapeIcs(ev.location)}`);
    lines.push('END:VEVENT');
  }

  for (const l of leaves) {
    const endDate = parseIso(l.endDateIso) ?? parseIso(l.startDateIso);
    const endExcl = endDate ? formatIso(plusDays(endDate, 1)) : l.startDateIso;
    lines.push(
      'BEGIN:VEVENT',
      `UID:leave-${l.id}@calendrier-tunisie`,
      `DTSTART;VALUE=DATE:${compactDate(l.startDateIso)}`,
      `DTEND;VALUE=DATE:${compactDate(endExcl)}`,
      `SUMMARY:${escapeIcs(l.title || (isArabic ? 'إجازة' : 'Congé'))}`,
      'END:VEVENT',
    );
  }

  lines.push('END:VCALENDAR');
  return lines.join('\r\n');
}

export function triggerFileDownload(content: string, filename: string, mimeType: string): void {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

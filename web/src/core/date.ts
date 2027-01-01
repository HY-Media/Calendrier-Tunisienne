import type { CalendarEvent, GregorianDate, LeaveEntry, AbsenceEntry } from '../types';

export const TUNIS_TIME_ZONE = 'Africa/Tunis';

export function floorMod(a: number, b: number): number {
  return ((a % b) + b) % b;
}

export function isLeapYear(year: number): boolean {
  return (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
}

export function daysInMonth(year: number, month: number): number {
  switch (month) {
    case 1:
    case 3:
    case 5:
    case 7:
    case 8:
    case 10:
    case 12:
      return 31;
    case 4:
    case 6:
    case 9:
    case 11:
      return 30;
    case 2:
      return isLeapYear(year) ? 29 : 28;
    default:
      return 30;
  }
}

export function toJdn(date: GregorianDate): number {
  const a = Math.floor((14 - date.month) / 12);
  const y = date.year + 4800 - a;
  const m = date.month + 12 * a - 3;
  return (
    date.day +
    Math.floor((153 * m + 2) / 5) +
    365 * y +
    Math.floor(y / 4) -
    Math.floor(y / 100) +
    Math.floor(y / 400) -
    32045
  );
}

export function fromJdn(jdn: number): GregorianDate {
  const f = jdn + 1401 + Math.floor((Math.floor((4 * jdn + 274277) / 146097) * 3) / 4) - 38;
  const e = 4 * f + 3;
  const g = Math.floor((e % 1461) / 4);
  const h = 5 * g + 2;
  const day = Math.floor((h % 153) / 5) + 1;
  const month = (Math.floor(h / 153 + 2) % 12) + 1;
  const year = Math.floor(e / 1461) - 4716 + Math.floor((12 + 2 - month) / 12);
  return { year, month, day };
}

/** ISO-8601 day of week: 1 = Monday ... 7 = Sunday */
export function dayOfWeekIso(date: GregorianDate): number {
  return floorMod(toJdn(date), 7) + 1;
}

export function compareDates(a: GregorianDate, b: GregorianDate): number {
  if (a.year !== b.year) return a.year - b.year;
  if (a.month !== b.month) return a.month - b.month;
  return a.day - b.day;
}

export function datesEqual(a: GregorianDate, b: GregorianDate): boolean {
  return a.year === b.year && a.month === b.month && a.day === b.day;
}

export function plusDays(date: GregorianDate, days: number): GregorianDate {
  return fromJdn(toJdn(date) + days);
}

export function daysUntil(from: GregorianDate, to: GregorianDate): number {
  return toJdn(to) - toJdn(from);
}

export function plusMonths(date: GregorianDate, months: number): GregorianDate {
  const total = date.year * 12 + (date.month - 1) + months;
  const ny = Math.floor(total / 12);
  const nm = floorMod(total, 12) + 1;
  return { year: ny, month: nm, day: Math.min(date.day, daysInMonth(ny, nm)) };
}

export function formatIso(date: GregorianDate): string {
  return `${String(date.year).padStart(4, '0')}-${String(date.month).padStart(2, '0')}-${String(date.day).padStart(2, '0')}`;
}

export function formatCompact(date: GregorianDate): string {
  return `${String(date.day).padStart(2, '0')}/${String(date.month).padStart(2, '0')}/${date.year}`;
}

export function parseIso(iso: string): GregorianDate | null {
  const parts = iso.trim().split('-');
  if (parts.length !== 3) return null;
  const year = Number.parseInt(parts[0], 10);
  const month = Number.parseInt(parts[1], 10);
  const day = Number.parseInt(parts[2], 10);
  if (Number.isNaN(year) || Number.isNaN(month) || Number.isNaN(day)) return null;
  if (month < 1 || month > 12) return null;
  if (day < 1 || day > daysInMonth(year, month)) return null;
  return { year, month, day };
}

export function todayInTunis(): GregorianDate {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: TUNIS_TIME_ZONE,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date());
  const y = Number(parts.find((p) => p.type === 'year')?.value ?? 2027);
  const m = Number(parts.find((p) => p.type === 'month')?.value ?? 1);
  const d = Number(parts.find((p) => p.type === 'day')?.value ?? 1);
  return { year: y, month: m, day: d };
}

export function currentMinutesInTunis(): number {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: TUNIS_TIME_ZONE,
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).formatToParts(new Date());
  const h = Number(parts.find((p) => p.type === 'hour')?.value ?? 0) % 24;
  const m = Number(parts.find((p) => p.type === 'minute')?.value ?? 0);
  return h * 60 + m;
}

/** Exact millis timestamp for a date + HH:mm in Africa/Tunis (CET = UTC+1, no DST). */
export function toTunisMillis(date: GregorianDate, hour: number, minute: number): number {
  const h = Math.max(0, Math.min(23, hour));
  const m = Math.max(0, Math.min(59, minute));
  return Date.UTC(date.year, date.month - 1, date.day, h - 1, m, 0, 0);
}

export function dateFromTunisMillis(millis: number): GregorianDate {
  const d = new Date(millis + 60 * 60 * 1000); // Africa/Tunis is UTC+1 year-round
  return {
    year: d.getUTCFullYear(),
    month: d.getUTCMonth() + 1,
    day: d.getUTCDate(),
  };
}

export function eventOccursOn(event: CalendarEvent, target: GregorianDate): boolean {
  const base = parseIso(event.dateIso);
  if (!base) return false;
  if (compareDates(target, base) < 0) return false;
  switch (event.recurrence) {
    case 'NONE':
      return datesEqual(target, base);
    case 'DAILY':
      return true;
    case 'WEEKLY':
      return daysUntil(base, target) % 7 === 0;
    case 'MONTHLY':
      return target.day === Math.min(base.day, daysInMonth(target.year, target.month));
    case 'YEARLY':
      return (
        target.month === base.month &&
        target.day === Math.min(base.day, daysInMonth(target.year, base.month))
      );
  }
}

export function nextOccurrenceFrom(event: CalendarEvent, from: GregorianDate): GregorianDate {
  const base = parseIso(event.dateIso);
  if (!base) return plusDays(from, 9999);
  if (compareDates(base, from) >= 0) return base;
  let cursor = from;
  for (let i = 0; i <= 366; i++) {
    if (eventOccursOn(event, cursor)) return cursor;
    cursor = plusDays(cursor, 1);
  }
  return base;
}

export function leaveCovers(leave: LeaveEntry, target: GregorianDate): boolean {
  const s = parseIso(leave.startDateIso);
  if (!s) return false;
  const e = parseIso(leave.endDateIso) ?? s;
  return compareDates(target, s) >= 0 && compareDates(target, e) <= 0;
}

export function absenceCovers(absence: AbsenceEntry, target: GregorianDate): boolean {
  const s = parseIso(absence.startDateIso);
  if (!s) return false;
  const e = parseIso(absence.endDateIso) ?? s;
  return compareDates(target, s) >= 0 && compareDates(target, e) <= 0;
}

export function calculateLeaveDays(
  start: GregorianDate,
  end: GregorianDate,
  workingDays: number[],
  workingDaysOnly: boolean,
): number {
  if (compareDates(end, start) < 0) return 0;
  const totalSpan = daysUntil(start, end) + 1;
  if (!workingDaysOnly) return totalSpan;
  const workingSet = new Set(workingDays);
  let count = 0;
  let cursor = start;
  while (compareDates(cursor, end) <= 0) {
    if (workingSet.has(dayOfWeekIso(cursor))) count++;
    cursor = plusDays(cursor, 1);
  }
  return count;
}

export function buildMonthGrid(year: number, month: number): (GregorianDate | null)[] {
  const firstDay: GregorianDate = { year, month, day: 1 };
  const leading = dayOfWeekIso(firstDay) - 1; // Mon=0 .. Sun=6
  const total = daysInMonth(year, month);
  const cells: (GregorianDate | null)[] = [];
  for (let i = 0; i < leading; i++) cells.push(null);
  for (let d = 1; d <= total; d++) cells.push({ year, month, day: d });
  while (cells.length % 7 !== 0) cells.push(null);
  return cells;
}

export function getWeekDates(date: GregorianDate): GregorianDate[] {
  const monday = plusDays(date, -(dayOfWeekIso(date) - 1));
  return Array.from({ length: 7 }, (_, i) => plusDays(monday, i));
}

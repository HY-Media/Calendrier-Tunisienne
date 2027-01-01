import type { GregorianDate, HijriCalculationMethod, HijriDate } from '../types';
import { floorMod, fromJdn, plusDays, toJdn, toTunisMillis } from './date';

const CIVIL_EPOCH_JDN = 1948440;
const ASTRONOMICAL_EPOCH_JDN = 1948439;

export const HIJRI_MONTHS_FR = [
  'Mouharram',
  'Safar',
  "Rabi' al-Awwal",
  "Rabi' al-Thani",
  'Joumada al-Oula',
  'Joumada al-Thania',
  'Rajab',
  'Chaabane',
  'Ramadan',
  'Chawwal',
  "Dhou al-Qi'da",
  'Dhou al-Hijja',
];

export const HIJRI_MONTHS_AR = [
  'محرم',
  'صفر',
  'ربيع الأول',
  'ربيع الثاني',
  'جمادى الأولى',
  'جمادى الثانية',
  'رجب',
  'شعبان',
  'رمضان',
  'شوال',
  'ذو القعدة',
  'ذو الحجة',
];

export const GREGORIAN_MONTHS_FR = [
  'Janvier', 'Février', 'Mars', 'Avril', 'Mai', 'Juin',
  'Juillet', 'Août', 'Septembre', 'Octobre', 'Novembre', 'Décembre',
];

export const GREGORIAN_MONTHS_AR = [
  'جانفي', 'فيفري', 'مارس', 'أفريل', 'ماي', 'جوان',
  'جويلية', 'أوت', 'سبتمبر', 'أكتوبر', 'نوفمبر', 'ديسمبر',
];

export const WEEKDAYS_SHORT_FR = ['Lun', 'Mar', 'Mer', 'Jeu', 'Ven', 'Sam', 'Dim'];
export const WEEKDAYS_SHORT_AR = ['الإثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت', 'الأحد'];

export const WEEKDAYS_FULL_FR = [
  'Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi', 'Dimanche',
];
export const WEEKDAYS_FULL_AR = [
  'الإثنين', 'الثلاثاء', 'الأربعاء', 'الخميس', 'الجمعة', 'السبت', 'الأحد',
];

function tabularToJdn(hijri: HijriDate, epoch: number, civil: boolean): number {
  const bias = civil ? 14 : 15;
  const daysBeforeMonth = 29 * (hijri.month - 1) + Math.floor(hijri.month / 2);
  const leapYearsBefore = Math.floor(((hijri.year - 1) * 11 + bias) / 30);
  return hijri.day + daysBeforeMonth + (hijri.year - 1) * 354 + leapYearsBefore + epoch - 1;
}

function jdnToTabular(jdn: number, epoch: number, civil: boolean): HijriDate {
  const daysSinceEpoch = jdn - epoch;
  let hy = Math.floor((30 * daysSinceEpoch + 10646) / 10631);
  if (hy < 1) hy = 1;
  while (tabularToJdn({ year: hy + 1, month: 1, day: 1 }, epoch, civil) <= jdn) hy++;
  while (hy > 1 && tabularToJdn({ year: hy, month: 1, day: 1 }, epoch, civil) > jdn) hy--;
  let hm = 1;
  while (hm < 12 && tabularToJdn({ year: hy, month: hm + 1, day: 1 }, epoch, civil) <= jdn) hm++;
  const hd = jdn - tabularToJdn({ year: hy, month: hm, day: 1 }, epoch, civil) + 1;
  return { year: hy, month: hm, day: hd };
}

let cachedUmmAlQuraFmt: Intl.DateTimeFormat | null | undefined;
function getUmmAlQuraFormatter(): Intl.DateTimeFormat | null {
  if (cachedUmmAlQuraFmt !== undefined) return cachedUmmAlQuraFmt;
  try {
    const fmt = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', {
      timeZone: 'Africa/Tunis',
      year: 'numeric',
      month: 'numeric',
      day: 'numeric',
    });
    const resolved = fmt.resolvedOptions().calendar;
    cachedUmmAlQuraFmt = resolved.includes('umalqura') ? fmt : null;
  } catch {
    cachedUmmAlQuraFmt = null;
  }
  return cachedUmmAlQuraFmt;
}

function ummAlQuraFromGregorian(date: GregorianDate): HijriDate {
  const fmt = getUmmAlQuraFormatter();
  if (!fmt) return jdnToTabular(toJdn(date), CIVIL_EPOCH_JDN, true);
  try {
    const parts = fmt.formatToParts(new Date(toTunisMillis(date, 12, 0)));
    const y = Number(parts.find((p) => p.type === 'year')?.value);
    const m = Number(parts.find((p) => p.type === 'month')?.value);
    const d = Number(parts.find((p) => p.type === 'day')?.value);
    if (!Number.isFinite(y) || !Number.isFinite(m) || !Number.isFinite(d)) {
      return jdnToTabular(toJdn(date), CIVIL_EPOCH_JDN, true);
    }
    return { year: y, month: m, day: d };
  } catch {
    return jdnToTabular(toJdn(date), CIVIL_EPOCH_JDN, true);
  }
}

function compareHijri(a: HijriDate, b: HijriDate): number {
  if (a.year !== b.year) return a.year - b.year;
  if (a.month !== b.month) return a.month - b.month;
  return a.day - b.day;
}

function ummAlQuraToGregorian(hijri: HijriDate): GregorianDate {
  const fmt = getUmmAlQuraFormatter();
  if (!fmt) return fromJdn(tabularToJdn(hijri, CIVIL_EPOCH_JDN, true));
  // Start from tabular civil estimate and refine by at most a few days (exact inverse).
  let guess = fromJdn(tabularToJdn(hijri, CIVIL_EPOCH_JDN, true));
  for (let i = 0; i < 12; i++) {
    const current = ummAlQuraFromGregorian(guess);
    const cmp = compareHijri(current, hijri);
    if (cmp === 0) return guess;
    const stepDays = cmp < 0 ? 1 : -1;
    // Jump larger if year/month mismatch
    if (current.year !== hijri.year) {
      guess = plusDays(guess, (hijri.year - current.year) * 354);
    } else if (current.month !== hijri.month) {
      guess = plusDays(guess, (hijri.month - current.month) * 29);
    } else {
      guess = plusDays(guess, hijri.day - current.day || stepDays);
    }
  }
  return guess;
}

export function isTabularLeapYear(year: number, civil = true): boolean {
  const bias = civil ? 14 : 15;
  return floorMod(11 * year + bias, 30) < 11;
}

export function gregorianToHijri(
  date: GregorianDate,
  method: HijriCalculationMethod = 'TUNISIA_VISIBILITY',
  offsetDays = 0,
): HijriDate {
  const clamped = Math.max(-3, Math.min(3, offsetDays));
  const adjusted = plusDays(date, clamped);
  switch (method) {
    case 'UMM_AL_QURA':
    case 'TUNISIA_VISIBILITY':
      return ummAlQuraFromGregorian(adjusted);
    case 'TABULAR_CIVIL':
      return jdnToTabular(toJdn(adjusted), CIVIL_EPOCH_JDN, true);
    case 'ASTRONOMICAL':
      return jdnToTabular(toJdn(adjusted), ASTRONOMICAL_EPOCH_JDN, false);
  }
}

export function hijriToGregorian(
  hijri: HijriDate,
  method: HijriCalculationMethod = 'TUNISIA_VISIBILITY',
  offsetDays = 0,
): GregorianDate {
  const clamped = Math.max(-3, Math.min(3, offsetDays));
  let base: GregorianDate;
  switch (method) {
    case 'UMM_AL_QURA':
    case 'TUNISIA_VISIBILITY':
      base = ummAlQuraToGregorian(hijri);
      break;
    case 'TABULAR_CIVIL':
      base = fromJdn(tabularToJdn(hijri, CIVIL_EPOCH_JDN, true));
      break;
    case 'ASTRONOMICAL':
      base = fromJdn(tabularToJdn(hijri, ASTRONOMICAL_EPOCH_JDN, false));
      break;
  }
  return plusDays(base, -clamped);
}

export function findGregorianDatesForHijri(
  gregorianYear: number,
  hijriMonth: number,
  hijriDay: number,
  method: HijriCalculationMethod,
  offsetDays: number,
): GregorianDate[] {
  const approxStart = gregorianToHijri({ year: gregorianYear, month: 1, day: 1 }, method, offsetDays).year - 1;
  const approxEnd = gregorianToHijri({ year: gregorianYear, month: 12, day: 31 }, method, offsetDays).year + 1;
  const results: GregorianDate[] = [];
  const seen = new Set<string>();
  for (let hy = approxStart; hy <= approxEnd; hy++) {
    const candidate = hijriToGregorian({ year: hy, month: hijriMonth, day: hijriDay }, method, offsetDays);
    const key = `${candidate.year}-${candidate.month}-${candidate.day}`;
    if (candidate.year === gregorianYear && !seen.has(key)) {
      seen.add(key);
      results.push(candidate);
    }
  }
  return results.sort((a, b) => toJdn(a) - toJdn(b));
}

export function formatHijriNumeric(hijri: HijriDate): string {
  return `${String(hijri.day).padStart(2, '0')}/${String(hijri.month).padStart(2, '0')}/${hijri.year}`;
}

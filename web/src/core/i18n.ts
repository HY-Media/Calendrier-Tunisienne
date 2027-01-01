import type {
  EventCategory,
  EventDomain,
  GregorianDate,
  HijriCalculationMethod,
  HijriDate,
  HolidayType,
  LeaveType,
  PrayerCalculationMethod,
  PrayerType,
  RecurrenceType,
  ReminderType,
} from '../types';
import { dayOfWeekIso } from './date';
import {
  GREGORIAN_MONTHS_AR,
  GREGORIAN_MONTHS_FR,
  HIJRI_MONTHS_AR,
  HIJRI_MONTHS_FR,
  WEEKDAYS_FULL_AR,
  WEEKDAYS_FULL_FR,
  WEEKDAYS_SHORT_AR,
  WEEKDAYS_SHORT_FR,
} from './hijri';

export const t = (isArabic: boolean, fr: string, ar: string): string => (isArabic ? ar : fr);

export function monthName(month: number, isArabic: boolean): string {
  const idx = Math.max(0, Math.min(11, month - 1));
  return isArabic ? GREGORIAN_MONTHS_AR[idx] : GREGORIAN_MONTHS_FR[idx];
}

export function hijriMonthName(month: number, isArabic: boolean): string {
  const idx = Math.max(0, Math.min(11, month - 1));
  return isArabic ? HIJRI_MONTHS_AR[idx] : HIJRI_MONTHS_FR[idx];
}

export function weekdayShort(isoDay: number, isArabic: boolean): string {
  const idx = Math.max(0, Math.min(6, isoDay - 1));
  return isArabic ? WEEKDAYS_SHORT_AR[idx] : WEEKDAYS_SHORT_FR[idx];
}

export function weekdayFull(isoDay: number, isArabic: boolean): string {
  const idx = Math.max(0, Math.min(6, isoDay - 1));
  return isArabic ? WEEKDAYS_FULL_AR[idx] : WEEKDAYS_FULL_FR[idx];
}

export function formatGregorianFull(date: GregorianDate, isArabic: boolean): string {
  return `${weekdayFull(dayOfWeekIso(date), isArabic)} ${date.day} ${monthName(date.month, isArabic)} ${date.year}`;
}

export function formatGregorianMedium(date: GregorianDate, isArabic: boolean): string {
  return `${date.day} ${monthName(date.month, isArabic)} ${date.year}`;
}

export function formatHijriFull(hijri: HijriDate, isArabic: boolean): string {
  return `${hijri.day} ${hijriMonthName(hijri.month, isArabic)} ${hijri.year} ${isArabic ? 'هـ' : 'H'}`;
}

export function prayerName(type: PrayerType, isArabic: boolean): string {
  switch (type) {
    case 'FAJR': return t(isArabic, 'Fajr', 'الفجر');
    case 'SUNRISE': return t(isArabic, 'Chourouk', 'الشروق');
    case 'DHUHR': return t(isArabic, 'Dhuhr', 'الظهر');
    case 'ASR': return t(isArabic, 'Asr', 'العصر');
    case 'MAGHRIB': return t(isArabic, 'Maghrib', 'المغرب');
    case 'ISHA': return t(isArabic, 'Isha', 'العشاء');
  }
}

export function prayerMethodLabel(method: PrayerCalculationMethod, isArabic: boolean): string {
  switch (method) {
    case 'TUNISIA_MINISTRY': return t(isArabic, 'Tunisie (18° / 18°)', 'تونس (18° / 18°)');
    case 'MWL': return t(isArabic, 'Ligue Islamique (18° / 17°)', 'رابطة العالم الإسلامي (18° / 17°)');
    case 'EGYPTIAN': return t(isArabic, 'Égypte (19.5° / 17.5°)', 'المصرية (19.5° / 17.5°)');
  }
}

export function domainLabel(domain: EventDomain, isArabic: boolean): string {
  return domain === 'PERSONAL' ? t(isArabic, 'Personnel', 'شخصي') : t(isArabic, 'Professionnel', 'مهني');
}

export function categoryLabel(category: EventCategory, isArabic: boolean): string {
  switch (category) {
    case 'PERSONAL': return t(isArabic, 'Personnel', 'شخصي');
    case 'FAMILY': return t(isArabic, 'Famille', 'عائلة');
    case 'BIRTHDAY': return t(isArabic, 'Anniversaire', 'عيد ميلاد');
    case 'APPOINTMENT': return t(isArabic, 'Rendez-vous', 'موعد');
    case 'HEALTH': return t(isArabic, 'Santé', 'صحة');
    case 'EDUCATION': return t(isArabic, 'Éducation', 'تعليم');
    case 'REMINDER': return t(isArabic, 'Rappel', 'تذكير');
    case 'OTHER': return t(isArabic, 'Autre', 'أخرى');
    case 'MEETING': return t(isArabic, 'Réunion', 'اجتماع');
    case 'TRAINING': return t(isArabic, 'Formation', 'تكوين');
    case 'MISSION': return t(isArabic, 'Mission', 'مهمة');
    case 'COMPANY_EVENT': return t(isArabic, 'Événement pro', 'فعالية مهنية');
    case 'DEADLINE': return t(isArabic, 'Échéance admin.', 'أجل إداري');
    case 'IMPORTANT': return t(isArabic, 'Date importante', 'تاريخ مهم');
  }
}

export function leaveTypeLabel(type: LeaveType, isArabic: boolean): string {
  switch (type) {
    case 'ANNUAL': return t(isArabic, 'Congé annuel', 'عطلة سنوية');
    case 'EXCEPTIONAL': return t(isArabic, 'Congé exceptionnel', 'عطلة استثنائية');
    case 'SICK': return t(isArabic, 'Congé maladie', 'عطلة مرضية');
    case 'RECOVERY': return t(isArabic, 'Récupération', 'استراحة تعويضية');
    case 'OTHER': return t(isArabic, 'Autre', 'أخرى');
  }
}

export function reminderLabel(type: ReminderType, isArabic: boolean): string {
  switch (type) {
    case 'NONE': return t(isArabic, 'Aucun rappel', 'بدون تذكير');
    case 'SAME_DAY': return t(isArabic, 'Le jour même', 'في نفس اليوم');
    case 'ONE_DAY_BEFORE': return t(isArabic, '1 jour avant', 'قبل يوم واحد');
    case 'ONE_WEEK_BEFORE': return t(isArabic, '1 semaine avant', 'قبل أسبوع');
    case 'CUSTOM_MINUTES': return t(isArabic, 'Personnalisé', 'مخصص');
  }
}

export function recurrenceLabel(type: RecurrenceType, isArabic: boolean): string {
  switch (type) {
    case 'NONE': return t(isArabic, 'Une seule fois', 'مرة واحدة');
    case 'DAILY': return t(isArabic, 'Quotidien', 'يومي');
    case 'WEEKLY': return t(isArabic, 'Hebdomadaire', 'أسبوعي');
    case 'MONTHLY': return t(isArabic, 'Mensuel', 'شهري');
    case 'YEARLY': return t(isArabic, 'Annuel', 'سنوي');
  }
}

export function holidayTypeLabel(type: HolidayType, isArabic: boolean): string {
  switch (type) {
    case 'NATIONAL': return t(isArabic, 'Fête nationale', 'عيد وطني');
    case 'RELIGIOUS': return t(isArabic, 'Fête religieuse', 'عيد ديني');
    case 'EXCEPTIONAL': return t(isArabic, 'Journée exceptionnelle', 'يوم استثنائي');
  }
}

export function hijriMethodLabel(method: HijriCalculationMethod, isArabic: boolean): string {
  switch (method) {
    case 'TUNISIA_VISIBILITY': return t(isArabic, 'Tunisie (prévisionnel)', 'تونس (تقديري)');
    case 'UMM_AL_QURA': return t(isArabic, 'Umm al-Qura', 'أم القرى');
    case 'TABULAR_CIVIL': return t(isArabic, 'Tabulaire civil', 'الجدول المدني');
    case 'ASTRONOMICAL': return t(isArabic, 'Astronomique', 'فلكي');
  }
}

export function hijriMethodDesc(method: HijriCalculationMethod, isArabic: boolean): string {
  switch (method) {
    case 'TUNISIA_VISIBILITY':
      return t(
        isArabic,
        'Base prévisionnelle adaptée à la Tunisie. Les fêtes religieuses restent modifiables et à confirmer officiellement.',
        'قاعدة تقديرية مخصصة لتونس. تبقى الأعياد الدينية قابلة للتعديل والتأكيد الرسمي.',
      );
    case 'UMM_AL_QURA':
      return t(isArabic, 'Calendrier officiel Umm al-Qura (hors ligne).', 'تقويم أم القرى الرسمي (يعمل دون إنترنت).');
    case 'TABULAR_CIVIL':
      return t(isArabic, 'Cycle arithmétique standard de 30 ans (civil).', 'الدورة الحسابية القياسية 30 سنة (مدني).');
    case 'ASTRONOMICAL':
      return t(isArabic, 'Cycle tabulaire astronomique (époque 15 juil. 622).', 'الدورة الحسابية الفلكية (بداية 15 جويلية 622).');
  }
}

export function countdownText(days: number, isArabic: boolean): string {
  if (days < 0) return t(isArabic, 'Passé', 'منقضي');
  if (days === 0) return t(isArabic, "Aujourd'hui", 'اليوم');
  if (days === 1) return t(isArabic, 'Demain', 'غداً');
  return t(isArabic, `Dans ${days} jours`, `بعد ${days} يوم`);
}

export function categoryColor(category: EventCategory): string {
  switch (category) {
    case 'PERSONAL': return '#2563EB';
    case 'FAMILY': return '#0D9488';
    case 'BIRTHDAY': return '#DB2777';
    case 'APPOINTMENT': return '#4F46E5';
    case 'HEALTH': return '#059669';
    case 'EDUCATION': return '#7C3AED';
    case 'REMINDER': return '#D97706';
    case 'OTHER': return '#64748B';
    case 'MEETING': return '#1D447B';
    case 'TRAINING': return '#0284C7';
    case 'MISSION': return '#0F766E';
    case 'COMPANY_EVENT': return '#6D28D9';
    case 'DEADLINE': return '#C8102E';
    case 'IMPORTANT': return '#B8860B';
  }
}

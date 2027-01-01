export type AppLanguage = 'FR' | 'AR';

export type AppTab = 'DASHBOARD' | 'CALENDAR' | 'EVENTS' | 'HR' | 'SEARCH' | 'SETTINGS';

export type CalendarViewMode = 'MONTH' | 'WEEK' | 'YEAR';

export type SearchFilter =
  | 'ALL'
  | 'PERSONAL'
  | 'PROFESSIONAL'
  | 'LEAVES'
  | 'ABSENCES'
  | 'HOLIDAYS'
  | 'BIRTHDAYS'
  | 'REMINDERS';

export type HijriCalculationMethod =
  | 'TUNISIA_VISIBILITY'
  | 'UMM_AL_QURA'
  | 'TABULAR_CIVIL'
  | 'ASTRONOMICAL';

export type PrayerCalculationMethod =
  | 'TUNISIA_MINISTRY'
  | 'MWL'
  | 'EGYPTIAN';

export type PrayerType = 'FAJR' | 'SUNRISE' | 'DHUHR' | 'ASR' | 'MAGHRIB' | 'ISHA';

export type ObligatoryPrayerType = 'FAJR' | 'DHUHR' | 'ASR' | 'MAGHRIB' | 'ISHA';

export type HolidayType = 'NATIONAL' | 'RELIGIOUS' | 'EXCEPTIONAL';

export type EventDomain = 'PERSONAL' | 'PROFESSIONAL';

export type EventCategory =
  | 'PERSONAL'
  | 'FAMILY'
  | 'BIRTHDAY'
  | 'APPOINTMENT'
  | 'HEALTH'
  | 'EDUCATION'
  | 'REMINDER'
  | 'OTHER'
  | 'MEETING'
  | 'TRAINING'
  | 'MISSION'
  | 'COMPANY_EVENT'
  | 'DEADLINE'
  | 'IMPORTANT';

export type LeaveType = 'ANNUAL' | 'EXCEPTIONAL' | 'SICK' | 'RECOVERY' | 'OTHER';

export type ReminderType =
  | 'NONE'
  | 'SAME_DAY'
  | 'ONE_DAY_BEFORE'
  | 'ONE_WEEK_BEFORE'
  | 'CUSTOM_MINUTES';

export type RecurrenceType = 'NONE' | 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY';

export interface GregorianDate {
  year: number;
  month: number; // 1..12
  day: number; // 1..31
}

export interface HijriDate {
  year: number;
  month: number; // 1..12
  day: number; // 1..30
}

export interface CalendarEvent {
  id: string;
  title: string;
  description: string;
  domain: EventDomain;
  category: EventCategory;
  dateIso: string;
  startTime: string;
  endTime: string;
  isAllDay: boolean;
  location: string;
  notes: string;
  reminderType: ReminderType;
  customReminderMinutes: number;
  recurrence: RecurrenceType;
  createdAt: number;
  updatedAt: number;
}

export interface LeaveEntry {
  id: string;
  title: string;
  type: LeaveType;
  startDateIso: string;
  endDateIso: string;
  dayCount: number;
  countWorkingDaysOnly: boolean;
  comments: string;
  createdAt: number;
}

export interface AbsenceEntry {
  id: string;
  startDateIso: string;
  endDateIso: string;
  reason: string;
  notes: string;
  createdAt: number;
}

export interface HolidayOverride {
  id: string;
  baseKey: string;
  year: number;
  overrideDateIso: string | null;
  durationDays: number;
  nameFr: string;
  nameAr: string;
  descriptionFr: string;
  descriptionAr: string;
  isConfirmed: boolean;
  isCustom: boolean;
  sourceNote: string;
}

export interface ResolvedHoliday {
  id: string;
  baseKey: string;
  nameFr: string;
  nameAr: string;
  descriptionFr: string;
  descriptionAr: string;
  startDate: GregorianDate;
  endDate: GregorianDate;
  durationDays: number;
  type: HolidayType;
  isConfirmed: boolean;
  isCustom: boolean;
  sourceNote: string;
}

export interface AppSettings {
  language: AppLanguage;
  darkMode: boolean;
  hijriMethod: HijriCalculationMethod;
  hijriOffsetDays: number;
  workingDays: number[]; // ISO 1=Mon .. 7=Sun
  notificationsEnabled: boolean;
  prayerNotificationsEnabled: boolean;
  enabledPrayerTypes: ObligatoryPrayerType[];
  prayerNotifyMinutesBefore: number;
  holidayNotificationsEnabled: boolean;
  holidayNotifyDaysBefore: number;
  leaveNotificationsEnabled: boolean;
  pinHash: string;
  defaultReminderTime: string;
  prayerRegionId: string;
  prayerMethod: PrayerCalculationMethod;
}

export interface TunisiaRegion {
  id: string;
  nameFr: string;
  nameAr: string;
  latitude: number;
  longitude: number;
}

export interface DailyPrayerTimes {
  date: GregorianDate;
  region: TunisiaRegion;
  method: PrayerCalculationMethod;
  fajrMinutes: number;
  sunriseMinutes: number;
  dhuhrMinutes: number;
  asrMinutes: number;
  maghribMinutes: number;
  ishaMinutes: number;
}

export const OBLIGATORY_PRAYERS: ObligatoryPrayerType[] = [
  'FAJR',
  'DHUHR',
  'ASR',
  'MAGHRIB',
  'ISHA',
];

export const PERSONAL_CATEGORIES: EventCategory[] = [
  'PERSONAL',
  'FAMILY',
  'BIRTHDAY',
  'APPOINTMENT',
  'HEALTH',
  'EDUCATION',
  'REMINDER',
  'OTHER',
];

export const PROFESSIONAL_CATEGORIES: EventCategory[] = [
  'MEETING',
  'TRAINING',
  'MISSION',
  'COMPANY_EVENT',
  'DEADLINE',
  'IMPORTANT',
];

export const DEFAULT_SETTINGS: AppSettings = {
  language: 'FR',
  darkMode: false,
  hijriMethod: 'TUNISIA_VISIBILITY',
  hijriOffsetDays: 0,
  workingDays: [1, 2, 3, 4, 5],
  notificationsEnabled: true,
  prayerNotificationsEnabled: true,
  enabledPrayerTypes: [...OBLIGATORY_PRAYERS],
  prayerNotifyMinutesBefore: 0,
  holidayNotificationsEnabled: true,
  holidayNotifyDaysBefore: 1,
  leaveNotificationsEnabled: true,
  pinHash: '',
  defaultReminderTime: '09:00',
  prayerRegionId: 'tunis',
  prayerMethod: 'TUNISIA_MINISTRY',
};

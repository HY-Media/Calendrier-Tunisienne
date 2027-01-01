import type {
  AbsenceEntry,
  AppSettings,
  CalendarEvent,
  HolidayOverride,
  LeaveEntry,
} from '../types';
import { DEFAULT_SETTINGS } from '../types';

const STORAGE_KEY = 'calendrier_tunisie_web_v1';

export interface PersistedState {
  settings: AppSettings;
  events: CalendarEvent[];
  leaves: LeaveEntry[];
  absences: AbsenceEntry[];
  holidayOverrides: HolidayOverride[];
}

export function loadPersistedState(): PersistedState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return {
        settings: DEFAULT_SETTINGS,
        events: [],
        leaves: [],
        absences: [],
        holidayOverrides: [],
      };
    }
    const parsed = JSON.parse(raw) as Partial<PersistedState>;
    return {
      settings: {
        ...DEFAULT_SETTINGS,
        ...(parsed.settings ?? {}),
        workingDays:
          Array.isArray(parsed.settings?.workingDays) && parsed.settings.workingDays.length > 0
            ? parsed.settings.workingDays
            : DEFAULT_SETTINGS.workingDays,
        enabledPrayerTypes: Array.isArray(parsed.settings?.enabledPrayerTypes)
          ? parsed.settings.enabledPrayerTypes
          : DEFAULT_SETTINGS.enabledPrayerTypes,
      },
      events: Array.isArray(parsed.events) ? parsed.events : [],
      leaves: Array.isArray(parsed.leaves) ? parsed.leaves : [],
      absences: Array.isArray(parsed.absences) ? parsed.absences : [],
      holidayOverrides: Array.isArray(parsed.holidayOverrides) ? parsed.holidayOverrides : [],
    };
  } catch {
    return {
      settings: DEFAULT_SETTINGS,
      events: [],
      leaves: [],
      absences: [],
      holidayOverrides: [],
    };
  }
}

export function savePersistedState(state: PersistedState): void {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
  } catch {
    // Ignore quota errors in restricted browsing modes
  }
}

export function clearPersistedState(): void {
  try {
    localStorage.removeItem(STORAGE_KEY);
  } catch {
    // Ignore
  }
}

export async function hashPin(pin: string): Promise<string> {
  if (!pin) return '';
  const data = new TextEncoder().encode(`tn_cal_local_pin:${pin}`);
  if (crypto?.subtle?.digest) {
    const buf = await crypto.subtle.digest('SHA-256', data);
    return Array.from(new Uint8Array(buf))
      .map((b) => b.toString(16).padStart(2, '0'))
      .join('');
  }
  // Fallback simple hash if subtle crypto unavailable on non-HTTPS origin
  let h = 5381;
  for (const byte of data) h = ((h << 5) + h) ^ byte;
  return `fallback_${(h >>> 0).toString(16)}`;
}

export async function verifyPin(input: string, storedHash: string): Promise<boolean> {
  if (!storedHash) return true;
  return (await hashPin(input)) === storedHash;
}

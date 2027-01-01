import type {
  DailyPrayerTimes,
  GregorianDate,
  ObligatoryPrayerType,
  PrayerCalculationMethod,
  PrayerType,
  TunisiaRegion,
} from '../types';
import { floorMod } from './date';

const TUNIS_UTC_OFFSET_HOURS = 1.0;

export const PRAYER_METHODS: Record<
  PrayerCalculationMethod,
  { fajrAngle: number; ishaAngle: number; dhuhrOffsetMinutes: number; maghribOffsetMinutes: number }
> = {
  TUNISIA_MINISTRY: { fajrAngle: 18.0, ishaAngle: 18.0, dhuhrOffsetMinutes: 2.0, maghribOffsetMinutes: 2.0 },
  MWL: { fajrAngle: 18.0, ishaAngle: 17.0, dhuhrOffsetMinutes: 1.0, maghribOffsetMinutes: 1.0 },
  EGYPTIAN: { fajrAngle: 19.5, ishaAngle: 17.5, dhuhrOffsetMinutes: 1.0, maghribOffsetMinutes: 1.0 },
};

export const TUNISIA_REGIONS: TunisiaRegion[] = [
  { id: 'tunis', nameFr: 'Tunis', nameAr: 'تونس', latitude: 36.8065, longitude: 10.1815 },
  { id: 'ariana', nameFr: 'Ariana', nameAr: 'أريانة', latitude: 36.8665, longitude: 10.1647 },
  { id: 'ben_arous', nameFr: 'Ben Arous', nameAr: 'بن عروس', latitude: 36.7531, longitude: 10.2189 },
  { id: 'manouba', nameFr: 'Manouba', nameAr: 'منوبة', latitude: 36.8081, longitude: 10.0972 },
  { id: 'nabeul', nameFr: 'Nabeul', nameAr: 'نابل', latitude: 36.4513, longitude: 10.7357 },
  { id: 'zaghouan', nameFr: 'Zaghouan', nameAr: 'زغوان', latitude: 36.4029, longitude: 10.1429 },
  { id: 'bizerte', nameFr: 'Bizerte', nameAr: 'بنزرت', latitude: 37.2744, longitude: 9.8739 },
  { id: 'beja', nameFr: 'Béja', nameAr: 'باجة', latitude: 36.7256, longitude: 9.1817 },
  { id: 'jendouba', nameFr: 'Jendouba', nameAr: 'جندوبة', latitude: 36.5011, longitude: 8.7802 },
  { id: 'kef', nameFr: 'Le Kef', nameAr: 'الكاف', latitude: 36.1826, longitude: 8.7148 },
  { id: 'siliana', nameFr: 'Siliana', nameAr: 'سليانة', latitude: 36.0849, longitude: 9.3708 },
  { id: 'sousse', nameFr: 'Sousse', nameAr: 'سوسة', latitude: 35.8256, longitude: 10.6369 },
  { id: 'monastir', nameFr: 'Monastir', nameAr: 'المنستير', latitude: 35.7643, longitude: 10.8113 },
  { id: 'mahdia', nameFr: 'Mahdia', nameAr: 'المهدية', latitude: 35.5047, longitude: 11.0622 },
  { id: 'sfax', nameFr: 'Sfax', nameAr: 'صفاقس', latitude: 34.7406, longitude: 10.7603 },
  { id: 'kairouan', nameFr: 'Kairouan', nameAr: 'القيروان', latitude: 35.6781, longitude: 10.0963 },
  { id: 'kasserine', nameFr: 'Kasserine', nameAr: 'القصرين', latitude: 35.1676, longitude: 8.8365 },
  { id: 'sidi_bouzid', nameFr: 'Sidi Bouzid', nameAr: 'سيدي بوزيد', latitude: 35.0382, longitude: 9.4849 },
  { id: 'gabes', nameFr: 'Gabès', nameAr: 'قابس', latitude: 33.8815, longitude: 10.0982 },
  { id: 'medenine', nameFr: 'Médenine', nameAr: 'مدنين', latitude: 33.3549, longitude: 10.5055 },
  { id: 'tataouine', nameFr: 'Tataouine', nameAr: 'تطاوين', latitude: 32.9297, longitude: 10.4518 },
  { id: 'gafsa', nameFr: 'Gafsa', nameAr: 'قفصة', latitude: 34.425, longitude: 8.7842 },
  { id: 'tozeur', nameFr: 'Tozeur', nameAr: 'توزر', latitude: 33.9197, longitude: 8.1335 },
  { id: 'kebili', nameFr: 'Kébili', nameAr: 'قبلي', latitude: 33.7044, longitude: 8.969 },
];

export function regionById(id: string): TunisiaRegion {
  return TUNISIA_REGIONS.find((r) => r.id === id) ?? TUNISIA_REGIONS[0];
}

const sinDeg = (deg: number) => Math.sin((deg * Math.PI) / 180);
const cosDeg = (deg: number) => Math.cos((deg * Math.PI) / 180);
const tanDeg = (deg: number) => Math.tan((deg * Math.PI) / 180);

function normalizeDegrees(angle: number): number {
  const r = angle % 360;
  return r < 0 ? r + 360 : r;
}

function normalizeHours(hours: number): number {
  const r = hours % 24;
  return r < 0 ? r + 24 : r;
}

function julianDateAtMidnightUtc(year: number, month: number, day: number): number {
  let y = year;
  let m = month;
  if (m <= 2) {
    y -= 1;
    m += 12;
  }
  const a = Math.floor(y / 100);
  const b = 2 - a + Math.floor(a / 4);
  return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5;
}

function sunPosition(jd: number): [number, number] {
  const d = jd - 2451545.0;
  const g = normalizeDegrees(357.529 + 0.98560028 * d);
  const q = normalizeDegrees(280.459 + 0.98564736 * d);
  const l = normalizeDegrees(q + 1.915 * sinDeg(g) + 0.02 * sinDeg(2 * g));
  const e = 23.439 - 0.00000036 * d;

  const raRad = Math.atan2(cosDeg(e) * sinDeg(l), cosDeg(l));
  const raHours = normalizeHours((raRad * 180) / Math.PI / 15);
  const declDeg = (Math.asin(sinDeg(e) * sinDeg(l)) * 180) / Math.PI;
  const eqTime = q / 15 - raHours;
  const eqWrapped = eqTime > 12 ? eqTime - 24 : eqTime < -12 ? eqTime + 24 : eqTime;
  return [eqWrapped, declDeg];
}

function asrElevationDegrees(latDeg: number, declDeg: number, shadowFactor: number): number {
  const term = shadowFactor + tanDeg(Math.abs(latDeg - declDeg));
  return (Math.atan(1 / term) * 180) / Math.PI;
}

function hourAngle(latDeg: number, declDeg: number, altitudeDeg: number): number {
  const num = sinDeg(altitudeDeg) - sinDeg(latDeg) * sinDeg(declDeg);
  const den = cosDeg(latDeg) * cosDeg(declDeg);
  const cosH = Math.max(-1, Math.min(1, num / den));
  return ((Math.acos(cosH) * 180) / Math.PI) / 15;
}

function toRoundedMinutes(hours: number): number {
  return floorMod(Math.round(hours * 60), 24 * 60);
}

export function formatMinutes(totalMinutes: number): string {
  const wrapped = floorMod(totalMinutes, 24 * 60);
  const h = Math.floor(wrapped / 60);
  const m = wrapped % 60;
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`;
}

export function calculatePrayerTimes(
  date: GregorianDate,
  region: TunisiaRegion,
  method: PrayerCalculationMethod = 'TUNISIA_MINISTRY',
): DailyPrayerTimes {
  const cfg = PRAYER_METHODS[method];
  const jd = julianDateAtMidnightUtc(date.year, date.month, date.day) - region.longitude / (15 * 24);
  const [eqTimeNoon, declNoon] = sunPosition(jd + 0.5);
  const transitHours = 12 + TUNIS_UTC_OFFSET_HOURS - region.longitude / 15 - eqTimeNoon;

  const dhuhrHours = transitHours + cfg.dhuhrOffsetMinutes / 60;
  const sunriseOffset = hourAngle(region.latitude, declNoon, -0.833);
  const sunriseHours = transitHours - sunriseOffset;
  const maghribHours = transitHours + sunriseOffset + cfg.maghribOffsetMinutes / 60;

  const [, declFajr] = sunPosition(jd + (transitHours - 5.5) / 24);
  const fajrHours = transitHours - hourAngle(region.latitude, declFajr, -cfg.fajrAngle);

  const asrAngle = asrElevationDegrees(region.latitude, declNoon, 1.0);
  const asrHours = transitHours + hourAngle(region.latitude, declNoon, asrAngle);

  const [, declIsha] = sunPosition(jd + (transitHours + 6.5) / 24);
  const ishaHours = transitHours + hourAngle(region.latitude, declIsha, -cfg.ishaAngle);

  return {
    date,
    region,
    method,
    fajrMinutes: toRoundedMinutes(fajrHours),
    sunriseMinutes: toRoundedMinutes(sunriseHours),
    dhuhrMinutes: toRoundedMinutes(dhuhrHours),
    asrMinutes: toRoundedMinutes(asrHours),
    maghribMinutes: toRoundedMinutes(maghribHours),
    ishaMinutes: toRoundedMinutes(ishaHours),
  };
}

export function minutesForPrayer(times: DailyPrayerTimes, type: PrayerType): number {
  switch (type) {
    case 'FAJR': return times.fajrMinutes;
    case 'SUNRISE': return times.sunriseMinutes;
    case 'DHUHR': return times.dhuhrMinutes;
    case 'ASR': return times.asrMinutes;
    case 'MAGHRIB': return times.maghribMinutes;
    case 'ISHA': return times.ishaMinutes;
  }
}

export function nextPrayer(
  times: DailyPrayerTimes,
  nowMinutesOfDay: number,
): { type: ObligatoryPrayerType; minutesRemaining: number } {
  const list: ObligatoryPrayerType[] = ['FAJR', 'DHUHR', 'ASR', 'MAGHRIB', 'ISHA'];
  for (const type of list) {
    const mins = minutesForPrayer(times, type);
    if (mins > nowMinutesOfDay) {
      return { type, minutesRemaining: mins - nowMinutesOfDay };
    }
  }
  const tomorrow: GregorianDate = { ...times.date, day: times.date.day + 1 };
  const safeTomorrow = new Date(Date.UTC(tomorrow.year, tomorrow.month - 1, tomorrow.day));
  const tomorrowDate: GregorianDate = {
    year: safeTomorrow.getUTCFullYear(),
    month: safeTomorrow.getUTCMonth() + 1,
    day: safeTomorrow.getUTCDate(),
  };
  const tomorrowTimes = calculatePrayerTimes(tomorrowDate, times.region, times.method);
  return {
    type: 'FAJR',
    minutesRemaining: 24 * 60 - nowMinutesOfDay + tomorrowTimes.fajrMinutes,
  };
}

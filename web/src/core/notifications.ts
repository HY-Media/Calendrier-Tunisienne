import type {
  AppSettings,
  CalendarEvent,
  LeaveEntry,
  ResolvedHoliday,
} from '../types';
import {
  currentMinutesInTunis,
  eventOccursOn,
  formatIso,
  parseIso,
  plusDays,
  todayInTunis,
} from './date';
import { prayerName, t } from './i18n';
import {
  calculatePrayerTimes,
  formatMinutes,
  minutesForPrayer,
  nextPrayer,
  regionById,
} from './prayer';

export function supportsBrowserNotifications(): boolean {
  return typeof window !== 'undefined' && 'Notification' in window;
}

export function getNotificationPermission(): NotificationPermission | 'unsupported' {
  if (!supportsBrowserNotifications()) return 'unsupported';
  return Notification.permission;
}

export async function requestNotificationPermission(): Promise<NotificationPermission | 'unsupported'> {
  if (!supportsBrowserNotifications()) return 'unsupported';
  try {
    return await Notification.requestPermission();
  } catch {
    return Notification.permission;
  }
}

export function showBrowserOrToastNotification(
  title: string,
  body: string,
  onToast: (msg: string) => void,
): void {
  if (supportsBrowserNotifications() && Notification.permission === 'granted') {
    try {
      new Notification(title, {
        body,
        icon: '/images/app-icon.jpg',
        badge: '/images/app-icon.jpg',
      });
      return;
    } catch {
      // Fallback to in-app toast
    }
  }
  onToast(`${title} — ${body}`);
}

export function sendTestNotification(
  settings: AppSettings,
  isPrayer: boolean,
  onToast: (msg: string) => void,
): void {
  const isAr = settings.language === 'AR';
  const region = regionById(settings.prayerRegionId);
  const today = todayInTunis();
  const times = calculatePrayerTimes(today, region, settings.prayerMethod);
  const upcoming = nextPrayer(times, currentMinutesInTunis());

  if (isPrayer) {
    showBrowserOrToastNotification(
      t(isAr, `Test prière : ${prayerName(upcoming.type, false)}`, `اختبار الصلاة: ${prayerName(upcoming.type, true)}`),
      t(
        isAr,
        `Prochaine prière à ${formatMinutes(minutesForPrayer(times, upcoming.type))} • ${region.nameFr}`,
        `الصلاة القادمة على الساعة ${formatMinutes(minutesForPrayer(times, upcoming.type))} • ${region.nameAr}`,
      ),
      onToast,
    );
  } else {
    showBrowserOrToastNotification(
      t(isAr, 'Test événement : Calendrier Tunisie', 'اختبار الحدث: تقويم تونس'),
      t(
        isAr,
        "Les rappels d'événements, jours fériés et congés sont actifs.",
        'تذكيرات الأحداث والأعياد والإجازات مفعّلة بنجاح.',
      ),
      onToast,
    );
  }
}

/**
 * Checks every minute (while the web app is open) whether a prayer, event, holiday,
 * or leave reminder should fire right now in Africa/Tunis timezone.
 */
export function checkDueNotifications(
  settings: AppSettings,
  events: CalendarEvent[],
  holidays: ResolvedHoliday[],
  leaves: LeaveEntry[],
  firedKeys: Set<string>,
  onToast: (msg: string) => void,
): void {
  if (!settings.notificationsEnabled) return;
  const isAr = settings.language === 'AR';
  const today = todayInTunis();
  const nowMin = currentMinutesInTunis();
  const todayIso = formatIso(today);

  // 1. Prayer alerts
  if (settings.prayerNotificationsEnabled) {
    const region = regionById(settings.prayerRegionId);
    const times = calculatePrayerTimes(today, region, settings.prayerMethod);
    const lead = Math.max(0, settings.prayerNotifyMinutesBefore);
    for (const pt of settings.enabledPrayerTypes) {
      const targetMin = minutesForPrayer(times, pt) - lead;
      if (nowMin === targetMin) {
        const key = `prayer_${todayIso}_${pt}_${lead}`;
        if (!firedKeys.has(key)) {
          firedKeys.add(key);
          const pName = prayerName(pt, isAr);
          const title =
            lead > 0
              ? t(isAr, `${pName} dans ${lead} min`, `صلاة ${pName} بعد ${lead} دقيقة`)
              : t(isAr, `C'est l'heure de ${pName}`, `حان وقت صلاة ${pName}`);
          const body = `${formatMinutes(minutesForPrayer(times, pt))} • ${isAr ? region.nameAr : region.nameFr}`;
          showBrowserOrToastNotification(title, body, onToast);
        }
      }
    }
  }

  // 2. Events (including recurring)
  for (const ev of events) {
    if (ev.reminderType === 'NONE') continue;
    const offsetDays =
      ev.reminderType === 'ONE_DAY_BEFORE' ? 1 : ev.reminderType === 'ONE_WEEK_BEFORE' ? 7 : 0;
    const checkDate = plusDays(today, offsetDays);
    if (!eventOccursOn(ev, checkDate)) continue;

    let triggerMin = 9 * 60;
    if (!ev.isAllDay && ev.startTime.includes(':')) {
      const [h, m] = ev.startTime.split(':').map(Number);
      triggerMin = (h || 0) * 60 + (m || 0);
      if (ev.reminderType === 'CUSTOM_MINUTES') {
        triggerMin -= Math.max(1, ev.customReminderMinutes);
      }
    } else if (ev.reminderType === 'SAME_DAY' && ev.isAllDay) {
      triggerMin = 8 * 60 + 30;
    }

    if (nowMin === triggerMin) {
      const key = `ev_${ev.id}_${todayIso}_${triggerMin}`;
      if (!firedKeys.has(key)) {
        firedKeys.add(key);
        showBrowserOrToastNotification(
          ev.title,
          `${formatIso(checkDate)}${ev.location ? ` • ${ev.location}` : ''}`,
          onToast,
        );
      }
    }
  }

  // 3. Holiday alerts (09:00 Africa/Tunis)
  if (settings.holidayNotificationsEnabled && nowMin === 9 * 60) {
    const targetDate = plusDays(today, settings.holidayNotifyDaysBefore);
    for (const h of holidays) {
      if (formatIso(h.startDate) === formatIso(targetDate)) {
        const key = `hol_${h.id}_${todayIso}`;
        if (!firedKeys.has(key)) {
          firedKeys.add(key);
          const status = h.isConfirmed ? t(isAr, 'Officiel', 'رسمي') : t(isAr, 'Prévisionnel', 'تقديري');
          showBrowserOrToastNotification(
            `${isAr ? h.nameAr : h.nameFr} (${status})`,
            formatIso(h.startDate),
            onToast,
          );
        }
      }
    }
  }

  // 4. Leave alerts (09:00 day before)
  if (settings.leaveNotificationsEnabled && nowMin === 9 * 60) {
    const tomorrowIso = formatIso(plusDays(today, 1));
    for (const l of leaves) {
      const s = parseIso(l.startDateIso);
      if (s && formatIso(s) === tomorrowIso) {
        const key = `leave_${l.id}_${todayIso}`;
        if (!firedKeys.has(key)) {
          firedKeys.add(key);
          showBrowserOrToastNotification(
            t(isAr, `Demain : ${l.title || 'Congé'}`, `غداً: ${l.title || 'إجازة'}`),
            `${l.dayCount} ${t(isAr, 'jour(s)', 'يوم')}`,
            onToast,
          );
        }
      }
    }
  }
}

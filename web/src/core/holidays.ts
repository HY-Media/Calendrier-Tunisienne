import type {
  GregorianDate,
  HijriCalculationMethod,
  HolidayOverride,
  ResolvedHoliday,
} from '../types';
import { compareDates, parseIso, plusDays } from './date';
import { findGregorianDatesForHijri } from './hijri';

interface FixedNationalSpec {
  key: string;
  month: number;
  day: number;
  nameFr: string;
  nameAr: string;
  descFr: string;
  descAr: string;
}

interface ReligiousSpec {
  key: string;
  hijriMonth: number;
  hijriDay: number;
  defaultDurationDays: number;
  nameFr: string;
  nameAr: string;
  descFr: string;
  descAr: string;
}

const NATIONAL_HOLIDAYS: FixedNationalSpec[] = [
  {
    key: 'new_year', month: 1, day: 1,
    nameFr: 'Nouvel An', nameAr: 'رأس السنة الميلادية',
    descFr: "Premier jour de l'année grégorienne, jour férié officiel en Tunisie.",
    descAr: 'أول يوم من السنة الميلادية الجديدة، عطلة رسمية في تونس.',
  },
  {
    key: 'independence_day', month: 3, day: 20,
    nameFr: "Fête de l'Indépendance", nameAr: 'عيد الاستقلال',
    descFr: "Commémoration de l'indépendance de la Tunisie proclamée le 20 mars 1956.",
    descAr: 'إحياء ذكرى استقلال تونس المعلن في 20 مارس 1956.',
  },
  {
    key: 'martyrs_day', month: 4, day: 9,
    nameFr: 'Journée des Martyrs', nameAr: 'عيد الشهداء',
    descFr: 'Hommage aux martyrs de la lutte nationale du 9 avril 1938.',
    descAr: 'تكريم شهداء الحركة الوطنية الذين سقطوا يوم 9 أفريل 1938.',
  },
  {
    key: 'labour_day', month: 5, day: 1,
    nameFr: 'Fête du Travail', nameAr: 'عيد الشغل',
    descFr: 'Journée internationale des travailleurs, fériée et chômée.',
    descAr: 'اليوم العالمي للعمال، عطلة رسمية خالصة الأجر.',
  },
  {
    key: 'republic_day', month: 7, day: 25,
    nameFr: 'Fête de la République', nameAr: 'عيد الجمهورية',
    descFr: 'Proclamation de la République tunisienne le 25 juillet 1957.',
    descAr: 'ذكرى إعلان الجمهورية التونسية يوم 25 جويلية 1957.',
  },
  {
    key: 'womens_day', month: 8, day: 13,
    nameFr: 'Fête de la Femme', nameAr: 'عيد المرأة',
    descFr: 'Anniversaire de la promulgation du Code du Statut Personnel le 13 août 1956.',
    descAr: 'ذكرى إصدار مجلة الأحوال الشخصية يوم 13 أوت 1956.',
  },
  {
    key: 'evacuation_day', month: 10, day: 15,
    nameFr: "Fête de l'Évacuation", nameAr: 'عيد الجلاء',
    descFr: "Commémoration de l'évacuation de Bizerte le 15 octobre 1963.",
    descAr: 'إحياء ذكرى جلاء آخر جندي أجنبي عن بنزرت يوم 15 أكتوبر 1963.',
  },
  {
    key: 'revolution_day', month: 12, day: 17,
    nameFr: 'Fête de la Révolution', nameAr: 'عيد الثورة',
    descFr: 'Commémoration du déclenchement de la Révolution tunisienne le 17 décembre 2010.',
    descAr: 'إحياء ذكرى اندلاع الثورة التونسية يوم 17 ديسمبر 2010.',
  },
];

const RELIGIOUS_HOLIDAYS: ReligiousSpec[] = [
  {
    key: 'aid_el_fitr', hijriMonth: 10, hijriDay: 1, defaultDurationDays: 3,
    nameFr: 'Aïd el-Fitr', nameAr: 'عيد الفطر المبارك',
    descFr: "Fête de la rupture du jeûne clôturant le mois de Ramadan. Date prévisionnelle soumise à l'observation du croissant lunaire.",
    descAr: 'عيد الفطر الذي يتوج شهر رمضان المبارك. التاريخ تقديري ويخضع لرؤية الهلال والإعلان الرسمي.',
  },
  {
    key: 'aid_el_adha', hijriMonth: 12, hijriDay: 10, defaultDurationDays: 2,
    nameFr: 'Aïd el-Adha', nameAr: 'عيد الأضحى المبارك',
    descFr: 'Fête du sacrifice célébrée le 10 Dhou al-Hijja. Date prévisionnelle soumise à confirmation officielle.',
    descAr: 'عيد الأضحى المبارك يوم 10 ذو الحجة. التاريخ تقديري ويخضع للتأكيد الرسمي.',
  },
  {
    key: 'hijri_new_year', hijriMonth: 1, hijriDay: 1, defaultDurationDays: 1,
    nameFr: 'Nouvel An hégirien', nameAr: 'رأس السنة الهجرية',
    descFr: "Premier jour de Mouharram marquant le début de l'année hégirienne. Date prévisionnelle.",
    descAr: 'فاتح شهر محرم وبداية السنة الهجرية الجديدة. التاريخ تقديري.',
  },
  {
    key: 'mouled', hijriMonth: 3, hijriDay: 12, defaultDurationDays: 1,
    nameFr: 'Mouled', nameAr: 'المولد النبوي الشريف',
    descFr: "Célébration de la naissance du Prophète Mohamed le 12 Rabi' al-Awwal. Date prévisionnelle.",
    descAr: 'ذكرى مولد النبي محمد صلى الله عليه وسلم يوم 12 ربيع الأول. التاريخ تقديري.',
  },
];

export function holidayCovers(holiday: ResolvedHoliday, date: GregorianDate): boolean {
  return compareDates(date, holiday.startDate) >= 0 && compareDates(date, holiday.endDate) <= 0;
}

export function holidaysForYear(
  year: number,
  method: HijriCalculationMethod,
  offsetDays: number,
  overrides: HolidayOverride[],
): ResolvedHoliday[] {
  const ovMap = new Map(
    overrides.filter((o) => o.year === year && !o.isCustom).map((o) => [o.baseKey, o]),
  );
  const result: ResolvedHoliday[] = [];

  for (const spec of NATIONAL_HOLIDAYS) {
    const ov = ovMap.get(spec.key);
    const startDate =
      (ov?.overrideDateIso ? parseIso(ov.overrideDateIso) : null) ?? { year, month: spec.month, day: spec.day };
    const durationDays = Math.max(1, ov?.durationDays ?? 1);
    result.push({
      id: `${spec.key}_${year}`,
      baseKey: spec.key,
      nameFr: ov?.nameFr?.trim() ? ov.nameFr : spec.nameFr,
      nameAr: ov?.nameAr?.trim() ? ov.nameAr : spec.nameAr,
      descriptionFr: ov?.descriptionFr?.trim() ? ov.descriptionFr : spec.descFr,
      descriptionAr: ov?.descriptionAr?.trim() ? ov.descriptionAr : spec.descAr,
      startDate,
      endDate: plusDays(startDate, durationDays - 1),
      durationDays,
      type: 'NATIONAL',
      isConfirmed: ov ? ov.isConfirmed : true,
      isCustom: false,
      sourceNote: ov?.sourceNote ?? '',
    });
  }

  for (const spec of RELIGIOUS_HOLIDAYS) {
    const ov = ovMap.get(spec.key);
    if (ov?.overrideDateIso) {
      const parsed = parseIso(ov.overrideDateIso);
      if (parsed) {
        const durationDays = Math.max(1, ov.durationDays);
        result.push({
          id: `${spec.key}_${year}`,
          baseKey: spec.key,
          nameFr: ov.nameFr?.trim() ? ov.nameFr : spec.nameFr,
          nameAr: ov.nameAr?.trim() ? ov.nameAr : spec.nameAr,
          descriptionFr: ov.descriptionFr?.trim() ? ov.descriptionFr : spec.descFr,
          descriptionAr: ov.descriptionAr?.trim() ? ov.descriptionAr : spec.descAr,
          startDate: parsed,
          endDate: plusDays(parsed, durationDays - 1),
          durationDays,
          type: 'RELIGIOUS',
          isConfirmed: ov.isConfirmed,
          isCustom: false,
          sourceNote: ov.sourceNote,
        });
        continue;
      }
    }

    const dates = findGregorianDatesForHijri(year, spec.hijriMonth, spec.hijriDay, method, offsetDays);
    dates.forEach((d, idx) => {
      const durationDays = Math.max(1, ov?.durationDays ?? spec.defaultDurationDays);
      result.push({
        id: idx === 0 ? `${spec.key}_${year}` : `${spec.key}_${year}_${idx}`,
        baseKey: spec.key,
        nameFr: ov?.nameFr?.trim() ? ov.nameFr : spec.nameFr,
        nameAr: ov?.nameAr?.trim() ? ov.nameAr : spec.nameAr,
        descriptionFr: ov?.descriptionFr?.trim() ? ov.descriptionFr : spec.descFr,
        descriptionAr: ov?.descriptionAr?.trim() ? ov.descriptionAr : spec.descAr,
        startDate: d,
        endDate: plusDays(d, durationDays - 1),
        durationDays,
        type: 'RELIGIOUS',
        isConfirmed: ov?.isConfirmed ?? false,
        isCustom: false,
        sourceNote: ov?.sourceNote ?? '',
      });
    });
  }

  for (const ov of overrides) {
    if (ov.year !== year || !ov.isCustom || !ov.overrideDateIso) continue;
    const startDate = parseIso(ov.overrideDateIso);
    if (!startDate) continue;
    const durationDays = Math.max(1, ov.durationDays);
    result.push({
      id: ov.id,
      baseKey: ov.baseKey,
      nameFr: ov.nameFr,
      nameAr: ov.nameAr.trim() ? ov.nameAr : ov.nameFr,
      descriptionFr: ov.descriptionFr,
      descriptionAr: ov.descriptionAr.trim() ? ov.descriptionAr : ov.descriptionFr,
      startDate,
      endDate: plusDays(startDate, durationDays - 1),
      durationDays,
      type: 'EXCEPTIONAL',
      isConfirmed: ov.isConfirmed,
      isCustom: true,
      sourceNote: ov.sourceNote,
    });
  }

  return result.sort((a, b) => compareDates(a.startDate, b.startDate));
}

export function holidaysAround(
  referenceDate: GregorianDate,
  method: HijriCalculationMethod,
  offsetDays: number,
  overrides: HolidayOverride[],
): ResolvedHoliday[] {
  return [referenceDate.year - 1, referenceDate.year, referenceDate.year + 1]
    .flatMap((y) => holidaysForYear(y, method, offsetDays, overrides))
    .sort((a, b) => compareDates(a.startDate, b.startDate));
}

export function nextHoliday(
  fromDate: GregorianDate,
  method: HijriCalculationMethod,
  offsetDays: number,
  overrides: HolidayOverride[],
): ResolvedHoliday | null {
  return (
    holidaysAround(fromDate, method, offsetDays, overrides).find(
      (h) => compareDates(h.endDate, fromDate) >= 0,
    ) ?? null
  );
}

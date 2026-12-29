package com.example.core.holidays

import com.example.core.date.GregorianDate
import com.example.core.date.HijriCalculationMethod
import com.example.core.date.HijriConverter
import com.example.data.local.HolidayOverrideEntity

enum class HolidayType {
    NATIONAL,
    RELIGIOUS,
    EXCEPTIONAL
}

data class ResolvedHoliday(
    val id: String,
    val baseKey: String,
    val nameFr: String,
    val nameAr: String,
    val descriptionFr: String,
    val descriptionAr: String,
    val startDate: GregorianDate,
    val durationDays: Int,
    val type: HolidayType,
    val isConfirmed: Boolean,
    val isCustom: Boolean = false,
    val sourceNote: String = ""
) {
    val endDate: GregorianDate
        get() = startDate.plusDays((durationDays - 1).coerceAtLeast(0))

    fun covers(date: GregorianDate): Boolean = date >= startDate && date <= endDate

    fun displayName(isArabic: Boolean): String = if (isArabic) nameAr else nameFr

    fun displayDescription(isArabic: Boolean): String = if (isArabic) descriptionAr else descriptionFr
}

object TunisiaHolidayEngine {

    private data class FixedNationalSpec(
        val key: String,
        val month: Int,
        val day: Int,
        val nameFr: String,
        val nameAr: String,
        val descFr: String,
        val descAr: String
    )

    private data class ReligiousSpec(
        val key: String,
        val hijriMonth: Int,
        val hijriDay: Int,
        val defaultDurationDays: Int,
        val nameFr: String,
        val nameAr: String,
        val descFr: String,
        val descAr: String
    )

    private val NATIONAL_HOLIDAYS = listOf(
        FixedNationalSpec(
            key = "new_year",
            month = 1, day = 1,
            nameFr = "Nouvel An",
            nameAr = "رأس السنة الميلادية",
            descFr = "Premier jour de l'année grégorienne, jour férié officiel en Tunisie.",
            descAr = "أول يوم من السنة الميلادية الجديدة، عطلة رسمية في تونس."
        ),
        FixedNationalSpec(
            key = "independence_day",
            month = 3, day = 20,
            nameFr = "Fête de l'Indépendance",
            nameAr = "عيد الاستقلال",
            descFr = "Commémoration de l'indépendance de la Tunisie proclamée le 20 mars 1956.",
            descAr = "إحياء ذكرى استقلال تونس المعلن في 20 مارس 1956."
        ),
        FixedNationalSpec(
            key = "martyrs_day",
            month = 4, day = 9,
            nameFr = "Journée des Martyrs",
            nameAr = "عيد الشهداء",
            descFr = "Hommage aux martyrs de la lutte nationale du 9 avril 1938.",
            descAr = "تكريم شهداء الحركة الوطنية الذين سقطوا يوم 9 أفريل 1938."
        ),
        FixedNationalSpec(
            key = "labour_day",
            month = 5, day = 1,
            nameFr = "Fête du Travail",
            nameAr = "عيد الشغل",
            descFr = "Journée internationale des travailleurs, fériée et chômée.",
            descAr = "اليوم العالمي للعمال، عطلة رسمية خالصة الأجر."
        ),
        FixedNationalSpec(
            key = "republic_day",
            month = 7, day = 25,
            nameFr = "Fête de la République",
            nameAr = "عيد الجمهورية",
            descFr = "Proclamation de la République tunisienne le 25 juillet 1957.",
            descAr = "ذكرى إعلان الجمهورية التونسية يوم 25 جويلية 1957."
        ),
        FixedNationalSpec(
            key = "womens_day",
            month = 8, day = 13,
            nameFr = "Fête de la Femme",
            nameAr = "عيد المرأة",
            descFr = "Anniversaire de la promulgation du Code du Statut Personnel le 13 août 1956.",
            descAr = "ذكرى إصدار مجلة الأحوال الشخصية يوم 13 أوت 1956."
        ),
        FixedNationalSpec(
            key = "evacuation_day",
            month = 10, day = 15,
            nameFr = "Fête de l'Évacuation",
            nameAr = "عيد الجلاء",
            descFr = "Commémoration de l'évacuation de Bizerte le 15 octobre 1963.",
            descAr = "إحياء ذكرى جلاء آخر جندي أجنبي عن بنزرت يوم 15 أكتوبر 1963."
        ),
        FixedNationalSpec(
            key = "revolution_day",
            month = 12, day = 17,
            nameFr = "Fête de la Révolution",
            nameAr = "عيد الثورة",
            descFr = "Commémoration du déclenchement de la Révolution tunisienne le 17 décembre 2010.",
            descAr = "إحياء ذكرى اندلاع الثورة التونسية يوم 17 ديسمبر 2010."
        )
    )

    private val RELIGIOUS_HOLIDAYS = listOf(
        ReligiousSpec(
            key = "aid_el_fitr",
            hijriMonth = 10, hijriDay = 1, defaultDurationDays = 3,
            nameFr = "Aïd el-Fitr",
            nameAr = "عيد الفطر المبارك",
            descFr = "Fête de la rupture du jeûne clôturant le mois de Ramadan. Date prévisionnelle soumise à l'observation du croissant lunaire.",
            descAr = "عيد الفطر الذي يتوج شهر رمضان المبارك. التاريخ تقديري ويخضع لرؤية الهلال والإعلان الرسمي."
        ),
        ReligiousSpec(
            key = "aid_el_adha",
            hijriMonth = 12, hijriDay = 10, defaultDurationDays = 2,
            nameFr = "Aïd el-Adha",
            nameAr = "عيد الأضحى المبارك",
            descFr = "Fête du sacrifice célébrée le 10 Dhou al-Hijja. Date prévisionnelle soumise à confirmation officielle.",
            descAr = "عيد الأضحى المبارك يوم 10 ذو الحجة. التاريخ تقديري ويخضع للتأكيد الرسمي."
        ),
        ReligiousSpec(
            key = "hijri_new_year",
            hijriMonth = 1, hijriDay = 1, defaultDurationDays = 1,
            nameFr = "Nouvel An hégirien",
            nameAr = "رأس السنة الهجرية",
            descFr = "Premier jour de Mouharram marquant le début de l'année hégirienne. Date prévisionnelle.",
            descAr = "فاتح شهر محرم وبداية السنة الهجرية الجديدة. التاريخ تقديري."
        ),
        ReligiousSpec(
            key = "mouled",
            hijriMonth = 3, hijriDay = 12, defaultDurationDays = 1,
            nameFr = "Mouled",
            nameAr = "المولد النبوي الشريف",
            descFr = "Célébration de la naissance du Prophète Mohamed le 12 Rabi' al-Awwal. Date prévisionnelle.",
            descAr = "ذكرى مولد النبي محمد صلى الله عليه وسلم يوم 12 ربيع الأول. التاريخ تقديري."
        )
    )

    fun holidaysForYear(
        year: Int,
        method: HijriCalculationMethod,
        offsetDays: Int,
        overrides: List<HolidayOverrideEntity>
    ): List<ResolvedHoliday> {
        val overrideMap = overrides.filter { it.year == year && !it.isCustom }.associateBy { it.baseKey }
        val result = mutableListOf<ResolvedHoliday>()

        // Fixed national holidays (officially confirmed by law)
        for (spec in NATIONAL_HOLIDAYS) {
            val ov = overrideMap[spec.key]
            val start = ov?.overrideDateIso?.let(GregorianDate::parseIso)
                ?: GregorianDate(year, spec.month, spec.day)
            result.add(
                ResolvedHoliday(
                    id = "${spec.key}_$year",
                    baseKey = spec.key,
                    nameFr = ov?.nameFr?.takeIf { it.isNotBlank() } ?: spec.nameFr,
                    nameAr = ov?.nameAr?.takeIf { it.isNotBlank() } ?: spec.nameAr,
                    descriptionFr = ov?.descriptionFr?.takeIf { it.isNotBlank() } ?: spec.descFr,
                    descriptionAr = ov?.descriptionAr?.takeIf { it.isNotBlank() } ?: spec.descAr,
                    startDate = start,
                    durationDays = (ov?.durationDays ?: 1).coerceAtLeast(1),
                    type = HolidayType.NATIONAL,
                    isConfirmed = ov?.isConfirmed ?: true,
                    isCustom = false,
                    sourceNote = ov?.sourceNote ?: ""
                )
            )
        }

        // Religious holidays (default: PROVISIONAL / NOT confirmed until official announcement)
        for (spec in RELIGIOUS_HOLIDAYS) {
            val dates = HijriConverter.findGregorianDatesForHijri(
                gregorianYear = year,
                hijriMonth = spec.hijriMonth,
                hijriDay = spec.hijriDay,
                method = method,
                offsetDays = offsetDays
            )
            val ov = overrideMap[spec.key]
            if (ov?.overrideDateIso != null) {
                val parsed = GregorianDate.parseIso(ov.overrideDateIso)
                if (parsed != null) {
                    result.add(
                        ResolvedHoliday(
                            id = "${spec.key}_$year",
                            baseKey = spec.key,
                            nameFr = ov.nameFr.takeIf { it.isNotBlank() } ?: spec.nameFr,
                            nameAr = ov.nameAr.takeIf { it.isNotBlank() } ?: spec.nameAr,
                            descriptionFr = ov.descriptionFr.takeIf { it.isNotBlank() } ?: spec.descFr,
                            descriptionAr = ov.descriptionAr.takeIf { it.isNotBlank() } ?: spec.descAr,
                            startDate = parsed,
                            durationDays = ov.durationDays.coerceAtLeast(1),
                            type = HolidayType.RELIGIOUS,
                            isConfirmed = ov.isConfirmed,
                            isCustom = false,
                            sourceNote = ov.sourceNote
                        )
                    )
                    continue
                }
            }
            dates.forEachIndexed { idx, d ->
                result.add(
                    ResolvedHoliday(
                        id = if (idx == 0) "${spec.key}_$year" else "${spec.key}_${year}_$idx",
                        baseKey = spec.key,
                        nameFr = ov?.nameFr?.takeIf { it.isNotBlank() } ?: spec.nameFr,
                        nameAr = ov?.nameAr?.takeIf { it.isNotBlank() } ?: spec.nameAr,
                        descriptionFr = ov?.descriptionFr?.takeIf { it.isNotBlank() } ?: spec.descFr,
                        descriptionAr = ov?.descriptionAr?.takeIf { it.isNotBlank() } ?: spec.descAr,
                        startDate = d,
                        durationDays = (ov?.durationDays ?: spec.defaultDurationDays).coerceAtLeast(1),
                        type = HolidayType.RELIGIOUS,
                        isConfirmed = ov?.isConfirmed ?: false,
                        isCustom = false,
                        sourceNote = ov?.sourceNote ?: ""
                    )
                )
            }
        }

        // Custom exceptional holidays for this year
        overrides.filter { it.year == year && it.isCustom }.forEach { ov ->
            val start = ov.overrideDateIso?.let(GregorianDate::parseIso) ?: return@forEach
            result.add(
                ResolvedHoliday(
                    id = ov.id,
                    baseKey = ov.baseKey,
                    nameFr = ov.nameFr,
                    nameAr = ov.nameAr.ifBlank { ov.nameFr },
                    descriptionFr = ov.descriptionFr,
                    descriptionAr = ov.descriptionAr.ifBlank { ov.descriptionFr },
                    startDate = start,
                    durationDays = ov.durationDays.coerceAtLeast(1),
                    type = HolidayType.EXCEPTIONAL,
                    isConfirmed = ov.isConfirmed,
                    isCustom = true,
                    sourceNote = ov.sourceNote
                )
            )
        }

        return result.sortedBy { it.startDate }
    }

    fun holidaysAround(
        referenceDate: GregorianDate,
        method: HijriCalculationMethod,
        offsetDays: Int,
        overrides: List<HolidayOverrideEntity>
    ): List<ResolvedHoliday> {
        return (referenceDate.year - 1..referenceDate.year + 1)
            .flatMap { holidaysForYear(it, method, offsetDays, overrides) }
            .sortedBy { it.startDate }
    }

    fun nextHoliday(
        fromDate: GregorianDate,
        method: HijriCalculationMethod,
        offsetDays: Int,
        overrides: List<HolidayOverrideEntity>
    ): ResolvedHoliday? {
        return holidaysAround(fromDate, method, offsetDays, overrides)
            .firstOrNull { it.endDate >= fromDate }
    }
}

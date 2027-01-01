package com.example.core.export

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.core.date.GregorianDate
import com.example.core.date.HijriConverter
import com.example.core.holidays.HolidayType
import com.example.core.holidays.ResolvedHoliday
import com.example.core.holidays.TunisiaHolidayEngine
import com.example.core.i18n.AppStrings
import com.example.data.local.AbsenceEntity
import com.example.data.local.AppLanguage
import com.example.data.local.CalendarEventEntity
import com.example.data.local.HolidayOverrideEntity
import com.example.data.local.LeaveEntity
import com.example.data.prefs.AppSettings
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileOutputStream
import java.io.OutputStream

data class BackupBundle(
    val settings: AppSettings?,
    val events: List<CalendarEventEntity>,
    val leaves: List<LeaveEntity>,
    val absences: List<AbsenceEntity>,
    val holidayOverrides: List<HolidayOverrideEntity>
)

object ExportManager {

    fun buildJsonBackup(
        settings: AppSettings,
        events: List<CalendarEventEntity>,
        leaves: List<LeaveEntity>,
        absences: List<AbsenceEntity>,
        overrides: List<HolidayOverrideEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "Calendrier Tunisie")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("language", settings.language.name)
            put("darkMode", settings.darkMode)
            put("hijriMethod", settings.hijriMethod.name)
            put("hijriOffsetDays", settings.hijriOffsetDays)
            put("workingDays", JSONArray(settings.workingDays.sorted()))
            put("notificationsEnabled", settings.notificationsEnabled)
            put("prayerNotificationsEnabled", settings.prayerNotificationsEnabled)
            put("enabledPrayerTypes", JSONArray(settings.enabledPrayerTypes.map { it.name }))
            put("prayerNotifyMinutesBefore", settings.prayerNotifyMinutesBefore)
            put("holidayNotificationsEnabled", settings.holidayNotificationsEnabled)
            put("holidayNotifyDaysBefore", settings.holidayNotifyDaysBefore)
            put("leaveNotificationsEnabled", settings.leaveNotificationsEnabled)
            put("prayerRegionId", settings.prayerRegionId)
            put("prayerMethod", settings.prayerMethod.name)
        }
        root.put("settings", settingsObj)

        val eventsArr = JSONArray()
        events.forEach { e ->
            eventsArr.put(JSONObject().apply {
                put("id", e.id)
                put("title", e.title)
                put("description", e.description)
                put("domain", e.domain)
                put("category", e.category)
                put("dateIso", e.dateIso)
                put("startTime", e.startTime)
                put("endTime", e.endTime)
                put("isAllDay", e.isAllDay)
                put("location", e.location)
                put("notes", e.notes)
                put("reminderType", e.reminderType)
                put("customReminderMinutes", e.customReminderMinutes)
                put("recurrence", e.recurrence)
                put("createdAt", e.createdAt)
                put("updatedAt", e.updatedAt)
            })
        }
        root.put("events", eventsArr)

        val leavesArr = JSONArray()
        leaves.forEach { l ->
            leavesArr.put(JSONObject().apply {
                put("id", l.id)
                put("title", l.title)
                put("type", l.type)
                put("startDateIso", l.startDateIso)
                put("endDateIso", l.endDateIso)
                put("dayCount", l.dayCount)
                put("countWorkingDaysOnly", l.countWorkingDaysOnly)
                put("comments", l.comments)
                put("createdAt", l.createdAt)
            })
        }
        root.put("leaves", leavesArr)

        val absencesArr = JSONArray()
        absences.forEach { a ->
            absencesArr.put(JSONObject().apply {
                put("id", a.id)
                put("startDateIso", a.startDateIso)
                put("endDateIso", a.endDateIso)
                put("reason", a.reason)
                put("notes", a.notes)
                put("createdAt", a.createdAt)
            })
        }
        root.put("absences", absencesArr)

        val overridesArr = JSONArray()
        overrides.forEach { o ->
            overridesArr.put(JSONObject().apply {
                put("id", o.id)
                put("baseKey", o.baseKey)
                put("year", o.year)
                put("overrideDateIso", o.overrideDateIso ?: JSONObject.NULL)
                put("durationDays", o.durationDays)
                put("nameFr", o.nameFr)
                put("nameAr", o.nameAr)
                put("descriptionFr", o.descriptionFr)
                put("descriptionAr", o.descriptionAr)
                put("isConfirmed", o.isConfirmed)
                put("isCustom", o.isCustom)
                put("sourceNote", o.sourceNote)
            })
        }
        root.put("holidayOverrides", overridesArr)

        return root.toString(2)
    }

    fun parseJsonBackup(jsonText: String): BackupBundle {
        val root = JSONObject(jsonText)

        val parsedSettings = root.optJSONObject("settings")?.let { s ->
            val daysArr = s.optJSONArray("workingDays")
            val days = buildSet {
                if (daysArr != null) {
                    for (i in 0 until daysArr.length()) {
                        val d = daysArr.optInt(i)
                        if (d in 1..7) add(d)
                    }
                }
            }.ifEmpty { setOf(1, 2, 3, 4, 5) }

            val prayersArr = s.optJSONArray("enabledPrayerTypes")
            val enabledPrayers = if (prayersArr == null) {
                AppSettings.DEFAULT_ENABLED_PRAYERS
            } else {
                buildSet {
                    for (i in 0 until prayersArr.length()) {
                        val name = prayersArr.optString(i)
                        val pt = runCatching { com.example.core.prayer.PrayerType.valueOf(name) }.getOrNull()
                        if (pt != null && pt in AppSettings.OBLIGATORY_PRAYERS) add(pt)
                    }
                }
            }

            AppSettings(
                language = runCatching { AppLanguage.valueOf(s.optString("language", "FR")) }.getOrDefault(AppLanguage.FR),
                darkMode = s.optBoolean("darkMode", false),
                hijriMethod = runCatching {
                    com.example.core.date.HijriCalculationMethod.valueOf(s.optString("hijriMethod", "TUNISIA_VISIBILITY"))
                }.getOrDefault(com.example.core.date.HijriCalculationMethod.TUNISIA_VISIBILITY),
                hijriOffsetDays = s.optInt("hijriOffsetDays", 0).coerceIn(-2, 2),
                workingDays = days,
                notificationsEnabled = s.optBoolean("notificationsEnabled", true),
                prayerNotificationsEnabled = s.optBoolean("prayerNotificationsEnabled", true),
                enabledPrayerTypes = enabledPrayers,
                prayerNotifyMinutesBefore = s.optInt("prayerNotifyMinutesBefore", 0).coerceIn(0, 60),
                holidayNotificationsEnabled = s.optBoolean("holidayNotificationsEnabled", true),
                holidayNotifyDaysBefore = s.optInt("holidayNotifyDaysBefore", 1).coerceIn(0, 14),
                leaveNotificationsEnabled = s.optBoolean("leaveNotificationsEnabled", true),
                prayerRegionId = s.optString("prayerRegionId", "tunis").ifBlank { "tunis" },
                prayerMethod = runCatching {
                    com.example.core.prayer.PrayerCalculationMethod.valueOf(s.optString("prayerMethod", "TUNISIA_MINISTRY"))
                }.getOrDefault(com.example.core.prayer.PrayerCalculationMethod.TUNISIA_MINISTRY)
            )
        }

        val events = mutableListOf<CalendarEventEntity>()
        root.optJSONArray("events")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val dateIso = o.optString("dateIso")
                if (GregorianDate.parseIso(dateIso) == null) continue
                events.add(
                    CalendarEventEntity(
                        id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        title = o.optString("title"),
                        description = o.optString("description"),
                        domain = o.optString("domain", "PERSONAL"),
                        category = o.optString("category", "PERSONAL"),
                        dateIso = dateIso,
                        startTime = o.optString("startTime"),
                        endTime = o.optString("endTime"),
                        isAllDay = o.optBoolean("isAllDay", true),
                        location = o.optString("location"),
                        notes = o.optString("notes"),
                        reminderType = o.optString("reminderType", "NONE"),
                        customReminderMinutes = o.optInt("customReminderMinutes", 60),
                        recurrence = o.optString("recurrence", "NONE"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val leaves = mutableListOf<LeaveEntity>()
        root.optJSONArray("leaves")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sIso = o.optString("startDateIso")
                val eIso = o.optString("endDateIso")
                if (GregorianDate.parseIso(sIso) == null || GregorianDate.parseIso(eIso) == null) continue
                leaves.add(
                    LeaveEntity(
                        id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        title = o.optString("title"),
                        type = o.optString("type", "ANNUAL"),
                        startDateIso = sIso,
                        endDateIso = eIso,
                        dayCount = o.optInt("dayCount", 1),
                        countWorkingDaysOnly = o.optBoolean("countWorkingDaysOnly", true),
                        comments = o.optString("comments"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val absences = mutableListOf<AbsenceEntity>()
        root.optJSONArray("absences")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sIso = o.optString("startDateIso")
                val eIso = o.optString("endDateIso")
                if (GregorianDate.parseIso(sIso) == null || GregorianDate.parseIso(eIso) == null) continue
                absences.add(
                    AbsenceEntity(
                        id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        startDateIso = sIso,
                        endDateIso = eIso,
                        reason = o.optString("reason"),
                        notes = o.optString("notes"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val overrides = mutableListOf<HolidayOverrideEntity>()
        root.optJSONArray("holidayOverrides")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val overrideDate = if (o.isNull("overrideDateIso")) null else o.optString("overrideDateIso").ifBlank { null }
                overrides.add(
                    HolidayOverrideEntity(
                        id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                        baseKey = o.optString("baseKey"),
                        year = o.optInt("year"),
                        overrideDateIso = overrideDate,
                        durationDays = o.optInt("durationDays", 1).coerceAtLeast(1),
                        nameFr = o.optString("nameFr"),
                        nameAr = o.optString("nameAr"),
                        descriptionFr = o.optString("descriptionFr"),
                        descriptionAr = o.optString("descriptionAr"),
                        isConfirmed = o.optBoolean("isConfirmed", false),
                        isCustom = o.optBoolean("isCustom", false),
                        sourceNote = o.optString("sourceNote")
                    )
                )
            }
        }

        return BackupBundle(parsedSettings, events, leaves, absences, overrides)
    }

    fun buildIcsExport(
        events: List<CalendarEventEntity>,
        holidays: List<ResolvedHoliday>,
        leaves: List<LeaveEntity>,
        isArabic: Boolean
    ): String {
        val sb = StringBuilder()
        sb.appendLine("BEGIN:VCALENDAR")
        sb.appendLine("VERSION:2.0")
        sb.appendLine("PRODID:-//Calendrier Tunisie//FR-AR//TN")
        sb.appendLine("CALSCALE:GREGORIAN")
        sb.appendLine("X-WR-TIMEZONE:Africa/Tunis")
        sb.appendLine("X-WR-CALNAME:Calendrier Tunisie")

        holidays.forEach { h ->
            val start = h.startDate.formatIso().replace("-", "")
            val end = h.endDate.plusDays(1).formatIso().replace("-", "")
            val status = if (h.isConfirmed) {
                AppStrings.t(isArabic, "Officiel", "رسمي")
            } else {
                AppStrings.t(isArabic, "Prévisionnel", "تقديري")
            }
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:${h.id}@calendrier-tunisie.local")
            sb.appendLine("DTSTART;VALUE=DATE:$start")
            sb.appendLine("DTEND;VALUE=DATE:$end")
            sb.appendLine("SUMMARY:${escapeIcs(h.displayName(isArabic))} ($status)")
            sb.appendLine("DESCRIPTION:${escapeIcs(h.displayDescription(isArabic))}")
            sb.appendLine("END:VEVENT")
        }

        events.forEach { e ->
            val d = e.date ?: return@forEach
            val dateStr = d.formatIso().replace("-", "")
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:${e.id}@calendrier-tunisie.local")
            if (e.isAllDay || e.startTime.isBlank()) {
                val endStr = d.plusDays(1).formatIso().replace("-", "")
                sb.appendLine("DTSTART;VALUE=DATE:$dateStr")
                sb.appendLine("DTEND;VALUE=DATE:$endStr")
            } else {
                val st = e.startTime.replace(":", "").padEnd(4, '0') + "00"
                val et = (e.endTime.ifBlank { e.startTime }).replace(":", "").padEnd(4, '0') + "00"
                sb.appendLine("DTSTART;TZID=Africa/Tunis:${dateStr}T$st")
                sb.appendLine("DTEND;TZID=Africa/Tunis:${dateStr}T$et")
            }
            sb.appendLine("SUMMARY:${escapeIcs(e.title)}")
            if (e.description.isNotBlank() || e.notes.isNotBlank()) {
                sb.appendLine("DESCRIPTION:${escapeIcs(listOf(e.description, e.notes).filter { it.isNotBlank() }.joinToString("\\n"))}")
            }
            if (e.location.isNotBlank()) sb.appendLine("LOCATION:${escapeIcs(e.location)}")
            when (e.recurrenceEnum) {
                com.example.data.local.RecurrenceType.DAILY -> sb.appendLine("RRULE:FREQ=DAILY")
                com.example.data.local.RecurrenceType.WEEKLY -> sb.appendLine("RRULE:FREQ=WEEKLY")
                com.example.data.local.RecurrenceType.MONTHLY -> sb.appendLine("RRULE:FREQ=MONTHLY")
                com.example.data.local.RecurrenceType.YEARLY -> sb.appendLine("RRULE:FREQ=YEARLY")
                else -> {}
            }
            sb.appendLine("END:VEVENT")
        }

        leaves.forEach { l ->
            val s = l.startDate ?: return@forEach
            val e = l.endDate ?: s
            val label = l.title.ifBlank { AppStrings.leaveTypeLabel(l.typeEnum, isArabic) }
            sb.appendLine("BEGIN:VEVENT")
            sb.appendLine("UID:leave_${l.id}@calendrier-tunisie.local")
            sb.appendLine("DTSTART;VALUE=DATE:${s.formatIso().replace("-", "")}")
            sb.appendLine("DTEND;VALUE=DATE:${e.plusDays(1).formatIso().replace("-", "")}")
            sb.appendLine("SUMMARY:${escapeIcs(label)}")
            if (l.comments.isNotBlank()) sb.appendLine("DESCRIPTION:${escapeIcs(l.comments)}")
            sb.appendLine("END:VEVENT")
        }

        sb.appendLine("END:VCALENDAR")
        return sb.toString()
    }

    private fun escapeIcs(text: String): String =
        text.replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace("\n", "\\n")

    fun writeMonthlyPdf(
        output: OutputStream,
        year: Int,
        month: Int,
        settings: AppSettings,
        events: List<CalendarEventEntity>,
        holidays: List<ResolvedHoliday>
    ) {
        val doc = createMonthlyPdfDocument(year, month, settings, events, holidays)
        doc.writeTo(output)
        doc.close()
    }

    fun printCalendar(
        context: Context,
        jobName: String,
        year: Int,
        month: Int?, // null = annual overview (12 pages)
        settings: AppSettings,
        events: List<CalendarEventEntity>,
        overrides: List<HolidayOverrideEntity>
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            private var pdfDoc: PdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                val pageCount = if (month == null) 12 else 1
                pdfDoc = PdfDocument()
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pageCount)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = pdfDoc ?: PdfDocument()
                val yearHolidays = TunisiaHolidayEngine.holidaysForYear(
                    year, settings.hijriMethod, settings.hijriOffsetDays, overrides
                )
                val months = if (month == null) (1..12) else (month..month)
                months.forEachIndexed { idx, m ->
                    drawMonthPage(doc, idx + 1, year, m, settings, events, yearHolidays)
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { doc.writeTo(it) }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                } finally {
                    doc.close()
                    pdfDoc = null
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4.asLandscape())
            .build()
        printManager.print(jobName, adapter, attrs)
    }

    private fun createMonthlyPdfDocument(
        year: Int,
        month: Int,
        settings: AppSettings,
        events: List<CalendarEventEntity>,
        holidays: List<ResolvedHoliday>
    ): PdfDocument {
        val doc = PdfDocument()
        drawMonthPage(doc, 1, year, month, settings, events, holidays)
        return doc
    }

    private fun drawMonthPage(
        doc: PdfDocument,
        pageNumber: Int,
        year: Int,
        month: Int,
        settings: AppSettings,
        events: List<CalendarEventEntity>,
        holidays: List<ResolvedHoliday>
    ) {
        val isArabic = settings.isArabic
        // A4 Landscape in points (72 dpi)
        val width = 842
        val height = 595
        val pageInfo = PdfDocument.PageInfo.Builder(width, height, pageNumber).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val navy = Color.rgb(15, 37, 71)
        val gold = Color.rgb(184, 134, 11)
        val crimson = Color.rgb(200, 16, 46)
        val softBlue = Color.rgb(230, 240, 250)
        val borderColor = Color.rgb(208, 219, 232)
        val slate = Color.rgb(71, 85, 105)
        val restBg = Color.rgb(241, 245, 249)

        val bgPaint = Paint().apply { color = Color.WHITE }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Header band
        val headerPaint = Paint().apply { color = navy }
        canvas.drawRect(0f, 0f, width.toFloat(), 74f, headerPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(212, 175, 55)
            textSize = 12f
        }
        val monthTitle = "${AppStrings.monthName(month, isArabic)} $year"
        val firstDay = GregorianDate(year, month, 1)
        val lastDay = GregorianDate(year, month, GregorianDate.daysInMonth(year, month))
        val hStart = HijriConverter.gregorianToHijri(firstDay, settings.hijriMethod, settings.hijriOffsetDays)
        val hEnd = HijriConverter.gregorianToHijri(lastDay, settings.hijriMethod, settings.hijriOffsetDays)
        val hijriRange = if (hStart.month == hEnd.month) {
            "${AppStrings.hijriMonthName(hStart.month, isArabic)} ${hStart.year}"
        } else {
            "${AppStrings.hijriMonthName(hStart.month, isArabic)} / ${AppStrings.hijriMonthName(hEnd.month, isArabic)} ${hEnd.year}"
        }

        canvas.drawText(monthTitle, 28f, 36f, titlePaint)
        canvas.drawText("Calendrier Tunisie – التقويم التونسي  •  $hijriRange", 28f, 56f, subPaint)

        val marginX = 24f
        val gridTop = 104f
        val gridBottom = height - 86f
        val cellW = (width - marginX * 2f) / 7f

        // Weekday header
        val dowBg = Paint().apply { color = softBlue }
        val dowText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for (i in 0 until 7) {
            val left = marginX + i * cellW
            canvas.drawRect(left, 80f, left + cellW, gridTop - 2f, dowBg)
            canvas.drawText(
                AppStrings.weekdayShort(i + 1, isArabic),
                left + cellW / 2f,
                96f,
                dowText
            )
        }

        val startOffset = firstDay.dayOfWeek - 1 // 0..6 (Monday first)
        val daysCount = GregorianDate.daysInMonth(year, month)
        val rows = ((startOffset + daysCount + 6) / 7).coerceAtLeast(5)
        val cellH = (gridBottom - gridTop) / rows

        val borderPaint = Paint().apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val dayNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val hijriPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 7.5f
        }

        for (day in 1..daysCount) {
            val slot = startOffset + (day - 1)
            val row = slot / 7
            val col = slot % 7
            val left = marginX + col * cellW
            val top = gridTop + row * cellH
            val rect = RectF(left, top, left + cellW, top + cellH)
            val date = GregorianDate(year, month, day)
            val hijri = HijriConverter.gregorianToHijri(date, settings.hijriMethod, settings.hijriOffsetDays)
            val dayHolidays = holidays.filter { it.covers(date) }
            val dayEvents = events.filter { it.occursOn(date) }

            val fill = when {
                dayHolidays.any { it.type == HolidayType.RELIGIOUS } -> Color.rgb(251, 244, 225)
                dayHolidays.isNotEmpty() -> Color.rgb(253, 236, 238)
                date.dayOfWeek !in settings.workingDays -> restBg
                else -> Color.WHITE
            }
            canvas.drawRect(rect, Paint().apply { color = fill })
            canvas.drawRect(rect, borderPaint)

            dayNumPaint.color = if (dayHolidays.isNotEmpty()) crimson else navy
            canvas.drawText(day.toString(), left + 6f, top + 16f, dayNumPaint)

            val hLabel = if (hijri.day == 1) {
                "1 ${AppStrings.hijriMonthName(hijri.month, isArabic).take(6)}"
            } else {
                "${hijri.day}"
            }
            canvas.drawText(hLabel, left + cellW - 5f, top + 14f, hijriPaint)

            var yCursor = top + 29f
            dayHolidays.take(1).forEach { h ->
                itemPaint.color = if (h.type == HolidayType.RELIGIOUS) gold else crimson
                canvas.drawText(h.displayName(isArabic).take(18), left + 5f, yCursor, itemPaint)
                yCursor += 10f
            }
            dayEvents.take(2).forEach { ev ->
                if (yCursor < top + cellH - 6f) {
                    itemPaint.color = navy
                    canvas.drawText("• ${ev.title.take(16)}", left + 5f, yCursor, itemPaint)
                    yCursor += 10f
                }
            }
        }

        // Footer legend
        val monthHolidays = holidays.filter {
            (it.startDate.year == year && it.startDate.month == month) ||
                (it.endDate.year == year && it.endDate.month == month)
        }
        val footerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = navy
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = slate
            textSize = 9.5f
        }
        canvas.drawText(
            AppStrings.t(isArabic, "Jours fériés du mois :", "الأعياد والعطل خلال الشهر :"),
            marginX,
            height - 62f,
            footerTitlePaint
        )
        val summary = if (monthHolidays.isEmpty()) {
            AppStrings.t(isArabic, "Aucun jour férié ce mois-ci.", "لا توجد عطل رسمية في هذا الشهر.")
        } else {
            monthHolidays.joinToString("   |   ") { h ->
                val tag = if (h.isConfirmed) "" else " (${AppStrings.t(isArabic, "prév.", "تقديري")})"
                "${h.startDate.day}/$month ${h.displayName(isArabic)}$tag"
            }
        }
        canvas.drawText(summary.take(140), marginX, height - 46f, footerTextPaint)
        canvas.drawText(
            AppStrings.t(
                isArabic,
                "Fuseau horaire : Africa/Tunis • Stockage local hors ligne • Dates religieuses soumises à confirmation officielle.",
                "التوقيت: Africa/Tunis • تخزين محلي دون إنترنت • التواريخ الدينية خاضعة للتأكيد الرسمي."
            ),
            marginX,
            height - 22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(120, 134, 154); textSize = 8.5f }
        )

        doc.finishPage(page)
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.date.GregorianDate
import com.example.core.date.HijriConverter
import com.example.core.holidays.HolidayType
import com.example.core.holidays.ResolvedHoliday
import com.example.core.i18n.AppStrings
import com.example.data.local.AbsenceEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.LeaveEntity
import com.example.data.prefs.AppSettings
import com.example.ui.theme.LocalExtendedColors

@Composable
fun MonthCalendarCard(
    year: Int,
    month: Int,
    today: GregorianDate,
    selectedDate: GregorianDate,
    settings: AppSettings,
    holidays: List<ResolvedHoliday>,
    events: List<CalendarEventEntity>,
    leaves: List<LeaveEntity>,
    absences: List<AbsenceEntity>,
    onSelectDate: (GregorianDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = settings.isArabic
    val ext = LocalExtendedColors.current

    val firstDay = remember(year, month) { GregorianDate(year, month, 1) }
    val daysInMonth = remember(year, month) { GregorianDate.daysInMonth(year, month) }
    val lastDay = remember(year, month) { GregorianDate(year, month, daysInMonth) }
    val hijriRange = remember(year, month, settings.hijriMethod, settings.hijriOffsetDays, isArabic) {
        val h1 = HijriConverter.gregorianToHijri(firstDay, settings.hijriMethod, settings.hijriOffsetDays)
        val h2 = HijriConverter.gregorianToHijri(lastDay, settings.hijriMethod, settings.hijriOffsetDays)
        if (h1.month == h2.month && h1.year == h2.year) {
            "${AppStrings.hijriMonthName(h1.month, isArabic)} ${h1.year}"
        } else if (h1.year == h2.year) {
            "${AppStrings.hijriMonthName(h1.month, isArabic)} / ${AppStrings.hijriMonthName(h2.month, isArabic)} ${h1.year}"
        } else {
            "${AppStrings.hijriMonthName(h1.month, isArabic)} ${h1.year} / ${AppStrings.hijriMonthName(h2.month, isArabic)} ${h2.year}"
        }
    }

    val startOffset = firstDay.dayOfWeek - 1 // Monday=0 .. Sunday=6
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevMonth,
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = AppStrings.t(isArabic, "Mois précédent", "الشهر السابق")
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${AppStrings.monthName(month, isArabic)} $year",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = hijriRange,
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.gold,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = AppStrings.t(isArabic, "Mois suivant", "الشهر التالي")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Legend dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(ext.nationalHoliday, AppStrings.t(isArabic, "National", "وطني"))
                    LegendDot(ext.gold, AppStrings.t(isArabic, "Religieux", "ديني"))
                    LegendDot(ext.leave, AppStrings.t(isArabic, "Congé", "عطلة"))
                }
                TextButton(
                    onClick = onToday,
                    modifier = Modifier.testTag("calendar_today_button")
                ) {
                    Icon(Icons.Outlined.Today, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = AppStrings.t(isArabic, "Aujourd'hui", "اليوم"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Weekday row
            Row(modifier = Modifier.fillMaxWidth()) {
                for (dow in 1..7) {
                    val isRest = dow !in settings.workingDays
                    Text(
                        text = AppStrings.weekdayShort(dow, isArabic).take(3),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isRest) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Weeks grid
            val rowCount = totalCells / 7
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (col in 0 until 7) {
                        val idx = row * 7 + col
                        val dayNum = idx - startOffset + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = GregorianDate(year, month, dayNum)
                            val hijri = HijriConverter.gregorianToHijri(
                                date, settings.hijriMethod, settings.hijriOffsetDays
                            )
                            val dayHolidays = holidays.filter { it.covers(date) }
                            val dayEvents = events.filter { it.occursOn(date) }
                            val hasLeave = leaves.any { it.covers(date) }
                            val hasAbsence = absences.any { it.covers(date) }
                            val isToday = date == today
                            val isSelected = date == selectedDate
                            val isRest = date.dayOfWeek !in settings.workingDays

                            DayCell(
                                dayNum = dayNum,
                                hijriDay = hijri.day,
                                isToday = isToday,
                                isSelected = isSelected,
                                isRestDay = isRest,
                                holidays = dayHolidays,
                                events = dayEvents,
                                hasLeave = hasLeave,
                                hasAbsence = hasAbsence,
                                onClick = { onSelectDate(date) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f).height(54.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    dayNum: Int,
    hijriDay: Int,
    isToday: Boolean,
    isSelected: Boolean,
    isRestDay: Boolean,
    holidays: List<ResolvedHoliday>,
    events: List<CalendarEventEntity>,
    hasLeave: Boolean,
    hasAbsence: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val hasReligious = holidays.any { it.type == HolidayType.RELIGIOUS }
    val hasNational = holidays.any { it.type == HolidayType.NATIONAL || it.type == HolidayType.EXCEPTIONAL }

    val bg = when {
        isSelected -> MaterialTheme.colorScheme.primary
        hasReligious -> ext.goldContainer
        hasNational -> ext.nationalHolidayContainer
        hasLeave -> ext.leaveContainer
        hasAbsence -> ext.absenceContainer
        isRestDay -> ext.restDayBg
        else -> Color.Transparent
    }

    val borderStroke = when {
        isToday && !isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        hasReligious && !isSelected -> BorderStroke(1.dp, ext.gold.copy(alpha = 0.5f))
        hasNational && !isSelected -> BorderStroke(1.dp, ext.nationalHoliday.copy(alpha = 0.4f))
        else -> null
    }

    val mainTextColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        hasReligious -> ext.onGoldContainer
        hasNational -> ext.nationalHoliday
        isToday -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val hijriColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
        hijriDay == 1 -> ext.gold
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    }

    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .then(if (borderStroke != null) Modifier.border(borderStroke, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = dayNum.toString(),
                fontSize = 14.sp,
                fontWeight = if (isToday || isSelected || holidays.isNotEmpty()) FontWeight.Bold else FontWeight.Medium,
                color = mainTextColor
            )
            Text(
                text = hijriDay.toString(),
                fontSize = 10.sp,
                fontWeight = if (hijriDay == 1) FontWeight.Bold else FontWeight.Normal,
                color = hijriColor
            )
            // Indicator dots row
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(6.dp)
            ) {
                if (holidays.isNotEmpty()) {
                    val c = if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else if (hasReligious) ext.gold else ext.nationalHoliday
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(c))
                }
                events.take(3).forEach { ev ->
                    val c = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    else categoryColor(ev.categoryEnum)
                    Box(modifier = Modifier.size(4.5.dp).clip(CircleShape).background(c))
                }
                if (hasLeave) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else ext.leave)
                    )
                }
                if (hasAbsence) {
                    Box(
                        modifier = Modifier
                            .size(4.5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else ext.absence)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun WeekCalendarList(
    selectedDate: GregorianDate,
    today: GregorianDate,
    settings: AppSettings,
    holidays: List<ResolvedHoliday>,
    events: List<CalendarEventEntity>,
    leaves: List<LeaveEntity>,
    absences: List<AbsenceEntity>,
    onSelectDate: (GregorianDate) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = settings.isArabic
    val ext = LocalExtendedColors.current
    val monday = selectedDate.plusDays(-(selectedDate.dayOfWeek - 1))
    val weekDays = (0..6).map { monday.plusDays(it) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevWeek) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                }
                Text(
                    text = "${AppStrings.formatGregorianMedium(weekDays.first(), isArabic)} – ${AppStrings.formatGregorianMedium(weekDays.last(), isArabic)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = onNextWeek) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        weekDays.forEach { day ->
            val hijri = HijriConverter.gregorianToHijri(day, settings.hijriMethod, settings.hijriOffsetDays)
            val dayHolidays = holidays.filter { it.covers(day) }
            val dayEvents = events.filter { it.occursOn(day) }
            val dayLeaves = leaves.filter { it.covers(day) }
            val dayAbsences = absences.filter { it.covers(day) }
            val isToday = day == today
            val isSelected = day == selectedDate
            val isRest = day.dayOfWeek !in settings.workingDays

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (isRest) ext.restDayBg else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected || isToday) 1.5.dp else 1.dp,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isToday -> ext.gold
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                onClick = { onSelectDate(day) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.width(64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = AppStrings.weekdayShort(day.dayOfWeek, isArabic),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = day.day.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${hijri.day} ${AppStrings.hijriMonthName(hijri.month, isArabic).take(6)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.gold,
                            maxLines = 1
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        dayHolidays.forEach { h ->
                            val c = if (h.type == HolidayType.RELIGIOUS) ext.gold else ext.nationalHoliday
                            val bg = if (h.type == HolidayType.RELIGIOUS) ext.goldContainer else ext.nationalHolidayContainer
                            Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = h.displayName(isArabic),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!h.isConfirmed) {
                                        Text(
                                            text = "• ${AppStrings.t(isArabic, "Prév.", "تقديري")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c
                                        )
                                    }
                                }
                            }
                        }
                        dayEvents.forEach { ev ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor(ev.categoryEnum))
                                )
                                Text(
                                    text = if (ev.startTime.isNotBlank() && !ev.isAllDay) "${ev.startTime}  ${ev.title}" else ev.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        dayLeaves.forEach { l ->
                            Text(
                                text = "● ${l.title.ifBlank { AppStrings.leaveTypeLabel(l.typeEnum, isArabic) }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.leave,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        dayAbsences.forEach { a ->
                            Text(
                                text = "● ${a.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.absence,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (dayHolidays.isEmpty() && dayEvents.isEmpty() && dayLeaves.isEmpty() && dayAbsences.isEmpty()) {
                            Text(
                                text = if (isRest) AppStrings.t(isArabic, "Jour de repos", "يوم راحة")
                                else AppStrings.t(isArabic, "Aucun événement", "لا توجد أحداث"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnnualCalendarGrid(
    year: Int,
    today: GregorianDate,
    settings: AppSettings,
    holidays: List<ResolvedHoliday>,
    events: List<CalendarEventEntity>,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = settings.isArabic
    val ext = LocalExtendedColors.current

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevYear) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
                }
                Text(
                    text = "$year",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = onNextYear) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                }
            }
        }

        val months = (1..12).chunked(2)
        months.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { m ->
                    val first = GregorianDate(year, m, 1)
                    val days = GregorianDate.daysInMonth(year, m)
                    val offset = first.dayOfWeek - 1
                    val monthHolidays = holidays.filter {
                        (it.startDate.year == year && it.startDate.month == m) ||
                            (it.endDate.year == year && it.endDate.month == m)
                    }
                    val monthEventsCount = (1..days).count { d ->
                        val date = GregorianDate(year, m, d)
                        events.any { it.occursOn(date) }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (year == today.year && m == today.month) 1.5.dp else 1.dp,
                            if (year == today.year && m == today.month) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        onClick = { onSelectMonth(m) }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppStrings.monthName(m, isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (monthEventsCount > 0) {
                                    Text(
                                        text = "$monthEventsCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            val rows = ((offset + days + 6) / 7)
                            for (r in 0 until rows) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    for (c in 0 until 7) {
                                        val d = r * 7 + c - offset + 1
                                        if (d in 1..days) {
                                            val date = GregorianDate(year, m, d)
                                            val h = holidays.firstOrNull { it.covers(date) }
                                            val isToday = date == today
                                            val dotBg = when {
                                                isToday -> MaterialTheme.colorScheme.primary
                                                h?.type == HolidayType.RELIGIOUS -> ext.goldContainer
                                                h != null -> ext.nationalHolidayContainer
                                                else -> Color.Transparent
                                            }
                                            val fg = when {
                                                isToday -> MaterialTheme.colorScheme.onPrimary
                                                h?.type == HolidayType.RELIGIOUS -> ext.onGoldContainer
                                                h != null -> ext.nationalHoliday
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(18.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(dotBg),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = d.toString(),
                                                    fontSize = 9.sp,
                                                    color = fg,
                                                    fontWeight = if (h != null || isToday) FontWeight.Bold else FontWeight.Normal
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.weight(1f).height(18.dp))
                                        }
                                    }
                                }
                            }
                            if (monthHolidays.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = monthHolidays.joinToString(" • ") { "${it.startDate.day} ${it.displayName(isArabic).take(12)}" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.gold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

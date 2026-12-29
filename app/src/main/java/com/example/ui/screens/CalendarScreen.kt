package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.date.GregorianDate
import com.example.core.date.HijriConverter
import com.example.core.holidays.HolidayType
import com.example.core.i18n.AppStrings
import com.example.data.local.CalendarEventEntity
import com.example.ui.CalendarViewMode
import com.example.ui.MainUiState
import com.example.ui.components.AbsenceBadgeIcon
import com.example.ui.components.AnnualCalendarGrid
import com.example.ui.components.HolidayListCard
import com.example.ui.components.HolidayStatusPill
import com.example.ui.components.MonthCalendarCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeekCalendarList
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.leaveColor
import com.example.ui.theme.LocalExtendedColors

@Composable
fun CalendarScreen(
    state: MainUiState,
    onSetViewMode: (CalendarViewMode) -> Unit,
    onSelectDate: (GregorianDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onPrevYear: () -> Unit,
    onNextYear: () -> Unit,
    onJumpToMonth: (Int) -> Unit,
    onToday: () -> Unit,
    onAddEventOnDate: (GregorianDate) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onPrint: (Int, Int?) -> Unit,
    onOpenRegionPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = state.settings.isArabic
    val ext = LocalExtendedColors.current
    val selected = state.selectedDate
    val selectedHijri = remember(selected, state.settings.hijriMethod, state.settings.hijriOffsetDays) {
        HijriConverter.gregorianToHijri(selected, state.settings.hijriMethod, state.settings.hijriOffsetDays)
    }
    val selectedPrayers = remember(selected, state.settings.prayerRegionId, state.settings.prayerMethod) {
        val region = com.example.core.prayer.PrayerTimesEngine.regionById(state.settings.prayerRegionId)
        com.example.core.prayer.PrayerTimesEngine.calculate(selected, region, state.settings.prayerMethod)
    }
    val yearHolidays = state.holidaysForDisplayedYear
    val selectedHolidays = state.holidaysAroundSelected.filter { it.covers(selected) }
    val selectedEvents = state.events.filter { it.occursOn(selected) }
    val selectedLeaves = state.leaves.filter { it.covers(selected) }
    val selectedAbsences = state.absences.filter { it.covers(selected) }
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = AppStrings.t(isArabic, "Calendrier", "التقويم"),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row {
                        IconButton(
                            onClick = onToday,
                            modifier = Modifier.testTag("cal_screen_today")
                        ) {
                            Icon(
                                Icons.Outlined.Today,
                                contentDescription = AppStrings.t(isArabic, "Aujourd'hui", "اليوم")
                            )
                        }
                        IconButton(
                            onClick = {
                                val targetMonth = if (state.calendarViewMode == CalendarViewMode.YEAR) null else state.displayedMonth
                                onPrint(state.displayedYear, targetMonth)
                            },
                            modifier = Modifier.testTag("cal_screen_print")
                        ) {
                            Icon(
                                Icons.Outlined.Print,
                                contentDescription = AppStrings.t(isArabic, "Imprimer", "طباعة")
                            )
                        }
                    }
                }
            }

            // View Mode Segmented Switcher (Month / Week / Year)
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = listOf(
                        CalendarViewMode.MONTH to AppStrings.t(isArabic, "Mois", "شهري"),
                        CalendarViewMode.WEEK to AppStrings.t(isArabic, "Semaine", "أسبوعي"),
                        CalendarViewMode.YEAR to AppStrings.t(isArabic, "Année", "سنوي")
                    )
                    modes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = state.calendarViewMode == mode,
                            onClick = { onSetViewMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            modifier = Modifier.testTag("calendar_mode_${mode.name.lowercase()}")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            // Main Calendar View
            item {
                when (state.calendarViewMode) {
                    CalendarViewMode.MONTH -> MonthCalendarCard(
                        year = state.displayedYear,
                        month = state.displayedMonth,
                        today = state.today,
                        selectedDate = selected,
                        settings = state.settings,
                        holidays = yearHolidays,
                        events = state.events,
                        leaves = state.leaves,
                        absences = state.absences,
                        onSelectDate = onSelectDate,
                        onPrevMonth = onPrevMonth,
                        onNextMonth = onNextMonth,
                        onToday = onToday
                    )
                    CalendarViewMode.WEEK -> WeekCalendarList(
                        selectedDate = selected,
                        today = state.today,
                        settings = state.settings,
                        holidays = state.holidaysAroundSelected,
                        events = state.events,
                        leaves = state.leaves,
                        absences = state.absences,
                        onSelectDate = onSelectDate,
                        onPrevWeek = onPrevWeek,
                        onNextWeek = onNextWeek
                    )
                    CalendarViewMode.YEAR -> AnnualCalendarGrid(
                        year = state.displayedYear,
                        today = state.today,
                        settings = state.settings,
                        holidays = yearHolidays,
                        events = state.events,
                        onPrevYear = onPrevYear,
                        onNextYear = onNextYear,
                        onSelectMonth = onJumpToMonth
                    )
                }
            }

            // Selected Date Detail Panel
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.formatGregorianFull(selected, isArabic),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppStrings.formatHijriFull(selectedHijri, isArabic),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ext.gold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Button(
                                onClick = { onAddEventOnDate(selected) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("add_event_selected_date")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(isArabic, "Ajouter", "إضافة"))
                            }
                        }

                        com.example.ui.components.CompactPrayerTimesStrip(
                            prayerTimes = selectedPrayers,
                            isArabic = isArabic,
                            onSelectRegionClick = onOpenRegionPicker
                        )

                        selectedHolidays.forEach { h ->
                            val isRel = h.type == HolidayType.RELIGIOUS
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isRel) ext.goldContainer else ext.nationalHolidayContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = h.displayName(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isRel) ext.onGoldContainer else ext.nationalHoliday,
                                            modifier = Modifier.weight(1f)
                                        )
                                        HolidayStatusPill(isConfirmed = h.isConfirmed, isArabic = isArabic)
                                    }
                                    Text(
                                        text = h.displayDescription(isArabic),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        selectedLeaves.forEach { l ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.leaveContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(leaveColor(l.typeEnum))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = l.title.ifBlank { AppStrings.leaveTypeLabel(l.typeEnum, isArabic) },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ext.leave
                                        )
                                        Text(
                                            text = "${l.startDateIso} → ${l.endDateIso} (${l.dayCount} j)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        selectedAbsences.forEach { a ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ext.absenceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AbsenceBadgeIcon()
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = a.reason,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${a.startDateIso} → ${a.endDateIso}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        selectedEvents.forEach { ev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(categoryColor(ev.categoryEnum).copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            categoryIcon(ev.categoryEnum),
                                            contentDescription = null,
                                            tint = categoryColor(ev.categoryEnum),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ev.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(AppStrings.categoryLabel(ev.categoryEnum, isArabic))
                                                if (!ev.isAllDay && ev.startTime.isNotBlank()) {
                                                    append(" • ${ev.startTime}")
                                                    if (ev.endTime.isNotBlank()) append("-${ev.endTime}")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onEditEvent(ev) }) {
                                        Icon(
                                            Icons.Outlined.Edit,
                                            contentDescription = AppStrings.t(isArabic, "Modifier", "تعديل"),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteEvent(ev.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = AppStrings.t(isArabic, "Supprimer", "حذف"),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedHolidays.isEmpty() && selectedEvents.isEmpty() && selectedLeaves.isEmpty() && selectedAbsences.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Event,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = AppStrings.t(
                                        isArabic,
                                        "Aucun événement ce jour-là.",
                                        "لا توجد أحداث مسجلة في هذا اليوم."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Annual Holidays List
            item {
                SectionHeader(
                    title = AppStrings.t(
                        isArabic,
                        "Jours fériés en Tunisie (${state.displayedYear})",
                        "الأعياد والعطل في تونس (${state.displayedYear})"
                    )
                )
            }
            items(yearHolidays.size) { i ->
                val h = yearHolidays[i]
                HolidayListCard(
                    holiday = h,
                    isArabic = isArabic,
                    onClick = { onSelectDate(h.startDate) }
                )
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}

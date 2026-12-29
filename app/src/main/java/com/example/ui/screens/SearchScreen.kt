package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.date.GregorianDate
import com.example.core.date.HijriConverter
import com.example.core.i18n.AppStrings
import com.example.data.local.CalendarEventEntity
import com.example.data.local.EventCategory
import com.example.data.local.EventDomain
import com.example.data.local.ReminderType
import com.example.ui.MainUiState
import com.example.ui.SearchFilter
import com.example.ui.components.AbsenceBadgeIcon
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HolidayListCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalExtendedColors

@Composable
fun SearchScreen(
    state: MainUiState,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onSelectDate: (GregorianDate) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = state.settings.isArabic
    val ext = LocalExtendedColors.current
    val q = state.searchQuery.trim().lowercase()

    val holidays = remember(state.holidaysAroundToday, q, state.searchFilter, state.displayedYear, state.settings.hijriMethod, state.settings.hijriOffsetDays) {
        if (state.searchFilter != SearchFilter.ALL && state.searchFilter != SearchFilter.HOLIDAYS) {
            emptyList()
        } else {
            val pool = if (q.isEmpty()) state.holidaysForDisplayedYear else state.holidaysAroundToday
            pool.filter { h ->
                if (q.isEmpty()) true else {
                    val hijri = HijriConverter.gregorianToHijri(h.startDate, state.settings.hijriMethod, state.settings.hijriOffsetDays)
                    h.nameFr.lowercase().contains(q) ||
                        h.nameAr.lowercase().contains(q) ||
                        h.descriptionFr.lowercase().contains(q) ||
                        h.descriptionAr.lowercase().contains(q) ||
                        h.startDate.formatIso().contains(q) ||
                        h.startDate.formatCompact().contains(q) ||
                        hijri.formatNumeric().contains(q) ||
                        HijriConverter.HIJRI_MONTHS_FR[hijri.month - 1].lowercase().contains(q) ||
                        HijriConverter.HIJRI_MONTHS_AR[hijri.month - 1].lowercase().contains(q) ||
                        HijriConverter.GREGORIAN_MONTHS_FR[h.startDate.month - 1].lowercase().contains(q) ||
                        HijriConverter.GREGORIAN_MONTHS_AR[h.startDate.month - 1].lowercase().contains(q)
                }
            }
        }
    }

    val events = remember(state.events, q, state.searchFilter, state.settings.hijriMethod, state.settings.hijriOffsetDays) {
        state.events.filter { e ->
            val filterMatch = when (state.searchFilter) {
                SearchFilter.ALL -> true
                SearchFilter.PERSONAL -> e.domainEnum == EventDomain.PERSONAL
                SearchFilter.PROFESSIONAL -> e.domainEnum == EventDomain.PROFESSIONAL
                SearchFilter.BIRTHDAYS -> e.categoryEnum == EventCategory.BIRTHDAY
                SearchFilter.REMINDERS -> e.reminderEnum != ReminderType.NONE
                else -> false
            }
            if (!filterMatch) return@filter false
            if (q.isEmpty()) true else {
                val d = e.date
                val hijri = d?.let { HijriConverter.gregorianToHijri(it, state.settings.hijriMethod, state.settings.hijriOffsetDays) }
                e.title.lowercase().contains(q) ||
                    e.description.lowercase().contains(q) ||
                    e.location.lowercase().contains(q) ||
                    e.notes.lowercase().contains(q) ||
                    e.dateIso.contains(q) ||
                    (d?.formatCompact()?.contains(q) == true) ||
                    (hijri?.formatNumeric()?.contains(q) == true) ||
                    (hijri?.let { HijriConverter.HIJRI_MONTHS_FR[it.month - 1].lowercase().contains(q) } == true) ||
                    (hijri?.let { HijriConverter.HIJRI_MONTHS_AR[it.month - 1].lowercase().contains(q) } == true)
            }
        }
    }

    val leaves = remember(state.leaves, q, state.searchFilter) {
        if (state.searchFilter != SearchFilter.ALL && state.searchFilter != SearchFilter.LEAVES) emptyList()
        else state.leaves.filter { l ->
            q.isEmpty() ||
                l.title.lowercase().contains(q) ||
                l.comments.lowercase().contains(q) ||
                l.startDateIso.contains(q) ||
                l.endDateIso.contains(q) ||
                AppStrings.leaveTypeLabel(l.typeEnum, false).lowercase().contains(q) ||
                AppStrings.leaveTypeLabel(l.typeEnum, true).lowercase().contains(q)
        }
    }

    val absences = remember(state.absences, q, state.searchFilter) {
        if (state.searchFilter != SearchFilter.ALL && state.searchFilter != SearchFilter.ABSENCES) emptyList()
        else state.absences.filter { a ->
            q.isEmpty() ||
                a.reason.lowercase().contains(q) ||
                a.notes.lowercase().contains(q) ||
                a.startDateIso.contains(q) ||
                a.endDateIso.contains(q)
        }
    }

    // Check if query parses as a direct Gregorian date
    val parsedDirectDate = remember(q) {
        GregorianDate.parseIso(q) ?: run {
            val parts = q.split("/")
            if (parts.size == 3) {
                val d = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val y = parts[2].toIntOrNull()
                if (d != null && m != null && y != null && m in 1..12 && d in 1..GregorianDate.daysInMonth(y, m)) {
                    GregorianDate(y, m, d)
                } else null
            } else null
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = AppStrings.t(isArabic, "Recherche & Filtres", "البحث والتصفية"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = AppStrings.t(isArabic, "Effacer", "مسح"))
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            AppStrings.t(
                                isArabic,
                                "Fête, événement, 2026-03-20, 20/03, رمضان...",
                                "عيد، حدث، 2026-03-20، رمضان، شوال..."
                            )
                        )
                    }
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val chips = listOf(
                        SearchFilter.ALL to AppStrings.t(isArabic, "Tous", "الكل"),
                        SearchFilter.HOLIDAYS to AppStrings.t(isArabic, "Jours fériés", "الأعياد"),
                        SearchFilter.PERSONAL to AppStrings.t(isArabic, "Personnel", "شخصي"),
                        SearchFilter.PROFESSIONAL to AppStrings.t(isArabic, "Professionnel", "مهني"),
                        SearchFilter.LEAVES to AppStrings.t(isArabic, "Congés", "الإجازات"),
                        SearchFilter.ABSENCES to AppStrings.t(isArabic, "Absences", "الغيابات"),
                        SearchFilter.BIRTHDAYS to AppStrings.t(isArabic, "Anniversaires", "أعياد الميلاد"),
                        SearchFilter.REMINDERS to AppStrings.t(isArabic, "Rappels", "التذكيرات")
                    )
                    chips.forEach { (filter, label) ->
                        FilterChip(
                            selected = state.searchFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("search_filter_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            if (parsedDirectDate != null) {
                val h = HijriConverter.gregorianToHijri(
                    parsedDirectDate, state.settings.hijriMethod, state.settings.hijriOffsetDays
                )
                item {
                    Surface(
                        onClick = { onSelectDate(parsedDirectDate) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = AppStrings.t(isArabic, "Aller à cette date :", "الانتقال إلى التاريخ:"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = AppStrings.formatGregorianFull(parsedDirectDate, isArabic),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = AppStrings.formatHijriFull(h, isArabic),
                                style = MaterialTheme.typography.bodySmall,
                                color = ext.gold
                            )
                        }
                    }
                }
            }

            if (holidays.isNotEmpty()) {
                item {
                    SectionHeader(title = AppStrings.t(isArabic, "Jours fériés (${holidays.size})", "الأعياد والعطل (${holidays.size})"))
                }
                items(holidays.size) { idx ->
                    val h = holidays[idx]
                    HolidayListCard(
                        holiday = h,
                        isArabic = isArabic,
                        onClick = { onSelectDate(h.startDate) }
                    )
                }
            }

            if (events.isNotEmpty()) {
                item {
                    SectionHeader(title = AppStrings.t(isArabic, "Événements (${events.size})", "الأحداث (${events.size})"))
                }
                items(events.size) { idx ->
                    val ev = events[idx]
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = { onEditEvent(ev) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(categoryColor(ev.categoryEnum).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    categoryIcon(ev.categoryEnum),
                                    contentDescription = null,
                                    tint = categoryColor(ev.categoryEnum),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${AppStrings.categoryLabel(ev.categoryEnum, isArabic)} • ${ev.dateIso}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (leaves.isNotEmpty()) {
                item {
                    SectionHeader(title = AppStrings.t(isArabic, "Congés (${leaves.size})", "الإجازات (${leaves.size})"))
                }
                items(leaves.size) { idx ->
                    val l = leaves[idx]
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ext.leaveContainer,
                        onClick = { l.startDate?.let(onSelectDate) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Outlined.BeachAccess, contentDescription = null, tint = ext.leave)
                            Column {
                                Text(
                                    l.title.ifBlank { AppStrings.leaveTypeLabel(l.typeEnum, isArabic) },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${l.startDateIso} → ${l.endDateIso} (${l.dayCount} j)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (absences.isNotEmpty()) {
                item {
                    SectionHeader(title = AppStrings.t(isArabic, "Absences (${absences.size})", "الغيابات (${absences.size})"))
                }
                items(absences.size) { idx ->
                    val a = absences[idx]
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ext.absenceContainer,
                        onClick = { a.startDate?.let(onSelectDate) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AbsenceBadgeIcon()
                            Column {
                                Text(a.reason, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "${a.startDateIso} → ${a.endDateIso}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (holidays.isEmpty() && events.isEmpty() && leaves.isEmpty() && absences.isEmpty() && parsedDirectDate == null) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Search,
                        title = AppStrings.t(isArabic, "Aucun résultat", "لا توجد نتائج"),
                        subtitle = AppStrings.t(
                            isArabic,
                            "Essayez une autre recherche, un mois hégirien (Ramadan, Chawwal) ou une date (JJ/MM/AAAA).",
                            "جرّب كلمة أخرى، أو شهراً هجرياً (رمضان، شوال) أو تاريخاً."
                        )
                    )
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}

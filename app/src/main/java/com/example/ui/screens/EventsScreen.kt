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
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.date.HijriConverter
import com.example.core.i18n.AppStrings
import com.example.data.local.CalendarEventEntity
import com.example.data.local.EventDomain
import com.example.data.local.RecurrenceType
import com.example.data.local.ReminderType
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.LocalExtendedColors

@Composable
fun EventsScreen(
    state: MainUiState,
    onAddEvent: (EventDomain) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onDeleteEvent: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = state.settings.isArabic
    val ext = LocalExtendedColors.current
    var selectedDomain by remember { mutableStateOf<EventDomain?>(null) }

    val filtered = remember(state.events, selectedDomain) {
        when (selectedDomain) {
            null -> state.events
            else -> state.events.filter { it.domainEnum == selectedDomain }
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = AppStrings.t(isArabic, "Événements", "الأحداث والمواعيد"),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "${filtered.size} enregistré(s) localement",
                                "${filtered.size} حدث محفوظ محلياً"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onAddEvent(selectedDomain ?: EventDomain.PERSONAL) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("events_add_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(AppStrings.t(isArabic, "Nouveau", "جديد"))
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedDomain == null,
                        onClick = { selectedDomain = null },
                        label = { Text(AppStrings.t(isArabic, "Tous", "الكل")) },
                        modifier = Modifier.testTag("events_filter_all")
                    )
                    FilterChip(
                        selected = selectedDomain == EventDomain.PERSONAL,
                        onClick = { selectedDomain = EventDomain.PERSONAL },
                        label = { Text(AppStrings.t(isArabic, "Personnel", "شخصي")) },
                        modifier = Modifier.testTag("events_filter_personal")
                    )
                    FilterChip(
                        selected = selectedDomain == EventDomain.PROFESSIONAL,
                        onClick = { selectedDomain = EventDomain.PROFESSIONAL },
                        label = { Text(AppStrings.t(isArabic, "Professionnel", "مهني")) },
                        modifier = Modifier.testTag("events_filter_pro")
                    )
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EventNote,
                        title = AppStrings.t(isArabic, "Aucun événement", "لا توجد أحداث"),
                        subtitle = AppStrings.t(
                            isArabic,
                            "Ajoutez vos rendez-vous, anniversaires, réunions ou échéances avec rappels et récurrence.",
                            "أضف مواعيدك، أعياد الميلاد، الاجتماعات أو الآجال مع تذكيرات وتكرار."
                        )
                    )
                }
            } else {
                items(filtered.size) { idx ->
                    val ev = filtered[idx]
                    val date = ev.date
                    val hijri = date?.let {
                        HijriConverter.gregorianToHijri(it, state.settings.hijriMethod, state.settings.hijriOffsetDays)
                    }
                    val catColor = categoryColor(ev.categoryEnum)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = { onEditEvent(ev) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(catColor.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        categoryIcon(ev.categoryEnum),
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            color = catColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = AppStrings.categoryLabel(ev.categoryEnum, isArabic),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = catColor,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        if (date != null) {
                                            Text(
                                                text = AppStrings.formatGregorianMedium(date, isArabic),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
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

                            if (hijri != null) {
                                Text(
                                    text = AppStrings.formatHijriFull(hijri, isArabic) +
                                        if (!ev.isAllDay && ev.startTime.isNotBlank()) " • ${ev.startTime}" +
                                            (if (ev.endTime.isNotBlank()) " – ${ev.endTime}" else "")
                                        else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.gold
                                )
                            }

                            if (ev.description.isNotBlank()) {
                                Text(
                                    text = ev.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (ev.location.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            ev.location,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (ev.reminderEnum != ReminderType.NONE) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.NotificationsActive,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = ext.gold
                                        )
                                        Text(
                                            AppStrings.reminderLabel(ev.reminderEnum, isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ext.gold
                                        )
                                    }
                                }
                                if (ev.recurrenceEnum != RecurrenceType.NONE) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.Repeat,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            AppStrings.recurrenceLabel(ev.recurrenceEnum, isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(84.dp)) }
        }
    }
}

package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.holidays.HolidayType
import com.example.core.holidays.ResolvedHoliday
import com.example.core.i18n.AppStrings
import com.example.data.local.EventCategory
import com.example.data.local.LeaveType
import com.example.ui.theme.AbsenceColor
import com.example.ui.theme.CatAppointment
import com.example.ui.theme.CatBirthday
import com.example.ui.theme.CatEducation
import com.example.ui.theme.CatFamily
import com.example.ui.theme.CatHealth
import com.example.ui.theme.CatOther
import com.example.ui.theme.CatPersonal
import com.example.ui.theme.CatReminder
import com.example.ui.theme.LeaveColor
import com.example.ui.theme.LocalExtendedColors
import com.example.ui.theme.ProCompany
import com.example.ui.theme.ProDeadline
import com.example.ui.theme.ProImportant
import com.example.ui.theme.ProMeeting
import com.example.ui.theme.ProMission
import com.example.ui.theme.ProTraining

fun categoryColor(category: EventCategory): Color = when (category) {
    EventCategory.PERSONAL -> CatPersonal
    EventCategory.FAMILY -> CatFamily
    EventCategory.BIRTHDAY -> CatBirthday
    EventCategory.APPOINTMENT -> CatAppointment
    EventCategory.HEALTH -> CatHealth
    EventCategory.EDUCATION -> CatEducation
    EventCategory.REMINDER -> CatReminder
    EventCategory.OTHER -> CatOther
    EventCategory.MEETING -> ProMeeting
    EventCategory.TRAINING -> ProTraining
    EventCategory.MISSION -> ProMission
    EventCategory.COMPANY_EVENT -> ProCompany
    EventCategory.DEADLINE -> ProDeadline
    EventCategory.IMPORTANT -> ProImportant
}

fun categoryIcon(category: EventCategory): ImageVector = when (category) {
    EventCategory.PERSONAL -> Icons.Outlined.Person
    EventCategory.FAMILY -> Icons.Outlined.FamilyRestroom
    EventCategory.BIRTHDAY -> Icons.Outlined.Cake
    EventCategory.APPOINTMENT -> Icons.Outlined.Event
    EventCategory.HEALTH -> Icons.Outlined.HealthAndSafety
    EventCategory.EDUCATION -> Icons.Outlined.School
    EventCategory.REMINDER -> Icons.Outlined.NotificationsActive
    EventCategory.OTHER -> Icons.Outlined.CalendarMonth
    EventCategory.MEETING -> Icons.Outlined.Groups
    EventCategory.TRAINING -> Icons.Outlined.School
    EventCategory.MISSION -> Icons.Outlined.Work
    EventCategory.COMPANY_EVENT -> Icons.Outlined.Badge
    EventCategory.DEADLINE -> Icons.Outlined.Flag
    EventCategory.IMPORTANT -> Icons.Outlined.Star
}

fun leaveColor(type: LeaveType): Color = when (type) {
    LeaveType.ANNUAL -> LeaveColor
    LeaveType.EXCEPTIONAL -> Color(0xFF0284C7)
    LeaveType.SICK -> Color(0xFFDC2626)
    LeaveType.RECOVERY -> Color(0xFF7C3AED)
    LeaveType.OTHER -> Color(0xFF475569)
}

@Composable
fun HolidayStatusPill(
    isConfirmed: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val bg = if (isConfirmed) ext.confirmedContainer else ext.goldContainer
    val fg = if (isConfirmed) ext.onConfirmedContainer else ext.onGoldContainer
    val icon = if (isConfirmed) Icons.Outlined.CheckCircle else Icons.Outlined.Schedule
    val text = if (isConfirmed) {
        AppStrings.t(isArabic, "Officiel", "رسمي مؤكد")
    } else {
        AppStrings.t(isArabic, "Prévisionnel", "تقديري")
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = text, tint = fg, modifier = Modifier.size(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HolidayListCard(
    holiday: ResolvedHoliday,
    isArabic: Boolean,
    daysFromToday: Int? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    val isReligious = holiday.type == HolidayType.RELIGIOUS
    val accent = when (holiday.type) {
        HolidayType.NATIONAL -> ext.nationalHoliday
        HolidayType.RELIGIOUS -> ext.gold
        HolidayType.EXCEPTIONAL -> MaterialTheme.colorScheme.secondary
    }
    val container = when (holiday.type) {
        HolidayType.NATIONAL -> ext.nationalHolidayContainer
        HolidayType.RELIGIOUS -> ext.goldContainer
        HolidayType.EXCEPTIONAL -> MaterialTheme.colorScheme.secondaryContainer
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = { onClick?.invoke() },
        enabled = onClick != null
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(container),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = holiday.startDate.day.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppStrings.monthName(holiday.startDate.month, isArabic).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = holiday.displayName(isArabic),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isReligious || !holiday.isConfirmed) {
                        HolidayStatusPill(isConfirmed = holiday.isConfirmed, isArabic = isArabic)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (holiday.durationDays > 1) {
                        "${AppStrings.formatGregorianMedium(holiday.startDate, isArabic)} → ${holiday.endDate.day} (${holiday.durationDays} j)"
                    } else {
                        AppStrings.formatGregorianFull(holiday.startDate, isArabic)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (daysFromToday != null && daysFromToday >= 0) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = container
                ) {
                    Text(
                        text = if (daysFromToday == 0) {
                            AppStrings.t(isArabic, "Auj.", "اليوم")
                        } else {
                            AppStrings.t(isArabic, "${daysFromToday}j", "${daysFromToday}ي")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            androidx.compose.material3.TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AbsenceBadgeIcon(modifier: Modifier = Modifier) {
    val ext = LocalExtendedColors.current
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ext.absenceContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.WorkHistory,
            contentDescription = null,
            tint = AbsenceColor,
            modifier = Modifier.size(20.dp)
        )
    }
}

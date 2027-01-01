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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.date.GregorianDate
import com.example.core.date.HijriConverter
import com.example.core.i18n.AppStrings
import com.example.data.local.CalendarEventEntity
import com.example.ui.AppTab
import com.example.ui.MainUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.HolidayListCard
import com.example.ui.components.HolidayStatusPill
import com.example.ui.components.MonthCalendarCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalExtendedColors

@Composable
fun DashboardScreen(
    state: MainUiState,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectDate: (GregorianDate) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onEditEvent: (CalendarEventEntity) -> Unit,
    onOpenRegionPicker: () -> Unit,
    modifier: Modifier = Modifier,
    onTogglePrayerNotifications: (() -> Unit)? = null
) {
    val isArabic = state.settings.isArabic
    val today = state.today
    val todayHijri = remember(today, state.settings.hijriMethod, state.settings.hijriOffsetDays) {
        HijriConverter.gregorianToHijri(today, state.settings.hijriMethod, state.settings.hijriOffsetDays)
    }
    val todayPrayers = remember(today, state.settings.prayerRegionId, state.settings.prayerMethod) {
        val region = com.example.core.prayer.PrayerTimesEngine.regionById(state.settings.prayerRegionId)
        com.example.core.prayer.PrayerTimesEngine.calculate(today, region, state.settings.prayerMethod)
    }
    val nextHoliday = state.nextHoliday
    val daysToNextHoliday = nextHoliday?.let {
        if (it.covers(today)) 0 else today.daysUntil(it.startDate)
    }
    val upcomingHolidays = remember(state.holidaysAroundToday, today) {
        state.holidaysAroundToday.filter { it.endDate >= today }.take(4)
    }
    val upcomingEvents = remember(state.events, today) {
        state.upcomingEvents.take(4)
    }
    val reminders = remember(state.events, today) {
        state.activeReminders.take(4)
    }
    val ext = LocalExtendedColors.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card
            item {
                DashboardHeroHeader(
                    isArabic = isArabic,
                    darkMode = state.settings.darkMode,
                    today = today,
                    onToggleLanguage = onToggleLanguage,
                    onToggleDarkMode = onToggleDarkMode,
                    onOpenSettings = onOpenSettings
                )
            }

            // 4 KPI Cards (2 x 2)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            icon = Icons.Outlined.Today,
                            label = AppStrings.t(isArabic, "Date grégorienne", "التاريخ الميلادي"),
                            value = "${today.day} ${AppStrings.monthName(today.month, isArabic)}",
                            subValue = "${AppStrings.weekdayFull(today.dayOfWeek, isArabic)} ${today.year}",
                            accentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            icon = Icons.Outlined.NightsStay,
                            label = AppStrings.t(isArabic, "Date hégirienne", "التاريخ الهجري"),
                            value = "${todayHijri.day} ${AppStrings.hijriMonthName(todayHijri.month, isArabic)}",
                            subValue = "${todayHijri.year} ${if (isArabic) "هـ" else "H"} • ${AppStrings.t(isArabic, "Tunis", "تونس")}",
                            accentColor = ext.gold,
                            containerColor = ext.goldContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KpiCard(
                            icon = Icons.Outlined.Flag,
                            label = AppStrings.t(isArabic, "Prochain jour férié", "العطلة القادمة"),
                            value = nextHoliday?.displayName(isArabic) ?: "—",
                            subValue = nextHoliday?.let { AppStrings.formatGregorianMedium(it.startDate, isArabic) } ?: "",
                            accentColor = ext.nationalHoliday,
                            containerColor = ext.nationalHolidayContainer,
                            badge = nextHoliday?.let {
                                { HolidayStatusPill(isConfirmed = it.isConfirmed, isArabic = isArabic) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            icon = Icons.Outlined.Schedule,
                            label = AppStrings.t(isArabic, "Compte à rebours", "العد التنازلي"),
                            value = daysToNextHoliday?.let {
                                if (it == 0) AppStrings.t(isArabic, "Auj.", "اليوم")
                                else AppStrings.t(isArabic, "$it jours", "$it يوم")
                            } ?: "—",
                            subValue = daysToNextHoliday?.let { AppStrings.countdownText(it, isArabic) } ?: "",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Tunisian Daily Prayer Times Card
            item {
                com.example.ui.components.PrayerTimesCard(
                    prayerTimes = todayPrayers,
                    isToday = true,
                    isArabic = isArabic,
                    onSelectRegionClick = onOpenRegionPicker,
                    prayerNotificationsEnabled = state.settings.notificationsEnabled &&
                        state.settings.prayerNotificationsEnabled,
                    onTogglePrayerNotifications = onTogglePrayerNotifications
                )
            }

            // Embedded Monthly Calendar
            item {
                MonthCalendarCard(
                    year = state.displayedYear,
                    month = state.displayedMonth,
                    today = today,
                    selectedDate = state.selectedDate,
                    settings = state.settings,
                    holidays = state.holidaysForDisplayedYear,
                    events = state.events,
                    leaves = state.leaves,
                    absences = state.absences,
                    onSelectDate = { date ->
                        onSelectDate(date)
                        onNavigateTab(AppTab.CALENDAR)
                    },
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth,
                    onToday = onToday
                )
            }

            // Quick HR & Leaves access card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = ext.leaveContainer,
                    border = BorderStroke(1.dp, ext.leave.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ext.leave.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.BeachAccess,
                                contentDescription = null,
                                tint = ext.leave,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.t(isArabic, "Espace RH & Congés", "فضاء العمل والإجازات"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = AppStrings.t(
                                    isArabic,
                                    "${state.leaves.size} congé(s) • ${state.absences.size} absence(s) enregistrés",
                                    "${state.leaves.size} عطلة • ${state.absences.size} غياب مسجل"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onNavigateTab(AppTab.HR) },
                            colors = ButtonDefaults.buttonColors(containerColor = ext.leave),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dashboard_quick_hr")
                        ) {
                            Text(AppStrings.t(isArabic, "Ouvrir", "فتح"))
                        }
                    }
                }
            }

            // Upcoming Holidays
            item {
                SectionHeader(
                    title = AppStrings.t(isArabic, "Prochains jours fériés", "الأعياد والعطل القادمة"),
                    actionLabel = AppStrings.t(isArabic, "Voir tout", "عرض الكل"),
                    onAction = { onNavigateTab(AppTab.CALENDAR) }
                )
            }
            items(upcomingHolidays.size) { index ->
                val h = upcomingHolidays[index]
                val days = if (h.covers(today)) 0 else today.daysUntil(h.startDate)
                HolidayListCard(
                    holiday = h,
                    isArabic = isArabic,
                    daysFromToday = days,
                    onClick = {
                        onSelectDate(h.startDate)
                        onNavigateTab(AppTab.CALENDAR)
                    }
                )
            }

            // Upcoming Events
            item {
                SectionHeader(
                    title = AppStrings.t(isArabic, "Prochains événements", "الأحداث القادمة"),
                    actionLabel = AppStrings.t(isArabic, "Gérer", "إدارة"),
                    onAction = { onNavigateTab(AppTab.EVENTS) }
                )
            }
            if (upcomingEvents.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.EventAvailable,
                        title = AppStrings.t(isArabic, "Aucun événement à venir", "لا توجد أحداث قادمة"),
                        subtitle = AppStrings.t(
                            isArabic,
                            "Utilisez le bouton + pour ajouter un rendez-vous, anniversaire ou réunion. Tout reste stocké localement.",
                            "اضغط على زر + لإضافة موعد أو عيد ميلاد أو اجتماع. كل البيانات تحفظ محلياً."
                        )
                    )
                }
            } else {
                items(upcomingEvents.size) { idx ->
                    val ev = upcomingEvents[idx]
                    val occ = state.nextOccurrenceFrom(ev, today)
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
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(categoryColor(ev.categoryEnum).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon(ev.categoryEnum),
                                    contentDescription = null,
                                    tint = categoryColor(ev.categoryEnum),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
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
                                        append(AppStrings.formatGregorianMedium(occ, isArabic))
                                        if (!ev.isAllDay && ev.startTime.isNotBlank()) append(" • ${ev.startTime}")
                                        if (ev.location.isNotBlank()) append(" • ${ev.location}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Active Reminders Summary
            item {
                SectionHeader(
                    title = AppStrings.t(isArabic, "Rappels actifs", "التذكيرات النشطة"),
                    actionLabel = AppStrings.t(isArabic, "Paramètres", "الإعدادات"),
                    onAction = onOpenSettings
                )
            }
            if (reminders.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = AppStrings.t(
                                    isArabic,
                                    "Aucun rappel configuré. Activez un rappel lors de la création d'un événement.",
                                    "لا توجد تذكيرات مفعلة حالياً. يمكنك إضافة تذكير عند إنشاء أي حدث."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(reminders.size) { i ->
                    val r = reminders[i]
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = { onEditEvent(r) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = ext.gold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = r.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = AppStrings.reminderLabel(r.reminderEnum, isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.gold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Offline & no-account trust pill
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Outlined.WorkOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "100% hors ligne • Aucun compte requis • Fuseau : Africa/Tunis",
                                "100% دون إنترنت • بدون حساب • التوقيت: Africa/Tunis"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(84.dp))
            }
        }
    }
}

@Composable
private fun DashboardHeroHeader(
    isArabic: Boolean,
    darkMode: Boolean,
    today: GregorianDate,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val ext = LocalExtendedColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_dashboard_hero_1798532461556)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(listOf(ext.heroStart, ext.heroEnd))
            )
    ) {
        AsyncImage(
            model = R.drawable.img_dashboard_hero_1798532461556,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            alpha = 0.88f,
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(138.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF0A1B36).copy(alpha = 0.72f),
                            Color(0xFF0F2547).copy(alpha = 0.15f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.t(isArabic, "Calendrier Tunisie", "التقويم التونسي"),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = AppStrings.t(isArabic, "التقويم التونسي", "Calendrier grégorien & hégirien"),
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onToggleDarkMode,
                    modifier = Modifier.testTag("toggle_theme_button")
                ) {
                    Icon(
                        imageVector = if (darkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = AppStrings.t(isArabic, "Changer le thème", "تبديل المظهر"),
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = AppStrings.t(isArabic, "Paramètres", "الإعدادات"),
                        tint = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = AppStrings.formatGregorianFull(today, isArabic),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("toggle_language_button")
                ) {
                    Text(
                        text = if (isArabic) "FR / العربية" else "العربية / FR",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    subValue: String,
    accentColor: Color,
    containerColor: Color,
    badge: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                badge?.invoke()
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

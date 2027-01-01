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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.core.prayer.DailyPrayerTimes
import com.example.core.prayer.PrayerTimesEngine
import com.example.core.prayer.PrayerType
import com.example.core.prayer.TunisiaRegion
import com.example.ui.theme.LocalExtendedColors
import kotlinx.coroutines.delay

@Composable
fun PrayerTimesCard(
    prayerTimes: DailyPrayerTimes,
    isToday: Boolean,
    isArabic: Boolean,
    onSelectRegionClick: () -> Unit,
    modifier: Modifier = Modifier,
    prayerNotificationsEnabled: Boolean = false,
    onTogglePrayerNotifications: (() -> Unit)? = null
) {
    val ext = LocalExtendedColors.current
    var nowMinutes by remember { mutableIntStateOf(PrayerTimesEngine.currentMinutesInTunis()) }

    LaunchedEffect(isToday) {
        if (isToday) {
            while (true) {
                nowMinutes = PrayerTimesEngine.currentMinutesInTunis()
                delay(30_000L)
            }
        }
    }

    val nextPrayerInfo = if (isToday) prayerTimes.nextPrayer(nowMinutes) else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_times_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header row: title + notification bell + region selector chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ext.goldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NightsStay,
                            contentDescription = null,
                            tint = ext.gold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = AppStrings.t(isArabic, "Horaires de prière", "أوقات الصلاة"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "Chourouk ${prayerTimes.formatted(PrayerType.SUNRISE)}",
                                "الشروق ${prayerTimes.formatted(PrayerType.SUNRISE)}"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onTogglePrayerNotifications != null) {
                        IconButton(
                            onClick = onTogglePrayerNotifications,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("prayer_notif_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (prayerNotificationsEnabled) {
                                    Icons.Outlined.NotificationsActive
                                } else {
                                    Icons.Outlined.NotificationsOff
                                },
                                contentDescription = AppStrings.t(
                                    isArabic,
                                    if (prayerNotificationsEnabled) "Désactiver les alertes de prière" else "Activer les alertes de prière",
                                    if (prayerNotificationsEnabled) "إيقاف تنبيهات الصلاة" else "تفعيل تنبيهات الصلاة"
                                ),
                                tint = if (prayerNotificationsEnabled) ext.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onSelectRegionClick,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("prayer_region_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = AppStrings.t(isArabic, "Changer de région", "تغيير الولاية"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = prayerTimes.region.displayName(isArabic),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Next prayer countdown banner (only for Today)
            if (nextPrayerInfo != null) {
                val (nextType, minsLeft) = nextPrayerInfo
                val hrs = minsLeft / 60
                val mins = minsLeft % 60
                val countdown = if (hrs > 0) {
                    AppStrings.t(isArabic, "${hrs}h ${mins.toString().padStart(2, '0')}m", "$hrs س $mins د")
                } else {
                    AppStrings.t(isArabic, "$mins min", "$mins دقيقة")
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ext.goldContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "Prochaine prière : ${nextType.displayName(false)} (${prayerTimes.formatted(nextType)})",
                                "الصلاة القادمة: ${nextType.displayName(true)} (${prayerTimes.formatted(nextType)})"
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.onGoldContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = countdown,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ext.gold
                        )
                    }
                }
            }

            // 5 Obligatory Prayers Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                prayerTimes.mainPrayers().forEach { (type, time) ->
                    val isNext = nextPrayerInfo?.first == type
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (isNext) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = prayerIcon(type),
                                contentDescription = null,
                                tint = if (isNext) MaterialTheme.colorScheme.onPrimary else ext.gold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = type.displayName(isArabic),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isNext) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = time,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isNext) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Text(
                text = AppStrings.t(
                    isArabic,
                    "Calcul astronomique local (${prayerTimes.method.displayName(false)}) • À titre indicatif.",
                    "حساب فلكي محلي (${prayerTimes.method.displayName(true)}) • للأغراض الاسترشادية."
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun CompactPrayerTimesStrip(
    prayerTimes: DailyPrayerTimes,
    isArabic: Boolean,
    onSelectRegionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalExtendedColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NightsStay,
                        contentDescription = null,
                        tint = ext.gold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = AppStrings.t(
                            isArabic,
                            "Prières (${prayerTimes.region.displayName(false)})",
                            "الصلاة (${prayerTimes.region.displayName(true)})"
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                androidx.compose.material3.TextButton(
                    onClick = onSelectRegionClick,
                    modifier = Modifier.testTag("compact_prayer_region_button")
                ) {
                    Text(
                        text = AppStrings.t(isArabic, "Changer", "تغيير"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                prayerTimes.mainPrayers().forEach { (type, time) ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = type.displayName(isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = time,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Outlined.WbTwilight
    PrayerType.SUNRISE -> Icons.Outlined.WbTwilight
    PrayerType.DHUHR -> Icons.Outlined.WbSunny
    PrayerType.ASR -> Icons.Outlined.WbSunny
    PrayerType.MAGHRIB -> Icons.Outlined.WbTwilight
    PrayerType.ISHA -> Icons.Outlined.NightsStay
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionPickerSheet(
    selectedRegionId: String,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSelectRegion: (TunisiaRegion) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filteredRegions = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) PrayerTimesEngine.REGIONS
        else PrayerTimesEngine.REGIONS.filter {
            it.nameFr.lowercase().contains(q) || it.nameAr.lowercase().contains(q)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = AppStrings.t(
                    isArabic,
                    "Choisir un gouvernorat (24 régions)",
                    "اختر الولاية (24 ولاية تونسية)"
                ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text(AppStrings.t(isArabic, "Tunis, Sfax, Sousse...", "تونس، صفاقس، سوسة...")) },
                modifier = Modifier.fillMaxWidth().testTag("region_search_input")
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredRegions, key = { it.id }) { region ->
                    val isSelected = region.id == selectedRegionId
                    Surface(
                        onClick = { onSelectRegion(region) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("region_item_${region.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = region.displayName(isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isArabic) region.nameFr else region.nameAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

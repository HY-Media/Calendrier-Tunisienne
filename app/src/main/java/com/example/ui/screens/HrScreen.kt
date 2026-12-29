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
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.WorkHistory
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppStrings
import com.example.data.local.AbsenceEntity
import com.example.data.local.LeaveEntity
import com.example.ui.MainUiState
import com.example.ui.components.AbsenceBadgeIcon
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.leaveColor
import com.example.ui.theme.LocalExtendedColors

@Composable
fun HrScreen(
    state: MainUiState,
    onAddLeave: () -> Unit,
    onEditLeave: (LeaveEntity) -> Unit,
    onDeleteLeave: (String) -> Unit,
    onAddAbsence: () -> Unit,
    onEditAbsence: (AbsenceEntity) -> Unit,
    onDeleteAbsence: (String) -> Unit,
    onToggleWorkingDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isArabic = state.settings.isArabic
    val ext = LocalExtendedColors.current
    var subTab by remember { mutableIntStateOf(0) } // 0 = Leaves, 1 = Absences, 2 = Working Days

    val totalLeaveDays = state.leaves.sumOf { it.dayCount }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = AppStrings.t(isArabic, "Espace Pro & RH", "الفضاء المهني والموارد البشرية"),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppStrings.t(
                            isArabic,
                            "Congés, absences et jours de travail • Sans compte",
                            "الإجازات، الغيابات وأيام العمل • دون حساب"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Summary KPI Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HrSummaryPill(
                        label = AppStrings.t(isArabic, "Jours de congé", "أيام العطل"),
                        value = "$totalLeaveDays",
                        color = ext.leave,
                        bg = ext.leaveContainer,
                        modifier = Modifier.weight(1f)
                    )
                    HrSummaryPill(
                        label = AppStrings.t(isArabic, "Absences", "الغيابات"),
                        value = "${state.absences.size}",
                        color = ext.absence,
                        bg = ext.absenceContainer,
                        modifier = Modifier.weight(1f)
                    )
                    HrSummaryPill(
                        label = AppStrings.t(isArabic, "Jours travaillés", "أيام العمل"),
                        value = "${state.settings.workingDays.size}/7",
                        color = MaterialTheme.colorScheme.primary,
                        bg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        AppStrings.t(isArabic, "Congés", "الإجازات"),
                        AppStrings.t(isArabic, "Absences", "الغيابات"),
                        AppStrings.t(isArabic, "Horaires", "أيام العمل")
                    )
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = subTab == idx,
                            onClick = { subTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("hr_subtab_$idx")
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }

            when (subTab) {
                0 -> {
                    item {
                        Button(
                            onClick = onAddLeave,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hr_add_leave_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(isArabic, "Ajouter un congé", "إضافة عطلة / إجازة"))
                        }
                    }
                    if (state.leaves.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.BeachAccess,
                                title = AppStrings.t(isArabic, "Aucun congé enregistré", "لا توجد إجازات مسجلة"),
                                subtitle = AppStrings.t(
                                    isArabic,
                                    "Suivez vos congés annuels, exceptionnels, maladie ou récupérations. Ils apparaissent directement dans le calendrier.",
                                    "تابع إجازاتك السنوية والاستثنائية والمرضية وستظهر مباشرة داخل التقويم."
                                )
                            )
                        }
                    } else {
                        items(state.leaves.size) { idx ->
                            val l = state.leaves[idx]
                            val c = leaveColor(l.typeEnum)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(c.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${l.dayCount}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = c,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = AppStrings.t(isArabic, "j", "ي"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = l.title.ifBlank { AppStrings.leaveTypeLabel(l.typeEnum, isArabic) },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = AppStrings.leaveTypeLabel(l.typeEnum, isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${l.startDateIso} → ${l.endDateIso}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (l.comments.isNotBlank()) {
                                            Text(
                                                text = l.comments,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onEditLeave(l) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteLeave(l.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Button(
                            onClick = onAddAbsence,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hr_add_absence_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(isArabic, "Ajouter une absence", "تسجيل غياب"))
                        }
                    }
                    if (state.absences.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.WorkHistory,
                                title = AppStrings.t(isArabic, "Aucune absence enregistrée", "لا توجد غيابات مسجلة"),
                                subtitle = AppStrings.t(
                                    isArabic,
                                    "Enregistrez une absence avec période et motif pour la visualiser dans votre calendrier.",
                                    "سجّل فترة الغياب والسبب لعرضها مباشرة في التقويم."
                                )
                            )
                        }
                    } else {
                        items(state.absences.size) { idx ->
                            val a = state.absences[idx]
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AbsenceBadgeIcon()
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = a.reason,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${a.startDateIso} → ${a.endDateIso}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (a.notes.isNotBlank()) {
                                            Text(
                                                text = a.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onEditAbsence(a) }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onDeleteAbsence(a.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = AppStrings.t(
                                        isArabic,
                                        "Configuration des jours travaillés",
                                        "تحديد أيام العمل وأيام الراحة"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = AppStrings.t(
                                        isArabic,
                                        "Personnalisez librement votre semaine (ex: lun–ven, lun–sam, dim–jeu...). Les jours non travaillés sont grisés et exclus du calcul des congés ouvrables.",
                                        "اختر أيام العمل حسب طبيعة نشاطك. يتم تظليل أيام الراحة واستثناؤها من حساب أيام العطل العملية."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(6.dp))
                                (1..7).forEach { dow ->
                                    val checked = dow in state.settings.workingDays
                                    Surface(
                                        onClick = { onToggleWorkingDay(dow) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { onToggleWorkingDay(dow) }
                                            )
                                            Text(
                                                text = AppStrings.weekdayFull(dow, isArabic),
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = if (checked) AppStrings.t(isArabic, "Travaillé", "عمل")
                                                else AppStrings.t(isArabic, "Repos", "راحة"),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (checked) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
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

@Composable
private fun HrSummaryPill(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

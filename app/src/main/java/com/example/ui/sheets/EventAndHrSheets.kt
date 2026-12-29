package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.date.GregorianDate
import com.example.core.holidays.ResolvedHoliday
import com.example.core.i18n.AppStrings
import com.example.data.CalendarRepository
import com.example.data.local.AbsenceEntity
import com.example.data.local.CalendarEventEntity
import com.example.data.local.EventCategory
import com.example.data.local.EventDomain
import com.example.data.local.HolidayOverrideEntity
import com.example.data.local.LeaveEntity
import com.example.data.local.LeaveType
import com.example.data.local.RecurrenceType
import com.example.data.local.ReminderType
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    initialEvent: CalendarEventEntity?,
    initialDate: GregorianDate,
    initialDomain: EventDomain,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (CalendarEventEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialEvent?.title.orEmpty()) }
    var description by remember { mutableStateOf(initialEvent?.description.orEmpty()) }
    var domain by remember { mutableStateOf(initialEvent?.domainEnum ?: initialDomain) }
    var category by remember {
        mutableStateOf(
            initialEvent?.categoryEnum
                ?: if (initialDomain == EventDomain.PROFESSIONAL) EventCategory.MEETING else EventCategory.PERSONAL
        )
    }
    var date by remember { mutableStateOf(initialEvent?.date ?: initialDate) }
    var isAllDay by remember { mutableStateOf(initialEvent?.isAllDay ?: true) }
    var startTime by remember { mutableStateOf(initialEvent?.startTime?.ifBlank { "09:00" } ?: "09:00") }
    var endTime by remember { mutableStateOf(initialEvent?.endTime?.ifBlank { "10:00" } ?: "10:00") }
    var location by remember { mutableStateOf(initialEvent?.location.orEmpty()) }
    var notes by remember { mutableStateOf(initialEvent?.notes.orEmpty()) }
    var reminder by remember { mutableStateOf(initialEvent?.reminderEnum ?: ReminderType.NONE) }
    var customMinutes by remember { mutableStateOf((initialEvent?.customReminderMinutes ?: 60).toString()) }
    var recurrence by remember { mutableStateOf(initialEvent?.recurrenceEnum ?: RecurrenceType.NONE) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialEvent == null) {
                    AppStrings.t(isArabic, "Nouvel événement", "حدث جديد")
                } else {
                    AppStrings.t(isArabic, "Modifier l'événement", "تعديل الحدث")
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = domain == EventDomain.PERSONAL,
                    onClick = {
                        domain = EventDomain.PERSONAL
                        if (category.domain != EventDomain.PERSONAL) category = EventCategory.PERSONAL
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(AppStrings.domainLabel(EventDomain.PERSONAL, isArabic)) }
                SegmentedButton(
                    selected = domain == EventDomain.PROFESSIONAL,
                    onClick = {
                        domain = EventDomain.PROFESSIONAL
                        if (category.domain != EventDomain.PROFESSIONAL) category = EventCategory.MEETING
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(AppStrings.domainLabel(EventDomain.PROFESSIONAL, isArabic)) }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(AppStrings.t(isArabic, "Titre *", "العنوان *")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("event_title_input")
            )

            // Categories
            Text(
                AppStrings.t(isArabic, "Catégorie", "الفئة"),
                style = MaterialTheme.typography.labelLarge
            )
            val cats = if (domain == EventDomain.PERSONAL) EventCategory.personalCategories else EventCategory.professionalCategories
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cats.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(AppStrings.categoryLabel(cat, isArabic)) }
                    )
                }
            }

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    AppStrings.t(isArabic, "Date : ", "التاريخ : ") +
                        AppStrings.formatGregorianFull(date, isArabic)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(AppStrings.t(isArabic, "Journée entière", "طوال اليوم"))
                Switch(checked = isAllDay, onCheckedChange = { isAllDay = it })
            }

            if (!isAllDay) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text(AppStrings.t(isArabic, "Début (HH:mm)", "البداية")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text(AppStrings.t(isArabic, "Fin (HH:mm)", "النهاية")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(AppStrings.t(isArabic, "Description", "الوصف")) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(AppStrings.t(isArabic, "Lieu", "المكان")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(AppStrings.t(isArabic, "Notes", "ملاحظات")) },
                modifier = Modifier.fillMaxWidth()
            )

            Text(AppStrings.t(isArabic, "Rappel", "التذكير"), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReminderType.entries.forEach { rt ->
                    FilterChip(
                        selected = reminder == rt,
                        onClick = { reminder = rt },
                        label = { Text(AppStrings.reminderLabel(rt, isArabic)) }
                    )
                }
            }
            if (reminder == ReminderType.CUSTOM_MINUTES) {
                OutlinedTextField(
                    value = customMinutes,
                    onValueChange = { if (it.all(Char::isDigit)) customMinutes = it },
                    label = { Text(AppStrings.t(isArabic, "Minutes avant l'événement", "دقائق قبل الحدث")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Text(AppStrings.t(isArabic, "Récurrence", "التكرار"), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RecurrenceType.entries.forEach { rc ->
                    FilterChip(
                        selected = recurrence == rc,
                        onClick = { recurrence = rc },
                        label = { Text(AppStrings.recurrenceLabel(rc, isArabic)) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    if (title.isBlank()) return@Button
                    onSave(
                        CalendarEventEntity(
                            id = initialEvent?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            description = description.trim(),
                            domain = domain.name,
                            category = category.name,
                            dateIso = date.formatIso(),
                            startTime = if (isAllDay) "" else startTime.trim(),
                            endTime = if (isAllDay) "" else endTime.trim(),
                            isAllDay = isAllDay,
                            location = location.trim(),
                            notes = notes.trim(),
                            reminderType = reminder.name,
                            customReminderMinutes = customMinutes.toIntOrNull()?.coerceAtLeast(1) ?: 60,
                            recurrence = recurrence.name,
                            createdAt = initialEvent?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("event_save_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(AppStrings.t(isArabic, "Enregistrer", "حفظ"))
            }
        }
    }

    if (showDatePicker) {
        TunisDatePickerDialog(
            initialDate = date,
            isArabic = isArabic,
            onDismiss = { showDatePicker = false },
            onSelect = {
                date = it
                showDatePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveEditorSheet(
    initialLeave: LeaveEntity?,
    initialDate: GregorianDate,
    workingDays: Set<Int>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (LeaveEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialLeave?.title.orEmpty()) }
    var type by remember { mutableStateOf(initialLeave?.typeEnum ?: LeaveType.ANNUAL) }
    var startDate by remember { mutableStateOf(initialLeave?.startDate ?: initialDate) }
    var endDate by remember { mutableStateOf(initialLeave?.endDate ?: initialDate) }
    var workingOnly by remember { mutableStateOf(initialLeave?.countWorkingDaysOnly ?: true) }
    var comments by remember { mutableStateOf(initialLeave?.comments.orEmpty()) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    val computedDays = CalendarRepository.calculateLeaveDays(startDate, endDate, workingDays, workingOnly)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = AppStrings.t(isArabic, "Gestion de congé", "إضافة / تعديل إجازة"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(AppStrings.t(isArabic, "Libellé (optionnel)", "العنوان (اختياري)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaveType.entries.forEach { lt ->
                    FilterChip(
                        selected = type == lt,
                        onClick = { type = lt },
                        label = { Text(AppStrings.leaveTypeLabel(lt, isArabic)) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
                    Text(AppStrings.t(isArabic, "Du ", "من ") + startDate.formatCompact())
                }
                OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f)) {
                    Text(AppStrings.t(isArabic, "Au ", "إلى ") + endDate.formatCompact())
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    AppStrings.t(
                        isArabic,
                        "Compter uniquement les jours travaillés ($computedDays j)",
                        "حساب أيام العمل فقط ($computedDays يوم)"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = workingOnly, onCheckedChange = { workingOnly = it })
            }
            OutlinedTextField(
                value = comments,
                onValueChange = { comments = it },
                label = { Text(AppStrings.t(isArabic, "Commentaires", "ملاحظات")) },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val safeEnd = if (endDate < startDate) startDate else endDate
                    onSave(
                        LeaveEntity(
                            id = initialLeave?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            type = type.name,
                            startDateIso = startDate.formatIso(),
                            endDateIso = safeEnd.formatIso(),
                            dayCount = computedDays.coerceAtLeast(1),
                            countWorkingDaysOnly = workingOnly,
                            comments = comments.trim(),
                            createdAt = initialLeave?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("leave_save_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(AppStrings.t(isArabic, "Enregistrer", "حفظ"))
            }
        }
    }

    if (pickStart) {
        TunisDatePickerDialog(startDate, isArabic, { pickStart = false }) {
            startDate = it
            if (endDate < it) endDate = it
            pickStart = false
        }
    }
    if (pickEnd) {
        TunisDatePickerDialog(endDate, isArabic, { pickEnd = false }) {
            endDate = if (it < startDate) startDate else it
            pickEnd = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbsenceEditorSheet(
    initialAbsence: AbsenceEntity?,
    initialDate: GregorianDate,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (AbsenceEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var reason by remember { mutableStateOf(initialAbsence?.reason.orEmpty()) }
    var notes by remember { mutableStateOf(initialAbsence?.notes.orEmpty()) }
    var startDate by remember { mutableStateOf(initialAbsence?.startDate ?: initialDate) }
    var endDate by remember { mutableStateOf(initialAbsence?.endDate ?: initialDate) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                AppStrings.t(isArabic, "Enregistrer une absence", "تسجيل غياب"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(AppStrings.t(isArabic, "Motif *", "السبب *")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("absence_reason_input")
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickStart = true }, modifier = Modifier.weight(1f)) {
                    Text(AppStrings.t(isArabic, "Du ", "من ") + startDate.formatCompact())
                }
                OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f)) {
                    Text(AppStrings.t(isArabic, "Au ", "إلى ") + endDate.formatCompact())
                }
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(AppStrings.t(isArabic, "Notes", "ملاحظات")) },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (reason.isBlank()) return@Button
                    val safeEnd = if (endDate < startDate) startDate else endDate
                    onSave(
                        AbsenceEntity(
                            id = initialAbsence?.id ?: UUID.randomUUID().toString(),
                            startDateIso = startDate.formatIso(),
                            endDateIso = safeEnd.formatIso(),
                            reason = reason.trim(),
                            notes = notes.trim(),
                            createdAt = initialAbsence?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                },
                enabled = reason.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("absence_save_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(AppStrings.t(isArabic, "Enregistrer", "حفظ"))
            }
        }
    }

    if (pickStart) {
        TunisDatePickerDialog(startDate, isArabic, { pickStart = false }) {
            startDate = it
            if (endDate < it) endDate = it
            pickStart = false
        }
    }
    if (pickEnd) {
        TunisDatePickerDialog(endDate, isArabic, { pickEnd = false }) {
            endDate = if (it < startDate) startDate else it
            pickEnd = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HolidayOverrideSheet(
    holiday: ResolvedHoliday?,
    targetYear: Int,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (HolidayOverrideEntity) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isCustom = holiday == null || holiday.isCustom
    var nameFr by remember { mutableStateOf(holiday?.nameFr.orEmpty()) }
    var nameAr by remember { mutableStateOf(holiday?.nameAr.orEmpty()) }
    var descFr by remember { mutableStateOf(holiday?.descriptionFr.orEmpty()) }
    var descAr by remember { mutableStateOf(holiday?.descriptionAr.orEmpty()) }
    var startDate by remember { mutableStateOf(holiday?.startDate ?: GregorianDate(targetYear, 1, 1)) }
    var duration by remember { mutableStateOf((holiday?.durationDays ?: 1).toString()) }
    var isConfirmed by remember { mutableStateOf(holiday?.isConfirmed ?: true) }
    var sourceNote by remember { mutableStateOf(holiday?.sourceNote.orEmpty()) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (holiday == null) {
                    AppStrings.t(isArabic, "Ajouter une journée exceptionnelle", "إضافة يوم عطلة استثنائي")
                } else {
                    AppStrings.t(isArabic, "Modifier / Confirmer", "تعديل / تأكيد العيد")
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = nameFr,
                onValueChange = { nameFr = it },
                label = { Text(AppStrings.t(isArabic, "Nom (Français) *", "الاسم (بالفرنسية) *")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = nameAr,
                onValueChange = { nameAr = it },
                label = { Text(AppStrings.t(isArabic, "Nom (Arabe)", "الاسم (بالعربية)")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text(AppStrings.t(isArabic, "Date : ", "التاريخ : ") + startDate.formatIso())
            }
            OutlinedTextField(
                value = duration,
                onValueChange = { if (it.all(Char::isDigit)) duration = it },
                label = { Text(AppStrings.t(isArabic, "Durée (jours)", "المدة (أيام)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    AppStrings.t(isArabic, "Officiellement confirmé", "مؤكد رسمياً"),
                    style = MaterialTheme.typography.bodyLarge
                )
                Switch(checked = isConfirmed, onCheckedChange = { isConfirmed = it })
            }
            OutlinedTextField(
                value = sourceNote,
                onValueChange = { sourceNote = it },
                label = { Text(AppStrings.t(isArabic, "Source officielle / note", "المصدر الرسمي / ملاحظة")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = descFr,
                onValueChange = { descFr = it },
                label = { Text(AppStrings.t(isArabic, "Description (FR)", "الوصف (فرنسية)")) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = descAr,
                onValueChange = { descAr = it },
                label = { Text(AppStrings.t(isArabic, "Description (AR)", "الوصف (عربية)")) },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (nameFr.isBlank()) return@Button
                    val id = holiday?.id ?: "custom_${UUID.randomUUID()}"
                    val key = holiday?.baseKey ?: id
                    onSave(
                        HolidayOverrideEntity(
                            id = id,
                            baseKey = key,
                            year = startDate.year,
                            overrideDateIso = startDate.formatIso(),
                            durationDays = duration.toIntOrNull()?.coerceIn(1, 15) ?: 1,
                            nameFr = nameFr.trim(),
                            nameAr = nameAr.trim().ifBlank { nameFr.trim() },
                            descriptionFr = descFr.trim(),
                            descriptionAr = descAr.trim().ifBlank { descFr.trim() },
                            isConfirmed = isConfirmed,
                            isCustom = isCustom,
                            sourceNote = sourceNote.trim()
                        )
                    )
                },
                enabled = nameFr.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(AppStrings.t(isArabic, "Enregistrer", "حفظ"))
            }
        }
    }

    if (showDatePicker) {
        TunisDatePickerDialog(startDate, isArabic, { showDatePicker = false }) {
            startDate = it
            showDatePicker = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunisDatePickerDialog(
    initialDate: GregorianDate,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSelect: (GregorianDate) -> Unit
) {
    val initUtcMillis = remember(initialDate) {
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(initialDate.year, initialDate.month - 1, initialDate.day, 12, 0, 0)
        }.timeInMillis
    }
    val state = rememberDatePickerState(initialSelectedDateMillis = initUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis ?: initUtcMillis
                    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = millis }
                    onSelect(
                        GregorianDate(
                            year = cal.get(Calendar.YEAR),
                            month = cal.get(Calendar.MONTH) + 1,
                            day = cal.get(Calendar.DAY_OF_MONTH)
                        )
                    )
                }
            ) { Text(AppStrings.t(isArabic, "Choisir", "اختيار")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.t(isArabic, "Annuler", "إلغاء")) }
        }
    ) {
        DatePicker(state = state)
    }
}

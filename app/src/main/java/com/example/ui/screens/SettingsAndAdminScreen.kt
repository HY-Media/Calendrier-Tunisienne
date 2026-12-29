package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.date.HijriCalculationMethod
import com.example.core.holidays.ResolvedHoliday
import com.example.core.i18n.AppStrings
import com.example.data.local.AppLanguage
import com.example.data.prefs.PreferencesRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.MainUiState
import com.example.ui.components.HolidayStatusPill
import com.example.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetDarkMode: (Boolean) -> Unit,
    onSetHijriMethod: (HijriCalculationMethod) -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onOpenRegionPicker: () -> Unit,
    onSetPrayerMethod: (com.example.core.prayer.PrayerCalculationMethod) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetHolidayNotificationsEnabled: (Boolean) -> Unit,
    onSetHolidayNotifyDays: (Int) -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportIcs: () -> Unit,
    onExportPdf: () -> Unit,
    onPrintMonthly: () -> Unit,
    onPrintAnnual: () -> Unit,
    onOpenAdmin: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isArabic = state.settings.isArabic
    val context = LocalContext.current
    val ext = LocalExtendedColors.current
    var showGuide by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var notifPermissionGranted by remember {
        mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
        if (granted) onSetNotificationsEnabled(true)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        AppStrings.t(isArabic, "Paramètres", "الإعدادات"),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = AppStrings.t(isArabic, "Retour", "رجوع")
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Appearance & Language
                item {
                    SettingsSectionCard(AppStrings.t(isArabic, "Langue & Apparence", "اللغة والمظهر")) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            SegmentedButton(
                                selected = state.settings.language == AppLanguage.FR,
                                onClick = { onSetLanguage(AppLanguage.FR) },
                                shape = SegmentedButtonDefaults.itemShape(0, 2)
                            ) { Text("Français (LTR)") }
                            SegmentedButton(
                                selected = state.settings.language == AppLanguage.AR,
                                onClick = { onSetLanguage(AppLanguage.AR) },
                                shape = SegmentedButtonDefaults.itemShape(1, 2)
                            ) { Text("العربية (RTL)") }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                AppStrings.t(isArabic, "Mode sombre", "الوضع الداكن"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Switch(
                                checked = state.settings.darkMode,
                                onCheckedChange = onSetDarkMode
                            )
                        }
                    }
                }

                // Hijri Calculation
                item {
                    SettingsSectionCard(AppStrings.t(isArabic, "Calendrier hégirien", "التقويم الهجري")) {
                        HijriCalculationMethod.entries.forEach { method ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = state.settings.hijriMethod == method,
                                    onClick = { onSetHijriMethod(method) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        AppStrings.hijriMethodLabel(method, isArabic),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        AppStrings.hijriMethodDesc(method, isArabic),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "Ajustement manuel : ${if (state.settings.hijriOffsetDays >= 0) "+" else ""}${state.settings.hijriOffsetDays} jour(s)",
                                "تصحيح يدوي: ${if (state.settings.hijriOffsetDays >= 0) "+" else ""}${state.settings.hijriOffsetDays} يوم"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = ext.gold
                        )
                        Slider(
                            value = state.settings.hijriOffsetDays.toFloat(),
                            onValueChange = { onSetHijriOffset(it.toInt()) },
                            valueRange = -2f..2f,
                            steps = 3
                        )
                    }
                }

                // Prayer Times Settings
                item {
                    val currentRegion = com.example.core.prayer.PrayerTimesEngine.regionById(state.settings.prayerRegionId)
                    SettingsSectionCard(AppStrings.t(isArabic, "Horaires de prière", "أوقات الصلاة")) {
                        OutlinedButton(
                            onClick = onOpenRegionPicker,
                            modifier = Modifier.fillMaxWidth().testTag("settings_prayer_region_button")
                        ) {
                            Text(
                                AppStrings.t(
                                    isArabic,
                                    "Région : ${currentRegion.nameFr}",
                                    "الولاية : ${currentRegion.nameAr}"
                                )
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        com.example.core.prayer.PrayerCalculationMethod.entries.forEach { method ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = state.settings.prayerMethod == method,
                                    onClick = { onSetPrayerMethod(method) }
                                )
                                Text(
                                    text = method.displayName(isArabic),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Notifications
                item {
                    SettingsSectionCard(AppStrings.t(isArabic, "Notifications & Rappels", "الإشعارات والتذكيرات")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                AppStrings.t(isArabic, "Activer les rappels locaux", "تفعيل التذكيرات المحلية"),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.settings.notificationsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifPermissionGranted) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetNotificationsEnabled(enabled)
                                    }
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                AppStrings.t(isArabic, "Alerter avant les jours fériés", "التنبيه قبل الأعياد والعطل"),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.settings.holidayNotificationsEnabled,
                                onCheckedChange = onSetHolidayNotificationsEnabled,
                                enabled = state.settings.notificationsEnabled
                            )
                        }
                        if (state.settings.holidayNotificationsEnabled && state.settings.notificationsEnabled) {
                            Text(
                                text = AppStrings.t(
                                    isArabic,
                                    "Délai d'alerte : ${state.settings.holidayNotifyDaysBefore} jour(s) avant",
                                    "التنبيه قبل ${state.settings.holidayNotifyDaysBefore} يوم"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = state.settings.holidayNotifyDaysBefore.toFloat(),
                                onValueChange = { onSetHolidayNotifyDays(it.toInt()) },
                                valueRange = 0f..7f,
                                steps = 6
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Outlined.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = AppStrings.t(
                                        isArabic,
                                        "Les notifications nécessitent l'autorisation système et peuvent être retardées par l'économie de batterie lorsque l'application est fermée.",
                                        "تتطلب الإشعارات موافقة النظام وقد تتأخر بسبب وضع توفير البطارية عند إغلاق التطبيق."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Export & Print
                item {
                    SettingsSectionCard(AppStrings.t(isArabic, "Exportation, Impression & Sauvegarde", "التصدير والطباعة والنسخ الاحتياطي")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportPdf,
                                modifier = Modifier.weight(1f).testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onExportIcs,
                                modifier = Modifier.weight(1f).testTag("export_ics_button")
                            ) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ICS", maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPrintMonthly,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(isArabic, "Impr. mois", "طباعة شهر"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onPrintAnnual,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(isArabic, "Impr. année", "طباعة سنة"), maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onExportJson,
                                modifier = Modifier.weight(1f).testTag("export_json_button")
                            ) {
                                Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(isArabic, "Sauv. JSON", "نسخ JSON"), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onImportJson,
                                modifier = Modifier.weight(1f).testTag("import_json_button")
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(isArabic, "Restaurer", "استعادة"), maxLines = 1)
                            }
                        }
                    }
                }

                // Local Admin (PIN protected)
                item {
                    SettingsSectionCard(AppStrings.t(isArabic, "Administration locale", "الإدارة المحلية")) {
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "Modifier les jours fériés, confirmer officiellement les dates religieuses, ajouter des journées exceptionnelles et gérer le code PIN local.",
                                "تعديل الأعياد، تأكيد التواريخ الدينية رسمياً، إضافة أيام استثنائية وإدارة رمز PIN المحلي."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenAdmin,
                            modifier = Modifier.fillMaxWidth().testTag("open_admin_button")
                        ) {
                            Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(isArabic, "Ouvrir l'administration locale", "فتح الإدارة المحلية"))
                        }
                    }
                }

                // User Guide & Privacy Reset
                item {
                    SettingsSectionCard(AppStrings.t(isArabic, "Aide & Confidentialité", "المساعدة والخصوصية")) {
                        OutlinedButton(
                            onClick = { showGuide = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(isArabic, "Guide d'utilisation", "دليل الاستخدام"))
                        }
                        Text(
                            text = AppStrings.t(
                                isArabic,
                                "Aucun compte utilisateur, aucune collecte de données, stockage 100% local sur cet appareil (Africa/Tunis).",
                                "لا يوجد حساب مستخدم، لا يتم جمع أي بيانات، تخزين محلي 100% على هذا الجهاز (Africa/Tunis)."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().testTag("clear_all_data_button")
                        ) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.t(isArabic, "Supprimer toutes les données locales", "مسح جميع البيانات المحلية"))
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            title = { Text(AppStrings.t(isArabic, "Guide d'utilisation", "دليل الاستخدام")) },
            text = {
                Text(
                    AppStrings.t(
                        isArabic,
                        "1. Aucun compte requis : ouvrez l'application et utilisez-la immédiatement hors ligne.\n\n" +
                            "2. Double calendrier : chaque case affiche la date grégorienne et hégirienne (Africa/Tunis). Basculez entre Mois, Semaine et Année.\n\n" +
                            "3. Fêtes religieuses : affichées en doré avec le badge Prévisionnel. Un administrateur local peut les confirmer officiellement ou ajuster la date.\n\n" +
                            "4. RH & Congés : enregistrez vos congés, absences et choisissez librement vos jours travaillés.\n\n" +
                            "5. Sauvegarde : exportez régulièrement en JSON, ICS ou PDF depuis les Paramètres.",
                        "1. بدون حساب: استخدم التطبيق مباشرة دون اتصال بالإنترنت.\n\n" +
                            "2. تقويم مزدوج: يعرض كل يوم التاريخ الميلادي والهجري (Africa/Tunis) مع عرض شهري وأسبوعي وسنوي.\n\n" +
                            "3. الأعياد الدينية: تظهر باللون الذهبي كـ تقديرية، ويمكن تأكيدها أو تعديلها من الإدارة المحلية.\n\n" +
                            "4. الموارد البشرية: سجّل العطل والغيابات وحدّد أيام العمل الأسبوعية.\n\n" +
                            "5. النسخ الاحتياطي: صدّر بياناتك بصيغة JSON أو ICS أو PDF من الإعدادات."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showGuide = false }) {
                    Text(AppStrings.t(isArabic, "Fermer", "إغلاق"))
                }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(AppStrings.t(isArabic, "Tout supprimer ?", "مسح جميع البيانات؟")) },
            text = {
                Text(
                    AppStrings.t(
                        isArabic,
                        "Cette action effacera tous vos événements, congés, absences, modifications de jours fériés et préférences locales. Pensez à exporter un JSON avant.",
                        "سيتم حذف جميع الأحداث والعطل والغيابات والتعديلات المحلية نهائياً. يُنصح بتصدير نسخة JSON أولاً."
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClear = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(AppStrings.t(isArabic, "Supprimer", "حذف"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(AppStrings.t(isArabic, "Annuler", "إلغاء"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalAdminScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onUnlock: () -> Unit,
    onSetPin: (String) -> Unit,
    onEditHoliday: (ResolvedHoliday) -> Unit,
    onAddCustomHoliday: () -> Unit,
    onDeleteOverride: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isArabic = state.settings.isArabic
    var pinInput by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    val yearHolidays = state.holidaysForDisplayedYear

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        AppStrings.t(isArabic, "Administration locale", "الإدارة المحلية"),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (state.settings.hasPin && !state.adminUnlocked) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        AppStrings.t(isArabic, "Saisir le code PIN local", "أدخل رمز PIN المحلي"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        AppStrings.t(
                            isArabic,
                            "Ce code PIN évite les modifications accidentelles. Il ne constitue pas une sécurité forte contre un accès direct au stockage de l'appareil.",
                            "هذا الرمز يمنع التعديلات العرضية ولا يُعد حماية مشفرة قوية ضد من يملك وصولاً مباشراً لملفات الجهاز."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 8 && it.all(Char::isDigit)) {
                                pinInput = it
                                pinError = false
                            }
                        },
                        label = { Text("PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = pinError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinError) {
                        Text(
                            AppStrings.t(isArabic, "Code PIN incorrect.", "رمز PIN غير صحيح."),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(
                        onClick = {
                            if (PreferencesRepository.verifyPin(pinInput, state.settings.pinHash)) {
                                onUnlock()
                            } else {
                                pinError = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(AppStrings.t(isArabic, "Déverrouiller", "فتح"))
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 780.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = AppStrings.t(
                                    isArabic,
                                    "Note : Le code PIN local sert uniquement à prévenir les modifications accidentelles et n'offre pas une protection forte contre un accès physique au stockage.",
                                    "ملاحظة: رمز PIN المحلي مخصص فقط لتجنب التعديل العرضي ولا يوفر حماية قوية ضد الوصول المباشر إلى تخزين الجهاز."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // PIN Config Card
                    item {
                        SettingsSectionCard(AppStrings.t(isArabic, "Code PIN local", "رمز PIN المحلي")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newPin,
                                    onValueChange = { if (it.length <= 8 && it.all(Char::isDigit)) newPin = it },
                                    label = { Text(AppStrings.t(isArabic, "Nouveau PIN (4–8 chiffres)", "رمز جديد (4-8 أرقام)")) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (newPin.length >= 4) {
                                            onSetPin(newPin)
                                            newPin = ""
                                        }
                                    },
                                    enabled = newPin.length >= 4
                                ) {
                                    Text(AppStrings.t(isArabic, "Définir", "حفظ"))
                                }
                            }
                            if (state.settings.hasPin) {
                                TextButton(onClick = { onSetPin("") }) {
                                    Text(
                                        AppStrings.t(isArabic, "Retirer le code PIN", "إزالة رمز PIN"),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    // Add Exceptional Holiday
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                AppStrings.t(
                                    isArabic,
                                    "Jours fériés ${state.displayedYear}",
                                    "الأعياد والعطل ${state.displayedYear}"
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(onClick = onAddCustomHoliday) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.t(isArabic, "Exceptionnel", "يوم استثنائي"))
                            }
                        }
                    }

                    items(yearHolidays.size) { idx ->
                        val h = yearHolidays[idx]
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            h.displayName(isArabic),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        HolidayStatusPill(isConfirmed = h.isConfirmed, isArabic = isArabic)
                                    }
                                    Text(
                                        "${h.startDate.formatIso()} (${h.durationDays} j)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (h.sourceNote.isNotBlank()) {
                                        Text(
                                            h.sourceNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                IconButton(onClick = { onEditHoliday(h) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null)
                                }
                                if (h.isCustom) {
                                    IconButton(onClick = { onDeleteOverride(h.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteForever,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

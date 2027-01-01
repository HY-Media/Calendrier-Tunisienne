import { useRef, useState } from 'react';
import {
  Bell,
  Download,
  Edit3,
  Info,
  Lock,
  Plus,
  Printer,
  Shield,
  Trash2,
  Upload,
} from 'lucide-react';
import type {
  AppSettings,
  HijriCalculationMethod,
  ObligatoryPrayerType,
  PrayerCalculationMethod,
  ResolvedHoliday,
} from '../types';
import { OBLIGATORY_PRAYERS } from '../types';
import { formatIso } from '../core/date';
import {
  hijriMethodDesc,
  hijriMethodLabel,
  prayerMethodLabel,
  prayerName,
  t,
} from '../core/i18n';
import {
  getNotificationPermission,
  requestNotificationPermission,
} from '../core/notifications';
import { regionById } from '../core/prayer';
import { verifyPin } from '../core/storage';

export function SettingsScreen({
  settings,
  displayedYear,
  holidaysForDisplayedYear,
  onUpdateSettings,
  onOpenRegionPicker,
  onTogglePrayerType,
  onSendTestNotification,
  onExportJson,
  onImportJson,
  onExportIcs,
  onClearAllData,
  onEditHoliday,
  onAddCustomHoliday,
  onDeleteOverride,
  onSetAdminPin,
  onToast,
}: {
  settings: AppSettings;
  displayedYear: number;
  holidaysForDisplayedYear: ResolvedHoliday[];
  onUpdateSettings: (patch: Partial<AppSettings>) => void;
  onOpenRegionPicker: () => void;
  onTogglePrayerType: (pt: ObligatoryPrayerType) => void;
  onSendTestNotification: (isPrayer: boolean) => void;
  onExportJson: () => void;
  onImportJson: (text: string) => void;
  onExportIcs: () => void;
  onClearAllData: () => void;
  onEditHoliday: (h: ResolvedHoliday) => void;
  onAddCustomHoliday: () => void;
  onDeleteOverride: (id: string) => void;
  onSetAdminPin: (pin: string) => void;
  onToast: (msg: string) => void;
}) {
  const isArabic = settings.language === 'AR';
  const fileRef = useRef<HTMLInputElement>(null);
  const currentRegion = regionById(settings.prayerRegionId);

  const [permStatus, setPermStatus] = useState(getNotificationPermission());
  const [adminOpen, setAdminOpen] = useState(false);
  const [adminUnlocked, setAdminUnlocked] = useState(false);
  const [pinInput, setPinInput] = useState('');
  const [newPin, setNewPin] = useState('');
  const [pinError, setPinError] = useState(false);

  const handleRequestPerm = async () => {
    const res = await requestNotificationPermission();
    setPermStatus(res);
    if (res === 'granted') {
      onUpdateSettings({ notificationsEnabled: true });
      onToast(t(isArabic, 'Notifications navigateur autorisées.', 'تم تفعيل إشعارات المتصفح.'));
    }
  };

  const handleUnlockAdmin = async () => {
    const ok = await verifyPin(pinInput, settings.pinHash);
    if (ok) {
      setAdminUnlocked(true);
      setPinError(false);
      setPinInput('');
    } else {
      setPinError(true);
    }
  };

  return (
    <div className="page-container">
      <div className="page-header">
        <div>
          <h1 className="page-title">{t(isArabic, 'Paramètres & Administration', 'الإعدادات والإدارة')}</h1>
          <p className="page-desc">
            {t(
              isArabic,
              '100% local dans votre navigateur • Compatible avec la sauvegarde JSON Android',
              'محلي 100% داخل المتصفح • متوافق مع نسخة JSON لتطبيق أندرويد',
            )}
          </p>
        </div>
      </div>

      <div className="settings-grid">
        <div className="stack" style={{ gap: 16 }}>
        {/* Language & Theme */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">{t(isArabic, 'Langue & Apparence', 'اللغة والمظهر')}</h2>
          </div>
          <div className="segmented" style={{ width: '100%', marginBottom: 12 }}>
            <button
              type="button"
              id="lang-fr-btn"
              className={`segmented-btn ${settings.language === 'FR' ? 'active' : ''}`}
              style={{ flex: 1 }}
              onClick={() => onUpdateSettings({ language: 'FR' })}
            >
              Français (LTR)
            </button>
            <button
              type="button"
              id="lang-ar-btn"
              className={`segmented-btn ${settings.language === 'AR' ? 'active' : ''}`}
              style={{ flex: 1 }}
              onClick={() => onUpdateSettings({ language: 'AR' })}
            >
              العربية (RTL)
            </button>
          </div>
          <div className="switch-row">
            <span style={{ fontWeight: 600 }}>{t(isArabic, 'Mode sombre', 'الوضع الداكن')}</span>
            <label className="switch">
              <input
                id="dark-mode-switch"
                type="checkbox"
                checked={settings.darkMode}
                onChange={(e) => onUpdateSettings({ darkMode: e.target.checked })}
              />
              <span className="switch-slider" />
            </label>
          </div>
        </section>

        {/* Hijri Calendar Settings */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">{t(isArabic, 'Calendrier hégirien', 'التقويم الهجري')}</h2>
          </div>
          <div className="stack" style={{ gap: 8, marginBottom: 12 }}>
            {(['TUNISIA_VISIBILITY', 'UMM_AL_QURA', 'TABULAR_CIVIL', 'ASTRONOMICAL'] as HijriCalculationMethod[]).map(
              (method) => (
                <label key={method} className="list-item" style={{ cursor: 'pointer', paddingBlock: 10 }}>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>
                      {hijriMethodLabel(method, isArabic)}
                    </div>
                    <div style={{ fontSize: '0.74rem', color: 'var(--ink-muted)' }}>
                      {hijriMethodDesc(method, isArabic)}
                    </div>
                  </div>
                  <input
                    type="radio"
                    name="hijriMethod"
                    checked={settings.hijriMethod === method}
                    onChange={() => onUpdateSettings({ hijriMethod: method })}
                  />
                </label>
              ),
            )}
          </div>
          <label className="field">
            <span className="field-label" style={{ color: 'var(--gold)' }}>
              {t(
                isArabic,
                `Ajustement manuel : ${settings.hijriOffsetDays >= 0 ? '+' : ''}${settings.hijriOffsetDays} jour(s)`,
                `تصحيح يدوي: ${settings.hijriOffsetDays >= 0 ? '+' : ''}${settings.hijriOffsetDays} يوم`,
              )}
            </span>
            <input
              type="range"
              className="range-input"
              min={-2}
              max={2}
              step={1}
              value={settings.hijriOffsetDays}
              onChange={(e) => onUpdateSettings({ hijriOffsetDays: Number(e.target.value) })}
            />
          </label>
        </section>

        {/* Local Admin */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">{t(isArabic, 'Administration locale', 'الإدارة المحلية')}</h2>
            <Shield size={18} style={{ color: 'var(--primary)' }} />
          </div>
          <p className="card-subtitle" style={{ marginBottom: 12 }}>
            {t(
              isArabic,
              'Confirmer officiellement les fêtes religieuses, modifier les dates et ajouter des journées exceptionnelles.',
              'تأكيد التواريخ الدينية رسمياً وتعديل الأعياد وإضافة أيام استثنائية.',
            )}
          </p>
          <button
            type="button"
            className="btn btn-primary"
            style={{ width: '100%' }}
            onClick={() => {
              setAdminOpen((v) => !v);
              if (!settings.pinHash) setAdminUnlocked(true);
            }}
          >
            <Shield size={16} />
            <span>
              {adminOpen
                ? t(isArabic, "Masquer l'administration", 'إخفاء الإدارة')
                : t(isArabic, "Ouvrir l'administration locale", 'فتح الإدارة المحلية')}
            </span>
          </button>
        </section>
        </div>

        <div className="stack" style={{ gap: 16 }}>
        {/* Prayer Times Settings */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">{t(isArabic, 'Horaires de prière', 'أوقات الصلاة')}</h2>
          </div>
          <button
            type="button"
            className="btn btn-outline"
            style={{ width: '100%', marginBottom: 12 }}
            onClick={onOpenRegionPicker}
          >
            {t(
              isArabic,
              `Région : ${currentRegion.nameFr}`,
              `الولاية : ${currentRegion.nameAr}`,
            )}
          </button>
          <div className="stack" style={{ gap: 6 }}>
            {(['TUNISIA_MINISTRY', 'MWL', 'EGYPTIAN'] as PrayerCalculationMethod[]).map((method) => (
              <label key={method} className="list-item" style={{ cursor: 'pointer', paddingBlock: 10 }}>
                <span style={{ fontSize: '0.88rem', fontWeight: 600 }}>
                  {prayerMethodLabel(method, isArabic)}
                </span>
                <input
                  type="radio"
                  name="prayerMethod"
                  checked={settings.prayerMethod === method}
                  onChange={() => onUpdateSettings({ prayerMethod: method })}
                />
              </label>
            ))}
          </div>
        </section>

        {/* Notifications Panel */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">{t(isArabic, 'Notifications & Rappels', 'الإشعارات والتذكيرات')}</h2>
            <Bell size={18} style={{ color: 'var(--gold)' }} />
          </div>

          <div className="switch-row">
            <span style={{ fontWeight: 600 }}>
              {t(isArabic, 'Activer les rappels locaux', 'تفعيل التذكيرات المحلية')}
            </span>
            <label className="switch">
              <input
                type="checkbox"
                checked={settings.notificationsEnabled}
                onChange={(e) => {
                  const enabled = e.target.checked;
                  if (enabled && permStatus === 'default') handleRequestPerm();
                  onUpdateSettings({ notificationsEnabled: enabled });
                }}
              />
              <span className="switch-slider" />
            </label>
          </div>

          {permStatus === 'default' && (
            <button
              type="button"
              className="btn btn-outline btn-sm"
              style={{ width: '100%', marginTop: 8 }}
              onClick={handleRequestPerm}
            >
              <Bell size={14} />
              <span>{t(isArabic, 'Autoriser les notifications navigateur', 'السماح بإشعارات المتصفح')}</span>
            </button>
          )}

          <hr className="divider" />

          <div className="switch-row">
            <div>
              <div style={{ fontWeight: 600 }}>
                {t(isArabic, 'Alertes des prières (5 prières)', 'تنبيهات الصلوات الخمس')}
              </div>
              <div style={{ fontSize: '0.75rem', color: 'var(--ink-subtle)' }}>
                {t(isArabic, 'Selon votre gouvernorat', 'حسب ولايتك المختارة')}
              </div>
            </div>
            <label className="switch">
              <input
                type="checkbox"
                disabled={!settings.notificationsEnabled}
                checked={settings.prayerNotificationsEnabled}
                onChange={(e) => onUpdateSettings({ prayerNotificationsEnabled: e.target.checked })}
              />
              <span className="switch-slider" />
            </label>
          </div>

          {settings.notificationsEnabled && settings.prayerNotificationsEnabled && (
            <div className="stack" style={{ gap: 10, marginTop: 8 }}>
              <div className="chips-row">
                {OBLIGATORY_PRAYERS.map((pt) => (
                  <button
                    key={pt}
                    type="button"
                    className={`chip ${settings.enabledPrayerTypes.includes(pt) ? 'active' : ''}`}
                    onClick={() => onTogglePrayerType(pt)}
                  >
                    {prayerName(pt, isArabic)}
                  </button>
                ))}
              </div>
              <div className="chips-row">
                {[0, 5, 10, 15, 30].map((mins) => (
                  <button
                    key={mins}
                    type="button"
                    className={`chip ${settings.prayerNotifyMinutesBefore === mins ? 'active' : ''}`}
                    onClick={() => onUpdateSettings({ prayerNotifyMinutesBefore: mins })}
                  >
                    {mins === 0
                      ? t(isArabic, "À l'heure", 'عند الوقت')
                      : t(isArabic, `${mins} min avant`, `قبل ${mins} د`)}
                  </button>
                ))}
              </div>
            </div>
          )}

          <hr className="divider" />

          <div className="switch-row">
            <span style={{ fontSize: '0.88rem' }}>
              {t(isArabic, 'Alerter avant les jours fériés', 'التنبيه قبل الأعياد والعطل')}
            </span>
            <label className="switch">
              <input
                type="checkbox"
                disabled={!settings.notificationsEnabled}
                checked={settings.holidayNotificationsEnabled}
                onChange={(e) => onUpdateSettings({ holidayNotificationsEnabled: e.target.checked })}
              />
              <span className="switch-slider" />
            </label>
          </div>

          {settings.notificationsEnabled && settings.holidayNotificationsEnabled && (
            <label className="field" style={{ marginTop: 6 }}>
              <span className="field-label">
                {t(
                  isArabic,
                  `Délai : ${settings.holidayNotifyDaysBefore} jour(s) avant`,
                  `التنبيه قبل ${settings.holidayNotifyDaysBefore} يوم`,
                )}
              </span>
              <input
                type="range"
                className="range-input"
                min={0}
                max={7}
                step={1}
                value={settings.holidayNotifyDaysBefore}
                onChange={(e) => onUpdateSettings({ holidayNotifyDaysBefore: Number(e.target.value) })}
              />
            </label>
          )}

          <div className="switch-row" style={{ marginTop: 6 }}>
            <span style={{ fontSize: '0.88rem' }}>
              {t(isArabic, 'Rappels des congés (RH)', 'تذكيرات الإجازات')}
            </span>
            <label className="switch">
              <input
                type="checkbox"
                disabled={!settings.notificationsEnabled}
                checked={settings.leaveNotificationsEnabled}
                onChange={(e) => onUpdateSettings({ leaveNotificationsEnabled: e.target.checked })}
              />
              <span className="switch-slider" />
            </label>
          </div>

          <div className="form-grid-2" style={{ marginTop: 12 }}>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => onSendTestNotification(true)}>
              {t(isArabic, 'Tester prière', 'تجربة صلاة')}
            </button>
            <button type="button" className="btn btn-outline btn-sm" onClick={() => onSendTestNotification(false)}>
              {t(isArabic, 'Tester événement', 'تجربة حدث')}
            </button>
          </div>

          <div className="info-banner" style={{ marginTop: 12 }}>
            <Info size={16} style={{ flexShrink: 0, color: 'var(--primary)' }} />
            <span>
              {t(
                isArabic,
                "Sur le web, les notifications locales se déclenchent tant que l'onglet est ouvert (et utilisent l'API Notification du navigateur avec repli toast).",
                'على الويب، تعمل التنبيهات المحلية طالما أن الصفحة مفتوحة (عبر واجهة إشعارات المتصفح).',
              )}
            </span>
          </div>
        </section>

        {/* Export, Import & Print */}
        <section className="card">
          <div className="card-header">
            <h2 className="card-title">{t(isArabic, 'Export, Sauvegarde & Impression', 'التصدير والنسخ الاحتياطي والطباعة')}</h2>
          </div>
          <div className="form-grid-2" style={{ marginBottom: 10 }}>
            <button type="button" className="btn btn-primary" onClick={onExportJson}>
              <Download size={16} />
              <span>{t(isArabic, 'Sauv. JSON', 'نسخ JSON')}</span>
            </button>
            <button type="button" className="btn btn-outline" onClick={() => fileRef.current?.click()}>
              <Upload size={16} />
              <span>{t(isArabic, 'Restaurer JSON', 'استعادة JSON')}</span>
            </button>
            <button type="button" className="btn btn-outline" onClick={onExportIcs}>
              <Download size={16} />
              <span>{t(isArabic, 'Exporter ICS', 'تصدير ICS')}</span>
            </button>
            <button type="button" className="btn btn-outline" onClick={() => window.print()}>
              <Printer size={16} />
              <span>{t(isArabic, 'Imprimer / PDF', 'طباعة / PDF')}</span>
            </button>
          </div>
          <input
            ref={fileRef}
            type="file"
            accept=".json,application/json"
            style={{ display: 'none' }}
            onChange={(e) => {
              const file = e.target.files?.[0];
              if (!file) return;
              file.text().then(onImportJson);
              e.target.value = '';
            }}
          />
          <button
            type="button"
            className="btn btn-danger"
            style={{ width: '100%' }}
            onClick={() => {
              if (
                window.confirm(
                  t(
                    isArabic,
                    'Supprimer toutes les données locales ? Pensez à exporter un JSON avant.',
                    'مسح جميع البيانات المحلية نهائياً؟ يُنصح بتصدير نسخة JSON أولاً.',
                  ),
                )
              ) {
                onClearAllData();
              }
            }}
          >
            <Trash2 size={16} />
            <span>{t(isArabic, 'Supprimer toutes les données locales', 'مسح جميع البيانات المحلية')}</span>
          </button>
        </section>
        </div>
      </div>

      {/* Expandable Local Admin Panel */}
      {adminOpen && (
        <section className="card">
          {settings.pinHash && !adminUnlocked ? (
            <div style={{ maxWidth: 380, margin: '0 auto', textAlign: 'center' }} className="stack">
              <Lock size={34} style={{ margin: '0 auto', color: 'var(--primary)' }} />
              <h3 className="card-title">{t(isArabic, 'Saisir le code PIN local', 'أدخل رمز PIN المحلي')}</h3>
              <input
                type="password"
                className="input"
                placeholder="PIN"
                value={pinInput}
                onChange={(e) => {
                  setPinInput(e.target.value.replace(/\D/g, '').slice(0, 8));
                  setPinError(false);
                }}
              />
              {pinError && (
                <p style={{ color: 'var(--red)', fontSize: '0.82rem' }}>
                  {t(isArabic, 'Code PIN incorrect.', 'رمز PIN غير صحيح.')}
                </p>
              )}
              <button type="button" className="btn btn-primary" onClick={handleUnlockAdmin}>
                {t(isArabic, 'Déverrouiller', 'فتح')}
              </button>
            </div>
          ) : (
            <div className="stack" style={{ gap: 16 }}>
              <div className="card-header" style={{ marginBottom: 0 }}>
                <h2 className="card-title">
                  {t(isArabic, `Jours fériés ${displayedYear}`, `الأعياد والعطل ${displayedYear}`)}
                </h2>
                <button type="button" className="btn btn-primary btn-sm" onClick={onAddCustomHoliday}>
                  <Plus size={14} />
                  <span>{t(isArabic, 'Jour exceptionnel', 'يوم استثنائي')}</span>
                </button>
              </div>

              <div className="form-grid-2" style={{ maxWidth: 460 }}>
                <input
                  type="password"
                  className="input"
                  placeholder={t(isArabic, 'Nouveau PIN (4–8 chiffres)', 'رمز PIN جديد (4-8 أرقام)')}
                  value={newPin}
                  onChange={(e) => setNewPin(e.target.value.replace(/\D/g, '').slice(0, 8))}
                />
                <div style={{ display: 'flex', gap: 8 }}>
                  <button
                    type="button"
                    className="btn btn-outline"
                    disabled={newPin.length < 4}
                    onClick={() => {
                      onSetAdminPin(newPin);
                      setNewPin('');
                    }}
                  >
                    {t(isArabic, 'Définir PIN', 'حفظ PIN')}
                  </button>
                  {settings.pinHash && (
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => onSetAdminPin('')}>
                      {t(isArabic, 'Retirer', 'إزالة')}
                    </button>
                  )}
                </div>
              </div>

              <div className="stack">
                {holidaysForDisplayedYear.map((h) => (
                  <div key={h.id} className="list-item">
                    <div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                        <span className="item-title">{isArabic ? h.nameAr : h.nameFr}</span>
                        <span className={`pill ${h.isConfirmed ? 'pill-confirmed' : 'pill-provisional'}`}>
                          {h.isConfirmed ? t(isArabic, 'Officiel', 'رسمي') : t(isArabic, 'Prévisionnel', 'تقديري')}
                        </span>
                      </div>
                      <div className="item-meta">
                        {formatIso(h.startDate)} ({h.durationDays} {t(isArabic, 'j', 'يوم')})
                        {h.sourceNote ? ` • ${h.sourceNote}` : ''}
                      </div>
                    </div>
                    <div className="item-actions">
                      <button type="button" className="icon-btn" onClick={() => onEditHoliday(h)} aria-label="Modifier">
                        <Edit3 size={15} />
                      </button>
                      {h.isCustom && (
                        <button
                          type="button"
                          className="icon-btn"
                          style={{ color: 'var(--red)' }}
                          onClick={() => onDeleteOverride(h.id)}
                          aria-label="Supprimer"
                        >
                          <Trash2 size={15} />
                        </button>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </section>
      )}
    </div>
  );
}

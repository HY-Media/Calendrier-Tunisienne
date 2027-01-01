import { useEffect, useMemo, useState } from 'react';
import {
  Bell,
  BellOff,
  Check,
  MapPin,
  Moon,
  Search,
  Sun,
  Sunrise,
  Sunset,
  X,
} from 'lucide-react';
import type { DailyPrayerTimes, PrayerType, TunisiaRegion } from '../types';
import { currentMinutesInTunis } from '../core/date';
import { prayerMethodLabel, prayerName, t } from '../core/i18n';
import { formatMinutes, minutesForPrayer, nextPrayer, TUNISIA_REGIONS } from '../core/prayer';

function PrayerIcon({ type, size = 16 }: { type: PrayerType; size?: number }) {
  switch (type) {
    case 'FAJR':
    case 'SUNRISE':
      return <Sunrise size={size} />;
    case 'DHUHR':
    case 'ASR':
      return <Sun size={size} />;
    case 'MAGHRIB':
      return <Sunset size={size} />;
    case 'ISHA':
      return <Moon size={size} />;
  }
}

interface PrayerTimesCardProps {
  prayerTimes: DailyPrayerTimes;
  isToday: boolean;
  isArabic: boolean;
  notificationsEnabled: boolean;
  onToggleNotifications: () => void;
  onOpenRegionPicker: () => void;
}

export function PrayerTimesCard({
  prayerTimes,
  isToday,
  isArabic,
  notificationsEnabled,
  onToggleNotifications,
  onOpenRegionPicker,
}: PrayerTimesCardProps) {
  const [nowMinutes, setNowMinutes] = useState(() => currentMinutesInTunis());

  useEffect(() => {
    if (!isToday) return;
    const id = window.setInterval(() => setNowMinutes(currentMinutesInTunis()), 30_000);
    return () => window.clearInterval(id);
  }, [isToday]);

  const next = isToday ? nextPrayer(prayerTimes, nowMinutes) : null;
  const mainPrayers: PrayerType[] = ['FAJR', 'DHUHR', 'ASR', 'MAGHRIB', 'ISHA'];

  const countdown = next
    ? (() => {
        const hrs = Math.floor(next.minutesRemaining / 60);
        const mins = next.minutesRemaining % 60;
        if (hrs > 0) {
          return t(isArabic, `${hrs}h ${String(mins).padStart(2, '0')}m`, `${hrs} س ${mins} د`);
        }
        return t(isArabic, `${mins} min`, `${mins} دقيقة`);
      })()
    : null;

  return (
    <section className="card" id="prayer-times-card">
      <div className="card-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
          <div
            className="item-icon-badge"
            style={{ background: 'var(--gold-bg)', color: 'var(--gold)' }}
          >
            <Moon size={18} />
          </div>
          <div>
            <h2 className="card-title">{t(isArabic, 'Horaires de prière', 'أوقات الصلاة')}</h2>
            <p className="card-subtitle">
              {t(
                isArabic,
                `Chourouk ${formatMinutes(prayerTimes.sunriseMinutes)}`,
                `الشروق ${formatMinutes(prayerTimes.sunriseMinutes)}`,
              )}
            </p>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <button
            type="button"
            id="prayer-notif-toggle-btn"
            className="icon-btn"
            onClick={onToggleNotifications}
            title={t(
              isArabic,
              notificationsEnabled ? 'Désactiver les alertes de prière' : 'Activer les alertes de prière',
              notificationsEnabled ? 'إيقاف تنبيهات الصلاة' : 'تفعيل تنبيهات الصلاة',
            )}
            style={{
              color: notificationsEnabled ? 'var(--gold)' : 'var(--ink-subtle)',
              borderColor: notificationsEnabled ? 'rgba(184, 134, 11, 0.4)' : undefined,
              background: notificationsEnabled ? 'var(--gold-bg)' : undefined,
            }}
          >
            {notificationsEnabled ? <Bell size={17} /> : <BellOff size={17} />}
          </button>

          <button
            type="button"
            id="prayer-region-btn"
            className="btn btn-sm"
            onClick={onOpenRegionPicker}
            style={{
              background: 'var(--primary-bg)',
              color: 'var(--primary-bg-ink)',
              borderRadius: 999,
            }}
          >
            <MapPin size={14} />
            <span>{isArabic ? prayerTimes.region.nameAr : prayerTimes.region.nameFr}</span>
          </button>
        </div>
      </div>

      {next && countdown && (
        <div className="prayer-banner">
          <span>
            {t(
              isArabic,
              `Prochaine prière : ${prayerName(next.type, false)} (${formatMinutes(minutesForPrayer(prayerTimes, next.type))})`,
              `الصلاة القادمة: ${prayerName(next.type, true)} (${formatMinutes(minutesForPrayer(prayerTimes, next.type))})`,
            )}
          </span>
          <span className="prayer-countdown">{countdown}</span>
        </div>
      )}

      <div className="prayer-grid">
        {mainPrayers.map((pt) => {
          const isNext = next?.type === pt;
          return (
            <div key={pt} className={`prayer-tile ${isNext ? 'next' : ''}`}>
              <span style={{ color: isNext ? '#f5df96' : 'var(--gold)' }}>
                <PrayerIcon type={pt} size={17} />
              </span>
              <span className="prayer-tile-name">{prayerName(pt, isArabic)}</span>
              <span className="prayer-tile-time">{formatMinutes(minutesForPrayer(prayerTimes, pt))}</span>
            </div>
          );
        })}
      </div>

      <p className="prayer-note">
        {t(
          isArabic,
          `Calcul astronomique local (${prayerMethodLabel(prayerTimes.method, false)}) • Africa/Tunis • À titre indicatif.`,
          `حساب فلكي محلي (${prayerMethodLabel(prayerTimes.method, true)}) • بتوقيت تونس • للأغراض الاسترشادية.`,
        )}
      </p>
    </section>
  );
}

export function CompactPrayerStrip({
  prayerTimes,
  isArabic,
  onOpenRegionPicker,
}: {
  prayerTimes: DailyPrayerTimes;
  isArabic: boolean;
  onOpenRegionPicker: () => void;
}) {
  const mainPrayers: PrayerType[] = ['FAJR', 'DHUHR', 'ASR', 'MAGHRIB', 'ISHA'];
  return (
    <div
      style={{
        background: 'var(--surface-low)',
        border: '1px solid var(--outline)',
        borderRadius: 'var(--radius-md)',
        padding: 12,
      }}
    >
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          marginBottom: 8,
        }}
      >
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, fontSize: '0.8rem', fontWeight: 700 }}>
          <Moon size={14} style={{ color: 'var(--gold)' }} />
          {t(
            isArabic,
            `Prières (${prayerTimes.region.nameFr})`,
            `الصلاة (${prayerTimes.region.nameAr})`,
          )}
        </span>
        <button type="button" className="btn btn-ghost btn-sm" onClick={onOpenRegionPicker}>
          {t(isArabic, 'Changer', 'تغيير')}
        </button>
      </div>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(5, 1fr)', gap: 4, textAlign: 'center' }}>
        {mainPrayers.map((pt) => (
          <div key={pt}>
            <div style={{ fontSize: '0.68rem', color: 'var(--ink-subtle)' }}>{prayerName(pt, isArabic)}</div>
            <div style={{ fontSize: '0.8rem', fontWeight: 800, fontVariantNumeric: 'tabular-nums' }}>
              {formatMinutes(minutesForPrayer(prayerTimes, pt))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function RegionPickerModal({
  selectedRegionId,
  isArabic,
  onSelect,
  onClose,
}: {
  selectedRegionId: string;
  isArabic: boolean;
  onSelect: (region: TunisiaRegion) => void;
  onClose: () => void;
}) {
  const [query, setQuery] = useState('');
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return TUNISIA_REGIONS;
    return TUNISIA_REGIONS.filter(
      (r) => r.nameFr.toLowerCase().includes(q) || r.nameAr.toLowerCase().includes(q),
    );
  }, [query]);

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()} role="dialog" aria-modal="true">
        <div className="modal-header">
          <h2 className="modal-title">
            {t(isArabic, 'Choisir un gouvernorat (24 régions)', 'اختر الولاية (24 ولاية تونسية)')}
          </h2>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Fermer">
            <X size={18} />
          </button>
        </div>

        <div style={{ position: 'relative' }}>
          <Search
            size={16}
            style={{
              position: 'absolute',
              top: '50%',
              transform: 'translateY(-50%)',
              insetInlineStart: 12,
              color: 'var(--ink-subtle)',
            }}
          />
          <input
            id="region-search-input"
            className="input"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={t(isArabic, 'Tunis, Sfax, Sousse...', 'تونس، صفاقس، سوسة...')}
            style={{ paddingInlineStart: 36 }}
            autoFocus
          />
        </div>

        <div className="region-list">
          {filtered.map((region) => {
            const selected = region.id === selectedRegionId;
            return (
              <button
                key={region.id}
                type="button"
                id={`region-item-${region.id}`}
                className={`region-item ${selected ? 'selected' : ''}`}
                onClick={() => onSelect(region)}
              >
                <div>
                  <div style={{ fontWeight: 700, fontSize: '0.88rem' }}>
                    {isArabic ? region.nameAr : region.nameFr}
                  </div>
                  <div style={{ fontSize: '0.72rem', color: 'var(--ink-subtle)' }}>
                    {isArabic ? region.nameFr : region.nameAr}
                  </div>
                </div>
                {selected && <Check size={16} style={{ color: 'var(--primary)' }} />}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}

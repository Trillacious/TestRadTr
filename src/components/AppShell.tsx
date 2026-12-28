import React, { useEffect, useState } from 'react';
import { Radio, ShieldCheck, X } from 'lucide-react';
import type { ScannerSettings, ScannerTab } from '../types/models';

interface AppShellProps {
  currentTab: ScannerTab;
  onSelectTab: (tab: ScannerTab) => void;
  navItems: Array<{ tab: ScannerTab; label: string; icon: React.ReactNode }>;
  children: React.ReactNode;
  miniBar?: React.ReactNode;
}

export const AppShell: React.FC<AppShellProps> = ({
  currentTab,
  onSelectTab,
  navItems,
  children,
  miniBar,
}) => {
  return (
    <div className="relative z-10 flex min-h-screen w-full" style={{ backgroundColor: 'transparent' }}>
      {/* Desktop Navigation Rail */}
      <aside
        className="hidden lg:flex flex-col items-center gap-1.5 py-4 px-2 border-r sticky top-0 h-screen w-[88px] shrink-0 backdrop-blur-md"
        style={{ backgroundColor: 'color-mix(in srgb, var(--bg2) 92%, transparent)', borderColor: 'var(--line)' }}
        aria-label="Primary navigation"
      >
        <div className="mb-3 flex flex-col items-center gap-1">
          <img src="/assets/icon.png" alt="Trill Safe Hood" className="w-10 h-10 rounded-xl object-cover" />
        </div>
        {navItems.map((item) => {
          const active = currentTab === item.tab;
          return (
            <button
              key={item.tab}
              type="button"
              onClick={() => onSelectTab(item.tab)}
              className="w-full min-h-[54px] rounded-xl flex flex-col items-center justify-center gap-1 px-1 transition-colors cursor-pointer whitespace-nowrap shrink-0"
              style={{
                backgroundColor: active ? 'color-mix(in srgb, var(--accent) 16%, transparent)' : 'transparent',
                color: active ? 'var(--accent)' : 'var(--dim2)',
              }}
            >
              {item.icon}
              <span className="text-[10px] font-semibold tracking-tight">{item.label}</span>
            </button>
          );
        })}
      </aside>

      {/* Main Content */}
      <div className="flex-1 min-w-0 flex flex-col min-h-screen" style={{ backgroundColor: 'color-mix(in srgb, var(--bg) 84%, transparent)' }}>
        <main className="flex-1 min-w-0 pb-24 lg:pb-6">{children}</main>

        {/* Mini Tuner Bar (when tuned on non-console tabs) */}
        {miniBar && (
          <div className="fixed left-0 right-0 bottom-16 lg:bottom-3 lg:left-[100px] lg:right-3 z-30">
            {miniBar}
          </div>
        )}

        {/* Mobile Bottom Tab Bar */}
        <nav
          className="lg:hidden fixed bottom-0 left-0 right-0 z-40 border-t backdrop-blur-md grid grid-cols-7 items-center h-16 px-1"
          style={{ backgroundColor: 'color-mix(in srgb, var(--bg2) 94%, transparent)', borderColor: 'var(--line)' }}
          aria-label="Bottom navigation"
        >
          {navItems.map((item) => {
            const active = currentTab === item.tab;
            return (
              <button
                key={item.tab}
                type="button"
                onClick={() => onSelectTab(item.tab)}
                className="min-h-[48px] flex flex-col items-center justify-center gap-0.5 rounded-lg transition-colors cursor-pointer"
                style={{
                  color: active ? 'var(--accent)' : 'var(--dim2)',
                  backgroundColor: active ? 'color-mix(in srgb, var(--accent) 12%, transparent)' : 'transparent',
                }}
              >
                {item.icon}
                <span className="text-[9px] font-semibold leading-none truncate max-w-full px-0.5">
                  {item.label}
                </span>
              </button>
            );
          })}
        </nav>
      </div>
    </div>
  );
};

interface AddFeedModalProps {
  open: boolean;
  onClose: () => void;
  onAdd: (name: string, url: string, category: string, location: string) => void;
  initial?: { name: string; url: string; category: string; location: string };
  title?: string;
}

export const AddFeedModal: React.FC<AddFeedModalProps> = ({
  open,
  onClose,
  onAdd,
  initial,
  title = 'Add HLS Stream',
}) => {
  const [name, setName] = useState(initial?.name ?? '');
  const [url, setUrl] = useState(initial?.url ?? '');
  const [category, setCategory] = useState(initial?.category ?? 'POLICE');
  const [location, setLocation] = useState(initial?.location ?? 'Cleveland, TN');
  const [error, setError] = useState('');

  useEffect(() => {
    if (open) {
      setName(initial?.name ?? '');
      setUrl(initial?.url ?? '');
      setCategory(initial?.category ?? 'POLICE');
      setLocation(initial?.location ?? 'Cleveland, TN');
      setError('');
    }
  }, [open, initial]);

  if (!open) return null;

  const submit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setError('Enter a stream name.');
      return;
    }
    const cleanUrl = url.trim();
    if (!/^https?:\/\/\S+$/i.test(cleanUrl)) {
      setError('Stream URL must start with http:// or https:// without spaces.');
      return;
    }
    onAdd(name.trim(), cleanUrl, category, location.trim() || 'Cleveland, TN');
    onClose();
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
      <div
        className="w-full max-w-md rounded-2xl border p-5 space-y-4"
        style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}
      >
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Radio className="w-5 h-5" style={{ color: 'var(--accent)' }} />
            <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>{title}</h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close dialog"
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg cursor-pointer"
            style={{ color: 'var(--dim)' }}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={submit} className="space-y-3">
          <label className="block space-y-1">
            <span className="text-xs font-medium" style={{ color: 'var(--dim)' }}>Stream name</span>
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Cleveland Police / Bradley County"
              className="w-full min-h-[44px] rounded-xl border px-3 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
          </label>
          <label className="block space-y-1">
            <span className="text-xs font-medium" style={{ color: 'var(--dim)' }}>HLS Stream URL (.m3u8)</span>
            <input
              type="url"
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              placeholder="https://example.com/stream/playlist.m3u8"
              className="w-full min-h-[44px] rounded-xl border px-3 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
          </label>
          <div className="grid grid-cols-2 gap-3">
            <label className="block space-y-1">
              <span className="text-xs font-medium" style={{ color: 'var(--dim)' }}>Category</span>
              <select
                value={category}
                onChange={(e) => setCategory(e.target.value)}
                className="w-full min-h-[44px] rounded-xl border px-3 text-sm"
                style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
              >
                <option value="POLICE">Police</option>
                <option value="FIRE_EMS">Fire / EMS</option>
                <option value="WEATHER">Weather</option>
                <option value="AVIATION">Aviation</option>
                <option value="RAIL_MARINE">Rail / Marine</option>
                <option value="AMATEUR">Ham / Tech</option>
              </select>
            </label>
            <label className="block space-y-1">
              <span className="text-xs font-medium" style={{ color: 'var(--dim)' }}>Location</span>
              <input
                type="text"
                value={location}
                onChange={(e) => setLocation(e.target.value)}
                className="w-full min-h-[44px] rounded-xl border px-3 text-sm bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
            </label>
          </div>
          {error && <p className="text-xs" style={{ color: 'var(--danger)' }}>{error}</p>}
          <div className="flex items-center justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              className="min-h-[44px] px-4 rounded-xl text-sm font-medium border cursor-pointer"
              style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
            >
              Cancel
            </button>
            <button
              type="submit"
              className="min-h-[44px] px-5 rounded-xl text-sm font-bold cursor-pointer"
              style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
            >
              Save &amp; Tune
            </button>
          </div>
        </form>
        <div className="flex items-center gap-2 text-[11px]" style={{ color: 'var(--dim2)' }}>
          <ShieldCheck className="w-4 h-4 shrink-0" />
          <span>Use only authorized public safety or radio streams.</span>
        </div>
      </div>
    </div>
  );
};

interface AlertBannerToastProps {
  phrase: string;
  feedName: string;
  excerpt: string;
  color: string;
  onJump: () => void;
  onDismiss: () => void;
}

export const AlertBannerToast: React.FC<AlertBannerToastProps> = ({
  phrase,
  feedName,
  excerpt,
  color,
  onJump,
  onDismiss,
}) => (
  <div
    className="fixed top-3 left-3 right-3 sm:left-auto sm:right-4 sm:w-[420px] z-50 rounded-2xl border p-4 shadow-2xl backdrop-blur-md"
    style={{
      backgroundColor: 'rgba(10, 12, 16, 0.96)',
      borderColor: color,
    }}
    role="alert"
  >
    <div className="flex items-start justify-between gap-3">
      <div className="min-w-0">
        <p className="text-[11px] font-bold font-mono-tabular" style={{ color }}>
          Trigger Match · {phrase}
        </p>
        <p className="text-xs truncate" style={{ color: 'var(--dim)' }}>{feedName}</p>
        <p className="text-sm mt-1 line-clamp-2" style={{ color: 'var(--txt)' }}>{excerpt}</p>
      </div>
      <button
        type="button"
        onClick={onDismiss}
        aria-label="Dismiss alert"
        className="min-h-[36px] min-w-[36px] flex items-center justify-center rounded-lg cursor-pointer"
        style={{ color: 'var(--dim)' }}
      >
        <X className="w-4 h-4" />
      </button>
    </div>
    <div className="flex gap-2 mt-3">
      <button
        type="button"
        onClick={onJump}
        className="min-h-[38px] px-4 rounded-lg text-xs font-bold cursor-pointer"
        style={{ backgroundColor: color, color: '#050505' }}
      >
        Open Console
      </button>
      <button
        type="button"
        onClick={onDismiss}
        className="min-h-[38px] px-3 rounded-lg text-xs font-medium border cursor-pointer"
        style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
      >
        Dismiss
      </button>
    </div>
  </div>
);

export const QuickSettingsSheet: React.FC<{
  open: boolean;
  onClose: () => void;
  settings: ScannerSettings;
  onUpdate: (patch: Partial<ScannerSettings>) => void;
  onReplayIntro: () => void;
}> = ({ open, onClose, settings, onUpdate, onReplayIntro }) => {
  if (!open) return null;
  const themes: Array<{ id: ScannerSettings['appTheme']; label: string }> = [
    { id: 'TRILL_DARK', label: 'Trill Dark' },
    { id: 'DAYLIGHT', label: 'Daylight' },
    { id: 'MIDNIGHT', label: 'Midnight' },
    { id: 'FOREST', label: 'Forest' },
    { id: 'AMBER', label: 'Amber' },
    { id: 'OCEAN', label: 'Ocean' },
    { id: 'MONO', label: 'Mono' },
  ];
  const sizes: ScannerSettings['textSize'][] = ['SMALL', 'MEDIUM', 'LARGE', 'XL', 'XXL', 'XXXL'];

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center bg-black/65 backdrop-blur-sm">
      <div
        className="w-full sm:max-w-lg max-h-[85vh] overflow-y-auto rounded-t-3xl sm:rounded-2xl border p-5 space-y-5"
        style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}
      >
        <div className="flex items-center justify-between">
          <h2 className="font-display text-lg font-bold" style={{ color: 'var(--txt)' }}>Display &amp; Receiver Settings</h2>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close settings"
            className="min-h-[40px] min-w-[40px] flex items-center justify-center rounded-lg cursor-pointer"
            style={{ color: 'var(--dim)' }}
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="space-y-2">
          <p className="text-xs font-semibold" style={{ color: 'var(--accent)' }}>Theme</p>
          <div className="flex flex-wrap gap-2">
            {themes.map((t) => {
              const active = settings.appTheme === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => onUpdate({ appTheme: t.id })}
                  className="min-h-[40px] px-3.5 rounded-xl text-xs font-semibold border cursor-pointer whitespace-nowrap"
                  style={{
                    backgroundColor: active ? 'var(--accent)' : 'var(--card)',
                    color: active ? 'var(--on-accent)' : 'var(--txt)',
                    borderColor: active ? 'var(--accent)' : 'var(--line)',
                  }}
                >
                  {t.label}
                </button>
              );
            })}
          </div>
        </div>

        <div className="space-y-2">
          <p className="text-xs font-semibold" style={{ color: 'var(--accent)' }}>Transcript text size</p>
          <div className="flex flex-wrap gap-2">
            {sizes.map((s) => {
              const active = settings.textSize === s;
              return (
                <button
                  key={s}
                  type="button"
                  onClick={() => onUpdate({ textSize: s })}
                  className="min-h-[38px] px-3 rounded-lg text-xs font-semibold border cursor-pointer"
                  style={{
                    backgroundColor: active ? 'var(--accent2)' : 'var(--card)',
                    color: active ? 'var(--on-accent)' : 'var(--txt)',
                    borderColor: active ? 'var(--accent2)' : 'var(--line)',
                  }}
                >
                  {s}
                </button>
              );
            })}
          </div>
        </div>

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => onUpdate({ density: settings.density === 'COMFORTABLE' ? 'COMPACT' : 'COMFORTABLE' })}
            className="min-h-[44px] px-3 rounded-xl border text-xs font-medium cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            Density: {settings.density === 'COMFORTABLE' ? 'Comfortable' : 'Compact'}
          </button>
          <button
            type="button"
            onClick={() => onUpdate({ distanceMode: settings.distanceMode === 'mi' ? 'km' : 'mi' })}
            className="min-h-[44px] px-3 rounded-xl border text-xs font-medium cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
          >
            Units: {settings.distanceMode === 'mi' ? 'Miles' : 'Kilometers'}
          </button>
        </div>

        <div className="space-y-2">
          {[
            { label: 'Auto-scroll transcripts', key: 'autoScroll' as const },
            { label: 'Auto-pin mentioned locations', key: 'autoPinLocations' as const },
            { label: 'Show Cleveland public places', key: 'showPublicPlaces' as const },
            { label: 'Case-sensitive keyword alerts', key: 'keywordCaseSensitive' as const },
            { label: 'Whole-word keyword matching', key: 'keywordWholeWord' as const },
            { label: 'Auto-clip on trigger match', key: 'autoClipOnTrigger' as const },
          ].map((item) => (
            <label
              key={item.key}
              className="flex items-center justify-between gap-3 py-2 border-b cursor-pointer"
              style={{ borderColor: 'var(--line)' }}
            >
              <span className="text-sm" style={{ color: 'var(--txt)' }}>{item.label}</span>
              <input
                type="checkbox"
                checked={settings[item.key]}
                onChange={(e) => onUpdate({ [item.key]: e.target.checked })}
                className="w-5 h-5 accent-[var(--accent)] cursor-pointer"
              />
            </label>
          ))}
        </div>

        <div className="flex items-center justify-between gap-3 pt-2">
          <button
            type="button"
            onClick={() => {
              onClose();
              onReplayIntro();
            }}
            className="min-h-[44px] px-4 rounded-xl border text-xs font-semibold cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
          >
            Replay Intro &amp; Truck
          </button>
          <button
            type="button"
            onClick={onClose}
            className="min-h-[44px] px-6 rounded-xl text-sm font-bold cursor-pointer"
            style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};

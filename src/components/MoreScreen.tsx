import React, { useMemo, useState } from 'react';
import {
  Bell,
  BookOpen,
  Cast,
  Cpu,
  Download,
  HelpCircle,
  Plus,
  Search,
  Settings,
  Trash2,
  Volume2,
} from 'lucide-react';
import { RADIO_CODES } from '../data/radioCodes';
import type {
  AlertIntensity,
  AlertTone,
  CodeGroup,
  ScannerSettings,
  SttProvider,
  TranscriptCastState,
  TranscriptSegment,
  TriggerRule,
} from '../types/models';
import { soundEffects } from '../utils/audioEngine';
import { THEME_LIST } from '../utils/themes';

type MoreSubTab = 'TRIGGERS' | 'AI' | 'CODES' | 'SETTINGS' | 'CAST' | 'GUIDE';

interface MoreScreenProps {
  settings: ScannerSettings;
  triggers: TriggerRule[];
  transcripts: TranscriptSegment[];
  castState: TranscriptCastState;
  onUpdateSettings: (patch: Partial<ScannerSettings>) => void;
  onAddTrigger: (phrase: string) => void;
  onToggleTrigger: (id: string) => void;
  onDeleteTrigger: (id: string) => void;
  onClearAutoPins: () => void;
  onTestAlertBanner: () => void;
  onToggleCast: () => void;
  onClearCache: () => void;
  onReplayIntro: () => void;
  onNotify: (msg: string) => void;
}

const SUB_TABS: Array<{ id: MoreSubTab; label: string; icon: React.ReactNode }> = [
  { id: 'TRIGGERS', label: 'Triggers', icon: <Bell className="w-4 h-4" /> },
  { id: 'AI', label: 'AI Model', icon: <Cpu className="w-4 h-4" /> },
  { id: 'CODES', label: '10-Codes', icon: <BookOpen className="w-4 h-4" /> },
  { id: 'SETTINGS', label: 'Settings', icon: <Settings className="w-4 h-4" /> },
  { id: 'CAST', label: 'Cast', icon: <Cast className="w-4 h-4" /> },
  { id: 'GUIDE', label: 'Guide', icon: <HelpCircle className="w-4 h-4" /> },
];

export const MoreScreen: React.FC<MoreScreenProps> = ({
  settings,
  triggers,
  transcripts,
  castState,
  onUpdateSettings,
  onAddTrigger,
  onToggleTrigger,
  onDeleteTrigger,
  onClearAutoPins,
  onTestAlertBanner,
  onToggleCast,
  onClearCache,
  onReplayIntro,
  onNotify,
}) => {
  const [subTab, setSubTab] = useState<MoreSubTab>('TRIGGERS');
  const [newRule, setNewRule] = useState('');
  const [codeQuery, setCodeQuery] = useState('');
  const [codeGroup, setCodeGroup] = useState<CodeGroup | 'ALL'>('ALL');

  const filteredCodes = useMemo(() => {
    const q = codeQuery.trim().toLowerCase();
    return RADIO_CODES.filter((c) => {
      if (codeGroup !== 'ALL' && c.group !== codeGroup) return false;
      if (!q) return true;
      return `${c.code} ${c.meaning} ${c.detail}`.toLowerCase().includes(q);
    });
  }, [codeQuery, codeGroup]);

  const exportTranscriptsJson = () => {
    const blob = new Blob([JSON.stringify(transcripts, null, 2)], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `trill_transcripts_${Date.now()}.json`;
    a.click();
    URL.revokeObjectURL(url);
    onNotify('Transcript JSON exported.');
  };

  return (
    <div className="max-w-5xl mx-auto px-3 sm:px-6 py-4 space-y-5">
      <header>
        <h1 className="font-display font-bold text-2xl" style={{ color: 'var(--txt)' }}>
          Tools &amp; Settings
        </h1>
        <p className="text-xs sm:text-sm" style={{ color: 'var(--dim2)' }}>
          Keyword triggers, speech engine, 10-code guide, casting, and preferences
        </p>
      </header>

      {/* Sub-Tabs */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {SUB_TABS.map((t) => {
          const active = subTab === t.id;
          return (
            <button
              key={t.id}
              type="button"
              onClick={() => setSubTab(t.id)}
              className="min-h-[42px] px-3.5 rounded-xl border text-xs font-semibold flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
              style={{
                backgroundColor: active ? 'var(--accent)' : 'var(--card)',
                color: active ? 'var(--on-accent)' : 'var(--dim)',
                borderColor: active ? 'var(--accent)' : 'var(--line)',
              }}
            >
              {t.icon} {t.label}
            </button>
          );
        })}
      </div>

      {/* TRIGGERS */}
      {subTab === 'TRIGGERS' && (
        <div className="rounded-2xl border p-5 space-y-5" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <form
            onSubmit={(e) => {
              e.preventDefault();
              if (!newRule.trim()) return;
              onAddTrigger(newRule.trim());
              setNewRule('');
            }}
            className="flex gap-2"
          >
            <input
              type="text"
              value={newRule}
              onChange={(e) => setNewRule(e.target.value)}
              placeholder="Add trigger phrase (e.g. shots fired, 10-33, Ocoee St)..."
              className="flex-1 min-h-[44px] rounded-xl border px-3 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
            <button
              type="submit"
              className="min-h-[44px] px-4 rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer"
              style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
            >
              <Plus className="w-4 h-4" /> Add
            </button>
          </form>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <label className="space-y-1">
              <span className="text-xs font-semibold" style={{ color: 'var(--dim)' }}>Alert Intensity</span>
              <select
                value={settings.alertIntensity}
                onChange={(e) => onUpdateSettings({ alertIntensity: e.target.value as AlertIntensity })}
                className="w-full min-h-[42px] rounded-xl border px-3 text-sm"
                style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
              >
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
              </select>
            </label>
            <label className="space-y-1">
              <span className="text-xs font-semibold" style={{ color: 'var(--dim)' }}>Alert Tone</span>
              <div className="flex gap-2">
                <select
                  value={settings.alertTone}
                  onChange={(e) => onUpdateSettings({ alertTone: e.target.value as AlertTone })}
                  className="flex-1 min-h-[42px] rounded-xl border px-3 text-sm"
                  style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
                >
                  <option value="DISPATCH_CHIME">Dispatch Chime</option>
                  <option value="RADIO_BEEP">Radio Beep</option>
                  <option value="EMERGENCY_PULSE">Emergency Pulse</option>
                  <option value="SOFT_NOTIFICATION">Soft Notification</option>
                </select>
                <button
                  type="button"
                  onClick={() => soundEffects.playAlertTone(settings.alertTone)}
                  aria-label="Test alert tone"
                  className="min-h-[42px] min-w-[42px] rounded-xl border flex items-center justify-center cursor-pointer"
                  style={{ borderColor: 'var(--line)', color: 'var(--accent)' }}
                >
                  <Volume2 className="w-4 h-4" />
                </button>
              </div>
            </label>
          </div>

          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={onTestAlertBanner}
              className="min-h-[40px] px-4 rounded-xl text-xs font-bold cursor-pointer"
              style={{ backgroundColor: 'var(--warning)', color: '#050505' }}
            >
              Test Alert Banner
            </button>
            <button
              type="button"
              onClick={onClearAutoPins}
              className="min-h-[40px] px-4 rounded-xl border text-xs font-semibold cursor-pointer"
              style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
            >
              Clear Auto-Pinned Markers
            </button>
          </div>

          <div className="space-y-1.5">
            {triggers.length === 0 ? (
              <p className="text-xs" style={{ color: 'var(--dim2)' }}>No rules added yet.</p>
            ) : (
              triggers.map((rule) => (
                <div key={rule.id} className="flex items-center justify-between gap-2 py-2 border-b text-sm" style={{ borderColor: 'var(--line)' }}>
                  <label className="flex items-center gap-2 cursor-pointer">
                    <input
                      type="checkbox"
                      checked={rule.isEnabled}
                      onChange={() => onToggleTrigger(rule.id)}
                      className="accent-[var(--accent)]"
                    />
                    <span className="font-mono-tabular" style={{ color: 'var(--txt)' }}>{rule.phrase}</span>
                  </label>
                  <div className="flex items-center gap-3 text-xs">
                    <span className="font-mono-tabular" style={{ color: 'var(--dim2)' }}>{rule.hitCount} hits</span>
                    <button type="button" onClick={() => onDeleteTrigger(rule.id)} style={{ color: 'var(--danger)' }} className="cursor-pointer">
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      )}

      {/* AI MODEL */}
      {subTab === 'AI' && (
        <div className="rounded-2xl border p-5 space-y-4" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>Speech-to-Text Engine</h2>
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            {[
              { id: 'WEB_SPEECH' as SttProvider, title: 'Web Speech API', desc: 'Built-in browser live mic transcription.' },
              { id: 'CUSTOM_WHISPER' as SttProvider, title: 'Custom Whisper URL', desc: 'Send audio files to your own Whisper API endpoint.' },
              { id: 'SIMULATED_LOCAL' as SttProvider, title: 'Manual / Decoder Only', desc: 'Paste or type radio calls directly for offline decoding.' },
            ].map((p) => {
              const active = settings.sttProvider === p.id;
              return (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => onUpdateSettings({ sttProvider: p.id })}
                  className="text-left rounded-xl border p-4 space-y-1 cursor-pointer"
                  style={{
                    borderColor: active ? 'var(--accent)' : 'var(--line)',
                    backgroundColor: active ? 'color-mix(in srgb, var(--accent) 12%, var(--card2))' : 'var(--card2)',
                  }}
                >
                  <p className="font-bold text-sm" style={{ color: 'var(--txt)' }}>{p.title}</p>
                  <p className="text-xs" style={{ color: 'var(--dim2)' }}>{p.desc}</p>
                </button>
              );
            })}
          </div>
          {settings.sttProvider === 'CUSTOM_WHISPER' && (
            <label className="block space-y-1">
              <span className="text-xs font-semibold" style={{ color: 'var(--dim)' }}>Whisper-compatible endpoint URL</span>
              <input
                type="url"
                value={settings.customWhisperUrl}
                onChange={(e) => onUpdateSettings({ customWhisperUrl: e.target.value })}
                placeholder="https://your-whisper-server/v1/audio/transcriptions"
                className="w-full min-h-[42px] rounded-xl border px-3 text-sm bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
            </label>
          )}
        </div>
      )}

      {/* 10-CODES */}
      {subTab === 'CODES' && (
        <div className="rounded-2xl border p-5 space-y-4" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <div className="flex flex-col sm:flex-row gap-2">
            <label className="relative flex-1">
              <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2" style={{ color: 'var(--dim2)' }} />
              <input
                type="search"
                value={codeQuery}
                onChange={(e) => setCodeQuery(e.target.value)}
                placeholder="Search 10-codes, signals, or phonetic alphabet..."
                className="w-full min-h-[42px] rounded-xl border pl-9 pr-3 text-sm bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
            </label>
            <select
              value={codeGroup}
              onChange={(e) => setCodeGroup(e.target.value as CodeGroup | 'ALL')}
              className="min-h-[42px] rounded-xl border px-3 text-xs"
              style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
            >
              <option value="ALL">All Groups</option>
              <option value="TEN_CODES">10-Codes</option>
              <option value="SIGNALS">Signals &amp; Jargon</option>
              <option value="PHONETIC">NATO Phonetic</option>
            </select>
          </div>
          <div className="space-y-2 max-h-[520px] overflow-y-auto pr-1">
            {filteredCodes.map((c) => (
              <div
                key={`${c.group}-${c.code}`}
                className="rounded-xl border p-3 flex items-center justify-between gap-3"
                style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}
              >
                <div className="min-w-0">
                  <p className="font-mono-tabular font-bold text-sm" style={{ color: c.isUrgent ? 'var(--danger)' : 'var(--accent)' }}>
                    {c.code} · <span style={{ color: 'var(--txt)' }}>{c.meaning}</span>
                  </p>
                  <p className="text-xs" style={{ color: 'var(--dim2)' }}>{c.detail}</p>
                </div>
                <button
                  type="button"
                  onClick={() => onAddTrigger(c.code)}
                  className="min-h-[34px] px-3 rounded-lg border text-[11px] font-semibold shrink-0 cursor-pointer"
                  style={{ borderColor: 'var(--line2)', color: 'var(--accent2)' }}
                >
                  + Alert
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* SETTINGS */}
      {subTab === 'SETTINGS' && (
        <div className="rounded-2xl border p-5 space-y-5" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <div className="space-y-2">
            <p className="text-xs font-bold" style={{ color: 'var(--accent)' }}>App Theme</p>
            <div className="flex flex-wrap gap-2">
              {THEME_LIST.map((t) => (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => onUpdateSettings({ appTheme: t.id })}
                  className="min-h-[40px] px-3.5 rounded-xl border text-xs font-semibold cursor-pointer"
                  style={{
                    backgroundColor: settings.appTheme === t.id ? t.accent : 'var(--card2)',
                    color: settings.appTheme === t.id ? t.onAccent : 'var(--txt)',
                    borderColor: settings.appTheme === t.id ? t.accent : 'var(--line)',
                  }}
                >
                  {t.label}
                </button>
              ))}
            </div>
          </div>

          <label className="block space-y-1">
            <span className="text-xs font-bold" style={{ color: 'var(--accent)' }}>Custom GeoJSON Overlay URL</span>
            <input
              type="url"
              value={settings.customGeoJsonUrl}
              onChange={(e) => onUpdateSettings({ customGeoJsonUrl: e.target.value })}
              placeholder="https://example.com/incidents.geojson"
              className="w-full min-h-[42px] rounded-xl border px-3 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
          </label>

          <label className="block space-y-1">
            <span className="text-xs font-bold" style={{ color: 'var(--dim)' }}>
              Channel Scan Interval: {settings.scanIntervalSeconds}s
            </span>
            <input
              type="range"
              min={5}
              max={60}
              step={5}
              value={settings.scanIntervalSeconds}
              onChange={(e) => onUpdateSettings({ scanIntervalSeconds: Number(e.target.value) })}
              className="w-full accent-[var(--accent)]"
            />
          </label>

          <div className="flex flex-wrap gap-2 pt-2">
            <button
              type="button"
              onClick={onReplayIntro}
              className="min-h-[42px] px-4 rounded-xl border text-xs font-semibold cursor-pointer"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            >
              Replay Brand Intro &amp; Truck
            </button>
            <button
              type="button"
              onClick={onClearCache}
              className="min-h-[42px] px-4 rounded-xl border text-xs font-semibold cursor-pointer"
              style={{ borderColor: 'var(--danger)', color: 'var(--danger)' }}
            >
              Clear Local Transcripts &amp; Cache
            </button>
          </div>
        </div>
      )}

      {/* CAST */}
      {subTab === 'CAST' && (
        <div className="rounded-2xl border p-5 space-y-4" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>
                Browser Transcript Cast
              </h2>
              <p className="text-xs" style={{ color: 'var(--dim2)' }}>
                Broadcast live decoded transcripts to other open tabs via BroadcastChannel ({castState.channelName})
              </p>
            </div>
            <button
              type="button"
              onClick={onToggleCast}
              className="min-h-[42px] px-5 rounded-xl text-xs font-bold cursor-pointer"
              style={{
                backgroundColor: castState.isRunning ? 'var(--danger)' : 'var(--accent2)',
                color: castState.isRunning ? '#fff' : 'var(--on-accent)',
              }}
            >
              {castState.isRunning ? 'Stop Casting' : 'Start Casting'}
            </button>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={exportTranscriptsJson}
              className="min-h-[40px] px-4 rounded-xl border text-xs font-semibold flex items-center gap-1.5 cursor-pointer"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            >
              <Download className="w-4 h-4" /> Export Transcripts JSON ({transcripts.length})
            </button>
          </div>
        </div>
      )}

      {/* GUIDE */}
      {subTab === 'GUIDE' && (
        <div className="rounded-2xl border p-5 space-y-3 text-sm leading-relaxed" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--dim)' }}>
          <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>Quick Start &amp; Safety Guide</h2>
          <p><strong style={{ color: 'var(--txt)' }}>1. Streams:</strong> Trill Safe Hood starts blank. Add an authorized <code className="font-mono-tabular">.m3u8</code> HLS radio URL on the Channels tab or Console header.</p>
          <p><strong style={{ color: 'var(--txt)' }}>2. Transcripts &amp; Codes:</strong> Enable Web Speech transcription or type/paste dispatch lines to normalize spoken digits, extract 10-codes, decode plain English, match alert triggers, and auto-pin Cleveland locations.</p>
          <p><strong style={{ color: 'var(--txt)' }}>3. Map &amp; Radar:</strong> Open Map for OpenFreeMap tiles, live RainViewer weather radar, NWS Tennessee alerts, custom marker pins, and neighborhood safety reports.</p>
          <p><strong style={{ color: 'var(--txt)' }}>4. Speed HUD:</strong> Tap the gauge to switch MPH / KM/H and double-tap to re-center on GPS.</p>
          <p><strong style={{ color: 'var(--txt)' }}>Privacy &amp; Accuracy Disclaimer:</strong> Automated transcripts, incident mentions, and community pins are unverified informational aids—not official emergency dispatch reports. Always call 911 in an emergency.</p>
        </div>
      )}
    </div>
  );
};

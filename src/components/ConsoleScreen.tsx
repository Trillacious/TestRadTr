import React, { useMemo, useRef, useState } from 'react';
import {
  Activity,
  Bookmark,
  Cast,
  Check,
  Edit3,
  FileAudio,
  MapPin,
  Mic,
  MicOff,
  Moon,
  Pause,
  Play,
  Plus,
  Radio,
  Save,
  Settings,
  Square,
  Sun,
  Trash2,
  Upload,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { CLEVELAND_PUBLIC_PLACES } from '../data/clevelandData';
import { RADIO_CODES } from '../data/radioCodes';
import type {
  CloudUserProfile,
  CustomMapMarker,
  ForumConfig,
  ForumPost,
  IncidentMention,
  ModWriteUp,
  PlayerState,
  ScannerFeed,
  ScannerSettings,
  SessionStats,
  TranscriptCastState,
  TranscriptCorrectionRule,
  TranscriptSegment,
  TriggerRule,
} from '../types/models';
import { INCIDENT_CATEGORY_LABELS, INCIDENT_MENTION_DISCLAIMER } from '../utils/incidentMentionClassifier';
import { hybridGeocodePlace } from '../utils/networkClients';
import { TEXT_SIZE_PX, TRILL_PALETTES } from '../utils/themes';
import { MiniForumPanel } from './MiniForumPanel';

interface ConsoleScreenProps {
  feeds: ScannerFeed[];
  player: PlayerState;
  settings: ScannerSettings;
  transcripts: TranscriptSegment[];
  corrections: TranscriptCorrectionRule[];
  triggers: TriggerRule[];
  markers: CustomMapMarker[];
  incidentMentions: IncidentMention[];
  stats: SessionStats;
  castState: TranscriptCastState;
  isRecording: boolean;
  isTranscribing: boolean;
  speechSupported: boolean;
  onPlayPause: () => void;
  onStop: () => void;
  onGainChange: (gain: number) => void;
  onToggleListenOnly: () => void;
  onToggleRecord: () => void;
  onSaveClip: () => void;
  onToggleTranscribe: () => void;
  onManualTranscript: (text: string) => void;
  onTranscribeAudioFile: (file: File) => void;
  onOpenAddFeed: () => void;
  onSelectFeed: (feed: ScannerFeed) => void;
  onUpdateSettings: (patch: Partial<ScannerSettings>) => void;
  onOpenSettingsSheet: () => void;
  onToggleCast: () => void;
  onEditTranscript: (id: string, newText: string, saveRule: boolean, wrongPhrase: string) => void;
  onAddCorrection: (wrong: string, correct: string) => void;
  onDeleteCorrection: (id: string) => void;
  onAddTrigger: (phrase: string) => void;
  onBulkAddTriggers: (phrases: string[]) => void;
  onToggleTrigger: (id: string) => void;
  onDeleteTrigger: (id: string) => void;
  onAddAllTenCodes: () => void;
  onRemoveAllTenCodes: () => void;
  onAddMarker: (marker: Omit<CustomMapMarker, 'id' | 'createdAtMs'>) => void;
  onClearAutoPins: () => void;
  onJumpToMapMarker: (markerId?: string) => void;
  onClearTranscripts: () => void;
  onNotify: (msg: string) => void;
  // Forum props
  activeUser: CloudUserProfile | null;
  users: CloudUserProfile[];
  posts: ForumPost[];
  forumConfig: ForumConfig;
  writeUps: ModWriteUp[];
  onSignIn: (u: CloudUserProfile) => void;
  onSignOut: () => void;
  onUpdateUsers: (next: CloudUserProfile[]) => void;
  onUpdatePosts: (next: ForumPost[]) => void;
  onUpdateConfig: (next: ForumConfig) => void;
  onUpdateWriteUps: (next: ModWriteUp[]) => void;
  onPublishGlobalFeed: (feed: ScannerFeed) => void;
  onDeleteGlobalFeed: (feedId: string) => void;
}

export const ConsoleScreen: React.FC<ConsoleScreenProps> = ({
  feeds,
  player,
  settings,
  transcripts,
  corrections,
  triggers,
  markers,
  incidentMentions,
  stats,
  castState,
  isRecording,
  isTranscribing,
  speechSupported,
  onPlayPause,
  onStop,
  onGainChange,
  onToggleListenOnly,
  onToggleRecord,
  onSaveClip,
  onToggleTranscribe,
  onManualTranscript,
  onTranscribeAudioFile,
  onOpenAddFeed,
  onSelectFeed,
  onUpdateSettings,
  onOpenSettingsSheet,
  onToggleCast,
  onEditTranscript,
  onAddCorrection,
  onDeleteCorrection,
  onAddTrigger,
  onBulkAddTriggers,
  onToggleTrigger,
  onDeleteTrigger,
  onAddAllTenCodes,
  onRemoveAllTenCodes,
  onAddMarker,
  onClearAutoPins,
  onJumpToMapMarker,
  onClearTranscripts,
  onNotify,
  activeUser,
  users,
  posts,
  forumConfig,
  writeUps,
  onSignIn,
  onSignOut,
  onUpdateUsers,
  onUpdatePosts,
  onUpdateConfig,
  onUpdateWriteUps,
  onPublishGlobalFeed,
  onDeleteGlobalFeed,
}) => {
  const fileRef = useRef<HTMLInputElement>(null);
  const [manualText, setManualText] = useState('');
  const [editingId, setEditingId] = useState<string | null>(null);
  const [editDraft, setEditDraft] = useState('');
  const [saveAsRule, setSaveAsRule] = useState(true);
  const [newTrigger, setNewTrigger] = useState('');
  const [bulkTriggers, setBulkTriggers] = useState('');
  const [showBulk, setShowBulk] = useState(false);
  const [newWrong, setNewWrong] = useState('');
  const [newCorrect, setNewCorrect] = useState('');
  const [pinQuery, setPinQuery] = useState('');
  const [pinLoading, setPinLoading] = useState(false);

  const palette = TRILL_PALETTES[settings.appTheme] ?? TRILL_PALETTES.TRILL_DARK;
  const textPx = TEXT_SIZE_PX[settings.textSize]?.px ?? 15;
  const isCompact = settings.density === 'COMPACT';

  const bars = useMemo(() => {
    const count = 22;
    const base = player.status === 'LIVE' ? Math.max(0.08, player.rmsLevel) : 0;
    return Array.from({ length: count }, (_, i) => {
      const wave = Math.abs(Math.sin((i + 1) * 0.7 + base * 12));
      const h = player.status === 'LIVE' ? Math.min(1, base * (0.45 + wave * 0.85)) : 0.08;
      return h;
    });
  }, [player.status, player.rmsLevel]);

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!manualText.trim()) return;
    onManualTranscript(manualText.trim());
    setManualText('');
  };

  const handlePinAddress = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pinQuery.trim()) return;
    setPinLoading(true);
    try {
      const res = await hybridGeocodePlace(pinQuery.trim());
      if (!res) {
        onNotify('Could not locate that Cleveland address.');
        return;
      }
      onAddMarker({
        label: res.label,
        iconType: 'PIN',
        colorHex: '#facc15',
        notes: res.displayName,
        latitude: res.latitude,
        longitude: res.longitude,
        osmDisplayName: res.displayName,
      });
      setPinQuery('');
      onNotify(`Pinned ${res.label} on the map.`);
    } finally {
      setPinLoading(false);
    }
  };

  const autoPinCount = markers.filter((m) => m.isAutoPinned).length;
  const elapsedMin = Math.max(0, Math.floor((Date.now() - stats.sessionStartedAtMs) / 60_000));

  return (
    <div className="max-w-7xl mx-auto px-3 sm:px-6 py-4 space-y-5">
      {/* Header Bar */}
      <header
        className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border px-4 py-3"
        style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
      >
        <div className="flex items-center gap-3 min-w-0">
          <img src="/assets/icon.png" alt="Trill Safe Hood" className="w-10 h-10 rounded-xl object-cover shrink-0" />
          <div className="min-w-0">
            <h1 className="font-display font-bold text-lg sm:text-xl leading-tight truncate" style={{ color: 'var(--txt)' }}>
              Trill Safe Hood
            </h1>
            <p className="text-xs truncate" style={{ color: 'var(--dim2)' }}>
              {player.activeFeed ? `${player.activeFeed.name} · ${player.status}` : 'Ready · Add an HLS stream to begin'}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2 flex-wrap">
          <button
            type="button"
            onClick={onToggleCast}
            className="min-h-[40px] px-3 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
            style={{
              borderColor: castState.isRunning ? 'var(--accent2)' : 'var(--line)',
              backgroundColor: castState.isRunning ? 'color-mix(in srgb, var(--accent2) 16%, transparent)' : 'transparent',
              color: castState.isRunning ? 'var(--accent2)' : 'var(--dim)',
            }}
          >
            <Cast className="w-4 h-4" />
            {castState.isRunning ? 'Casting' : 'Cast'}
          </button>
          <button
            type="button"
            onClick={() => onUpdateSettings({ appTheme: palette.isLight ? 'TRILL_DARK' : 'DAYLIGHT' })}
            aria-label="Toggle light or dark theme"
            className="min-h-[40px] min-w-[40px] rounded-xl border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--accent)' }}
          >
            {palette.isLight ? <Moon className="w-4 h-4" /> : <Sun className="w-4 h-4" />}
          </button>
          <button
            type="button"
            onClick={onOpenSettingsSheet}
            aria-label="Display settings"
            className="min-h-[40px] min-w-[40px] rounded-xl border flex items-center justify-center cursor-pointer"
            style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
          >
            <Settings className="w-4 h-4" />
          </button>
        </div>
      </header>

      {/* Main Responsive Grid */}
      <div className="grid grid-cols-1 xl:grid-cols-12 gap-5 items-start">
        {/* Left Column: Playback + Transcripts + Map Card + Mentions */}
        <div className="xl:col-span-8 space-y-5 min-w-0">
          {/* Blank Stream Onboarding */}
          {feeds.length === 0 && (
            <div
              className="rounded-2xl border p-5 sm:p-6 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
              style={{
                backgroundColor: 'var(--card)',
                borderColor: 'var(--accent)',
              }}
            >
              <div className="space-y-1.5">
                <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>
                  No streams added yet
                </h2>
                <p className="text-sm max-w-xl" style={{ color: 'var(--dim)' }}>
                  Add an authorized HLS (<code className="font-mono-tabular">.m3u8</code>) radio stream URL to listen live, record clips, and capture transcripts.
                </p>
              </div>
              <button
                type="button"
                onClick={onOpenAddFeed}
                className="min-h-[46px] px-5 rounded-xl font-bold text-sm flex items-center justify-center gap-2 shrink-0 cursor-pointer whitespace-nowrap"
                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
              >
                <Plus className="w-4 h-4" /> Add HLS Stream
              </button>
            </div>
          )}

          {/* Playback Deck */}
          <section
            className="rounded-2xl border p-4 sm:p-5 space-y-4"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
          >
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-2">
                  <Radio
                    className="w-4 h-4 shrink-0"
                    style={{ color: player.status === 'LIVE' ? 'var(--accent2)' : 'var(--accent)' }}
                  />
                  <span className="text-xs font-bold font-mono-tabular" style={{ color: player.status === 'LIVE' ? 'var(--accent2)' : 'var(--dim)' }}>
                    {player.status}
                  </span>
                  {player.activeFeed && (
                    <span className="text-xs truncate" style={{ color: 'var(--dim2)' }}>
                      · {player.activeFeed.category}
                    </span>
                  )}
                </div>
                <p className="font-display font-bold text-base sm:text-lg truncate mt-0.5" style={{ color: 'var(--txt)' }}>
                  {player.activeFeed ? player.activeFeed.name : 'Tuner Standby'}
                </p>
                {player.errorMessage && (
                  <p className="text-xs mt-1" style={{ color: 'var(--danger)' }}>{player.errorMessage}</p>
                )}
              </div>

              {feeds.length > 0 && (
                <select
                  aria-label="Quick select channel"
                  value={player.activeFeed?.id ?? ''}
                  onChange={(e) => {
                    const f = feeds.find((x) => x.id === e.target.value);
                    if (f) onSelectFeed(f);
                  }}
                  className="min-h-[40px] max-w-[220px] rounded-xl border px-3 text-xs"
                  style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
                >
                  <option value="">Choose stream…</option>
                  {feeds.map((f) => (
                    <option key={f.id} value={f.id}>{f.name}</option>
                  ))}
                </select>
              )}
            </div>

            {/* 22-Bar RMS Signal Meter */}
            <div
              className="h-14 rounded-xl border px-3 flex items-end gap-1 py-2"
              style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)' }}
              aria-label="Signal level meter"
            >
              {bars.map((h, i) => (
                <div
                  key={i}
                  className="flex-1 rounded-sm transition-all duration-100"
                  style={{
                    height: `${Math.max(8, Math.round(h * 100))}%`,
                    backgroundColor:
                      h > 0.78 ? 'var(--danger)' : h > 0.48 ? 'var(--accent)' : 'var(--accent2)',
                    opacity: player.status === 'LIVE' ? 0.95 : 0.35,
                  }}
                />
              ))}
            </div>

            {/* Controls */}
            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={player.activeFeed ? onPlayPause : onOpenAddFeed}
                className="min-h-[44px] px-5 rounded-xl font-bold text-sm flex items-center gap-2 cursor-pointer whitespace-nowrap"
                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
              >
                {player.status === 'LIVE' || player.status === 'BUFFERING' ? (
                  <>
                    <Pause className="w-4 h-4" /> Pause
                  </>
                ) : (
                  <>
                    <Play className="w-4 h-4" /> {player.activeFeed ? 'Listen' : 'Add Stream'}
                  </>
                )}
              </button>
              <button
                type="button"
                onClick={onStop}
                disabled={!player.activeFeed}
                aria-label="Stop stream"
                className="min-h-[44px] min-w-[44px] rounded-xl border flex items-center justify-center cursor-pointer disabled:opacity-40"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              >
                <Square className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={onToggleRecord}
                className="min-h-[44px] px-3.5 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
                style={{
                  borderColor: isRecording ? 'var(--danger)' : 'var(--line)',
                  backgroundColor: isRecording ? 'color-mix(in srgb, var(--danger) 18%, transparent)' : 'transparent',
                  color: isRecording ? 'var(--danger)' : 'var(--txt)',
                }}
              >
                <span className={`w-2.5 h-2.5 rounded-full ${isRecording ? 'animate-pulse bg-rose-500' : 'bg-zinc-500'}`} />
                {isRecording ? 'Recording' : 'Record'}
              </button>
              <button
                type="button"
                onClick={onSaveClip}
                className="min-h-[44px] px-3.5 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              >
                <Save className="w-4 h-4" /> Save Clip
              </button>
              <button
                type="button"
                onClick={onToggleTranscribe}
                className="min-h-[44px] px-3.5 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
                style={{
                  borderColor: isTranscribing ? 'var(--accent2)' : 'var(--line)',
                  backgroundColor: isTranscribing ? 'color-mix(in srgb, var(--accent2) 16%, transparent)' : 'transparent',
                  color: isTranscribing ? 'var(--accent2)' : 'var(--txt)',
                }}
              >
                {isTranscribing ? <Mic className="w-4 h-4" /> : <MicOff className="w-4 h-4" />}
                {isTranscribing ? 'Transcribing' : 'Transcribe'}
              </button>
              <button
                type="button"
                onClick={onToggleListenOnly}
                className="min-h-[44px] px-3 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
                style={{
                  borderColor: settings.listenOnly ? 'var(--warning)' : 'var(--line)',
                  color: settings.listenOnly ? 'var(--warning)' : 'var(--dim)',
                }}
              >
                {settings.listenOnly ? 'Listen Only' : 'Full Mode'}
              </button>
              <button
                type="button"
                onClick={() => fileRef.current?.click()}
                className="min-h-[44px] px-3 rounded-xl text-xs font-semibold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
                style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
              >
                <Upload className="w-4 h-4" /> Import Audio
              </button>
              <input
                ref={fileRef}
                type="file"
                accept="audio/*"
                className="hidden"
                onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (file) onTranscribeAudioFile(file);
                  e.target.value = '';
                }}
              />
            </div>

            {/* Gain + Format */}
            <div className="flex flex-wrap items-center justify-between gap-4 pt-1 border-t" style={{ borderColor: 'var(--line)' }}>
              <label className="flex items-center gap-3 flex-1 min-w-[200px]">
                {player.gain <= 0.02 ? (
                  <VolumeX className="w-4 h-4 shrink-0" style={{ color: 'var(--dim)' }} />
                ) : (
                  <Volume2 className="w-4 h-4 shrink-0" style={{ color: 'var(--accent)' }} />
                )}
                <input
                  type="range"
                  min={0}
                  max={2}
                  step={0.05}
                  value={player.gain}
                  onChange={(e) => onGainChange(Number(e.target.value))}
                  className="flex-1 accent-[var(--accent)] cursor-pointer"
                  aria-label="Audio gain"
                />
                <span className="text-xs font-mono-tabular w-12 text-right" style={{ color: 'var(--dim)' }}>
                  {Math.round(player.gain * 100)}%
                </span>
              </label>

              <button
                type="button"
                onClick={() => onUpdateSettings({ recordFormat: settings.recordFormat === 'WAV' ? 'M4A' : 'WAV' })}
                className="min-h-[36px] px-3 rounded-lg border text-xs font-mono-tabular font-semibold cursor-pointer"
                style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
              >
                <FileAudio className="w-3.5 h-3.5 inline mr-1" />
                {settings.recordFormat}
              </button>
            </div>
          </section>

          {/* Live Transcript Console */}
          <section
            className="rounded-2xl border p-4 sm:p-5 space-y-4"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <h2 className="font-display font-bold text-base sm:text-lg" style={{ color: 'var(--txt)' }}>
                  Live Transcript &amp; Decoder
                </h2>
                <p className="text-xs" style={{ color: 'var(--dim2)' }}>
                  {speechSupported
                    ? 'Web Speech API ready · Enter dispatch text below to decode codes & test alerts'
                    : 'Enter or import radio audio text below to decode 10-codes and pin locations'}
                </p>
              </div>
              {transcripts.length > 0 && (
                <button
                  type="button"
                  onClick={onClearTranscripts}
                  className="min-h-[36px] px-3 rounded-lg border text-xs font-medium cursor-pointer"
                  style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                >
                  Clear Log
                </button>
              )}
            </div>

            <form onSubmit={handleManualSubmit} className="flex flex-col sm:flex-row gap-2">
              <input
                type="text"
                value={manualText}
                onChange={(e) => setManualText(e.target.value)}
                placeholder="Type dispatch line (e.g. Unit 14 10-50 near Paul Huff Pkwy, request 10-52)..."
                className="flex-1 min-h-[44px] rounded-xl border px-3.5 text-sm bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
              <button
                type="submit"
                disabled={!manualText.trim()}
                className="min-h-[44px] px-5 rounded-xl text-sm font-bold cursor-pointer disabled:opacity-40 whitespace-nowrap"
                style={{ backgroundColor: 'var(--accent2)', color: 'var(--on-accent)' }}
              >
                Decode &amp; Log
              </button>
            </form>

            {transcripts.length === 0 ? (
              <div className="rounded-xl border border-dashed p-8 text-center space-y-1" style={{ borderColor: 'var(--line)', color: 'var(--dim2)' }}>
                <p className="text-sm font-medium" style={{ color: 'var(--dim)' }}>No radio transcripts logged yet</p>
                <p className="text-xs">Start live transcription or type a dispatch call above to see plain-English decoding, trigger matches, and auto-pins.</p>
              </div>
            ) : (
              <div className="space-y-3 max-h-[540px] overflow-y-auto pr-1">
                {transcripts.map((seg) => {
                  const urgencyColor =
                    seg.urgencyLevel === 'Critical'
                      ? 'var(--danger)'
                      : seg.urgencyLevel === 'Elevated'
                      ? 'var(--warning)'
                      : 'var(--accent2)';
                  const isEditing = editingId === seg.id;

                  return (
                    <article
                      key={seg.id}
                      className={`rounded-xl border ${isCompact ? 'p-2.5' : 'p-4'} space-y-2`}
                      style={{
                        backgroundColor: 'var(--card2)',
                        borderColor: seg.matchedTriggers.length > 0 ? 'var(--warning)' : 'var(--line)',
                      }}
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-mono-tabular font-semibold" style={{ color: 'var(--dim2)' }}>
                            {new Date(seg.timestampMs).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' })}
                          </span>
                          <span className="font-semibold" style={{ color: urgencyColor }}>
                            {seg.urgencyLevel} · {seg.incidentCategory}
                          </span>
                          {seg.matterTitle && (
                            <span className="px-2 py-0.5 rounded border text-[11px]" style={{ borderColor: 'var(--line2)', color: 'var(--violet)' }}>
                              {seg.matterTitle} ({seg.matterTranscriptCount ?? 1})
                            </span>
                          )}
                        </div>
                        <div className="flex items-center gap-1.5">
                          {seg.markerId && (
                            <button
                              type="button"
                              onClick={() => onJumpToMapMarker(seg.markerId)}
                              className="min-h-[30px] px-2 rounded-lg border text-[11px] font-semibold flex items-center gap-1 cursor-pointer"
                              style={{ borderColor: 'var(--accent)', color: 'var(--accent)' }}
                            >
                              <MapPin className="w-3 h-3" /> Pin
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => {
                              setEditingId(isEditing ? null : seg.id);
                              setEditDraft(seg.text);
                            }}
                            aria-label="Edit transcript"
                            className="min-h-[30px] min-w-[30px] rounded-lg border flex items-center justify-center cursor-pointer"
                            style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                          >
                            <Edit3 className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>

                      {isEditing ? (
                        <div className="space-y-2">
                          <textarea
                            value={editDraft}
                            onChange={(e) => setEditDraft(e.target.value)}
                            rows={2}
                            className="w-full rounded-lg border p-2 text-sm bg-transparent"
                            style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                          />
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <label className="flex items-center gap-2 text-xs cursor-pointer" style={{ color: 'var(--dim)' }}>
                              <input
                                type="checkbox"
                                checked={saveAsRule}
                                onChange={(e) => setSaveAsRule(e.target.checked)}
                                className="accent-[var(--accent)]"
                              />
                              Save as learned correction rule
                            </label>
                            <div className="flex gap-2">
                              <button
                                type="button"
                                onClick={() => setEditingId(null)}
                                className="min-h-[34px] px-3 rounded-lg text-xs border cursor-pointer"
                                style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                              >
                                Cancel
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  onEditTranscript(seg.id, editDraft.trim(), saveAsRule, seg.text);
                                  setEditingId(null);
                                }}
                                className="min-h-[34px] px-3 rounded-lg text-xs font-bold flex items-center gap-1 cursor-pointer"
                                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
                              >
                                <Check className="w-3.5 h-3.5" /> Save
                              </button>
                            </div>
                          </div>
                        </div>
                      ) : (
                        <p className="leading-relaxed" style={{ color: 'var(--txt)', fontSize: `${textPx}px` }}>
                          {seg.text}
                        </p>
                      )}

                      {seg.plainEnglishSummary && (
                        <p className="text-xs leading-relaxed border-l-2 pl-2.5" style={{ borderColor: 'var(--accent2)', color: 'var(--dim)' }}>
                          {seg.plainEnglishSummary}
                        </p>
                      )}

                      {(seg.detectedCodes.length > 0 || seg.matchedTriggers.length > 0 || seg.resolvedLocationLabel) && (
                        <div className="flex flex-wrap items-center gap-1.5 pt-1 text-[11px] font-mono-tabular">
                          {seg.detectedCodes.map((c) => (
                            <span key={c} className="px-2 py-0.5 rounded border" style={{ borderColor: 'var(--line2)', color: 'var(--accent2)' }}>
                              {c}
                            </span>
                          ))}
                          {seg.matchedTriggers.map((t) => (
                            <span key={t} className="px-2 py-0.5 rounded border font-bold" style={{ borderColor: 'var(--warning)', color: 'var(--warning)' }}>
                              ALERT: {t}
                            </span>
                          ))}
                          {seg.resolvedLocationLabel && (
                            <span className="px-2 py-0.5 rounded border" style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}>
                              {seg.resolvedLocationLabel}
                            </span>
                          )}
                        </div>
                      )}
                    </article>
                  );
                })}
              </div>
            )}
          </section>

          {/* Cleveland Quick Map Card */}
          <section
            className="rounded-2xl border p-4 sm:p-5 space-y-3"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <MapPin className="w-5 h-5" style={{ color: 'var(--accent)' }} />
                <h2 className="font-display font-bold text-base" style={{ color: 'var(--txt)' }}>
                  Cleveland Quick Pin
                </h2>
              </div>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => onJumpToMapMarker(undefined)}
                  className="min-h-[36px] px-3 rounded-lg text-xs font-semibold border cursor-pointer"
                  style={{ borderColor: 'var(--accent)', color: 'var(--accent)' }}
                >
                  Open Live Map
                </button>
                {autoPinCount > 0 && (
                  <button
                    type="button"
                    onClick={onClearAutoPins}
                    className="min-h-[36px] px-3 rounded-lg text-xs border cursor-pointer"
                    style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                  >
                    Clear Auto-Pins ({autoPinCount})
                  </button>
                )}
              </div>
            </div>

            <form onSubmit={handlePinAddress} className="flex gap-2">
              <input
                type="text"
                value={pinQuery}
                onChange={(e) => setPinQuery(e.target.value)}
                placeholder="Address, landmark, or lat, lon in Cleveland, TN..."
                className="flex-1 min-h-[42px] rounded-xl border px-3 text-sm bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
              <button
                type="submit"
                disabled={pinLoading || !pinQuery.trim()}
                className="min-h-[42px] px-4 rounded-xl text-xs font-bold cursor-pointer disabled:opacity-40 whitespace-nowrap"
                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
              >
                {pinLoading ? 'Pinning…' : 'Pin'}
              </button>
            </form>

            <div className="flex flex-wrap gap-1.5">
              {CLEVELAND_PUBLIC_PLACES.slice(0, 6).map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => {
                    onAddMarker({
                      label: p.name,
                      iconType: p.category === 'Safety' ? 'SHIELD' : 'PIN',
                      colorHex: p.category === 'Safety' ? '#00E5FF' : '#FACC15',
                      notes: p.address,
                      latitude: p.latitude,
                      longitude: p.longitude,
                    });
                    onNotify(`Pinned ${p.name}.`);
                  }}
                  className="min-h-[34px] px-2.5 rounded-lg border text-xs cursor-pointer"
                  style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
                >
                  + {p.name}
                </button>
              ))}
            </div>
          </section>

          {/* Incident Mention Log */}
          <section
            className="rounded-2xl border p-4 sm:p-5 space-y-3"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}
          >
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="font-display font-bold text-base flex items-center gap-2" style={{ color: 'var(--txt)' }}>
                <Activity className="w-4 h-4" style={{ color: 'var(--warning)' }} />
                Incident Mention Log ({incidentMentions.length})
              </h2>
              <span className="text-[11px] font-medium" style={{ color: 'var(--warning)' }}>
                {INCIDENT_MENTION_DISCLAIMER}
              </span>
            </div>
            {incidentMentions.length === 0 ? (
              <p className="text-xs" style={{ color: 'var(--dim2)' }}>
                Transcripts mentioning crime, weapons, crashes, chases, or emergencies appear here automatically.
              </p>
            ) : (
              <div className="space-y-2 max-h-60 overflow-y-auto">
                {incidentMentions.slice(0, 20).map((m) => (
                  <div key={m.id} className="rounded-xl border p-3 text-xs space-y-1" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap gap-1.5">
                        {m.categories.map((c) => (
                          <span key={c} className="px-1.5 py-0.5 rounded border font-semibold" style={{ borderColor: 'var(--warning)', color: 'var(--warning)' }}>
                            {INCIDENT_CATEGORY_LABELS[c]}
                          </span>
                        ))}
                      </div>
                      <span className="font-mono-tabular" style={{ color: 'var(--dim2)' }}>
                        {new Date(m.timestampMs).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                      </span>
                    </div>
                    <p style={{ color: 'var(--txt)' }}>{m.text}</p>
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Community Mini Forum */}
          <MiniForumPanel
            activeUser={activeUser}
            users={users}
            posts={posts}
            forumConfig={forumConfig}
            writeUps={writeUps}
            feeds={feeds}
            onSignIn={onSignIn}
            onSignOut={onSignOut}
            onUpdateUsers={onUpdateUsers}
            onUpdatePosts={onUpdatePosts}
            onUpdateConfig={onUpdateConfig}
            onUpdateWriteUps={onUpdateWriteUps}
            onPublishGlobalFeed={onPublishGlobalFeed}
            onDeleteGlobalFeed={onDeleteGlobalFeed}
            onNotify={onNotify}
          />
        </div>

        {/* Right Sidebar (Desktop) */}
        <aside className="xl:col-span-4 space-y-5 min-w-0">
          {/* Session Stats */}
          <section className="rounded-2xl border p-4 space-y-3" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
            <h2 className="font-display font-bold text-sm" style={{ color: 'var(--txt)' }}>Session Summary</h2>
            <div className="grid grid-cols-2 gap-3">
              {[
                { label: 'Transcripts', val: stats.totalSegments },
                { label: 'Codes Decoded', val: stats.codesDetected },
                { label: 'Trigger Hits', val: stats.triggerHits },
                { label: 'Elapsed', val: `${elapsedMin}m` },
              ].map((s) => (
                <div key={s.label} className="rounded-xl border p-3" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                  <p className="text-[11px]" style={{ color: 'var(--dim2)' }}>{s.label}</p>
                  <p className="font-mono-tabular font-bold text-xl mt-0.5" style={{ color: 'var(--accent)' }}>{s.val}</p>
                </div>
              ))}
            </div>
          </section>

          {/* Keyword Alerts */}
          <section className="rounded-2xl border p-4 space-y-3" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
            <div className="flex items-center justify-between gap-2">
              <h2 className="font-display font-bold text-sm flex items-center gap-1.5" style={{ color: 'var(--txt)' }}>
                <Bookmark className="w-4 h-4" style={{ color: 'var(--warning)' }} />
                Keyword Alerts ({triggers.length})
              </h2>
              <button
                type="button"
                onClick={() => setShowBulk(!showBulk)}
                className="text-xs font-semibold cursor-pointer"
                style={{ color: 'var(--accent)' }}
              >
                {showBulk ? 'Single' : 'Bulk'}
              </button>
            </div>

            {showBulk ? (
              <div className="space-y-2">
                <textarea
                  value={bulkTriggers}
                  onChange={(e) => setBulkTriggers(e.target.value)}
                  rows={3}
                  placeholder="One phrase per line or comma-separated..."
                  className="w-full rounded-xl border p-2.5 text-xs bg-transparent"
                  style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                />
                <button
                  type="button"
                  onClick={() => {
                    const list = bulkTriggers.split(/[,\n]+/).map((s) => s.trim()).filter(Boolean);
                    if (list.length) {
                      onBulkAddTriggers(list);
                      setBulkTriggers('');
                      setShowBulk(false);
                    }
                  }}
                  className="w-full min-h-[38px] rounded-xl text-xs font-bold cursor-pointer"
                  style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
                >
                  Add Keywords
                </button>
              </div>
            ) : (
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (!newTrigger.trim()) return;
                  onAddTrigger(newTrigger.trim());
                  setNewTrigger('');
                }}
                className="flex gap-2"
              >
                <input
                  type="text"
                  value={newTrigger}
                  onChange={(e) => setNewTrigger(e.target.value)}
                  placeholder="e.g. 10-50, pursuit, Paul Huff"
                  className="flex-1 min-h-[38px] rounded-xl border px-3 text-xs bg-transparent"
                  style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
                />
                <button
                  type="submit"
                  className="min-h-[38px] px-3.5 rounded-xl text-xs font-bold cursor-pointer"
                  style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
                >
                  Add
                </button>
              </form>
            )}

            <div className="flex gap-2">
              <button
                type="button"
                onClick={onAddAllTenCodes}
                className="flex-1 min-h-[34px] rounded-lg border text-[11px] font-semibold cursor-pointer"
                style={{ borderColor: 'var(--line2)', color: 'var(--accent2)' }}
              >
                Add All 10-Codes
              </button>
              <button
                type="button"
                onClick={onRemoveAllTenCodes}
                className="flex-1 min-h-[34px] rounded-lg border text-[11px] font-semibold cursor-pointer"
                style={{ borderColor: 'var(--line)', color: 'var(--dim)' }}
              >
                Clear 10-Codes
              </button>
            </div>

            <div className="space-y-1.5 max-h-56 overflow-y-auto">
              {triggers.length === 0 ? (
                <p className="text-xs" style={{ color: 'var(--dim2)' }}>No keyword rules yet.</p>
              ) : (
                triggers.map((rule) => (
                  <div key={rule.id} className="flex items-center justify-between gap-2 text-xs py-1.5 border-b" style={{ borderColor: 'var(--line)' }}>
                    <label className="flex items-center gap-2 min-w-0 cursor-pointer">
                      <input
                        type="checkbox"
                        checked={rule.isEnabled}
                        onChange={() => onToggleTrigger(rule.id)}
                        className="accent-[var(--accent)]"
                      />
                      <span className="truncate font-mono-tabular" style={{ color: rule.isEnabled ? 'var(--txt)' : 'var(--dim2)' }}>
                        {rule.phrase}
                      </span>
                    </label>
                    <div className="flex items-center gap-2 shrink-0">
                      <span className="font-mono-tabular text-[11px]" style={{ color: 'var(--dim2)' }}>{rule.hitCount}</span>
                      <button
                        type="button"
                        onClick={() => onDeleteTrigger(rule.id)}
                        aria-label={`Delete ${rule.phrase}`}
                        className="text-xs cursor-pointer"
                        style={{ color: 'var(--danger)' }}
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>
          </section>

          {/* Learned Corrections */}
          <section className="rounded-2xl border p-4 space-y-3" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
            <h2 className="font-display font-bold text-sm" style={{ color: 'var(--txt)' }}>
              Learned Corrections ({corrections.length})
            </h2>
            <form
              onSubmit={(e) => {
                e.preventDefault();
                if (!newWrong.trim() || !newCorrect.trim()) return;
                onAddCorrection(newWrong.trim(), newCorrect.trim());
                setNewWrong('');
                setNewCorrect('');
              }}
              className="grid grid-cols-2 gap-2"
            >
              <input
                type="text"
                value={newWrong}
                onChange={(e) => setNewWrong(e.target.value)}
                placeholder="Misheard phrase"
                className="min-h-[36px] rounded-lg border px-2.5 text-xs bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
              <input
                type="text"
                value={newCorrect}
                onChange={(e) => setNewCorrect(e.target.value)}
                placeholder="Correct phrase"
                className="min-h-[36px] rounded-lg border px-2.5 text-xs bg-transparent"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              />
              <button
                type="submit"
                className="col-span-2 min-h-[36px] rounded-lg border text-xs font-semibold cursor-pointer"
                style={{ borderColor: 'var(--line2)', color: 'var(--accent2)' }}
              >
                Save Correction Rule
              </button>
            </form>
            {corrections.length > 0 && (
              <div className="space-y-1.5 max-h-40 overflow-y-auto">
                {corrections.map((c) => (
                  <div key={c.id} className="flex items-center justify-between gap-2 text-xs">
                    <span className="truncate" style={{ color: 'var(--dim)' }}>
                      “{c.wrongPhrase}” → <strong style={{ color: 'var(--txt)' }}>{c.correctPhrase}</strong>
                    </span>
                    <button type="button" onClick={() => onDeleteCorrection(c.id)} style={{ color: 'var(--danger)' }} className="cursor-pointer">
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </section>

          {/* Quick 10-Codes Sidebar */}
          <section className="rounded-2xl border p-4 space-y-2" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
            <h2 className="font-display font-bold text-sm" style={{ color: 'var(--txt)' }}>Quick 10-Code Lookup</h2>
            <div className="space-y-1.5 max-h-64 overflow-y-auto pr-1">
              {RADIO_CODES.filter((c) => c.group === 'TEN_CODES').slice(0, 18).map((c) => (
                <div key={c.code} className="flex items-start justify-between gap-2 text-xs py-1 border-b" style={{ borderColor: 'var(--line)' }}>
                  <span className="font-mono-tabular font-bold shrink-0" style={{ color: c.isUrgent ? 'var(--danger)' : 'var(--accent)' }}>
                    {c.code}
                  </span>
                  <span className="text-right" style={{ color: 'var(--dim)' }}>{c.meaning}</span>
                </div>
              ))}
            </div>
          </section>
        </aside>
      </div>
    </div>
  );
};

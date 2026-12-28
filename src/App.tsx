import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import Hls from 'hls.js';
import {
  FileAudio,
  Gauge,
  Map as MapIcon,
  MoreHorizontal,
  Radio,
  ShieldAlert,
  Terminal,
} from 'lucide-react';
import { RADIO_CODES } from './data/radioCodes';
import type {
  AlertBannerData,
  CloudUserProfile,
  CommunityMapReport,
  CustomMapMarker,
  ForumConfig,
  ForumPost,
  IncidentMention,
  JailReportDocument,
  ModWriteUp,
  PlayerState,
  RadioRecording,
  ScannerFeed,
  ScannerSettings,
  ScannerTab,
  SessionStats,
  TranscriptCastState,
  TranscriptCorrectionRule,
  TranscriptSegment,
  TriggerAlertEvent,
  TriggerRule,
} from './types/models';
import { inferFeedCategory, looksLikeHlsUrl } from './types/models';
import { classifyAlertDivision, styleForAlertDivision } from './utils/alertPresentation';
import { soundEffects } from './utils/audioEngine';
import { classifyIncidentMentions } from './utils/incidentMentionClassifier';
import { extractPlaceMentionFromTranscript } from './utils/localGeocoder';
import { analyzeMatters } from './utils/matterAnalyzer';
import { analyzeTranscriptBreakdown } from './utils/plainEnglishBreakdown';
import {
  extractRadioCodes,
  matchTriggerRules,
  normalizeRadioTranscript,
} from './utils/policeRadioLexicon';
import { STORAGE_KEYS, loadAllState, saveJson } from './utils/storage';
import { applyThemeToDocument } from './utils/themes';
import {
  AddFeedModal,
  AlertBannerToast,
  AppShell,
  QuickSettingsSheet,
} from './components/AppShell';
import { BouncingCuffsBackground } from './components/BouncingCuffsBackground';
import { ChannelsScreen } from './components/ChannelsScreen';
import { ClipsScreen } from './components/ClipsScreen';
import { ConsoleScreen } from './components/ConsoleScreen';
import { IncidentMapScreen } from './components/IncidentMapScreen';
import { JailScreen } from './components/JailScreen';
import { MoreScreen } from './components/MoreScreen';
import { MiniTunerBar, ReceiverDeckOverlay } from './components/ReceiverDeckOverlay';
import { SpeedometerScreen } from './components/SpeedometerScreen';
import { TrillestRadioSplashScreen } from './components/TrillestRadioSplashScreen';

interface BrowserSpeechRecognition {
  continuous: boolean;
  interimResults: boolean;
  lang: string;
  onresult: ((ev: { results: ArrayLike<{ isFinal: boolean; 0: { transcript: string } }> }) => void) | null;
  onerror: ((ev: { error?: string }) => void) | null;
  onend: (() => void) | null;
  start: () => void;
  stop: () => void;
}

type SpeechCtor = new () => BrowserSpeechRecognition;

function getSpeechRecognitionCtor(): SpeechCtor | null {
  if (typeof window === 'undefined') return null;
  const w = window as unknown as {
    SpeechRecognition?: SpeechCtor;
    webkitSpeechRecognition?: SpeechCtor;
  };
  return w.SpeechRecognition ?? w.webkitSpeechRecognition ?? null;
}

const CAST_CHANNEL_NAME = 'trill-safe-hood-cast';

function applyCorrectionRules(text: string, rules: TranscriptCorrectionRule[]): string {
  let out = text;
  for (const r of rules) {
    if (!r.wrongPhrase.trim()) continue;
    const escaped = r.wrongPhrase.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const regex = new RegExp(escaped, r.caseSensitive ? 'g' : 'gi');
    out = out.replace(regex, r.correctPhrase);
  }
  return out;
}

export function App() {
  const initial = useMemo(() => loadAllState(), []);

  const [settings, setSettings] = useState<ScannerSettings>(initial.settings);
  const [showSplash, setShowSplash] = useState(!initial.settings.termsAccepted);
  const [currentTab, setCurrentTab] = useState<ScannerTab>('CONSOLE');

  const [feeds, setFeeds] = useState<ScannerFeed[]>(initial.feeds);
  const [transcripts, setTranscripts] = useState<TranscriptSegment[]>(initial.transcripts);
  const [corrections, setCorrections] = useState<TranscriptCorrectionRule[]>(initial.corrections);
  const [triggers, setTriggers] = useState<TriggerRule[]>(initial.triggers);
  const [alertHistory, setAlertHistory] = useState<TriggerAlertEvent[]>(initial.alerts);
  const [markers, setMarkers] = useState<CustomMapMarker[]>(initial.markers);
  const [recordings, setRecordings] = useState<RadioRecording[]>(initial.recordings);
  const [jailArchive, setJailArchive] = useState<Record<string, JailReportDocument>>(initial.jailArchive);
  const [mapReports, setMapReports] = useState<CommunityMapReport[]>(initial.mapReports);
  const [forumPosts, setForumPosts] = useState<ForumPost[]>(initial.forumPosts);
  const [forumConfig, setForumConfig] = useState<ForumConfig>(initial.forumConfig);
  const [users, setUsers] = useState<CloudUserProfile[]>(initial.users);
  const [activeUser, setActiveUser] = useState<CloudUserProfile | null>(initial.activeUser);
  const [writeUps, setWriteUps] = useState<ModWriteUp[]>(initial.writeUps);

  const [player, setPlayer] = useState<PlayerState>({
    activeFeed: null,
    status: 'IDLE',
    errorMessage: null,
    gain: 1,
    rmsLevel: 0,
    bandpassEnabled: true,
    compressorEnabled: true,
    squelchThreshold: 0.08,
    autoSquelchTranscribe: false,
    sleepTimerMinutes: null,
  });

  const [isRecording, setIsRecording] = useState(false);
  const [isTranscribing, setIsTranscribing] = useState(false);
  const [isScanMode, setIsScanMode] = useState(false);
  const [castState, setCastState] = useState<TranscriptCastState>({
    isRunning: false,
    channelName: CAST_CHANNEL_NAME,
    viewerCount: 0,
    lastBroadcastAtMs: 0,
  });

  const [addModalOpen, setAddModalOpen] = useState(false);
  const [editingFeed, setEditingFeed] = useState<ScannerFeed | null>(null);
  const [settingsSheetOpen, setSettingsSheetOpen] = useState(false);
  const [deckOpen, setDeckOpen] = useState(false);
  const [focusMarkerId, setFocusMarkerId] = useState<string | null>(null);
  const [banner, setBanner] = useState<AlertBannerData | null>(null);
  const [toast, setToast] = useState<string | null>(null);
  const [sessionStartedAtMs] = useState(() => Date.now());

  const audioRef = useRef<HTMLAudioElement | null>(null);
  const hlsRef = useRef<Hls | null>(null);
  const audioCtxRef = useRef<AudioContext | null>(null);
  const bandpassRef = useRef<BiquadFilterNode | null>(null);
  const compRef = useRef<DynamicsCompressorNode | null>(null);
  const gainRef = useRef<GainNode | null>(null);
  const analyserRef = useRef<AnalyserNode | null>(null);
  const sourceNodeRef = useRef<MediaElementAudioSourceNode | null>(null);
  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const recChunksRef = useRef<Blob[]>([]);
  const recStartRef = useRef<number>(0);
  const speechRef = useRef<BrowserSpeechRecognition | null>(null);
  const castChannelRef = useRef<BroadcastChannel | null>(null);
  const sleepTimerRef = useRef<number | null>(null);

  const speechSupported = useMemo(() => getSpeechRecognitionCtor() !== null, []);

  // Persistence effects
  useEffect(() => saveJson(STORAGE_KEYS.settings, settings), [settings]);
  useEffect(() => saveJson(STORAGE_KEYS.feeds, feeds), [feeds]);
  useEffect(() => saveJson(STORAGE_KEYS.transcripts, transcripts.slice(0, settings.historyLimit)), [transcripts, settings.historyLimit]);
  useEffect(() => saveJson(STORAGE_KEYS.corrections, corrections), [corrections]);
  useEffect(() => saveJson(STORAGE_KEYS.triggers, triggers), [triggers]);
  useEffect(() => saveJson(STORAGE_KEYS.alerts, alertHistory.slice(0, 120)), [alertHistory]);
  useEffect(() => saveJson(STORAGE_KEYS.markers, markers), [markers]);
  useEffect(() => saveJson(STORAGE_KEYS.recordings, recordings.map((r) => ({ ...r, audioUrl: r.audioUrl.startsWith('blob:') ? '' : r.audioUrl }))), [recordings]);
  useEffect(() => saveJson(STORAGE_KEYS.jailArchive, jailArchive), [jailArchive]);
  useEffect(() => saveJson(STORAGE_KEYS.mapReports, mapReports), [mapReports]);
  useEffect(() => saveJson(STORAGE_KEYS.forumPosts, forumPosts), [forumPosts]);
  useEffect(() => saveJson(STORAGE_KEYS.forumConfig, forumConfig), [forumConfig]);
  useEffect(() => saveJson(STORAGE_KEYS.users, users), [users]);
  useEffect(() => saveJson(STORAGE_KEYS.activeUser, activeUser), [activeUser]);
  useEffect(() => saveJson(STORAGE_KEYS.writeUps, writeUps), [writeUps]);

  // Apply theme
  useEffect(() => {
    applyThemeToDocument(settings.appTheme);
  }, [settings.appTheme]);

  const notify = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = window.setTimeout(() => setToast(null), 3200);
    return () => window.clearTimeout(t);
  }, [toast]);

  // Keep latest refs for callbacks inside speech/audio listeners
  const settingsRef = useRef(settings);
  settingsRef.current = settings;
  const triggersRef = useRef(triggers);
  triggersRef.current = triggers;
  const correctionsRef = useRef(corrections);
  correctionsRef.current = corrections;
  const playerRef = useRef(player);
  playerRef.current = player;
  const castStateRef = useRef(castState);
  castStateRef.current = castState;

  // Derived incident mentions & session stats
  const incidentMentions = useMemo<IncidentMention[]>(() => {
    const out: IncidentMention[] = [];
    for (const seg of transcripts) {
      const cls = classifyIncidentMentions(seg.text);
      if (cls.categories.length > 0) {
        out.push({
          id: `im-${seg.id}`,
          transcriptId: seg.id,
          timestampMs: seg.timestampMs,
          feedName: seg.feedName,
          text: seg.text,
          categories: cls.categories,
          matchedTerms: cls.matchedTerms,
          locationLabel: seg.resolvedLocationLabel,
        });
      }
    }
    return out;
  }, [transcripts]);

  const stats = useMemo<SessionStats>(() => ({
    totalSegments: transcripts.length,
    codesDetected: transcripts.reduce((sum, s) => sum + s.detectedCodes.length, 0),
    triggerHits: alertHistory.length,
    autoPinnedLocations: markers.filter((m) => m.isAutoPinned).length,
    sessionStartedAtMs,
  }), [transcripts, alertHistory, markers, sessionStartedAtMs]);

  const updateSettings = useCallback((patch: Partial<ScannerSettings>) => {
    setSettings((prev) => ({ ...prev, ...patch }));
  }, []);

  // Ensure Web Audio DSP graph attached to <audio>
  const ensureAudioGraph = useCallback(() => {
    const audioEl = audioRef.current;
    if (!audioEl || sourceNodeRef.current) return;
    try {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!AudioCtx) return;
      const ctx = new AudioCtx();
      const src = ctx.createMediaElementSource(audioEl);
      const bandpass = ctx.createBiquadFilter();
      bandpass.type = 'bandpass';
      bandpass.frequency.value = 1450;
      bandpass.Q.value = 0.7;
      const comp = ctx.createDynamicsCompressor();
      comp.threshold.value = -24;
      comp.ratio.value = 6;
      const gain = ctx.createGain();
      gain.gain.value = playerRef.current.gain;
      const analyser = ctx.createAnalyser();
      analyser.fftSize = 256;

      src.connect(bandpass);
      bandpass.connect(comp);
      comp.connect(gain);
      gain.connect(analyser);
      analyser.connect(ctx.destination);

      audioCtxRef.current = ctx;
      sourceNodeRef.current = src;
      bandpassRef.current = bandpass;
      compRef.current = comp;
      gainRef.current = gain;
      analyserRef.current = analyser;
    } catch {
      // Cross-origin audio may block MediaElementSource; still allow native playback
    }
  }, []);

  // Sync audio DSP params
  useEffect(() => {
    if (gainRef.current) gainRef.current.gain.value = player.gain;
    if (audioRef.current) audioRef.current.volume = Math.min(1, Math.max(0, player.gain));
    if (bandpassRef.current) {
      bandpassRef.current.type = player.bandpassEnabled ? 'bandpass' : 'allpass';
    }
    if (compRef.current) {
      compRef.current.ratio.value = player.compressorEnabled ? 6 : 1;
    }
  }, [player.gain, player.bandpassEnabled, player.compressorEnabled]);

  // RMS Level Meter loop
  useEffect(() => {
    if (player.status !== 'LIVE') return;
    let rafId = 0;
    const data = new Uint8Array(128);
    const loop = () => {
      if (analyserRef.current) {
        analyserRef.current.getByteTimeDomainData(data);
        let sum = 0;
        for (let i = 0; i < data.length; i++) {
          const v = (data[i] - 128) / 128;
          sum += v * v;
        }
        const rms = Math.min(1, Math.sqrt(sum / data.length) * 3.5);
        setPlayer((p) => (Math.abs(p.rmsLevel - rms) > 0.02 ? { ...p, rmsLevel: rms } : p));
      } else {
        setPlayer((p) => ({ ...p, rmsLevel: 0.25 + Math.random() * 0.25 }));
      }
      rafId = requestAnimationFrame(loop);
    };
    rafId = requestAnimationFrame(loop);
    return () => cancelAnimationFrame(rafId);
  }, [player.status]);

  const stopStream = useCallback(() => {
    hlsRef.current?.destroy();
    hlsRef.current = null;
    if (audioRef.current) {
      audioRef.current.pause();
      audioRef.current.removeAttribute('src');
      audioRef.current.load();
    }
    setPlayer((p) => ({ ...p, status: 'IDLE', rmsLevel: 0, errorMessage: null }));
  }, []);

  const tuneFeed = useCallback((feed: ScannerFeed) => {
    stopStream();
    setFeeds((prev) =>
      prev.map((f) => (f.id === feed.id ? { ...f, lastPlayedAt: Date.now(), clickCount: f.clickCount + 1 } : f))
    );
    setPlayer((p) => ({ ...p, activeFeed: feed, status: 'CONNECTING', errorMessage: null }));

    const audioEl = audioRef.current;
    if (!audioEl) return;
    audioEl.crossOrigin = 'anonymous';
    ensureAudioGraph();
    if (audioCtxRef.current?.state === 'suspended') {
      audioCtxRef.current.resume().catch(() => {});
    }

    const startPlay = () => {
      audioEl
        .play()
        .then(() => setPlayer((p) => ({ ...p, status: 'LIVE', errorMessage: null })))
        .catch(() => setPlayer((p) => ({ ...p, status: 'PAUSED', errorMessage: 'Tap Listen to start audio (browser autoplay paused).' })));
    };

    if (looksLikeHlsUrl(feed.streamUrl) && Hls.isSupported()) {
      const hls = new Hls({ enableWorker: true, lowLatencyMode: true });
      hlsRef.current = hls;
      hls.loadSource(feed.streamUrl);
      hls.attachMedia(audioEl);
      hls.on(Hls.Events.MANIFEST_PARSED, startPlay);
      hls.on(Hls.Events.ERROR, (_ev, data) => {
        if (data.fatal) {
          setPlayer((p) => ({
            ...p,
            status: 'ERROR',
            errorMessage: 'Stream unavailable or blocked by CORS policy. Verify the .m3u8 URL.',
          }));
        }
      });
    } else {
      audioEl.src = feed.streamUrl;
      audioEl.load();
      startPlay();
    }
  }, [ensureAudioGraph, stopStream]);

  const handlePlayPause = useCallback(() => {
    const audioEl = audioRef.current;
    if (!player.activeFeed || !audioEl) return;
    if (player.status === 'LIVE' || player.status === 'BUFFERING') {
      audioEl.pause();
      setPlayer((p) => ({ ...p, status: 'PAUSED' }));
    } else if (player.status === 'PAUSED' && (hlsRef.current || audioEl.src)) {
      if (audioCtxRef.current?.state === 'suspended') audioCtxRef.current.resume().catch(() => {});
      audioEl
        .play()
        .then(() => setPlayer((p) => ({ ...p, status: 'LIVE', errorMessage: null })))
        .catch(() => notify('Could not resume playback.'));
    } else {
      tuneFeed(player.activeFeed);
    }
  }, [player.activeFeed, player.status, tuneFeed, notify]);

  // Scan mode cycling
  useEffect(() => {
    if (!isScanMode || feeds.length < 2) return;
    const id = window.setInterval(() => {
      const currentIdx = feeds.findIndex((f) => f.id === playerRef.current.activeFeed?.id);
      const next = feeds[(currentIdx + 1) % feeds.length];
      if (next) tuneFeed(next);
    }, settings.scanIntervalSeconds * 1000);
    return () => window.clearInterval(id);
  }, [isScanMode, feeds, settings.scanIntervalSeconds, tuneFeed]);

  // Sleep timer
  useEffect(() => {
    if (sleepTimerRef.current) {
      window.clearTimeout(sleepTimerRef.current);
      sleepTimerRef.current = null;
    }
    if (player.sleepTimerMinutes) {
      sleepTimerRef.current = window.setTimeout(() => {
        stopStream();
        setPlayer((p) => ({ ...p, sleepTimerMinutes: null }));
        notify('Sleep timer stopped playback.');
      }, player.sleepTimerMinutes * 60_000);
    }
    return () => {
      if (sleepTimerRef.current) window.clearTimeout(sleepTimerRef.current);
    };
  }, [player.sleepTimerMinutes, stopStream, notify]);

  // Transcript processing pipeline
  const processTranscriptText = useCallback((rawText: string) => {
    const s = settingsRef.current;
    const corrected = applyCorrectionRules(rawText, correctionsRef.current);
    const normalized = normalizeRadioTranscript(corrected);
    if (!normalized) return;

    const codes = extractRadioCodes(normalized);
    const matched = matchTriggerRules(normalized, triggersRef.current, s.keywordCaseSensitive, s.keywordWholeWord);
    const placeMatch = extractPlaceMentionFromTranscript(normalized);
    const breakdown = analyzeTranscriptBreakdown(
      normalized,
      codes,
      matched.map((m) => m.phrase),
      placeMatch?.label ?? '',
      placeMatch?.displayName ?? ''
    );

    const now = Date.now();
    const feed = playerRef.current.activeFeed;
    const segId = `seg-${crypto.randomUUID().slice(0, 8)}`;

    let createdMarkerId: string | undefined;
    if (s.autoPinLocations && placeMatch) {
      createdMarkerId = `pin-${crypto.randomUUID().slice(0, 8)}`;
      const autoMarker: CustomMapMarker = {
        id: createdMarkerId,
        label: placeMatch.label,
        iconType: breakdown.suggestedIcon,
        colorHex: '#facc15',
        notes: normalized,
        latitude: placeMatch.latitude,
        longitude: placeMatch.longitude,
        createdAtMs: now,
        isAutoPinned: true,
        sourceTranscriptId: segId,
        osmDisplayName: placeMatch.displayName,
      };
      setMarkers((prev) => [autoMarker, ...prev]);
    }

    const seg: TranscriptSegment = {
      id: segId,
      feedId: feed?.id ?? 'manual',
      feedName: feed?.name ?? 'Console Input',
      timestampMs: now,
      durationMs: 0,
      text: normalized,
      originalText: rawText !== normalized ? rawText : undefined,
      detectedCodes: codes,
      matchedTriggers: matched.map((m) => m.phrase),
      incidentCategory: breakdown.incidentCategory,
      urgencyLevel: breakdown.urgencyLevel,
      plainEnglishSummary: breakdown.plainEnglishSummary,
      decodedTermsSummary: breakdown.decodedTermsSummary,
      resolvedLocationLabel: placeMatch?.label ?? '',
      osmDisplayName: placeMatch?.displayName,
      markerId: createdMarkerId,
    };

    setTranscripts((prev) => analyzeMatters([seg, ...prev].slice(0, s.historyLimit)));

    if (castStateRef.current.isRunning && castChannelRef.current) {
      castChannelRef.current.postMessage({ type: 'transcript', segment: seg });
      setCastState((c) => ({ ...c, lastBroadcastAtMs: now }));
    }

    if (matched.length > 0) {
      const hitIds = new Set(matched.map((m) => m.id));
      setTriggers((prev) =>
        prev.map((r) => (hitIds.has(r.id) ? { ...r, hitCount: r.hitCount + 1, lastHitAtMs: now } : r))
      );
      const events: TriggerAlertEvent[] = matched.map((m) => ({
        id: `al-${crypto.randomUUID().slice(0, 8)}`,
        ruleId: m.id,
        phrase: m.phrase,
        intensity: s.alertIntensity,
        feedId: seg.feedId,
        feedName: seg.feedName,
        transcriptExcerpt: seg.text,
        timestampMs: now,
      }));
      setAlertHistory((prev) => [...events, ...prev].slice(0, 120));
      const div = classifyAlertDivision(seg.text, seg.feedName);
      setBanner({
        id: `bn-${now}`,
        division: div,
        phrase: matched.map((m) => m.phrase).join(', '),
        feedName: seg.feedName,
        excerpt: seg.text,
        timestampMs: now,
      });
      soundEffects.playAlertTone(s.alertTone);
    }
  }, []);

  // Recording helpers
  const saveRecordedClip = useCallback((blob: Blob | null, titleOverride?: string) => {
    const feed = playerRef.current.activeFeed;
    const now = Date.now();
    const audioUrl = blob ? URL.createObjectURL(blob) : '';
    const latestTranscript = transcripts[0];
    const rec: RadioRecording = {
      id: `rec-${crypto.randomUUID().slice(0, 8)}`,
      title: titleOverride || `${feed?.name ?? 'Scanner'} Clip`,
      audioUrl,
      feedId: feed?.id ?? 'manual',
      feedName: feed?.name ?? 'Scanner',
      durationMs: recStartRef.current ? now - recStartRef.current : 0,
      fileSizeBytes: blob?.size ?? 0,
      transcriptText: latestTranscript?.text ?? '',
      createdAtMs: now,
      preRollSeconds: Math.round(settingsRef.current.preRollMs / 1000),
      breakdownSummary: latestTranscript?.plainEnglishSummary ?? '',
    };
    setRecordings((prev) => [rec, ...prev]);
    notify('Clip saved to Clips tab.');
  }, [transcripts, notify]);

  const toggleRecord = useCallback(async () => {
    if (isRecording && mediaRecorderRef.current) {
      mediaRecorderRef.current.stop();
      setIsRecording(false);
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      const mr = new MediaRecorder(stream);
      recChunksRef.current = [];
      recStartRef.current = Date.now();
      mr.ondataavailable = (ev) => {
        if (ev.data.size > 0) recChunksRef.current.push(ev.data);
      };
      mr.onstop = () => {
        const blob = new Blob(recChunksRef.current, { type: mr.mimeType || 'audio/webm' });
        stream.getTracks().forEach((t) => t.stop());
        saveRecordedClip(blob);
      };
      mr.start();
      mediaRecorderRef.current = mr;
      setIsRecording(true);
      notify('Recording microphone audio…');
    } catch {
      notify('Microphone permission needed to record audio clips.');
    }
  }, [isRecording, saveRecordedClip, notify]);

  // Web Speech live transcription
  const toggleTranscribe = useCallback(() => {
    if (isTranscribing) {
      speechRef.current?.stop();
      speechRef.current = null;
      setIsTranscribing(false);
      return;
    }
    const Ctor = getSpeechRecognitionCtor();
    if (!Ctor) {
      notify('Web Speech API unavailable here. Type or import audio below.');
      return;
    }
    try {
      const rec = new Ctor();
      rec.continuous = true;
      rec.interimResults = false;
      rec.lang = 'en-US';
      rec.onresult = (ev) => {
        const lastIdx = ev.results.length - 1;
        const result = ev.results[lastIdx];
        if (result?.isFinal && result[0]?.transcript) {
          processTranscriptText(result[0].transcript);
        }
      };
      rec.onerror = () => {
        setIsTranscribing(false);
        notify('Speech recognition stopped or permission denied.');
      };
      rec.onend = () => {
        setIsTranscribing(false);
      };
      rec.start();
      speechRef.current = rec;
      setIsTranscribing(true);
      notify('Listening via Web Speech API…');
    } catch {
      notify('Could not start speech recognition.');
    }
  }, [isTranscribing, processTranscriptText, notify]);

  const handleTranscribeAudioFile = async (file: File) => {
    if (settings.sttProvider === 'CUSTOM_WHISPER' && settings.customWhisperUrl.trim()) {
      try {
        const form = new FormData();
        form.append('file', file);
        form.append('model', 'whisper-1');
        const resp = await fetch(settings.customWhisperUrl.trim(), { method: 'POST', body: form });
        if (resp.ok) {
          const json = await resp.json();
          if (json?.text) {
            processTranscriptText(String(json.text));
            notify(`Transcribed ${file.name} via Whisper.`);
            return;
          }
        }
      } catch {
        // Fallback notice below
      }
      notify('Custom Whisper endpoint failed or blocked by CORS.');
      return;
    }
    notify(`Loaded ${file.name}. Configure a Custom Whisper URL in More → AI Model for automatic file transcription.`);
  };

  // BroadcastChannel Cast toggle
  const toggleCast = useCallback(() => {
    if (castState.isRunning) {
      castChannelRef.current?.close();
      castChannelRef.current = null;
      setCastState((c) => ({ ...c, isRunning: false }));
      notify('Transcript casting stopped.');
    } else {
      if (typeof BroadcastChannel === 'undefined') {
        notify('BroadcastChannel not supported in this browser.');
        return;
      }
      castChannelRef.current = new BroadcastChannel(CAST_CHANNEL_NAME);
      setCastState((c) => ({ ...c, isRunning: true }));
      notify('Casting live transcripts to open browser tabs.');
    }
  }, [castState.isRunning, notify]);

  const handleSaveFeedFromModal = (name: string, url: string, category: string, location: string) => {
    if (editingFeed) {
      const updated: ScannerFeed = {
        ...editingFeed,
        name,
        streamUrl: url,
        category: category as ScannerFeed['category'],
        state: location,
        isHls: looksLikeHlsUrl(url),
      };
      setFeeds((prev) => prev.map((f) => (f.id === editingFeed.id ? updated : f)));
      setEditingFeed(null);
      notify(`Updated ${name}`);
      return;
    }
    const feed: ScannerFeed = {
      id: `feed-${crypto.randomUUID().slice(0, 8)}`,
      name,
      streamUrl: url,
      category: (category || inferFeedCategory(name, location)) as ScannerFeed['category'],
      isHls: looksLikeHlsUrl(url),
      sourceType: 'MANUAL_HLS',
      country: 'United States',
      countryCode: 'US',
      state: location,
      tags: location,
      codec: looksLikeHlsUrl(url) ? 'HLS' : 'AUDIO',
      bitrateKbps: 64,
      clickCount: 0,
      votes: 0,
      isOnline: true,
      isFavorite: false,
      isCustom: true,
      homepageUrl: '',
      lastPlayedAt: 0,
    };
    setFeeds((prev) => [feed, ...prev]);
    tuneFeed(feed);
    notify(`Added & tuned ${feed.name}`);
  };

  const addTrigger = (phrase: string) => {
    const clean = phrase.trim();
    if (!clean) return;
    if (triggers.some((t) => t.phrase.toLowerCase() === clean.toLowerCase())) {
      notify(`"${clean}" is already in alerts.`);
      return;
    }
    setTriggers((prev) => [
      { id: `tr-${crypto.randomUUID().slice(0, 8)}`, phrase: clean, isEnabled: true, hitCount: 0, lastHitAtMs: 0 },
      ...prev,
    ]);
    notify(`Added alert rule: ${clean}`);
  };

  const navItems: Array<{ tab: ScannerTab; label: string; icon: React.ReactNode }> = [
    { tab: 'CONSOLE', label: 'Console', icon: <Terminal className="w-5 h-5" /> },
    { tab: 'CHANNELS', label: 'Channels', icon: <Radio className="w-5 h-5" /> },
    { tab: 'MAP', label: 'Map', icon: <MapIcon className="w-5 h-5" /> },
    { tab: 'SPEED', label: 'Speed', icon: <Gauge className="w-5 h-5" /> },
    { tab: 'CLIPS', label: 'Clips', icon: <FileAudio className="w-5 h-5" /> },
    { tab: 'JAIL', label: 'Jail', icon: <ShieldAlert className="w-5 h-5" /> },
    { tab: 'MORE', label: 'More', icon: <MoreHorizontal className="w-5 h-5" /> },
  ];

  const bannerStyle = banner ? styleForAlertDivision(banner.division) : null;

  return (
    <div className="relative min-h-screen w-full" style={{ backgroundColor: 'var(--bg)', color: 'var(--txt)' }}>
      {/* Hidden persistent audio element */}
      <audio ref={audioRef} className="hidden" />

      {/* Root-level bouncing handcuffs background */}
      <BouncingCuffsBackground alpha={showSplash ? 0.25 : 0.08} playBounceSound={false} />

      {showSplash ? (
        <TrillestRadioSplashScreen
          startAtTruck={settings.termsAccepted}
          onAcceptTerms={() => {
            updateSettings({ termsAccepted: true });
            setShowSplash(false);
          }}
        />
      ) : (
        <AppShell
          currentTab={currentTab}
          onSelectTab={setCurrentTab}
          navItems={navItems}
          miniBar={
            currentTab !== 'CONSOLE' && player.activeFeed ? (
              <MiniTunerBar
                player={player}
                onPlayPause={handlePlayPause}
                onStop={stopStream}
                onExpand={() => setDeckOpen(true)}
              />
            ) : undefined
          }
        >
          {currentTab === 'CONSOLE' && (
            <ConsoleScreen
              feeds={feeds}
              player={player}
              settings={settings}
              transcripts={transcripts}
              corrections={corrections}
              triggers={triggers}
              markers={markers}
              incidentMentions={incidentMentions}
              stats={stats}
              castState={castState}
              isRecording={isRecording}
              isTranscribing={isTranscribing}
              speechSupported={speechSupported}
              onPlayPause={handlePlayPause}
              onStop={stopStream}
              onGainChange={(gain) => setPlayer((p) => ({ ...p, gain }))}
              onToggleListenOnly={() => updateSettings({ listenOnly: !settings.listenOnly })}
              onToggleRecord={toggleRecord}
              onSaveClip={() => saveRecordedClip(null, `Snapshot ${new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}`)}
              onToggleTranscribe={toggleTranscribe}
              onManualTranscript={processTranscriptText}
              onTranscribeAudioFile={handleTranscribeAudioFile}
              onOpenAddFeed={() => {
                setEditingFeed(null);
                setAddModalOpen(true);
              }}
              onSelectFeed={tuneFeed}
              onUpdateSettings={updateSettings}
              onOpenSettingsSheet={() => setSettingsSheetOpen(true)}
              onToggleCast={toggleCast}
              onEditTranscript={(id, newText, saveRule, wrongPhrase) => {
                setTranscripts((prev) => prev.map((s) => (s.id === id ? { ...s, text: newText } : s)));
                if (saveRule && wrongPhrase && wrongPhrase !== newText) {
                  setCorrections((prev) => [
                    {
                      id: `cor-${crypto.randomUUID().slice(0, 8)}`,
                      wrongPhrase,
                      correctPhrase: newText,
                      caseSensitive: false,
                      createdAtMs: Date.now(),
                    },
                    ...prev,
                  ]);
                }
                notify('Transcript updated.');
              }}
              onAddCorrection={(wrongPhrase, correctPhrase) => {
                setCorrections((prev) => [
                  {
                    id: `cor-${crypto.randomUUID().slice(0, 8)}`,
                    wrongPhrase,
                    correctPhrase,
                    caseSensitive: false,
                    createdAtMs: Date.now(),
                  },
                  ...prev,
                ]);
                notify('Correction rule saved.');
              }}
              onDeleteCorrection={(id) => setCorrections((prev) => prev.filter((c) => c.id !== id))}
              onAddTrigger={addTrigger}
              onBulkAddTriggers={(phrases) => {
                const existing = new Set(triggers.map((t) => t.phrase.toLowerCase()));
                const additions = phrases
                  .filter((p) => !existing.has(p.toLowerCase()))
                  .map((phrase) => ({
                    id: `tr-${crypto.randomUUID().slice(0, 8)}`,
                    phrase,
                    isEnabled: true,
                    hitCount: 0,
                    lastHitAtMs: 0,
                  }));
                setTriggers((prev) => [...additions, ...prev]);
                notify(`Added ${additions.length} keyword rule(s).`);
              }}
              onToggleTrigger={(id) => setTriggers((prev) => prev.map((r) => (r.id === id ? { ...r, isEnabled: !r.isEnabled } : r)))}
              onDeleteTrigger={(id) => setTriggers((prev) => prev.filter((r) => r.id !== id))}
              onAddAllTenCodes={() => {
                const existing = new Set(triggers.map((t) => t.phrase.toUpperCase()));
                const additions = RADIO_CODES.filter((c) => c.group === 'TEN_CODES' && !existing.has(c.code.toUpperCase())).map((c) => ({
                  id: `tr-${crypto.randomUUID().slice(0, 8)}`,
                  phrase: c.code,
                  isEnabled: true,
                  hitCount: 0,
                  lastHitAtMs: 0,
                }));
                setTriggers((prev) => [...additions, ...prev]);
                notify(`Added ${additions.length} 10-codes to alerts.`);
              }}
              onRemoveAllTenCodes={() => {
                const setCodes = new Set(RADIO_CODES.filter((c) => c.group === 'TEN_CODES').map((c) => c.code.toUpperCase()));
                setTriggers((prev) => prev.filter((r) => !setCodes.has(r.phrase.toUpperCase())));
                notify('Removed 10-code alert rules.');
              }}
              onAddMarker={(m) => setMarkers((prev) => [{ ...m, id: `mk-${crypto.randomUUID().slice(0, 8)}`, createdAtMs: Date.now() }, ...prev])}
              onClearAutoPins={() => {
                setMarkers((prev) => prev.filter((m) => !m.isAutoPinned));
                notify('Cleared auto-pinned locations.');
              }}
              onJumpToMapMarker={(markerId) => {
                if (markerId) setFocusMarkerId(markerId);
                setCurrentTab('MAP');
              }}
              onClearTranscripts={() => setTranscripts([])}
              onNotify={notify}
              activeUser={activeUser}
              users={users}
              posts={forumPosts}
              forumConfig={forumConfig}
              writeUps={writeUps}
              onSignIn={setActiveUser}
              onSignOut={() => setActiveUser(null)}
              onUpdateUsers={setUsers}
              onUpdatePosts={setForumPosts}
              onUpdateConfig={setForumConfig}
              onUpdateWriteUps={setWriteUps}
              onPublishGlobalFeed={(feed) => setFeeds((prev) => [feed, ...prev])}
              onDeleteGlobalFeed={(id) => setFeeds((prev) => prev.filter((f) => f.id !== id))}
            />
          )}

          {currentTab === 'CHANNELS' && (
            <ChannelsScreen
              feeds={feeds}
              activeFeedId={player.activeFeed?.id ?? null}
              isScanMode={isScanMode}
              onToggleScanMode={() => setIsScanMode(!isScanMode)}
              onSelectFeed={(f) => {
                tuneFeed(f);
                setCurrentTab('CONSOLE');
              }}
              onToggleFavorite={(id) => setFeeds((prev) => prev.map((f) => (f.id === id ? { ...f, isFavorite: !f.isFavorite } : f)))}
              onDeleteFeed={(id) => {
                if (player.activeFeed?.id === id) stopStream();
                setFeeds((prev) => prev.filter((f) => f.id !== id));
                notify('Stream removed.');
              }}
              onOpenAddFeed={() => {
                setEditingFeed(null);
                setAddModalOpen(true);
              }}
              onEditFeed={(f) => {
                setEditingFeed(f);
                setAddModalOpen(true);
              }}
            />
          )}

          {currentTab === 'MAP' && (
            <IncidentMapScreen
              settings={settings}
              markers={markers}
              mapReports={mapReports}
              activeUser={activeUser}
              focusMarkerId={focusMarkerId}
              onClearFocusMarker={() => setFocusMarkerId(null)}
              onAddMarker={(m) => setMarkers((prev) => [{ ...m, id: `mk-${crypto.randomUUID().slice(0, 8)}`, createdAtMs: Date.now() }, ...prev])}
              onUpdateMarker={(m) => setMarkers((prev) => prev.map((x) => (x.id === m.id ? m : x)))}
              onDeleteMarker={(id) => setMarkers((prev) => prev.filter((x) => x.id !== id))}
              onAddMapReport={(r) => setMapReports((prev) => [{ ...r, id: `rep-${crypto.randomUUID().slice(0, 8)}`, createdAtMs: Date.now() }, ...prev])}
              onDeleteMapReport={(id) => setMapReports((prev) => prev.filter((x) => x.id !== id))}
              onUpdateSettings={updateSettings}
              onNotify={notify}
            />
          )}

          {currentTab === 'SPEED' && (
            <SpeedometerScreen settings={settings} onUpdateSettings={updateSettings} />
          )}

          {currentTab === 'CLIPS' && (
            <ClipsScreen
              recordings={recordings}
              alertHistory={alertHistory}
              onRenameRecording={(id, newTitle) => setRecordings((prev) => prev.map((r) => (r.id === id ? { ...r, title: newTitle } : r)))}
              onDeleteRecording={(id) => setRecordings((prev) => prev.filter((r) => r.id !== id))}
              onClearAlertHistory={() => setAlertHistory([])}
            />
          )}

          {currentTab === 'JAIL' && (
            <JailScreen
              archive={jailArchive}
              onSaveDocument={(doc) => setJailArchive((prev) => ({ ...prev, [doc.dateKey]: doc }))}
              onNotify={notify}
            />
          )}

          {currentTab === 'MORE' && (
            <MoreScreen
              settings={settings}
              triggers={triggers}
              transcripts={transcripts}
              castState={castState}
              onUpdateSettings={updateSettings}
              onAddTrigger={addTrigger}
              onToggleTrigger={(id) => setTriggers((prev) => prev.map((r) => (r.id === id ? { ...r, isEnabled: !r.isEnabled } : r)))}
              onDeleteTrigger={(id) => setTriggers((prev) => prev.filter((r) => r.id !== id))}
              onClearAutoPins={() => {
                setMarkers((prev) => prev.filter((m) => !m.isAutoPinned));
                notify('Cleared auto-pinned locations.');
              }}
              onTestAlertBanner={() => {
                soundEffects.playAlertTone(settings.alertTone);
                setBanner({
                  id: `test-${Date.now()}`,
                  division: 'POLICE',
                  phrase: '10-50 TEST',
                  feedName: 'Test Dispatch Channel',
                  excerpt: 'Units responding to 10-50 near Paul Huff Pkwy and N Ocoee St.',
                  timestampMs: Date.now(),
                });
              }}
              onToggleCast={toggleCast}
              onClearCache={() => {
                setTranscripts([]);
                setAlertHistory([]);
                notify('Cleared local transcripts and alert history.');
              }}
              onReplayIntro={() => setShowSplash(true)}
              onNotify={notify}
            />
          )}
        </AppShell>
      )}

      {/* Modals & Overlays */}
      <AddFeedModal
        open={addModalOpen}
        onClose={() => {
          setAddModalOpen(false);
          setEditingFeed(null);
        }}
        onAdd={handleSaveFeedFromModal}
        title={editingFeed ? 'Edit Stream' : 'Add HLS Stream'}
        initial={
          editingFeed
            ? {
                name: editingFeed.name,
                url: editingFeed.streamUrl,
                category: editingFeed.category,
                location: editingFeed.state,
              }
            : undefined
        }
      />

      <QuickSettingsSheet
        open={settingsSheetOpen}
        onClose={() => setSettingsSheetOpen(false)}
        settings={settings}
        onUpdate={updateSettings}
        onReplayIntro={() => setShowSplash(true)}
      />

      <ReceiverDeckOverlay
        open={deckOpen}
        onClose={() => setDeckOpen(false)}
        player={player}
        onPlayPause={handlePlayPause}
        onStop={stopStream}
        onPrev={() => {
          if (feeds.length === 0) return;
          const idx = feeds.findIndex((f) => f.id === player.activeFeed?.id);
          tuneFeed(feeds[(idx - 1 + feeds.length) % feeds.length]);
        }}
        onNext={() => {
          if (feeds.length === 0) return;
          const idx = feeds.findIndex((f) => f.id === player.activeFeed?.id);
          tuneFeed(feeds[(idx + 1) % feeds.length]);
        }}
        onGainChange={(gain) => setPlayer((p) => ({ ...p, gain }))}
        onToggleBandpass={() => setPlayer((p) => ({ ...p, bandpassEnabled: !p.bandpassEnabled }))}
        onToggleCompressor={() => setPlayer((p) => ({ ...p, compressorEnabled: !p.compressorEnabled }))}
        onSetSleepTimer={(sleepTimerMinutes) => setPlayer((p) => ({ ...p, sleepTimerMinutes }))}
      />

      {banner && bannerStyle && (
        <AlertBannerToast
          phrase={banner.phrase}
          feedName={banner.feedName}
          excerpt={banner.excerpt}
          color={bannerStyle.primaryColorHex}
          onJump={() => {
            setCurrentTab('CONSOLE');
            setBanner(null);
          }}
          onDismiss={() => setBanner(null)}
        />
      )}

      {toast && (
        <div
          className="fixed bottom-20 lg:bottom-5 left-1/2 -translate-x-1/2 z-50 px-4 py-2.5 rounded-xl border text-xs font-semibold shadow-2xl backdrop-blur-md"
          style={{
            backgroundColor: 'rgba(10, 12, 16, 0.94)',
            borderColor: 'var(--accent)',
            color: '#f7f7f2',
          }}
          role="status"
        >
          {toast}
        </div>
      )}
    </div>
  );
}

export default App;

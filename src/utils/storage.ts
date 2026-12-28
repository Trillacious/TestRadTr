import type {
  CloudUserProfile,
  CommunityMapReport,
  CustomMapMarker,
  ForumConfig,
  ForumPost,
  JailReportDocument,
  ModWriteUp,
  RadioRecording,
  ScannerFeed,
  ScannerSettings,
  TranscriptCorrectionRule,
  TranscriptSegment,
  TriggerAlertEvent,
  TriggerRule,
} from '../types/models';

export const DEFAULT_SETTINGS: ScannerSettings = {
  termsAccepted: false,
  appTheme: 'TRILL_DARK',
  textSize: 'MEDIUM',
  density: 'COMFORTABLE',
  distanceMode: 'mi',
  listenOnly: false,
  recordFormat: 'WAV',
  autoScroll: true,
  autoScrollAlways: false,
  audioCleanup: true,
  retryUncertain: true,
  keywordCaseSensitive: false,
  keywordWholeWord: true,
  historyLimit: 120,
  maxChunkSeconds: 8,
  hangoverMs: 650,
  preRollMs: 2500,
  micSensitivity: 0.55,
  alertIntensity: 'MEDIUM',
  alertTone: 'DISPATCH_CHIME',
  autoClipOnTrigger: true,
  autoPinLocations: true,
  showPublicPlaces: true,
  showTranscriptMarkers: true,
  showGpsMarker: true,
  customGeoJsonUrl: '',
  sttProvider: 'WEB_SPEECH',
  customWhisperUrl: '',
  autoReconnect: true,
  showOnlineOnly: false,
  scanIntervalSeconds: 20,
};

const PREFIX = 'trill_safe_hood_v4_';

export function loadJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(PREFIX + key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

export function saveJson<T>(key: string, value: T): void {
  try {
    localStorage.setItem(PREFIX + key, JSON.stringify(value));
  } catch {
    // Ignore quota errors
  }
}

export function removeKey(key: string): void {
  try {
    localStorage.removeItem(PREFIX + key);
  } catch {
    // Ignore
  }
}

export const STORAGE_KEYS = {
  settings: 'settings',
  feeds: 'feeds',
  transcripts: 'transcripts',
  corrections: 'corrections',
  triggers: 'triggers',
  alerts: 'alerts',
  markers: 'markers',
  recordings: 'recordings',
  jailArchive: 'jail_archive',
  mapReports: 'map_reports',
  forumPosts: 'forum_posts',
  forumConfig: 'forum_config',
  users: 'users',
  activeUser: 'active_user',
  writeUps: 'write_ups',
} as const;

export const SEED_USERS: CloudUserProfile[] = [
  {
    uid: 'admin-local',
    email: 'admin@trillproductions.local',
    displayName: 'Trill Admin',
    role: 'admin',
    isBanned: false,
    banReason: '',
    createdAtMs: Date.now() - 86_400_000 * 30,
    updatedAtMs: Date.now() - 86_400_000,
  },
];

export const SEED_FORUM_CONFIG: ForumConfig = {
  activeAlertLevel: 0,
  activeAlertMessage: '',
  passcodeHash: '',
  updatedAtMs: Date.now(),
};

export interface PersistedBundle {
  settings: ScannerSettings;
  feeds: ScannerFeed[];
  transcripts: TranscriptSegment[];
  corrections: TranscriptCorrectionRule[];
  triggers: TriggerRule[];
  alerts: TriggerAlertEvent[];
  markers: CustomMapMarker[];
  recordings: RadioRecording[];
  jailArchive: Record<string, JailReportDocument>;
  mapReports: CommunityMapReport[];
  forumPosts: ForumPost[];
  forumConfig: ForumConfig;
  users: CloudUserProfile[];
  activeUser: CloudUserProfile | null;
  writeUps: ModWriteUp[];
}

export function loadAllState(): PersistedBundle {
  return {
    settings: { ...DEFAULT_SETTINGS, ...loadJson<Partial<ScannerSettings>>(STORAGE_KEYS.settings, {}) },
    feeds: loadJson<ScannerFeed[]>(STORAGE_KEYS.feeds, []),
    transcripts: loadJson<TranscriptSegment[]>(STORAGE_KEYS.transcripts, []),
    corrections: loadJson<TranscriptCorrectionRule[]>(STORAGE_KEYS.corrections, []),
    triggers: loadJson<TriggerRule[]>(STORAGE_KEYS.triggers, []),
    alerts: loadJson<TriggerAlertEvent[]>(STORAGE_KEYS.alerts, []),
    markers: loadJson<CustomMapMarker[]>(STORAGE_KEYS.markers, []),
    recordings: loadJson<RadioRecording[]>(STORAGE_KEYS.recordings, []),
    jailArchive: loadJson<Record<string, JailReportDocument>>(STORAGE_KEYS.jailArchive, {}),
    mapReports: loadJson<CommunityMapReport[]>(STORAGE_KEYS.mapReports, []),
    forumPosts: loadJson<ForumPost[]>(STORAGE_KEYS.forumPosts, []),
    forumConfig: loadJson<ForumConfig>(STORAGE_KEYS.forumConfig, SEED_FORUM_CONFIG),
    users: loadJson<CloudUserProfile[]>(STORAGE_KEYS.users, SEED_USERS),
    activeUser: loadJson<CloudUserProfile | null>(STORAGE_KEYS.activeUser, null),
    writeUps: loadJson<ModWriteUp[]>(STORAGE_KEYS.writeUps, []),
  };
}

export type ScannerTab = 'CONSOLE' | 'CHANNELS' | 'MAP' | 'SPEED' | 'CLIPS' | 'JAIL' | 'MORE';

export type AppThemeId = 'TRILL_DARK' | 'DAYLIGHT' | 'MIDNIGHT' | 'FOREST' | 'AMBER' | 'OCEAN' | 'MONO';

export type TranscriptTextSize = 'SMALL' | 'MEDIUM' | 'LARGE' | 'XL' | 'XXL' | 'XXXL';

export type TranscriptDensity = 'COMFORTABLE' | 'COMPACT';

export type FeedSourceType = 'BROADCASTIFY' | 'MANUAL_HLS';

export type FeedCategory =
  | 'ALL'
  | 'HLS'
  | 'POLICE'
  | 'FIRE_EMS'
  | 'WEATHER'
  | 'AVIATION'
  | 'RAIL_MARINE'
  | 'AMATEUR';

export interface ScannerFeed {
  id: string;
  name: string;
  streamUrl: string;
  category: FeedCategory;
  isHls: boolean;
  sourceType: FeedSourceType;
  country: string;
  countryCode: string;
  state: string;
  tags: string;
  codec: string;
  bitrateKbps: number;
  clickCount: number;
  votes: number;
  isOnline: boolean;
  isFavorite: boolean;
  isCustom: boolean;
  homepageUrl: string;
  latitude?: number;
  longitude?: number;
  lastPlayedAt: number;
}

export type PlaybackStatus = 'IDLE' | 'CONNECTING' | 'BUFFERING' | 'LIVE' | 'PAUSED' | 'ERROR';

export interface PlayerState {
  activeFeed: ScannerFeed | null;
  status: PlaybackStatus;
  errorMessage: string | null;
  gain: number;
  rmsLevel: number;
  bandpassEnabled: boolean;
  compressorEnabled: boolean;
  squelchThreshold: number;
  autoSquelchTranscribe: boolean;
  sleepTimerMinutes: number | null;
}

export type CodeGroup = 'TEN_CODES' | 'SIGNALS' | 'PHONETIC';

export interface RadioCode {
  code: string;
  meaning: string;
  detail: string;
  group: CodeGroup;
  isUrgent?: boolean;
}

export type MarkerIconType =
  | 'SHIELD'
  | 'FIRE'
  | 'MEDICAL'
  | 'WARNING'
  | 'CAMERA'
  | 'CAR'
  | 'TOWER'
  | 'PIN';

export const MARKER_ICON_META: Record<
  MarkerIconType,
  { label: string; defaultColorHex: string; glyph: string }
> = {
  SHIELD: { label: 'Police / Unit', defaultColorHex: '#00E5FF', glyph: 'U' },
  FIRE: { label: 'Fire / Hazard', defaultColorHex: '#FF4D5A', glyph: 'F' },
  MEDICAL: { label: 'Medical / EMS', defaultColorHex: '#2EE59D', glyph: 'M' },
  WARNING: { label: 'Incident / Alert', defaultColorHex: '#FFB300', glyph: '!' },
  CAMERA: { label: 'Camera / Watch', defaultColorHex: '#9C7CFF', glyph: 'C' },
  CAR: { label: 'Traffic / Crash', defaultColorHex: '#4FC3F7', glyph: 'T' },
  TOWER: { label: 'Repeater / Tower', defaultColorHex: '#00E5FF', glyph: 'R' },
  PIN: { label: 'General Pin', defaultColorHex: '#FFB300', glyph: 'P' },
};

export interface CustomMapMarker {
  id: string;
  label: string;
  iconType: MarkerIconType;
  colorHex: string;
  notes: string;
  latitude: number;
  longitude: number;
  createdAtMs: number;
  isAutoPinned?: boolean;
  sourceTranscriptId?: string;
  osmDisplayName?: string;
}

export type IncidentSeverity = 'EXTREME' | 'SEVERE' | 'MODERATE' | 'MINOR' | 'UNKNOWN';
export type IncidentSource = 'NWS_ALERT' | 'CUSTOM_GEOJSON';

export interface MapPoint {
  latitude: number;
  longitude: number;
}

export interface MapIncident {
  id: string;
  title: string;
  event: string;
  severity: IncidentSeverity;
  areaDesc: string;
  headline: string;
  instruction: string;
  expiresAt: string;
  source: IncidentSource;
  centerPoint?: MapPoint;
  rawFeatureGeoJson?: unknown;
}

export interface TranscriptSegment {
  id: string;
  feedId: string;
  feedName: string;
  timestampMs: number;
  durationMs: number;
  text: string;
  originalText?: string;
  detectedCodes: string[];
  matchedTriggers: string[];
  incidentCategory: string;
  urgencyLevel: 'Routine' | 'Elevated' | 'Critical' | string;
  plainEnglishSummary: string;
  decodedTermsSummary: string;
  resolvedLocationLabel: string;
  osmDisplayName?: string;
  markerId?: string;
  distanceMiles?: number;
  audioBlobUrl?: string;
  matterId?: string;
  matterTitle?: string;
  matterStartMs?: number;
  matterEndMs?: number;
  matterNotes?: string;
  matterTranscriptCount?: number;
}

export interface TranscriptCorrectionRule {
  id: string;
  wrongPhrase: string;
  correctPhrase: string;
  caseSensitive: boolean;
  createdAtMs: number;
}

export type AlertTone = 'DISPATCH_CHIME' | 'RADIO_BEEP' | 'EMERGENCY_PULSE' | 'SOFT_NOTIFICATION';
export type AlertIntensity = 'LOW' | 'MEDIUM' | 'HIGH';

export interface TriggerRule {
  id: string;
  phrase: string;
  isEnabled: boolean;
  hitCount: number;
  lastHitAtMs: number;
}

export interface TriggerAlertEvent {
  id: string;
  ruleId: string;
  phrase: string;
  intensity: AlertIntensity;
  feedId: string;
  feedName: string;
  transcriptExcerpt: string;
  recordingId?: string;
  timestampMs: number;
}

export interface RadioRecording {
  id: string;
  title: string;
  audioUrl: string;
  feedId: string;
  feedName: string;
  durationMs: number;
  fileSizeBytes: number;
  triggerPhrase?: string;
  transcriptText: string;
  createdAtMs: number;
  preRollSeconds: number;
  breakdownSummary: string;
}

export type AlertDivision = 'POLICE' | 'DEPARTMENT' | 'EMS' | 'OTHER';

export interface AlertBannerData {
  id: string;
  division: AlertDivision;
  phrase: string;
  feedName: string;
  excerpt: string;
  timestampMs: number;
}

export type IncidentMentionCategory =
  | 'CRIME'
  | 'WEAPON'
  | 'EMERGENCY'
  | 'DISTURBANCE'
  | 'CUSTODY'
  | 'TRAFFIC'
  | 'CHASE'
  | 'THREAT'
  | 'DEAD';

export interface IncidentMention {
  id: string;
  transcriptId: string;
  timestampMs: number;
  feedName: string;
  text: string;
  categories: IncidentMentionCategory[];
  matchedTerms: string[];
  locationLabel: string;
}

export interface JailReportRecord {
  id: string;
  name: string;
  bookingNumber: string;
  bookDateTime: string;
  age: string;
  address: string;
  arrestingAgency: string;
  arrestingOfficer: string;
  arrestDateTime: string;
  sex: string;
  race: string;
  height: string;
  weight: string;
  eyeColor: string;
  hairColor: string;
  complexion: string;
  bond: string;
  charges: string;
  details: string;
  pageIndex: number;
  dateKey: string;
  imageUrl?: string;
  pageImageUrl?: string;
}

export interface JailReportDocument {
  dateKey: string;
  dateLabel: string;
  filename: string;
  sourceUrl: string;
  isFallbackDate: boolean;
  daysBackFromToday: number;
  records: JailReportRecord[];
}

export interface JailReportState {
  report: JailReportDocument | null;
  isLoading: boolean;
  error: string | null;
  selectedYear: number;
  selectedMonth: number;
  selectedDay: number;
  isToday: boolean;
  isArchiveSyncing: boolean;
  archiveStatusText: string;
  archiveSyncedDatesCount: number;
  archiveRecordCount: number;
}

export type SttProvider = 'WEB_SPEECH' | 'CUSTOM_WHISPER' | 'SIMULATED_LOCAL';

export interface ScannerSettings {
  termsAccepted: boolean;
  appTheme: AppThemeId;
  textSize: TranscriptTextSize;
  density: TranscriptDensity;
  distanceMode: 'mi' | 'km';
  listenOnly: boolean;
  recordFormat: 'WAV' | 'M4A';
  autoScroll: boolean;
  autoScrollAlways: boolean;
  audioCleanup: boolean;
  retryUncertain: boolean;
  keywordCaseSensitive: boolean;
  keywordWholeWord: boolean;
  historyLimit: number;
  maxChunkSeconds: number;
  hangoverMs: number;
  preRollMs: number;
  micSensitivity: number;
  alertIntensity: AlertIntensity;
  alertTone: AlertTone;
  autoClipOnTrigger: boolean;
  autoPinLocations: boolean;
  showPublicPlaces: boolean;
  showTranscriptMarkers: boolean;
  showGpsMarker: boolean;
  customGeoJsonUrl: string;
  sttProvider: SttProvider;
  customWhisperUrl: string;
  autoReconnect: boolean;
  showOnlineOnly: boolean;
  scanIntervalSeconds: number;
}

export interface SessionStats {
  totalSegments: number;
  codesDetected: number;
  triggerHits: number;
  autoPinnedLocations: number;
  sessionStartedAtMs: number;
}

export interface RadarFrame {
  timestampEpochSec: number;
  path: string;
}

export type UserRole = 'user' | 'moderator' | 'admin';

export interface CloudUserProfile {
  uid: string;
  email: string;
  displayName: string;
  role: UserRole;
  isBanned: boolean;
  banReason: string;
  createdAtMs: number;
  updatedAtMs: number;
}

export interface ModWriteUp {
  id: string;
  targetUid: string;
  targetName: string;
  reporterUid: string;
  reporterName: string;
  category: string;
  reason: string;
  postId?: string;
  status: 'pending' | 'approved_ban' | 'dismissed';
  createdAtMs: number;
  updatedAtMs: number;
}

export interface ForumComment {
  id: string;
  authorUid: string;
  authorName: string;
  body: string;
  status: 'pending' | 'approved' | 'rejected' | 'hidden';
  createdAtMs: number;
}

export interface ForumPost {
  id: string;
  authorUid: string;
  authorName: string;
  body: string;
  mediaThumbnail?: string;
  status: 'pending' | 'approved' | 'rejected' | 'hidden';
  ratingCount: number;
  ratingSum: number;
  userRatings: Record<string, number>;
  comments: ForumComment[];
  createdAtMs: number;
  updatedAtMs: number;
}

export interface ForumConfig {
  activeAlertLevel: number;
  activeAlertMessage: string;
  passcodeHash: string;
  updatedAtMs: number;
}

export interface CommunityMapReport {
  id: string;
  authorUid: string;
  authorName: string;
  category: string;
  notes: string;
  latitude: number;
  longitude: number;
  photoThumbnail?: string;
  createdAtMs: number;
}

export interface TranscriptCastState {
  isRunning: boolean;
  channelName: string;
  viewerCount: number;
  lastBroadcastAtMs: number;
}

export function isValidHttpUrl(raw: string): boolean {
  const trimmed = raw.trim();
  return (
    (trimmed.startsWith('http://') || trimmed.startsWith('https://')) &&
    !trimmed.includes(' ')
  );
}

export function looksLikeHlsUrl(raw: string): boolean {
  const lower = raw.toLowerCase();
  return lower.includes('.m3u8') || lower.includes('/hls/') || lower.includes('format=hls');
}

export function inferFeedCategory(name: string, tags: string): FeedCategory {
  const text = `${name} ${tags}`.toLowerCase();
  if (/police|sheriff|dispatch|law enforcement|patrol|\bpd\b/.test(text)) return 'POLICE';
  if (/fire|ems|rescue|ambulance|paramedic|\bfd\b/.test(text)) return 'FIRE_EMS';
  if (/noaa|weather|\bwx\b|metar|storm/.test(text)) return 'WEATHER';
  if (/atc|aviation|tower|approach|airport|air traffic/.test(text)) return 'AVIATION';
  if (/rail|train|csx|bnsf|marine|coast guard/.test(text)) return 'RAIL_MARINE';
  if (/ham|amateur|repeater|sdr|shortwave/.test(text)) return 'AMATEUR';
  return 'POLICE';
}

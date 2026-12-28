import { BRADLEY_PUBLIC_PLACES_FALLBACK, resolveLocalPlace } from './localGeocoder';
import { BRADLEY_VIEWBOX } from '../data/clevelandData';
import type { IncidentSeverity, IncidentSource, MapIncident, MapPoint, RadarFrame } from '../types/models';
import { isValidHttpUrl } from '../types/models';

export interface RadarTimelineResult {
  host: string;
  frames: RadarFrame[];
  error?: string;
}

export async function fetchRainViewerRadar(): Promise<RadarTimelineResult> {
  try {
    const resp = await fetch('https://api.rainviewer.com/public/weather-maps.json');
    if (!resp.ok) {
      return { host: '', frames: [], error: `RainViewer HTTP ${resp.status}` };
    }
    const json = await resp.json();
    const host = json?.host || 'https://tilecache.rainviewer.com';
    const past = Array.isArray(json?.radar?.past) ? json.radar.past : [];
    const frames: RadarFrame[] = past
      .filter((item: { time?: number; path?: string }) => item?.time && item?.path)
      .map((item: { time: number; path: string }) => ({
        timestampEpochSec: item.time,
        path: item.path,
      }))
      .sort((a: RadarFrame, b: RadarFrame) => a.timestampEpochSec - b.timestampEpochSec);
    return { host, frames };
  } catch (err) {
    return {
      host: '',
      frames: [],
      error: err instanceof Error ? err.message : 'Radar unavailable',
    };
  }
}

export function buildRadarTileUrl(host: string, frame: RadarFrame): string {
  return `${host.replace(/\/$/, '')}${frame.path}/256/{z}/{x}/{y}/2/1_1.png`;
}

function mapSeverity(raw?: string): IncidentSeverity {
  const s = (raw ?? '').toLowerCase();
  if (s === 'extreme') return 'EXTREME';
  if (s === 'severe') return 'SEVERE';
  if (s === 'moderate') return 'MODERATE';
  if (s === 'minor') return 'MINOR';
  return 'UNKNOWN';
}

function severityRank(s: IncidentSeverity): number {
  switch (s) {
    case 'EXTREME': return 0;
    case 'SEVERE': return 1;
    case 'MODERATE': return 2;
    case 'MINOR': return 3;
    default: return 4;
  }
}

function centroidOfRing(ring: number[][]): MapPoint | undefined {
  let latSum = 0;
  let lonSum = 0;
  let count = 0;
  for (const pt of ring) {
    if (!Array.isArray(pt) || pt.length < 2) continue;
    const lon = Number(pt[0]);
    const lat = Number(pt[1]);
    if (Number.isFinite(lat) && Number.isFinite(lon) && lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
      latSum += lat;
      lonSum += lon;
      count++;
    }
  }
  return count > 0 ? { latitude: latSum / count, longitude: lonSum / count } : undefined;
}

function extractCenter(geometry: { type?: string; coordinates?: unknown } | null): MapPoint | undefined {
  if (!geometry || !geometry.type || !geometry.coordinates) return undefined;
  if (geometry.type === 'Point') {
    const coords = geometry.coordinates as number[];
    if (Array.isArray(coords) && coords.length >= 2) {
      const lon = Number(coords[0]);
      const lat = Number(coords[1]);
      if (Number.isFinite(lat) && Number.isFinite(lon)) return { latitude: lat, longitude: lon };
    }
  } else if (geometry.type === 'Polygon') {
    const rings = geometry.coordinates as number[][][];
    if (Array.isArray(rings) && Array.isArray(rings[0])) return centroidOfRing(rings[0]);
  } else if (geometry.type === 'MultiPolygon') {
    const polys = geometry.coordinates as number[][][][];
    if (Array.isArray(polys) && Array.isArray(polys[0]?.[0])) return centroidOfRing(polys[0][0]);
  }
  return undefined;
}

export interface IncidentSyncResult {
  incidents: MapIncident[];
  polygonGeoJson: GeoJSON.FeatureCollection;
  pointGeoJson: GeoJSON.FeatureCollection;
  error?: string;
}

async function fetchGeoJsonIncidents(url: string, source: IncidentSource, maxItems = 80): Promise<IncidentSyncResult> {
  const emptyCol: GeoJSON.FeatureCollection = { type: 'FeatureCollection', features: [] };
  try {
    const resp = await fetch(url, {
      headers: {
        Accept: 'application/geo+json, application/json',
      },
    });
    if (!resp.ok) {
      return { incidents: [], polygonGeoJson: emptyCol, pointGeoJson: emptyCol, error: `HTTP ${resp.status}` };
    }
    const root = await resp.json();
    const features = Array.isArray(root?.features) ? root.features.slice(0, maxItems) : [];
    const incidents: MapIncident[] = [];
    const polygonFeatures: GeoJSON.Feature[] = [];
    const pointFeatures: GeoJSON.Feature[] = [];

    for (const f of features) {
      const props = f?.properties ?? {};
      const geometry = f?.geometry ?? null;
      const id = String(f?.id || props.id || `${source}-${crypto.randomUUID()}`);
      const event = String(props.event || props.type || props.category || (source === 'NWS_ALERT' ? 'Weather Alert' : 'Incident'));
      const title = String(props.headline || props.title || props.name || event);
      const severity = mapSeverity(props.severity || props.priority);
      const areaDesc = String(props.areaDesc || props.address || props.location || 'Regional area');
      const instruction = String(props.instruction || props.description || '').trim().slice(0, 520);
      const expiresAt = String(props.expires || props.timestamp || '');
      const center = extractCenter(geometry);

      const enrichedProps = { id, title: event, severity, source };
      if (geometry) {
        if (geometry.type === 'Polygon' || geometry.type === 'MultiPolygon') {
          polygonFeatures.push({ type: 'Feature', geometry, properties: enrichedProps });
          if (center) {
            pointFeatures.push({
              type: 'Feature',
              geometry: { type: 'Point', coordinates: [center.longitude, center.latitude] },
              properties: enrichedProps,
            });
          }
        } else if (geometry.type === 'Point') {
          pointFeatures.push({ type: 'Feature', geometry, properties: enrichedProps });
        }
      }

      incidents.push({
        id,
        title,
        event,
        severity,
        areaDesc,
        headline: title,
        instruction,
        expiresAt,
        source,
        centerPoint: center,
        rawFeatureGeoJson: geometry,
      });
    }

    incidents.sort((a, b) => severityRank(a.severity) - severityRank(b.severity));
    return {
      incidents,
      polygonGeoJson: { type: 'FeatureCollection', features: polygonFeatures },
      pointGeoJson: { type: 'FeatureCollection', features: pointFeatures },
    };
  } catch (err) {
    return {
      incidents: [],
      polygonGeoJson: emptyCol,
      pointGeoJson: emptyCol,
      error: err instanceof Error ? err.message : 'Unable to load alerts',
    };
  }
}

export function fetchNwsAlerts(): Promise<IncidentSyncResult> {
  return fetchGeoJsonIncidents('https://api.weather.gov/alerts/active?status=actual&area=TN', 'NWS_ALERT', 80);
}

export function fetchCustomGeoJson(url: string): Promise<IncidentSyncResult> {
  if (!isValidHttpUrl(url)) {
    return Promise.resolve({
      incidents: [],
      polygonGeoJson: { type: 'FeatureCollection', features: [] },
      pointGeoJson: { type: 'FeatureCollection', features: [] },
      error: 'Custom GeoJSON URL must start with http:// or https://',
    });
  }
  return fetchGeoJsonIncidents(url.trim(), 'CUSTOM_GEOJSON', 120);
}

export interface GeocodeResult {
  label: string;
  displayName: string;
  latitude: number;
  longitude: number;
}

export async function hybridGeocodePlace(query: string): Promise<GeocodeResult | null> {
  const trimmed = query.trim();
  if (!trimmed) return null;

  // 1. Direct "lat, lon" check
  const coordMatch = trimmed.match(/^\s*(-?\d{1,2}\.\d+)\s*,\s*(-?\d{1,3}\.\d+)\s*$/);
  if (coordMatch) {
    const lat = Number(coordMatch[1]);
    const lon = Number(coordMatch[2]);
    if (lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
      return {
        label: `${lat.toFixed(4)}, ${lon.toFixed(4)}`,
        displayName: `Coordinates (${lat.toFixed(5)}, ${lon.toFixed(5)})`,
        latitude: lat,
        longitude: lon,
      };
    }
  }

  // 2. Local curated Cleveland place match
  const local = resolveLocalPlace(trimmed);
  if (local) return local;

  // 3. OpenStreetMap Nominatim lookup biased to Bradley County, TN
  try {
    const url = new URL('https://nominatim.openstreetmap.org/search');
    url.searchParams.set('q', `${trimmed}, Cleveland, TN`);
    url.searchParams.set('format', 'json');
    url.searchParams.set('limit', '1');
    url.searchParams.set('viewbox', BRADLEY_VIEWBOX);
    url.searchParams.set('bounded', '0');

    const resp = await fetch(url.toString(), {
      headers: { Accept: 'application/json' },
    });
    if (resp.ok) {
      const items = await resp.json();
      if (Array.isArray(items) && items[0]) {
        return {
          label: trimmed,
          displayName: String(items[0].display_name || trimmed),
          latitude: Number(items[0].lat),
          longitude: Number(items[0].lon),
        };
      }
    }
  } catch {
    // Fallback below
  }

  return BRADLEY_PUBLIC_PLACES_FALLBACK(trimmed);
}

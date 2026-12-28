import React, { useCallback, useEffect, useRef, useState } from 'react';
import maplibregl from 'maplibre-gl';
import {
  Camera,
  CloudRain,
  Crosshair,
  Layers,
  MapPin,
  Pause,
  Play,
  Plus,
  RefreshCw,
  Trash2,
  X,
} from 'lucide-react';
import {
  BRADLEY_CENTER,
  CLEVELAND_BOUNDARY_GEOJSON,
  CLEVELAND_PUBLIC_PLACES,
  CLEVELAND_PUBLIC_PLACES_GEOJSON,
} from '../data/clevelandData';
import type {
  CloudUserProfile,
  CommunityMapReport,
  CustomMapMarker,
  MapIncident,
  MarkerIconType,
  RadarFrame,
  ScannerSettings,
} from '../types/models';
import { MARKER_ICON_META } from '../types/models';
import {
  buildRadarTileUrl,
  fetchCustomGeoJson,
  fetchNwsAlerts,
  fetchRainViewerRadar,
} from '../utils/networkClients';
import { TRILL_PALETTES } from '../utils/themes';

interface IncidentMapScreenProps {
  settings: ScannerSettings;
  markers: CustomMapMarker[];
  mapReports: CommunityMapReport[];
  activeUser: CloudUserProfile | null;
  focusMarkerId: string | null;
  onClearFocusMarker: () => void;
  onAddMarker: (m: Omit<CustomMapMarker, 'id' | 'createdAtMs'>) => void;
  onUpdateMarker: (m: CustomMapMarker) => void;
  onDeleteMarker: (id: string) => void;
  onAddMapReport: (r: Omit<CommunityMapReport, 'id' | 'createdAtMs'>) => void;
  onDeleteMapReport: (id: string) => void;
  onUpdateSettings: (patch: Partial<ScannerSettings>) => void;
  onNotify: (msg: string) => void;
}

const MARKER_TYPES: MarkerIconType[] = [
  'SHIELD',
  'FIRE',
  'MEDICAL',
  'WARNING',
  'CAMERA',
  'CAR',
  'TOWER',
  'PIN',
];

function resizePhotoToDataUrl(file: File): Promise<string> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Could not read photo'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Invalid image file'));
      img.onload = () => {
        const max = 480;
        const scale = Math.min(1, max / Math.max(img.width, img.height));
        const canvas = document.createElement('canvas');
        canvas.width = Math.max(1, Math.round(img.width * scale));
        canvas.height = Math.max(1, Math.round(img.height * scale));
        const ctx = canvas.getContext('2d');
        if (!ctx) return reject(new Error('Canvas unavailable'));
        ctx.drawImage(img, 0, 0, canvas.width, canvas.height);
        resolve(canvas.toDataURL('image/jpeg', 0.72));
      };
      img.src = String(reader.result);
    };
    reader.readAsDataURL(file);
  });
}

export const IncidentMapScreen: React.FC<IncidentMapScreenProps> = ({
  settings,
  markers,
  mapReports,
  activeUser,
  focusMarkerId,
  onClearFocusMarker,
  onAddMarker,
  onUpdateMarker,
  onDeleteMarker,
  onAddMapReport,
  onDeleteMapReport,
  onUpdateSettings,
  onNotify,
}) => {
  const containerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<maplibregl.Map | null>(null);
  const markerElsRef = useRef<maplibregl.Marker[]>([]);
  const gpsMarkerRef = useRef<maplibregl.Marker | null>(null);
  const [mapReady, setMapReady] = useState(false);

  // Layers & Radar
  const [radarHost, setRadarHost] = useState('');
  const [radarFrames, setRadarFrames] = useState<RadarFrame[]>([]);
  const [radarIndex, setRadarIndex] = useState(0);
  const [radarEnabled, setRadarEnabled] = useState(true);
  const [radarPlaying, setRadarPlaying] = useState(false);
  const [radarOpacity, setRadarOpacity] = useState(0.55);

  // Incidents
  const [incidents, setIncidents] = useState<MapIncident[]>([]);
  const [polyGeoJson, setPolyGeoJson] = useState<GeoJSON.FeatureCollection>({ type: 'FeatureCollection', features: [] });
  const [pointGeoJson, setPointGeoJson] = useState<GeoJSON.FeatureCollection>({ type: 'FeatureCollection', features: [] });
  const [syncing, setSyncing] = useState(false);

  // Interactions
  const [dropMode, setDropMode] = useState(false);
  const dropModeRef = useRef(false);
  dropModeRef.current = dropMode;

  const [composerOpen, setComposerOpen] = useState(false);
  const [editingMarker, setEditingMarker] = useState<CustomMapMarker | null>(null);
  const [draftCoord, setDraftCoord] = useState<{ lat: number; lon: number }>({
    lat: BRADLEY_CENTER.latitude,
    lon: BRADLEY_CENTER.longitude,
  });
  const [mLabel, setMLabel] = useState('');
  const [mType, setMType] = useState<MarkerIconType>('PIN');
  const [mColor, setMColor] = useState('#FACC15');
  const [mNotes, setMNotes] = useState('');

  // Community Report composer
  const [reportOpen, setReportOpen] = useState(false);
  const [repCategory, setRepCategory] = useState('Road Hazard');
  const [repNotes, setRepNotes] = useState('');
  const [repPhoto, setRepPhoto] = useState<string | undefined>(undefined);
  const [selectedIncident, setSelectedIncident] = useState<MapIncident | null>(null);

  const palette = TRILL_PALETTES[settings.appTheme] ?? TRILL_PALETTES.TRILL_DARK;
  const mapStyle = palette.isLight
    ? 'https://tiles.openfreemap.org/styles/positron'
    : 'https://tiles.openfreemap.org/styles/dark';

  const syncLiveData = useCallback(async () => {
    setSyncing(true);
    try {
      const [radarRes, nwsRes, customRes] = await Promise.all([
        fetchRainViewerRadar(),
        fetchNwsAlerts(),
        settings.customGeoJsonUrl.trim() ? fetchCustomGeoJson(settings.customGeoJsonUrl.trim()) : Promise.resolve(null),
      ]);
      if (radarRes.frames.length > 0) {
        setRadarHost(radarRes.host);
        setRadarFrames(radarRes.frames);
        setRadarIndex(radarRes.frames.length - 1);
      }
      const allIncidents = [...nwsRes.incidents, ...(customRes?.incidents ?? [])];
      const allPolys: GeoJSON.FeatureCollection = {
        type: 'FeatureCollection',
        features: [...nwsRes.polygonGeoJson.features, ...(customRes?.polygonGeoJson.features ?? [])],
      };
      const allPts: GeoJSON.FeatureCollection = {
        type: 'FeatureCollection',
        features: [...nwsRes.pointGeoJson.features, ...(customRes?.pointGeoJson.features ?? [])],
      };
      setIncidents(allIncidents);
      setPolyGeoJson(allPolys);
      setPointGeoJson(allPts);
    } finally {
      setSyncing(false);
    }
  }, [settings.customGeoJsonUrl]);

  useEffect(() => {
    syncLiveData();
  }, [syncLiveData]);

  // Radar animation loop
  useEffect(() => {
    if (!radarPlaying || radarFrames.length < 2) return;
    const id = window.setInterval(() => {
      setRadarIndex((prev) => (prev + 1) % radarFrames.length);
    }, 650);
    return () => window.clearInterval(id);
  }, [radarPlaying, radarFrames.length]);

  // Initialize MapLibre
  useEffect(() => {
    if (!containerRef.current) return;
    const map = new maplibregl.Map({
      container: containerRef.current,
      style: mapStyle,
      center: [BRADLEY_CENTER.longitude, BRADLEY_CENTER.latitude],
      zoom: BRADLEY_CENTER.zoom,
      attributionControl: { compact: true },
    });
    mapRef.current = map;
    map.addControl(new maplibregl.NavigationControl({ showCompass: true }), 'top-right');

    map.on('load', () => {
      // Boundary
      map.addSource('cleveland-boundary', {
        type: 'geojson',
        data: CLEVELAND_BOUNDARY_GEOJSON as unknown as GeoJSON.FeatureCollection,
      });
      map.addLayer({
        id: 'cleveland-boundary-fill',
        type: 'fill',
        source: 'cleveland-boundary',
        paint: { 'fill-color': '#facc15', 'fill-opacity': 0.05 },
      });
      map.addLayer({
        id: 'cleveland-boundary-line',
        type: 'line',
        source: 'cleveland-boundary',
        paint: { 'line-color': '#facc15', 'line-width': 2, 'line-opacity': 0.7 },
      });

      // Public places
      map.addSource('cleveland-places', {
        type: 'geojson',
        data: CLEVELAND_PUBLIC_PLACES_GEOJSON as unknown as GeoJSON.FeatureCollection,
      });
      map.addLayer({
        id: 'cleveland-places-circle',
        type: 'circle',
        source: 'cleveland-places',
        paint: {
          'circle-radius': 6,
          'circle-color': '#22c55e',
          'circle-stroke-width': 2,
          'circle-stroke-color': '#050505',
        },
      });
      map.addLayer({
        id: 'cleveland-places-label',
        type: 'symbol',
        source: 'cleveland-places',
        layout: {
          'text-field': ['get', 'name'],
          'text-size': 11,
          'text-offset': [0, 1.3],
          'text-anchor': 'top',
          'text-optional': true,
        },
        paint: {
          'text-color': palette.isLight ? '#10130E' : '#F7F7F2',
          'text-halo-color': palette.isLight ? '#FFFFFF' : '#050505',
          'text-halo-width': 1.2,
        },
      });

      // Live NWS / Custom GeoJSON sources
      map.addSource('incidents-poly', {
        type: 'geojson',
        data: { type: 'FeatureCollection', features: [] },
      });
      map.addLayer({
        id: 'incidents-poly-fill',
        type: 'fill',
        source: 'incidents-poly',
        paint: {
          'fill-color': [
            'match',
            ['get', 'severity'],
            'EXTREME', '#ff4d5a',
            'SEVERE', '#ff8a3d',
            'MODERATE', '#facc15',
            '#38bdf8',
          ],
          'fill-opacity': 0.18,
        },
      });
      map.addLayer({
        id: 'incidents-poly-line',
        type: 'line',
        source: 'incidents-poly',
        paint: {
          'line-color': [
            'match',
            ['get', 'severity'],
            'EXTREME', '#ff4d5a',
            'SEVERE', '#ff8a3d',
            'MODERATE', '#facc15',
            '#38bdf8',
          ],
          'line-width': 2,
        },
      });
      map.addSource('incidents-pt', {
        type: 'geojson',
        data: { type: 'FeatureCollection', features: [] },
      });
      map.addLayer({
        id: 'incidents-pt-circle',
        type: 'circle',
        source: 'incidents-pt',
        paint: {
          'circle-radius': 8,
          'circle-color': '#ff8a3d',
          'circle-stroke-width': 2,
          'circle-stroke-color': '#ffffff',
        },
      });

      setMapReady(true);
    });

    map.on('click', (e) => {
      if (dropModeRef.current) {
        setEditingMarker(null);
        setDraftCoord({ lat: e.lngLat.lat, lon: e.lngLat.lng });
        setMLabel('');
        setMType('PIN');
        setMColor('#FACC15');
        setMNotes('');
        setComposerOpen(true);
        setDropMode(false);
      }
    });

    return () => {
      setMapReady(false);
      markerElsRef.current.forEach((m) => m.remove());
      markerElsRef.current = [];
      gpsMarkerRef.current?.remove();
      map.remove();
      mapRef.current = null;
    };
  }, [mapStyle, palette.isLight]);

  // Sync incidents GeoJSON
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady) return;
    const pSrc = map.getSource('incidents-poly') as maplibregl.GeoJSONSource | undefined;
    const ptSrc = map.getSource('incidents-pt') as maplibregl.GeoJSONSource | undefined;
    pSrc?.setData(polyGeoJson as unknown as GeoJSON.FeatureCollection);
    ptSrc?.setData(pointGeoJson as unknown as GeoJSON.FeatureCollection);
  }, [mapReady, polyGeoJson, pointGeoJson]);

  // Toggle public places visibility
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady) return;
    const vis = settings.showPublicPlaces ? 'visible' : 'none';
    if (map.getLayer('cleveland-places-circle')) map.setLayoutProperty('cleveland-places-circle', 'visibility', vis);
    if (map.getLayer('cleveland-places-label')) map.setLayoutProperty('cleveland-places-label', 'visibility', vis);
  }, [mapReady, settings.showPublicPlaces]);

  // Update RainViewer radar tile layer
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady) return;
    const layerId = 'rainviewer-layer';
    const srcId = 'rainviewer-src';
    if (map.getLayer(layerId)) map.removeLayer(layerId);
    if (map.getSource(srcId)) map.removeSource(srcId);
    const frame = radarFrames[radarIndex];
    if (!radarEnabled || !radarHost || !frame) return;

    map.addSource(srcId, {
      type: 'raster',
      tiles: [buildRadarTileUrl(radarHost, frame)],
      tileSize: 256,
    });
    const beforeId = map.getLayer('cleveland-boundary-line') ? 'cleveland-boundary-line' : undefined;
    map.addLayer(
      {
        id: layerId,
        type: 'raster',
        source: srcId,
        paint: { 'raster-opacity': radarOpacity },
      },
      beforeId
    );
  }, [mapReady, radarEnabled, radarHost, radarFrames, radarIndex, radarOpacity]);

  // Render DOM markers (custom pins + community reports)
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady) return;
    markerElsRef.current.forEach((m) => m.remove());
    markerElsRef.current = [];

    const visibleMarkers = markers.filter((m) => settings.showTranscriptMarkers || !m.isAutoPinned);
    visibleMarkers.forEach((m) => {
      const el = document.createElement('button');
      el.type = 'button';
      el.className = 'w-8 h-8 rounded-full border-2 flex items-center justify-center font-bold text-xs shadow-lg cursor-pointer';
      el.style.backgroundColor = m.colorHex || '#facc15';
      el.style.borderColor = '#050505';
      el.style.color = '#050505';
      el.title = m.label;
      el.textContent = MARKER_ICON_META[m.iconType]?.glyph ?? 'P';
      el.onclick = (ev) => {
        ev.stopPropagation();
        setEditingMarker(m);
        setDraftCoord({ lat: m.latitude, lon: m.longitude });
        setMLabel(m.label);
        setMType(m.iconType);
        setMColor(m.colorHex);
        setMNotes(m.notes);
        setComposerOpen(true);
      };
      const mk = new maplibregl.Marker({ element: el }).setLngLat([m.longitude, m.latitude]).addTo(map);
      markerElsRef.current.push(mk);
    });

    mapReports.forEach((r) => {
      const el = document.createElement('button');
      el.type = 'button';
      el.className = 'px-2 py-1 rounded-md border text-[10px] font-bold shadow cursor-pointer';
      el.style.backgroundColor = '#fb7185';
      el.style.borderColor = '#050505';
      el.style.color = '#050505';
      el.textContent = 'RPT';
      el.title = `${r.category}: ${r.notes}`;
      el.onclick = (ev) => {
        ev.stopPropagation();
        onNotify(`${r.category} by ${r.authorName}: ${r.notes}`);
      };
      const mk = new maplibregl.Marker({ element: el }).setLngLat([r.longitude, r.latitude]).addTo(map);
      markerElsRef.current.push(mk);
    });
  }, [mapReady, markers, mapReports, settings.showTranscriptMarkers, onNotify]);

  // Focus marker if jumped from Console
  useEffect(() => {
    if (!focusMarkerId || !mapRef.current || !mapReady) return;
    const found = markers.find((m) => m.id === focusMarkerId);
    if (found) {
      mapRef.current.flyTo({ center: [found.longitude, found.latitude], zoom: 15 });
    }
    onClearFocusMarker();
  }, [focusMarkerId, markers, mapReady, onClearFocusMarker]);

  const handleLocateMe = () => {
    if (!navigator.geolocation) {
      onNotify('Geolocation is not supported in this browser.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const { latitude, longitude } = pos.coords;
        setDraftCoord({ lat: latitude, lon: longitude });
        const map = mapRef.current;
        if (map) {
          map.flyTo({ center: [longitude, latitude], zoom: 14 });
          gpsMarkerRef.current?.remove();
          const dot = document.createElement('div');
          dot.className = 'w-4 h-4 rounded-full border-2 border-white bg-cyan-400 shadow-lg';
          gpsMarkerRef.current = new maplibregl.Marker({ element: dot }).setLngLat([longitude, latitude]).addTo(map);
        }
      },
      () => onNotify('Location permission denied or unavailable.'),
      { enableHighAccuracy: true, timeout: 8000 }
    );
  };

  const handleSaveMarker = (e: React.FormEvent) => {
    e.preventDefault();
    if (!mLabel.trim()) return;
    if (editingMarker) {
      onUpdateMarker({
        ...editingMarker,
        label: mLabel.trim(),
        iconType: mType,
        colorHex: mColor,
        notes: mNotes.trim(),
      });
      onNotify('Pin updated.');
    } else {
      onAddMarker({
        label: mLabel.trim(),
        iconType: mType,
        colorHex: mColor,
        notes: mNotes.trim(),
        latitude: draftCoord.lat,
        longitude: draftCoord.lon,
      });
      onNotify('Pin dropped on map.');
    }
    setComposerOpen(false);
  };

  const handleSaveReport = (e: React.FormEvent) => {
    e.preventDefault();
    if (!repNotes.trim()) return;
    onAddMapReport({
      authorUid: activeUser?.uid ?? 'local-neighbor',
      authorName: activeUser?.displayName ?? 'Cleveland Neighbor',
      category: repCategory,
      notes: repNotes.trim(),
      latitude: draftCoord.lat,
      longitude: draftCoord.lon,
      photoThumbnail: repPhoto,
    });
    setRepNotes('');
    setRepPhoto(undefined);
    setReportOpen(false);
    onNotify('Community safety report pinned.');
  };

  const currentFrame = radarFrames[radarIndex];

  return (
    <div className="max-w-7xl mx-auto px-3 sm:px-6 py-4 space-y-4">
      <header className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display font-bold text-2xl" style={{ color: 'var(--txt)' }}>
            Cleveland &amp; Bradley Map
          </h1>
          <p className="text-xs sm:text-sm" style={{ color: 'var(--dim2)' }}>
            OpenFreeMap · Live RainViewer Radar · NWS Alerts · Community Pins
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => setDropMode(!dropMode)}
            className="min-h-[40px] px-3.5 rounded-xl text-xs font-bold border flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
            style={{
              borderColor: dropMode ? 'var(--accent)' : 'var(--line)',
              backgroundColor: dropMode ? 'var(--accent)' : 'var(--card)',
              color: dropMode ? 'var(--on-accent)' : 'var(--txt)',
            }}
          >
            <MapPin className="w-4 h-4" />
            {dropMode ? 'Tap Map to Drop' : 'Drop Pin'}
          </button>
          <button
            type="button"
            onClick={() => setReportOpen(true)}
            className="min-h-[40px] px-3.5 rounded-xl text-xs font-bold flex items-center gap-1.5 cursor-pointer whitespace-nowrap"
            style={{ backgroundColor: 'var(--accent2)', color: 'var(--on-accent)' }}
          >
            <Plus className="w-4 h-4" /> Safety Report
          </button>
          <button
            type="button"
            onClick={handleLocateMe}
            aria-label="Center on my GPS location"
            className="min-h-[40px] min-w-[40px] rounded-xl border flex items-center justify-center cursor-pointer"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--accent)' }}
          >
            <Crosshair className="w-4 h-4" />
          </button>
          <button
            type="button"
            onClick={syncLiveData}
            aria-label="Refresh radar and alerts"
            className="min-h-[40px] min-w-[40px] rounded-xl border flex items-center justify-center cursor-pointer"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--dim)' }}
          >
            <RefreshCw className={`w-4 h-4 ${syncing ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </header>

      {/* Map Viewport */}
      <div className="relative rounded-2xl overflow-hidden border h-[460px] sm:h-[540px]" style={{ borderColor: 'var(--line)' }}>
        <div ref={containerRef} className="w-full h-full" />

        {dropMode && (
          <div className="absolute top-3 left-1/2 -translate-x-1/2 z-10 rounded-xl px-4 py-2 text-xs font-bold shadow-lg" style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}>
            Click anywhere on the map to place a marker
          </div>
        )}

        {/* Radar Controls Overlay */}
        <div
          className="absolute bottom-3 left-3 right-3 sm:right-auto sm:w-[390px] z-10 rounded-xl border p-3 backdrop-blur-md space-y-2"
          style={{ backgroundColor: 'color-mix(in srgb, var(--bg2) 88%, transparent)', borderColor: 'var(--line)' }}
        >
          <div className="flex items-center justify-between gap-2">
            <button
              type="button"
              onClick={() => setRadarEnabled(!radarEnabled)}
              className="text-xs font-bold flex items-center gap-1.5 cursor-pointer"
              style={{ color: radarEnabled ? 'var(--accent2)' : 'var(--dim)' }}
            >
              <CloudRain className="w-4 h-4" />
              Radar {radarEnabled ? 'ON' : 'OFF'}
            </button>
            <span className="text-[11px] font-mono-tabular" style={{ color: 'var(--dim)' }}>
              {currentFrame
                ? new Date(currentFrame.timestampEpochSec * 1000).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })
                : 'No frames'}
            </span>
            <button
              type="button"
              onClick={() => onUpdateSettings({ showPublicPlaces: !settings.showPublicPlaces })}
              className="text-[11px] font-semibold flex items-center gap-1 cursor-pointer"
              style={{ color: settings.showPublicPlaces ? 'var(--accent)' : 'var(--dim2)' }}
            >
              <Layers className="w-3.5 h-3.5" /> Places
            </button>
          </div>
          {radarFrames.length > 0 && (
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setRadarPlaying(!radarPlaying)}
                aria-label={radarPlaying ? 'Pause radar' : 'Play radar'}
                className="min-h-[32px] min-w-[32px] rounded-lg border flex items-center justify-center cursor-pointer"
                style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              >
                {radarPlaying ? <Pause className="w-3.5 h-3.5" /> : <Play className="w-3.5 h-3.5" />}
              </button>
              <input
                type="range"
                min={0}
                max={Math.max(0, radarFrames.length - 1)}
                value={radarIndex}
                onChange={(e) => setRadarIndex(Number(e.target.value))}
                className="flex-1 accent-[var(--accent2)] cursor-pointer"
                aria-label="Radar time scrubber"
              />
              <input
                type="range"
                min={0.15}
                max={0.9}
                step={0.05}
                value={radarOpacity}
                onChange={(e) => setRadarOpacity(Number(e.target.value))}
                className="w-16 accent-[var(--accent)] cursor-pointer"
                aria-label="Radar opacity"
              />
            </div>
          )}
        </div>
      </div>

      {/* Quick Focus Public Places */}
      <div className="flex gap-2 overflow-x-auto pb-1">
        {CLEVELAND_PUBLIC_PLACES.map((p) => (
          <button
            key={p.id}
            type="button"
            onClick={() => mapRef.current?.flyTo({ center: [p.longitude, p.latitude], zoom: 16 })}
            className="min-h-[36px] px-3 rounded-xl border text-xs font-medium whitespace-nowrap shrink-0 cursor-pointer"
            style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)', color: 'var(--dim)' }}
          >
            {p.name}
          </button>
        ))}
      </div>

      {/* Bottom Panels: NWS Alerts & Community Reports */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <section className="rounded-2xl border p-4 space-y-3" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <h2 className="font-display font-bold text-base" style={{ color: 'var(--txt)' }}>
            Active Weather &amp; GeoJSON Alerts ({incidents.length})
          </h2>
          {incidents.length === 0 ? (
            <p className="text-xs" style={{ color: 'var(--dim2)' }}>No active Tennessee alerts right now.</p>
          ) : (
            <div className="space-y-2 max-h-64 overflow-y-auto">
              {incidents.map((inc) => (
                <button
                  key={inc.id}
                  type="button"
                  onClick={() => {
                    setSelectedIncident(inc);
                    if (inc.centerPoint) {
                      mapRef.current?.flyTo({ center: [inc.centerPoint.longitude, inc.centerPoint.latitude], zoom: 10 });
                    }
                  }}
                  className="w-full text-left rounded-xl border p-3 space-y-1 cursor-pointer"
                  style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}
                >
                  <div className="flex items-center justify-between gap-2 text-xs">
                    <span className="font-bold" style={{ color: inc.severity === 'EXTREME' ? 'var(--danger)' : 'var(--warning)' }}>
                      {inc.severity} · {inc.event}
                    </span>
                    <span className="font-mono-tabular" style={{ color: 'var(--dim2)' }}>{inc.source === 'NWS_ALERT' ? 'NWS' : 'GEO'}</span>
                  </div>
                  <p className="text-xs line-clamp-2" style={{ color: 'var(--txt)' }}>{inc.headline}</p>
                </button>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border p-4 space-y-3" style={{ backgroundColor: 'var(--card)', borderColor: 'var(--line)' }}>
          <h2 className="font-display font-bold text-base" style={{ color: 'var(--txt)' }}>
            Community Safety Reports ({mapReports.length})
          </h2>
          {mapReports.length === 0 ? (
            <p className="text-xs" style={{ color: 'var(--dim2)' }}>No neighbor reports pinned yet. Click Safety Report to drop one.</p>
          ) : (
            <div className="space-y-2 max-h-64 overflow-y-auto">
              {mapReports.map((r) => (
                <div key={r.id} className="rounded-xl border p-3 flex gap-3 items-start" style={{ borderColor: 'var(--line)', backgroundColor: 'var(--card2)' }}>
                  {r.photoThumbnail && (
                    <img src={r.photoThumbnail} alt={r.category} className="w-16 h-16 rounded-lg object-cover shrink-0" />
                  )}
                  <div className="flex-1 min-w-0 space-y-0.5 text-xs">
                    <p className="font-bold" style={{ color: 'var(--accent)' }}>{r.category}</p>
                    <p style={{ color: 'var(--txt)' }}>{r.notes}</p>
                    <p style={{ color: 'var(--dim2)' }}>
                      {r.authorName} · {new Date(r.createdAtMs).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onDeleteMapReport(r.id)}
                    aria-label="Delete report"
                    className="cursor-pointer"
                    style={{ color: 'var(--danger)' }}
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Selected Incident Modal */}
      {selectedIncident && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <div className="w-full max-w-lg rounded-2xl border p-5 space-y-3" style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}>
            <div className="flex items-start justify-between gap-2">
              <div>
                <p className="text-xs font-bold" style={{ color: 'var(--warning)' }}>{selectedIncident.severity} · {selectedIncident.event}</p>
                <h3 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>{selectedIncident.headline}</h3>
              </div>
              <button type="button" onClick={() => setSelectedIncident(null)} className="cursor-pointer" style={{ color: 'var(--dim)' }}>
                <X className="w-5 h-5" />
              </button>
            </div>
            <p className="text-xs" style={{ color: 'var(--dim2)' }}>{selectedIncident.areaDesc}</p>
            <p className="text-sm whitespace-pre-wrap" style={{ color: 'var(--txt)' }}>{selectedIncident.instruction || 'No additional instructions.'}</p>
          </div>
        </div>
      )}

      {/* Custom Marker Composer Modal */}
      {composerOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <form onSubmit={handleSaveMarker} className="w-full max-w-md rounded-2xl border p-5 space-y-4" style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}>
            <div className="flex items-center justify-between">
              <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>
                {editingMarker ? 'Edit Map Pin' : 'Drop Custom Pin'}
              </h2>
              <button type="button" onClick={() => setComposerOpen(false)} className="cursor-pointer" style={{ color: 'var(--dim)' }}>
                <X className="w-5 h-5" />
              </button>
            </div>
            <input
              type="text"
              value={mLabel}
              onChange={(e) => setMLabel(e.target.value)}
              placeholder="Pin label (e.g., Traffic Blockage)"
              className="w-full min-h-[42px] rounded-xl border px-3 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
              required
            />
            <div className="grid grid-cols-4 gap-1.5">
              {MARKER_TYPES.map((t) => (
                <button
                  key={t}
                  type="button"
                  onClick={() => {
                    setMType(t);
                    setMColor(MARKER_ICON_META[t].defaultColorHex);
                  }}
                  className="min-h-[38px] rounded-lg border text-[11px] font-semibold cursor-pointer"
                  style={{
                    borderColor: mType === t ? MARKER_ICON_META[t].defaultColorHex : 'var(--line)',
                    backgroundColor: mType === t ? `${MARKER_ICON_META[t].defaultColorHex}28` : 'transparent',
                    color: 'var(--txt)',
                  }}
                >
                  {MARKER_ICON_META[t].glyph} · {t.slice(0, 4)}
                </button>
              ))}
            </div>
            <textarea
              value={mNotes}
              onChange={(e) => setMNotes(e.target.value)}
              rows={2}
              placeholder="Notes or dispatch details..."
              className="w-full rounded-xl border px-3 py-2 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
            <div className="flex items-center justify-between gap-2">
              {editingMarker ? (
                <button
                  type="button"
                  onClick={() => {
                    onDeleteMarker(editingMarker.id);
                    setComposerOpen(false);
                    onNotify('Pin removed.');
                  }}
                  className="min-h-[40px] px-3 rounded-xl border text-xs font-semibold cursor-pointer"
                  style={{ borderColor: 'var(--danger)', color: 'var(--danger)' }}
                >
                  Delete
                </button>
              ) : (
                <span className="text-[11px] font-mono-tabular" style={{ color: 'var(--dim2)' }}>
                  {draftCoord.lat.toFixed(4)}, {draftCoord.lon.toFixed(4)}
                </span>
              )}
              <button
                type="submit"
                className="min-h-[40px] px-5 rounded-xl text-xs font-bold cursor-pointer"
                style={{ backgroundColor: 'var(--accent)', color: 'var(--on-accent)' }}
              >
                Save Pin
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Community Safety Report Modal */}
      {reportOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/70 backdrop-blur-sm">
          <form onSubmit={handleSaveReport} className="w-full max-w-md rounded-2xl border p-5 space-y-4" style={{ backgroundColor: 'var(--bg2)', borderColor: 'var(--line)' }}>
            <div className="flex items-center justify-between">
              <h2 className="font-display font-bold text-lg" style={{ color: 'var(--txt)' }}>New Community Safety Report</h2>
              <button type="button" onClick={() => setReportOpen(false)} className="cursor-pointer" style={{ color: 'var(--dim)' }}>
                <X className="w-5 h-5" />
              </button>
            </div>
            <select
              value={repCategory}
              onChange={(e) => setRepCategory(e.target.value)}
              className="w-full min-h-[42px] rounded-xl border px-3 text-sm"
              style={{ backgroundColor: 'var(--card2)', borderColor: 'var(--line)', color: 'var(--txt)' }}
            >
              <option>Road Hazard</option>
              <option>Crash / Traffic Backup</option>
              <option>Power Outage / Downed Line</option>
              <option>Suspicious Activity</option>
              <option>Weather Damage</option>
              <option>Fire / Smoke</option>
            </select>
            <textarea
              value={repNotes}
              onChange={(e) => setRepNotes(e.target.value)}
              rows={3}
              required
              placeholder="Describe what neighbors should know..."
              className="w-full rounded-xl border px-3 py-2 text-sm bg-transparent"
              style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}
            />
            <div className="flex items-center justify-between gap-2">
              <label className="min-h-[40px] px-3 rounded-xl border text-xs font-semibold flex items-center gap-1.5 cursor-pointer" style={{ borderColor: 'var(--line)', color: 'var(--txt)' }}>
                <Camera className="w-4 h-4" /> Attach Photo
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={async (e) => {
                    const file = e.target.files?.[0];
                    if (!file) return;
                    try {
                      const dataUrl = await resizePhotoToDataUrl(file);
                      setRepPhoto(dataUrl);
                    } catch {
                      onNotify('Could not load photo.');
                    }
                  }}
                />
              </label>
              <button
                type="submit"
                className="min-h-[40px] px-5 rounded-xl text-xs font-bold cursor-pointer"
                style={{ backgroundColor: 'var(--accent2)', color: 'var(--on-accent)' }}
              >
                Pin Report
              </button>
            </div>
            {repPhoto && <img src={repPhoto} alt="Preview" className="w-full h-32 object-cover rounded-xl" />}
          </form>
        </div>
      )}
    </div>
  );
};

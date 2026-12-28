import React, { useEffect, useRef, useState } from 'react';
import maplibregl from 'maplibre-gl';
import { Compass, Crosshair, FlipHorizontal, Navigation } from 'lucide-react';
import { BRADLEY_CENTER } from '../data/clevelandData';
import type { ScannerSettings } from '../types/models';
import {
  INITIAL_TELEMETRY,
  MotionTelemetryReducer,
  compassLabel,
  formatSpeed,
  type MotionTelemetry,
} from '../utils/motionPhysics';
import { TRILL_PALETTES } from '../utils/themes';

interface SpeedometerScreenProps {
  settings: ScannerSettings;
  onUpdateSettings: (patch: Partial<ScannerSettings>) => void;
}

export const SpeedometerScreen: React.FC<SpeedometerScreenProps> = ({ settings, onUpdateSettings }) => {
  const mapContainerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<maplibregl.Map | null>(null);
  const reducerRef = useRef(new MotionTelemetryReducer());
  const [telemetry, setTelemetry] = useState<MotionTelemetry>(INITIAL_TELEMETRY);
  const [geoStatus, setGeoStatus] = useState<'starting' | 'active' | 'denied' | 'unavailable'>('starting');
  const [expanded, setExpanded] = useState(false);
  const [hudMirror, setHudMirror] = useState(false);
  const [followLocation, setFollowLocation] = useState(true);

  const isKph = settings.distanceMode === 'km';
  const palette = TRILL_PALETTES[settings.appTheme] ?? TRILL_PALETTES.TRILL_DARK;

  useEffect(() => {
    if (!mapContainerRef.current) return;
    const map = new maplibregl.Map({
      container: mapContainerRef.current,
      style: palette.isLight
        ? 'https://tiles.openfreemap.org/styles/positron'
        : 'https://tiles.openfreemap.org/styles/dark',
      center: [BRADLEY_CENTER.longitude, BRADLEY_CENTER.latitude],
      zoom: 14,
      interactive: false,
      attributionControl: false,
    });
    mapRef.current = map;
    return () => {
      map.remove();
      mapRef.current = null;
    };
  }, [palette.isLight]);

  useEffect(() => {
    if (!navigator.geolocation) {
      setGeoStatus('unavailable');
      return;
    }
    const watchId = navigator.geolocation.watchPosition(
      (pos) => {
        setGeoStatus('active');
        const next = reducerRef.current.update({
          latitude: pos.coords.latitude,
          longitude: pos.coords.longitude,
          speedMps: pos.coords.speed,
          bearingDegrees: pos.coords.heading,
          accuracyMeters: pos.coords.accuracy,
          timestampEpochMs: pos.timestamp || Date.now(),
        });
        setTelemetry(next);
        if (followLocation && mapRef.current) {
          mapRef.current.easeTo({ center: [next.longitude, next.latitude], duration: 500 });
        }
      },
      () => setGeoStatus('denied'),
      { enableHighAccuracy: true, maximumAge: 1000, timeout: 10000 }
    );
    return () => navigator.geolocation.clearWatch(watchId);
  }, [followLocation]);

  const maxSpeed = isKph ? 180 : 120;
  const speedValue = isKph ? telemetry.speedMps * 3.6 : telemetry.speedMps * 2.2369363;
  const ratio = Math.min(1, Math.max(0, speedValue / maxSpeed));
  const arcRadius = 112;
  const arcLength = Math.PI * 1.4 * arcRadius;
  const dashOffset = arcLength * (1 - ratio);

  return (
    <div className="relative min-h-[calc(100vh-4rem)] lg:min-h-screen w-full overflow-hidden flex flex-col justify-between p-4 sm:p-6">
      {/* Faint 2D map background */}
      <div
        ref={mapContainerRef}
        className="absolute inset-0 pointer-events-none"
        style={{ opacity: 0.42 }}
        aria-hidden="true"
      />
      <div
        className="absolute inset-0 pointer-events-none"
        style={{
          background: 'radial-gradient(circle at 50% 45%, transparent 0%, var(--bg) 82%)',
        }}
        aria-hidden="true"
      />

      {/* Top Controls */}
      <header className="relative z-10 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-display font-bold text-2xl" style={{ color: 'var(--txt)' }}>
            Speed HUD
          </h1>
          <p className="text-xs font-mono-tabular" style={{ color: 'var(--dim)' }}>
            {geoStatus === 'active'
              ? telemetry.isStationary
                ? 'GPS Locked · Stationary'
                : 'GPS Locked · Moving'
              : geoStatus === 'denied'
              ? 'Location permission denied'
              : geoStatus === 'unavailable'
              ? 'GPS unavailable on this browser'
              : 'Waiting for GPS fix…'}
          </p>
        </div>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => setFollowLocation(!followLocation)}
            className="min-h-[40px] px-3 rounded-xl border text-xs font-semibold flex items-center gap-1.5 cursor-pointer"
            style={{
              backgroundColor: 'color-mix(in srgb, var(--bg2) 85%, transparent)',
              borderColor: followLocation ? 'var(--accent2)' : 'var(--line)',
              color: followLocation ? 'var(--accent2)' : 'var(--dim)',
            }}
          >
            <Crosshair className="w-4 h-4" /> Follow
          </button>
          <button
            type="button"
            onClick={() => setHudMirror(!hudMirror)}
            className="min-h-[40px] px-3 rounded-xl border text-xs font-semibold flex items-center gap-1.5 cursor-pointer"
            style={{
              backgroundColor: 'color-mix(in srgb, var(--bg2) 85%, transparent)',
              borderColor: hudMirror ? 'var(--accent)' : 'var(--line)',
              color: hudMirror ? 'var(--accent)' : 'var(--dim)',
            }}
          >
            <FlipHorizontal className="w-4 h-4" /> HUD Mirror
          </button>
        </div>
      </header>

      {/* Center Gauge */}
      <div
        className={`relative z-10 flex flex-col items-center justify-center my-6 select-none transition-transform ${
          hudMirror ? 'scale-y-[-1]' : ''
        }`}
      >
        <button
          type="button"
          onClick={() => onUpdateSettings({ distanceMode: isKph ? 'mi' : 'km' })}
          onDoubleClick={() => setFollowLocation(true)}
          className="relative flex items-center justify-center cursor-pointer"
          aria-label="Tap to toggle MPH or KM/H"
        >
          <svg width="280" height="280" viewBox="0 0 280 280" className="overflow-visible">
            <circle
              cx="140"
              cy="140"
              r={arcRadius}
              fill="none"
              stroke="var(--line)"
              strokeWidth="16"
              strokeLinecap="round"
              strokeDasharray={`${arcLength} ${2 * Math.PI * arcRadius}`}
              transform="rotate(144 140 140)"
            />
            <circle
              cx="140"
              cy="140"
              r={arcRadius}
              fill="none"
              stroke={ratio > 0.7 ? 'var(--danger)' : ratio > 0.45 ? 'var(--accent)' : 'var(--accent2)'}
              strokeWidth="16"
              strokeLinecap="round"
              strokeDasharray={`${arcLength} ${2 * Math.PI * arcRadius}`}
              strokeDashoffset={dashOffset}
              transform="rotate(144 140 140)"
              style={{ transition: 'stroke-dashoffset 220ms ease-out' }}
            />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center">
            <span className="font-mono-tabular font-black text-7xl leading-none" style={{ color: 'var(--txt)' }}>
              {formatSpeed(telemetry.speedMps, isKph)}
            </span>
            <span className="font-display font-bold text-sm tracking-widest mt-2" style={{ color: 'var(--accent)' }}>
              {isKph ? 'KM/H' : 'MPH'}
            </span>
            <span className="text-[11px] mt-1" style={{ color: 'var(--dim2)' }}>
              Tap to switch units
            </span>
          </div>
        </button>

        {/* Compass Rose */}
        <div
          className="mt-4 flex items-center gap-3 rounded-2xl border px-5 py-3 backdrop-blur-md"
          style={{ backgroundColor: 'color-mix(in srgb, var(--bg2) 85%, transparent)', borderColor: 'var(--line)' }}
        >
          <Compass
            className="w-6 h-6 transition-transform duration-300"
            style={{
              color: 'var(--accent2)',
              transform: `rotate(${telemetry.headingDegrees}deg)`,
            }}
          />
          <div className="text-left">
            <p className="font-mono-tabular font-bold text-lg leading-tight" style={{ color: 'var(--txt)' }}>
              {telemetry.hasHeading ? `${compassLabel(telemetry.headingDegrees)} · ${Math.round(telemetry.headingDegrees)}°` : '— °'}
            </p>
            <p className="text-[11px]" style={{ color: 'var(--dim2)' }}>
              Heading
            </p>
          </div>
        </div>
      </div>

      {/* Expandable Details */}
      <section
        className="relative z-10 max-w-2xl w-full mx-auto rounded-2xl border p-4 backdrop-blur-md space-y-3"
        style={{ backgroundColor: 'color-mix(in srgb, var(--bg2) 90%, transparent)', borderColor: 'var(--line)' }}
      >
        <button
          type="button"
          onClick={() => setExpanded(!expanded)}
          className="w-full flex items-center justify-between text-xs font-bold cursor-pointer"
          style={{ color: 'var(--accent)' }}
        >
          <span className="flex items-center gap-1.5">
            <Navigation className="w-4 h-4" />
            Telemetry &amp; Coordinates
          </span>
          <span>{expanded ? 'Hide' : 'Expand'}</span>
        </button>

        {expanded && (
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-1 font-mono-tabular text-xs">
            <div>
              <p style={{ color: 'var(--dim2)' }}>Latitude</p>
              <p className="font-bold mt-0.5" style={{ color: 'var(--txt)' }}>{telemetry.latitude.toFixed(5)}</p>
            </div>
            <div>
              <p style={{ color: 'var(--dim2)' }}>Longitude</p>
              <p className="font-bold mt-0.5" style={{ color: 'var(--txt)' }}>{telemetry.longitude.toFixed(5)}</p>
            </div>
            <div>
              <p style={{ color: 'var(--dim2)' }}>Accuracy</p>
              <p className="font-bold mt-0.5" style={{ color: 'var(--txt)' }}>
                {telemetry.accuracyMeters !== null ? `±${Math.round(telemetry.accuracyMeters)}m` : '—'}
              </p>
            </div>
            <div>
              <p style={{ color: 'var(--dim2)' }}>State</p>
              <p className="font-bold mt-0.5" style={{ color: 'var(--accent2)' }}>
                {telemetry.isStationary ? 'Stationary' : 'In Motion'}
              </p>
            </div>
          </div>
        )}
      </section>
    </div>
  );
};

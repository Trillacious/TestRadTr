import { CLEVELAND_PUBLIC_PLACES } from '../data/clevelandData';
import type { GeocodeResult } from './networkClients';

export function resolveLocalPlace(query: string): GeocodeResult | null {
  const lower = query.toLowerCase();
  for (const place of CLEVELAND_PUBLIC_PLACES) {
    if (
      place.name.toLowerCase().includes(lower) ||
      place.keywords.some((kw) => lower.includes(kw))
    ) {
      return {
        label: place.name,
        displayName: place.address,
        latitude: place.latitude,
        longitude: place.longitude,
      };
    }
  }
  return null;
}

export function extractPlaceMentionFromTranscript(text: string): GeocodeResult | null {
  const lower = text.toLowerCase();
  for (const place of CLEVELAND_PUBLIC_PLACES) {
    if (place.keywords.some((kw) => lower.includes(kw))) {
      return {
        label: place.name,
        displayName: place.address,
        latitude: place.latitude,
        longitude: place.longitude,
      };
    }
  }
  const commonStreets: Array<{ key: string; label: string; lat: number; lon: number }> = [
    { key: 'paul huff', label: 'Paul Huff Pkwy NW', lat: 35.1985, lon: -84.8885 },
    { key: 'keith st', label: 'Keith St NW', lat: 35.1885, lon: -84.8855 },
    { key: 'ocoee st', label: 'N Ocoee St', lat: 35.1645, lon: -84.8732 },
    { key: 'inman st', label: 'Inman St', lat: 35.1568, lon: -84.8768 },
    { key: 'blythe ave', label: 'Blythe Ave SE', lat: 35.1382, lon: -84.8825 },
    { key: 'i-75', label: 'I-75 Corridor', lat: 35.1745, lon: -84.9082 },
    { key: 'exit 25', label: 'I-75 Exit 25', lat: 35.1778, lon: -84.9045 },
    { key: 'exit 27', label: 'I-75 Exit 27', lat: 35.1995, lon: -84.8965 },
    { key: 'exit 20', label: 'I-75 Exit 20', lat: 35.1265, lon: -84.9225 },
    { key: 'georgetown rd', label: 'Georgetown Rd NW', lat: 35.1932, lon: -84.9182 },
    { key: 'wildwood ave', label: 'Wildwood Ave SE', lat: 35.1462, lon: -84.8645 },
    { key: 'dalton pike', label: 'Dalton Pike SE', lat: 35.1282, lon: -84.8555 },
  ];
  for (const s of commonStreets) {
    if (lower.includes(s.key)) {
      return {
        label: s.label,
        displayName: `${s.label}, Cleveland, TN`,
        latitude: s.lat,
        longitude: s.lon,
      };
    }
  }
  return null;
}

export function BRADLEY_PUBLIC_PLACES_FALLBACK(_query: string): GeocodeResult | null {
  return null;
}

import type { MarkerIconType } from '../types/models';

export interface TranscriptBreakdown {
  incidentCategory: string;
  urgencyLevel: 'Routine' | 'Elevated' | 'Critical';
  plainEnglishSummary: string;
  decodedTermsSummary: string;
  suggestedIcon: MarkerIconType;
}

const CODE_DICTIONARY: Array<[string, string]> = [
  ['10-0', 'Caution / officer safety warning'],
  ['10-1', 'Weak or unclear radio signal'],
  ['10-2', 'Strong, clear radio signal'],
  ['10-4', 'Message understood (okay)'],
  ['10-6', 'Busy — stand by'],
  ['10-7', 'Off duty / out of service'],
  ['10-8', 'Available for calls / in service'],
  ['10-9', 'Repeat your last message'],
  ['10-15', 'Suspect or prisoner in custody'],
  ['10-20', 'Current location'],
  ['10-22', 'Cancel / disregard previous call'],
  ['10-23', 'Arrived on scene'],
  ['10-27', "Driver's license check"],
  ['10-28', 'License plate / vehicle registration check'],
  ['10-29', 'Warrant / stolen check'],
  ['10-33', 'EMERGENCY — urgent help needed'],
  ['10-50', 'Traffic crash / car accident'],
  ['10-52', 'Ambulance needed'],
  ['10-70', 'Fire reported'],
  ['10-76', 'On the way (en route)'],
  ['10-78', 'Requesting backup units'],
  ['10-80', 'Active vehicle chase / pursuit'],
  ['10-97', 'Arrived at the location'],
  ['10-98', 'Call finished / task complete'],
  ['10-99', 'URGENT — officer needs immediate emergency help'],
  ['11-99', 'Officer needs emergency assistance'],
  ['CODE 1', 'Routine response (normal driving, no lights/sirens)'],
  ['CODE 2', 'Urgent response (lights on, minimal sirens)'],
  ['CODE 3', 'Emergency response (full lights and sirens)'],
  ['CODE 4', 'Situation under control — no extra help needed'],
  ['CODE 5', 'Stakeout / stay clear of area'],
  ['CODE 6', 'Out on investigation'],
  ['CODE 7', 'Meal break'],
  ['BOLO', 'Be On The Lookout (watch for a person or vehicle)'],
  ['APB', 'All Points Bulletin (alert to all officers)'],
  ['MVA', 'Car crash (motor vehicle accident)'],
  ['MVC', 'Car crash (motor vehicle collision)'],
  ['DUI', 'Possible drunk/impaired driver'],
  ['EMS', 'Paramedics / ambulance crew'],
  ['GSW', 'Gunshot wound'],
  ['GOA', 'Person/vehicle already left (Gone On Arrival)'],
  ['UTL', 'Could not find them (Unable To Locate)'],
  ['ATL', 'Searching for them (Attempt To Locate)'],
  ['DOA', 'Deceased on arrival'],
  ['ETA', 'Estimated arrival time'],
  ['RP', 'Person who called 911 (Reporting Party)'],
  ['LZ', 'Helicopter landing zone'],
  ['MAYDAY', 'Firefighter/responder in immediate life-threatening danger'],
  ['PAR', 'Headcount check of responders on scene'],
  ['SIGNAL 100', 'Hold all non-emergency radio traffic'],
];

const CODE_MAP = new Map(CODE_DICTIONARY);

function escapeRegExp(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

export function translateToPlainEnglish(text: string): string {
  let translated = text.trim().replace(/\s+/g, ' ');
  const sorted = [...CODE_DICTIONARY].sort((a, b) => b[0].length - a[0].length);
  for (const [code, meaning] of sorted) {
    const regex = new RegExp(`(?<![A-Za-z0-9])${escapeRegExp(code)}(?![A-Za-z0-9])`, 'gi');
    translated = translated.replace(regex, meaning);
  }
  return translated.charAt(0).toUpperCase() + translated.slice(1);
}

function classifyIncident(
  lower: string,
  codes: string[]
): { category: string; urgency: 'Routine' | 'Elevated' | 'Critical'; icon: MarkerIconType; headline: string } {
  const codeSet = new Set(codes.map((c) => c.toUpperCase()));

  if (lower.includes('mayday') || codeSet.has('10-99') || codeSet.has('11-99') || lower.includes('officer needs')) {
    return { category: 'Officer Emergency', urgency: 'Critical', icon: 'WARNING', headline: 'Urgent responder emergency — immediate help is being requested' };
  }
  if (lower.includes('shots fired') || lower.includes('gunshot') || codeSet.has('GSW') || lower.includes('stabbing') || lower.includes('armed') || lower.includes('weapon')) {
    return { category: 'Weapons / Threat', urgency: 'Critical', icon: 'WARNING', headline: 'Report of a possible weapon or violent threat' };
  }
  if (codeSet.has('10-80') || lower.includes('pursuit') || lower.includes('chasing') || lower.includes('high speed')) {
    return { category: 'Pursuit', urgency: 'Critical', icon: 'CAR', headline: 'Active vehicle or foot chase in progress' };
  }
  if (lower.includes('structure fire') || lower.includes('working fire') || lower.includes('house fire') || codeSet.has('10-70') || (lower.includes('smoke') && lower.includes('fire'))) {
    return { category: 'Fire / Rescue', urgency: 'Critical', icon: 'FIRE', headline: 'Firefighters responding to a reported fire or smoke hazard' };
  }
  if (codeSet.has('10-33') || lower.includes('signal 100')) {
    return { category: 'Emergency Traffic', urgency: 'Critical', icon: 'WARNING', headline: 'Emergency radio hold — only urgent transmissions allowed' };
  }
  if (codeSet.has('10-50') || codeSet.has('MVA') || codeSet.has('MVC') || lower.includes('accident') || lower.includes('crash') || lower.includes('wreck')) {
    return { category: 'Traffic Crash', urgency: 'Elevated', icon: 'CAR', headline: 'Responders are handling a reported vehicle crash' };
  }
  if (codeSet.has('10-52') || lower.includes('ambulance') || lower.includes('ems') || lower.includes('chest pain') || lower.includes('unresponsive') || lower.includes('overdose') || lower.includes('medical')) {
    return { category: 'Medical / EMS', urgency: 'Elevated', icon: 'MEDICAL', headline: 'Emergency medical crews are responding to assist a person' };
  }
  if (codeSet.has('CODE 3') || lower.includes('lights and sirens') || codeSet.has('10-78') || lower.includes('backup')) {
    return { category: 'Emergency Response', urgency: 'Elevated', icon: 'SHIELD', headline: 'Units are moving urgently with lights and sirens or requesting backup' };
  }
  if (codeSet.has('BOLO') || codeSet.has('APB') || lower.includes('suspicious') || codeSet.has('ATL')) {
    return { category: 'Lookout / BOLO', urgency: 'Elevated', icon: 'CAMERA', headline: 'Officers are watching for a specific person, vehicle, or suspicious activity' };
  }
  if (lower.includes('evacuate') || lower.includes('gas leak') || lower.includes('hazmat') || lower.includes('downed line')) {
    return { category: 'Hazard / Utility', urgency: 'Elevated', icon: 'FIRE', headline: 'Public safety crews addressing an area hazard or evacuation' };
  }
  if (lower.includes('traffic stop') || codeSet.has('10-28') || codeSet.has('10-27') || lower.includes('tag') || lower.includes('plate')) {
    return { category: 'Traffic Stop', urgency: 'Routine', icon: 'CAR', headline: 'Routine traffic stop or vehicle/license check' };
  }
  if (lower.includes('domestic') || lower.includes('disturbance') || lower.includes('fight') || lower.includes('trespass') || lower.includes('alarm')) {
    return { category: 'Disturbance / Call', urgency: 'Elevated', icon: 'SHIELD', headline: 'Officers checking on a reported disturbance, trespass, or alarm' };
  }
  if (codeSet.has('10-4') || codeSet.has('10-8') || codeSet.has('10-7') || codeSet.has('10-98')) {
    return { category: 'Status Update', urgency: 'Routine', icon: 'SHIELD', headline: 'Routine radio check-in or unit status update' };
  }
  return { category: 'Dispatch Traffic', urgency: 'Routine', icon: 'PIN', headline: 'General police or emergency radio update' };
}

export function analyzeTranscriptBreakdown(
  normalizedText: string,
  detectedCodes: string[],
  matchedTriggers: string[],
  locationLabel = '',
  osmContext = ''
): TranscriptBreakdown {
  const lower = normalizedText.toLowerCase();
  const decodedPairs: string[] = [];

  for (const code of detectedCodes) {
    const meaning = CODE_MAP.get(code.toUpperCase());
    if (meaning) decodedPairs.push(`${code.toUpperCase()} = ${meaning}`);
  }
  for (const [key, meaning] of CODE_DICTIONARY) {
    if (!decodedPairs.some((p) => p.startsWith(`${key} =`)) && lower.includes(key.toLowerCase())) {
      decodedPairs.push(`${key} = ${meaning}`);
    }
  }

  const cls = classifyIncident(lower, detectedCodes);
  const criticalSet = new Set(['10-33', '10-99', 'shots fired', 'mayday', 'officer needs', 'stabbing']);
  const urgency: 'Routine' | 'Elevated' | 'Critical' =
    cls.urgency === 'Critical' || matchedTriggers.some((t) => criticalSet.has(t.toLowerCase()))
      ? 'Critical'
      : cls.urgency === 'Elevated' || matchedTriggers.length > 0
      ? 'Elevated'
      : 'Routine';

  const whereClause =
    locationLabel && osmContext
      ? ` near ${locationLabel} (${osmContext.split(',')[0].trim()})`
      : locationLabel
      ? ` near ${locationLabel}`
      : '';

  const summaryParts: string[] = [`${cls.headline}${whereClause}.`];
  if (lower.includes('code 4')) summaryParts.push('The scene is under control and no additional backup is requested.');
  else if (lower.includes('10-22') || lower.includes('disregard') || lower.includes('cancel')) summaryParts.push('Earlier call has been canceled.');
  else if (lower.includes('goa') || lower.includes('utl')) summaryParts.push('Units checked the area and the subject/vehicle is no longer there.');
  else if (lower.includes('10-15') || lower.includes('in custody')) summaryParts.push('A suspect is detained / in custody.');
  else if (lower.includes('10-23') || lower.includes('10-97') || lower.includes('on scene')) summaryParts.push('Responders have arrived on scene.');
  else if (lower.includes('10-76') || lower.includes('en route')) summaryParts.push('Units are currently traveling to the location.');
  else if (lower.includes('10-98') || (lower.includes('clear') && lower.includes('10-8'))) summaryParts.push('The call is wrapping up and units are becoming available.');
  else if (lower.includes('10-28') || lower.includes('10-27') || lower.includes('10-29')) summaryParts.push('An officer is asking dispatch to run a license, plate, or warrant check.');

  return {
    incidentCategory: cls.category,
    urgencyLevel: urgency,
    plainEnglishSummary: [translateToPlainEnglish(normalizedText), summaryParts.join(' ')].filter(Boolean).join(' '),
    decodedTermsSummary: decodedPairs.join(' · '),
    suggestedIcon: cls.icon,
  };
}

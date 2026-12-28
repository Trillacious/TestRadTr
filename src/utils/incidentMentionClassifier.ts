import type { IncidentMentionCategory } from '../types/models';

export const INCIDENT_MENTION_DISCLAIMER = 'Not a verified crime report';

export const INCIDENT_CATEGORY_LABELS: Record<IncidentMentionCategory, string> = {
  CRIME: 'Crime',
  WEAPON: 'Weapon',
  EMERGENCY: 'Emergency',
  DISTURBANCE: 'Disturbance',
  CUSTODY: 'Custody',
  TRAFFIC: 'Traffic',
  CHASE: 'Chase',
  THREAT: 'Threat',
  DEAD: 'Fatal / DOA',
};

const CATEGORY_RULES: Array<[IncidentMentionCategory, string[]]> = [
  ['DEAD', ['doa', 'dead', 'deceased', 'fatality', 'fatal', 'coroner', 'body found', 'unresponsive', 'cardiac arrest', 'cpr in progress']],
  ['WEAPON', ['gun', 'firearm', 'pistol', 'rifle', 'shotgun', 'shots fired', 'shooting', 'gsw', 'stabbing', 'knife', 'machete', 'armed', 'weapon']],
  ['THREAT', ['threat', 'threatened', 'bomb', 'hostage', 'barricaded', 'active shooter', 'lockdown', 'suicide', 'self harm']],
  ['CHASE', ['pursuit', 'chase', 'fleeing', 'running', 'foot pursuit', 'bailed out', 'spike strips', 'pit maneuver', 'high speed', 'evading']],
  ['CRIME', ['robbery', 'burglary', 'breaking and entering', 'theft', 'stolen', 'shoplifting', 'larceny', 'vandalism', 'assault', 'battery', 'fraud', 'trespassing', '211', '459', '484']],
  ['CUSTODY', ['in custody', 'arrest', 'arrested', 'detained', 'handcuffs', 'warrant', 'transporting', 'jail', 'booked', '10-15', '10-29', '10-95']],
  ['DISTURBANCE', ['disturbance', 'domestic', 'fight', 'fighting', 'argument', 'screaming', 'disorderly', 'altercation', 'intoxicated', 'drunk', '415', 'harassment', 'noise complaint']],
  ['TRAFFIC', ['traffic', 'accident', 'crash', 'wreck', 'mva', '10-50', 'collision', 'rollover', 'hit and run', 'dui', 'reckless', 'road blocked', 'lane blocked', 'traffic stop']],
  ['EMERGENCY', ['10-33', '10-99', '11-99', 'code 3', 'signal 100', 'officer needs help', 'officer down', 'structure fire', 'house fire', 'brush fire', 'smoke', 'ems', 'overdose', 'narcan', 'seizure', 'emergency']],
];

function escapeRegExp(s: string): string {
  return s.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

export function classifyIncidentMentions(text: string): {
  categories: IncidentMentionCategory[];
  matchedTerms: string[];
} {
  if (!text.trim()) return { categories: [], matchedTerms: [] };
  const lower = text.toLowerCase();
  const categories: IncidentMentionCategory[] = [];
  const matchedTerms = new Set<string>();

  for (const [category, terms] of CATEGORY_RULES) {
    let hit = false;
    for (const term of terms) {
      const regex = new RegExp(`\\b${escapeRegExp(term)}\\b`, 'i');
      if (regex.test(lower)) {
        hit = true;
        matchedTerms.add(term);
      }
    }
    if (hit) categories.push(category);
  }
  return { categories, matchedTerms: Array.from(matchedTerms) };
}

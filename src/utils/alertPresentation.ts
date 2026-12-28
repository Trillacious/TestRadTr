import type { AlertDivision, MarkerIconType } from '../types/models';

export interface AlertVisualStyle {
  division: AlertDivision;
  label: string;
  primaryColorHex: string;
  secondaryColorHex: string;
  screenTintHex: string;
  iconType: MarkerIconType;
}

const EMS_PATTERN = /\b(ems|ambulance|paramedic|paramedics|medical|medic|chest pain|overdose|unresponsive|cardiac|rescue squad)\b/i;
const DEPARTMENT_PATTERN = /\b(fire|fire department|fire rescue|firefighters?|hazmat|hazardous materials?|utility|gas leak|evacuate|evacuation|rescue)\b/i;
const POLICE_PATTERN = /\b(police|pd|sheriff|officer|officers|deputy|deputies|dispatch|dispatcher|patrol|detectives?|investigation|10-\d{1,3}|code [1-8]|bolo|apb)\b/i;

export function classifyAlertDivision(text: string, feedName = ''): AlertDivision {
  const combined = `${text} ${feedName}`.toLowerCase();
  if (EMS_PATTERN.test(combined)) return 'EMS';
  if (DEPARTMENT_PATTERN.test(combined)) return 'DEPARTMENT';
  if (POLICE_PATTERN.test(combined)) return 'POLICE';
  return 'OTHER';
}

export function styleForAlertDivision(division: AlertDivision): AlertVisualStyle {
  switch (division) {
    case 'POLICE':
      return {
        division,
        label: 'Police',
        primaryColorHex: '#4FC3F7',
        secondaryColorHex: '#FFFFFF',
        screenTintHex: '#102A4A',
        iconType: 'SHIELD',
      };
    case 'DEPARTMENT':
      return {
        division,
        label: 'Department / Fire & Rescue',
        primaryColorHex: '#FF4D5A',
        secondaryColorHex: '#FFFFFF',
        screenTintHex: '#3B1117',
        iconType: 'FIRE',
      };
    case 'EMS':
      return {
        division,
        label: 'EMS',
        primaryColorHex: '#FF8A3D',
        secondaryColorHex: '#4FC3F7',
        screenTintHex: '#251B35',
        iconType: 'MEDICAL',
      };
    default:
      return {
        division: 'OTHER',
        label: 'Public Safety',
        primaryColorHex: '#FFB300',
        secondaryColorHex: '#EBF1F8',
        screenTintHex: '#25230F',
        iconType: 'WARNING',
      };
  }
}

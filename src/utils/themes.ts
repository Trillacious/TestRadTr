import type { AppThemeId, TranscriptTextSize } from '../types/models';

export interface TrillPalette {
  id: AppThemeId;
  label: string;
  isLight: boolean;
  bg: string;
  bg2: string;
  card: string;
  card2: string;
  txt: string;
  dim: string;
  dim2: string;
  line: string;
  line2: string;
  accent: string;
  accent2: string;
  violet: string;
  warning: string;
  danger: string;
  onAccent: string;
}

export const TRILL_PALETTES: Record<AppThemeId, TrillPalette> = {
  TRILL_DARK: {
    id: 'TRILL_DARK',
    label: 'Trill Dark',
    isLight: false,
    bg: '#050505',
    bg2: '#0A0A0A',
    card: 'rgba(10, 12, 8, 0.97)',
    card2: '#050505',
    txt: '#F7F7F2',
    dim: '#C4C4B5',
    dim2: '#929387',
    line: 'rgba(250, 204, 21, 0.22)',
    line2: 'rgba(34, 197, 94, 0.38)',
    accent: '#FACC15',
    accent2: '#22C55E',
    violet: '#A3E635',
    warning: '#FACC15',
    danger: '#FB7185',
    onAccent: '#050505',
  },
  DAYLIGHT: {
    id: 'DAYLIGHT',
    label: 'Daylight',
    isLight: true,
    bg: '#F4F6F0',
    bg2: '#FFFFFF',
    card: '#FFFFFF',
    card2: '#ECEFE6',
    txt: '#10130E',
    dim: '#41473C',
    dim2: '#636A5D',
    line: 'rgba(16, 19, 14, 0.16)',
    line2: 'rgba(22, 163, 74, 0.28)',
    accent: '#CA8A04',
    accent2: '#16A34A',
    violet: '#4D7C0F',
    warning: '#D97706',
    danger: '#E11D48',
    onAccent: '#FFFFFF',
  },
  MIDNIGHT: {
    id: 'MIDNIGHT',
    label: 'Midnight',
    isLight: false,
    bg: '#070B18',
    bg2: '#0C1226',
    card: 'rgba(14, 22, 46, 0.97)',
    card2: '#090E1E',
    txt: '#F1F5F9',
    dim: '#CBD5E1',
    dim2: '#94A3B8',
    line: 'rgba(103, 232, 249, 0.22)',
    line2: 'rgba(167, 139, 250, 0.32)',
    accent: '#67E8F9',
    accent2: '#A78BFA',
    violet: '#C084FC',
    warning: '#FBBF24',
    danger: '#FB7185',
    onAccent: '#070B18',
  },
  FOREST: {
    id: 'FOREST',
    label: 'Forest',
    isLight: false,
    bg: '#07110B',
    bg2: '#0C1B12',
    card: 'rgba(13, 29, 20, 0.97)',
    card2: '#07110B',
    txt: '#ECFDF5',
    dim: '#A7F3D0',
    dim2: '#6EE7B7',
    line: 'rgba(74, 222, 128, 0.22)',
    line2: 'rgba(163, 230, 53, 0.30)',
    accent: '#4ADE80',
    accent2: '#A3E635',
    violet: '#34D399',
    warning: '#FACC15',
    danger: '#FB7185',
    onAccent: '#07110B',
  },
  AMBER: {
    id: 'AMBER',
    label: 'Amber',
    isLight: false,
    bg: '#0C0902',
    bg2: '#171105',
    card: 'rgba(25, 19, 6, 0.97)',
    card2: '#0C0902',
    txt: '#FFFBEB',
    dim: '#FDE68A',
    dim2: '#D6B96E',
    line: 'rgba(251, 191, 36, 0.24)',
    line2: 'rgba(249, 115, 22, 0.32)',
    accent: '#FBBF24',
    accent2: '#F97316',
    violet: '#FCD34D',
    warning: '#FBBF24',
    danger: '#FB7185',
    onAccent: '#0C0902',
  },
  OCEAN: {
    id: 'OCEAN',
    label: 'Ocean',
    isLight: false,
    bg: '#04121C',
    bg2: '#082030',
    card: 'rgba(8, 33, 50, 0.97)',
    card2: '#04121C',
    txt: '#ECFEFF',
    dim: '#A5F3FC',
    dim2: '#67C4D4',
    line: 'rgba(34, 211, 238, 0.22)',
    line2: 'rgba(52, 211, 153, 0.30)',
    accent: '#22D3EE',
    accent2: '#34D399',
    violet: '#38BDF8',
    warning: '#FBBF24',
    danger: '#FB7185',
    onAccent: '#04121C',
  },
  MONO: {
    id: 'MONO',
    label: 'Mono',
    isLight: false,
    bg: '#000000',
    bg2: '#0D0D0D',
    card: '#0A0A0A',
    card2: '#000000',
    txt: '#FFFFFF',
    dim: '#D4D4D4',
    dim2: '#A3A3A3',
    line: 'rgba(255, 255, 255, 0.30)',
    line2: 'rgba(255, 255, 255, 0.50)',
    accent: '#FFFFFF',
    accent2: '#D4D4D4',
    violet: '#E5E5E5',
    warning: '#FFFFFF',
    danger: '#FB7185',
    onAccent: '#000000',
  },
};

export const THEME_LIST: TrillPalette[] = Object.values(TRILL_PALETTES);

export const TEXT_SIZE_PX: Record<TranscriptTextSize, { label: string; px: number }> = {
  SMALL: { label: 'Small', px: 13 },
  MEDIUM: { label: 'Medium', px: 15 },
  LARGE: { label: 'Large', px: 18 },
  XL: { label: 'XL', px: 21 },
  XXL: { label: '2XL', px: 24 },
  XXXL: { label: '3XL', px: 28 },
};

export function applyThemeToDocument(themeId: AppThemeId): void {
  const palette = TRILL_PALETTES[themeId] ?? TRILL_PALETTES.TRILL_DARK;
  const root = document.documentElement;
  root.style.setProperty('--bg', palette.bg);
  root.style.setProperty('--bg2', palette.bg2);
  root.style.setProperty('--card', palette.card);
  root.style.setProperty('--card2', palette.card2);
  root.style.setProperty('--txt', palette.txt);
  root.style.setProperty('--dim', palette.dim);
  root.style.setProperty('--dim2', palette.dim2);
  root.style.setProperty('--line', palette.line);
  root.style.setProperty('--line2', palette.line2);
  root.style.setProperty('--accent', palette.accent);
  root.style.setProperty('--accent2', palette.accent2);
  root.style.setProperty('--violet', palette.violet);
  root.style.setProperty('--warning', palette.warning);
  root.style.setProperty('--danger', palette.danger);
  root.style.setProperty('--on-accent', palette.onAccent);

  if (palette.isLight) {
    root.classList.remove('dark');
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', palette.bg);
  } else {
    root.classList.add('dark');
    document.querySelector('meta[name="theme-color"]')?.setAttribute('content', palette.bg);
  }
}

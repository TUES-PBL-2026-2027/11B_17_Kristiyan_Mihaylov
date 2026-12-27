import { useWindowDimensions } from 'react-native';

export const colors = {
  background: '#F3F7FF',
  surface: '#FFFFFF',
  sunken: '#E8F0FF',
  ink: '#0B1C3F',
  muted: '#54658A',
  line: '#D5E1F7',
  primary: '#1356E0',
  primaryPressed: '#0D42B3',
  primarySoft: '#E1ECFF',
  sky: '#8DB9FF',
  bright: '#2E7BFF',
  deep: '#0A2C74',
  night: '#071C4D',
  onDark: '#D3E3FF',
  danger: '#B4232C',
  dangerSoft: '#FDE8EA',
} as const;

export const gradients = {
  hero: ['#0A2C74', '#1356E0', '#2E7BFF'],
  icon: ['#3D87FF', '#1356E0'],
  night: ['#071C4D', '#0F3D9E'],
} as const;

export const fonts = {
  medium: 'Manrope_500Medium',
  semibold: 'Manrope_600SemiBold',
  bold: 'Manrope_700Bold',
  heavy: 'Manrope_800ExtraBold',
} as const;

export const radius = { small: 10, medium: 14, large: 20, pill: 999 } as const;

export const shadows = {
  card: '0px 1px 2px rgba(11, 28, 63, 0.05), 0px 8px 24px rgba(19, 86, 224, 0.08)',
  raised: '0px 2px 6px rgba(11, 28, 63, 0.08), 0px 18px 44px rgba(19, 86, 224, 0.18)',
  button: '0px 6px 16px rgba(19, 86, 224, 0.28)',
} as const;

export const contentWidth = { narrow: 680, wide: 1120 } as const;

export const useIsWide = () => useWindowDimensions().width >= 900;

/** The same values as theme.css, for the phone, which has no CSS. */
export const color = {
  // Text, lines and neutral grounds
  ink: '#0C1222',
  ink2: '#3D465A',
  mute: '#5D667A',
  off: '#8A92A3',
  ctl: '#AEB6C4',
  edge: '#CDD3DD',
  wait: '#CFD6E2',
  track: '#DDE2EA',
  line: '#E1E5EB',
  well: '#E9ECF2',
  ground: '#F3F4F7',

  // Main blue: buttons, links, the selected thing and "you"
  ti: '#1B36DC',
  tiHover: '#1830C2',
  tiPress: '#152AAC',
  tiDark: '#12239A',
  tiSoft: '#EDF0FE',
  tiMid: '#8C9BEA',
  tiBright: '#7E92FF',
  tiPale: '#AFBDFF',

  // Dark sections
  navy: '#0B1233',
  navy2: '#151E47',
  inkHover: '#1E2638',
  inkPress: '#2D3649',

  // Waiting for this person
  sun: '#F2A700',
  sunSoft: '#FFF3D6',
  sunDark: '#7A4B00',
  sunBright: '#FFC24A',

  // Done, active
  mint: '#0C7C59',
  mintSoft: '#E3F4EC',
  mintDark: '#075A40',

  // Error, no way back
  tom: '#C2321B',
  tomHover: '#AB2C18',
  tomPress: '#932515',
  tomSoft: '#FCEBE7',
  tomDark: '#9C2412',
  tomBright: '#FF8B77',
  tomLine: '#EBC2BA',

  // Behind a dialog
  scrim: 'rgba(11, 18, 51, 0.58)',
} as const;

/** One file per weight, in assets/fonts/telefon of the design package. */
export const font = {
  normal: 'Geologica-Regular',
  medium: 'Geologica-Medium',
  semibold: 'Geologica-SemiBold',
  bold: 'Geologica-Bold',
} as const;

export const text = {
  micro: { fontSize: 11, lineHeight: 16.5, letterSpacing: -0.09 },
  tag: { fontSize: 12, lineHeight: 18, letterSpacing: -0.1 },
  note: { fontSize: 13, lineHeight: 19.5, letterSpacing: -0.1 },
  small: { fontSize: 14, lineHeight: 21, letterSpacing: -0.11 },
  ui: { fontSize: 15, lineHeight: 22.5, letterSpacing: -0.12 },
  body: { fontSize: 16, lineHeight: 24, letterSpacing: -0.13 },
  lead: { fontSize: 18, lineHeight: 27, letterSpacing: -0.14 },
  title: { fontSize: 20, lineHeight: 30, letterSpacing: -0.16 },
  headline: { fontSize: 24, lineHeight: 36, letterSpacing: -0.19 },
} as const;

/** Always with font.semibold. */
export const heading = {
  24: { fontSize: 24, lineHeight: 30, letterSpacing: -0.82 },
  28: { fontSize: 28, lineHeight: 33.6, letterSpacing: -1.01 },
  32: { fontSize: 32, lineHeight: 36.8, letterSpacing: -1.22 },
  40: { fontSize: 40, lineHeight: 44.8, letterSpacing: -1.68 },
  48: { fontSize: 48, lineHeight: 52.8, letterSpacing: -2.21 },
  56: { fontSize: 56, lineHeight: 59.92, letterSpacing: -2.69 },
  64: { fontSize: 64, lineHeight: 66.56, letterSpacing: -3.07 },
} as const;

export const radius = {
  xs: 4,
  sm: 6,
  md: 8,
  lg: 10,
  xl: 12,
  '2xl': 14,
  '3xl': 18,
  '4xl': 24,
} as const;

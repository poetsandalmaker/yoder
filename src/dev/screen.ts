export type ScreenFit = { mode: 'fill' } | { mode: 'device'; w: number; h: number };

export const screenPresets: { label: string; fit: ScreenFit }[] = [
  { label: 'fill window', fit: { mode: 'fill' } },
  { label: '1024 × 600', fit: { mode: 'device', w: 1024, h: 600 } },
  { label: '1280 × 720', fit: { mode: 'device', w: 1280, h: 720 } },
  { label: '1920 × 720', fit: { mode: 'device', w: 1920, h: 720 } },
  { label: '2400 × 1080', fit: { mode: 'device', w: 2400, h: 1080 } },
];

/** `?screen=fill` or `?screen=1280x480` */
export function parseScreen(value: string | null): ScreenFit {
  if (!value || value === 'fill') return { mode: 'fill' };
  const match = /^(\d{2,5})x(\d{2,5})$/i.exec(value);
  if (!match) return { mode: 'fill' };
  return { mode: 'device', w: Number(match[1]), h: Number(match[2]) };
}

export const sameFit = (a: ScreenFit, b: ScreenFit) =>
  a.mode === b.mode && (a.mode === 'fill' || (a.w === (b as { w: number }).w && a.h === (b as { h: number }).h));

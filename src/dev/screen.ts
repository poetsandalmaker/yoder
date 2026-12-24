export type ScreenFit = { mode: 'fill' } | { mode: 'device'; w: number; h: number };

/** The head unit this launcher is being designed for. */
export const HEAD_UNIT: ScreenFit = { mode: 'device', w: 1024, h: 600 };

export const screenPresets: { label: string; fit: ScreenFit }[] = [
  { label: '1024 × 600 (head unit)', fit: HEAD_UNIT },
  { label: '1280 × 720', fit: { mode: 'device', w: 1280, h: 720 } },
  { label: '1920 × 720', fit: { mode: 'device', w: 1920, h: 720 } },
  { label: '2400 × 1080', fit: { mode: 'device', w: 2400, h: 1080 } },
  { label: 'fill window (no bezel)', fit: { mode: 'fill' } },
];

/** `?screen=fill` or `?screen=1280x480`; anything unset or invalid is the head unit. */
export function parseScreen(value: string | null): ScreenFit {
  if (value === 'fill') return { mode: 'fill' };
  const match = value ? /^(\d{2,5})x(\d{2,5})$/i.exec(value) : null;
  if (!match) return HEAD_UNIT;
  return { mode: 'device', w: Number(match[1]), h: Number(match[2]) };
}

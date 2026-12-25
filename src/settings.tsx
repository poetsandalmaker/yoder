import { createContext, useContext, useEffect, useLayoutEffect, useMemo, useState } from 'react';
import { detectLang, dicts, isLang, type Dict, type Lang } from './i18n';

/*
  The two global settings, in one place because they are the same kind of thing: a value every
  screen reads when it draws, never a value baked in when a screen was built. Flip either and the
  next frame follows.
*/

export type Units = 'km-l' | 'l-100km' | 'mpg-us' | 'mpg-imp';
export const unitIds: Units[] = ['km-l', 'l-100km', 'mpg-us', 'mpg-imp'];

export function isUnits(value: string | null): value is Units {
  return unitIds.some((id) => id === value);
}

export type Settings = {
  lang: Lang;
  setLang: (lang: Lang) => void;
  units: Units;
  setUnits: (units: Units) => void;
  /** false means every transition lands at once instead of travelling */
  motion: boolean;
  setMotion: (on: boolean) => void;
};

const SettingsContext = createContext<Settings | null>(null);

export function useSettings(): Settings {
  const settings = useContext(SettingsContext);
  if (!settings) throw new Error('useSettings outside its provider');
  return settings;
}

export function useT(): Dict {
  return dicts[useSettings().lang];
}

export function useLang(): Lang {
  return useSettings().lang;
}

/** the eco widget's readout in the chosen units: the figures are the mockup's, the units are real */
export function ecoReadout(units: Units, t: Dict) {
  const { miles, km } = t.widgets.eco;
  switch (units) {
    case 'km-l':
      return { economy: { value: '11.1', unit: 'km/L' }, range: { value: '602', unit: km } };
    case 'l-100km':
      return { economy: { value: '9.0', unit: 'L/100km' }, range: { value: '602', unit: km } };
    case 'mpg-imp':
      return { economy: { value: '31.4', unit: 'MPG' }, range: { value: '374', unit: miles } };
    default:
      return { economy: { value: '26.1', unit: 'MPG' }, range: { value: '374', unit: miles } };
  }
}

/**
 * Owns both settings, starts them from the URL then the device, and keeps three things in step:
 * the URL (so a reload keeps the language), the root element's `data-motion` (which is how CSS
 * learns to stop), and `<html lang>` for anything that asks the document.
 */
export function useSettingsState(): Settings {
  const params = useMemo(() => new URLSearchParams(window.location.search), []);

  const [lang, setLang] = useState<Lang>(() => {
    const fromUrl = params.get('lang');
    return isLang(fromUrl) ? fromUrl : detectLang();
  });
  const [units, setUnits] = useState<Units>(() => {
    const fromUrl = params.get('units');
    return isUnits(fromUrl) ? fromUrl : 'mpg-us';
  });
  const [motion, setMotion] = useState(() => params.get('motion') !== '0');

  useLayoutEffect(() => {
    const root = document.documentElement;
    root.dataset.motion = motion ? 'on' : 'off';
    root.lang = lang;
  }, [motion, lang]);

  useEffect(() => {
    const url = new URL(window.location.href);
    url.searchParams.set('lang', lang);
    url.searchParams.set('units', units);
    url.searchParams.set('motion', motion ? '1' : '0');
    window.history.replaceState(null, '', url);
  }, [lang, units, motion]);

  return useMemo(
    () => ({ lang, setLang, units, setUnits, motion, setMotion }),
    [lang, units, motion],
  );
}

export { SettingsContext };

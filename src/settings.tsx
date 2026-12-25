import { createContext, useCallback, useContext, useEffect, useLayoutEffect, useMemo, useState } from 'react';
import { applyFontFile, applyFontUrl, clearFontFile } from './font';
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
  /** the loaded face's display name, empty while the bundled font is in use */
  font: string;
  loadFont: (file: File) => Promise<void>;
  resetFont: () => void;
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

/**
 * The eco widget's readout in the chosen units. Figures stay numbers: the decimal separator is a
 * locale decision (fr-CA writes 9,0 where es-MX writes 9.0), so it belongs to the formatter, not
 * to the string.
 */
export function ecoReadout(units: Units, t: Dict) {
  const { miles, km } = t.widgets.eco;
  switch (units) {
    case 'km-l':
      return {
        economy: { value: 11.1, unit: 'km/L', digits: 1 },
        range: { value: 602, unit: km, digits: 0 },
      };
    case 'l-100km':
      return {
        economy: { value: 9, unit: 'L/100km', digits: 1 },
        range: { value: 602, unit: km, digits: 0 },
      };
    case 'mpg-imp':
      return {
        economy: { value: 31.4, unit: 'MPG', digits: 1 },
        range: { value: 374, unit: miles, digits: 0 },
      };
    default:
      return {
        economy: { value: 26.1, unit: 'MPG', digits: 1 },
        range: { value: 374, unit: miles, digits: 0 },
      };
  }
}

/** figures are formatted for the locale, never concatenated into a sentence */
export function formatNumber(value: number, lang: Lang, digits: number): string {
  return new Intl.NumberFormat(lang, {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits,
  }).format(value);
}

/** Canada reads L/100 km, Mexico reads km/L, the US reads MPG: units are part of the locale */
export function defaultUnits(lang: Lang): Units {
  if (lang === 'fr-CA') return 'l-100km';
  if (lang === 'es-MX') return 'km-l';
  return 'mpg-us';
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
    if (isUnits(fromUrl)) return fromUrl;
    const chosen = params.get('lang');
    return defaultUnits(isLang(chosen) ? chosen : detectLang());
  });
  const [motion, setMotion] = useState(() => params.get('motion') !== '0');
  const [font, setFont] = useState('');

  const loadFont = useCallback(async (file: File) => {
    setFont(await applyFontFile(file));
  }, []);

  const resetFont = useCallback(() => {
    clearFontFile();
    setFont('');
  }, []);

  /* ?font=<url> tries a candidate face without downloading it first */
  useEffect(() => {
    const url = params.get('font');
    if (!url) return;
    applyFontUrl(url).then(setFont).catch(() => setFont(''));
  }, [params]);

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
    () => ({ lang, setLang, units, setUnits, motion, setMotion, font, loadFont, resetFont }),
    [lang, units, motion, font, loadFont, resetFont],
  );
}

export { SettingsContext };

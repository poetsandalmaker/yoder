import { en, type Dict } from './en';
import { fr } from './fr';
import { es } from './es';

export type { Dict };
export type Lang = 'en' | 'fr' | 'es';

export const langs: Lang[] = ['en', 'fr', 'es'];
export const dicts: Record<Lang, Dict> = { en, fr, es };

export function isLang(value: string | null): value is Lang {
  return value === 'en' || value === 'fr' || value === 'es';
}

/**
 * The device's language when we speak it, English when we do not. There is no "follow system"
 * setting to switch off later: this is the starting point, and picking a language overrides it.
 */
export function detectLang(): Lang {
  const tag = (typeof navigator === 'undefined' ? 'en' : navigator.language).slice(0, 2).toLowerCase();
  return tag === 'fr' || tag === 'es' ? tag : 'en';
}

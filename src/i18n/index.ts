import { enUS, type Dict } from './en-US';
import { frCA } from './fr-CA';
import { esMX } from './es-MX';

export type { Dict };
export type Lang = 'en-US' | 'fr-CA' | 'es-MX';

export const langs: Lang[] = ['en-US', 'fr-CA', 'es-MX'];

export const dicts: Record<Lang, Dict> = { 'en-US': enUS, 'fr-CA': frCA, 'es-MX': esMX };

export function isLang(value: string | null): value is Lang {
  return value === 'en-US' || value === 'fr-CA' || value === 'es-MX';
}

/**
 * The device's language when we speak it, English when we do not. Any French device gets
 * Canadian French and any Spanish device gets Mexican Spanish: those are the variants we ship,
 * and a French-reading driver is better served by one of them than by English.
 */
export function detectLang(): Lang {
  const tag = (typeof navigator === 'undefined' ? 'en' : navigator.language).toLowerCase();
  if (tag.startsWith('fr')) return 'fr-CA';
  if (tag.startsWith('es')) return 'es-MX';
  return 'en-US';
}

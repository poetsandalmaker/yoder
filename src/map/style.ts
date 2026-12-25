import type { StyleSpecification } from 'maplibre-gl';
import bright from './styles/bright.json';

/** OpenFreeMap serves the planet free of charge; a local archive overrides this. */
export const HOSTED_TILES = 'https://tiles.openfreemap.org/planet';

const ATTRIBUTION =
  '<a href="https://openfreemap.org/" target="_blank" rel="noreferrer">OpenFreeMap</a> · ' +
  '<a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noreferrer">© OpenStreetMap contributors</a>';

export type StyleOptions = {
  night: boolean;
  /** a .pmtiles archive, local or remote; null means the hosted tile server */
  tiles: string | null;
};

export function buildStyle({ night, tiles }: StyleOptions): StyleSpecification {
  const style = structuredClone(bright) as any;

  if (tiles) {
    style.sources.openmaptiles = {
      type: 'vector',
      url: `pmtiles://${tiles}`,
      attribution: ATTRIBUTION,
    };
  } else {
    style.sources.openmaptiles.url = HOSTED_TILES;
    style.sources.openmaptiles.attribution = ATTRIBUTION;
  }

  // buildings are flat fills in Bright; the extrusion rides in the same slot, hidden until 3D
  const at = style.layers.findIndex((layer: any) => layer.id === 'building-top') + 1;
  style.layers.splice(at, 0, extrusion(night));

  if (night) darken(style);
  return style as StyleSpecification;
}

function extrusion(night: boolean) {
  return {
    id: 'building-3d',
    type: 'fill-extrusion',
    source: 'openmaptiles',
    'source-layer': 'building',
    minzoom: 14,
    filter: ['!=', ['get', 'hide_3d'], true],
    layout: { visibility: 'none' },
    paint: {
      'fill-extrusion-color': night ? '#232a37' : '#e3dbd1',
      'fill-extrusion-height': ['coalesce', ['get', 'render_height'], 0],
      'fill-extrusion-base': ['coalesce', ['get', 'render_min_height'], 0],
      'fill-extrusion-opacity': 0.9,
    },
  };
}

/*
  Night is a transformation, not a second style, so the two never drift apart. Luminance order is
  kept: a casing stays darker than the road it wraps, a park stays greener than the land beside
  it. Only the range is compressed into the dark band. Text inverts instead, because ink that sat
  dark on light has to sit light on dark, and its halo becomes the shadow it was.
*/
const SURFACE = { lo: 0.06, hi: 0.3, gamma: 2.2 };
const INK = { lo: 0.58, hi: 0.96 };

function darken(style: any) {
  for (const layer of style.layers) {
    if (layer.paint) layer.paint = walk(layer.paint, '');
  }
}

function walk(node: any, key: string): any {
  if (typeof node === 'string') return isColor(node) ? nightColor(node, key) : node;
  if (Array.isArray(node)) return node.map((value) => walk(value, key));
  if (node && typeof node === 'object') {
    const out: any = {};
    for (const name of Object.keys(node)) out[name] = walk(node[name], name);
    return out;
  }
  return node;
}

const HEX = /^#([0-9a-f]{3}|[0-9a-f]{6})$/i;
const isColor = (value: string) => HEX.test(value) || /^rgba?\(/i.test(value);

function nightColor(color: string, key: string): string {
  const { h, s, l } = toHsl(color);
  const hue = s < 0.12 ? 222 : h;
  const sat = Math.min(s * 0.6, 0.45);

  if (/halo/.test(key)) return toHex(hue, sat * 0.5, 0.05 + l * 0.07);
  if (/text-color|icon-color/.test(key)) return toHex(hue, sat * 0.5, INK.lo + l * (INK.hi - INK.lo));

  const level = SURFACE.lo + Math.pow(l, SURFACE.gamma) * (SURFACE.hi - SURFACE.lo);
  return toHex(hue, sat, level);
}

function toHsl(color: string): { h: number; s: number; l: number } {
  let r = 0;
  let g = 0;
  let b = 0;

  if (color[0] === '#') {
    const hex = color.length === 4 ? color.slice(1).replace(/./g, (c) => c + c) : color.slice(1);
    const n = parseInt(hex, 16);
    r = ((n >> 16) & 255) / 255;
    g = ((n >> 8) & 255) / 255;
    b = (n & 255) / 255;
  } else {
    const [r8, g8, b8] = color.replace(/[^\d.,]/g, '').split(',').map(Number);
    r = (r8 || 0) / 255;
    g = (g8 || 0) / 255;
    b = (b8 || 0) / 255;
  }

  const max = Math.max(r, g, b);
  const min = Math.min(r, g, b);
  const l = (max + min) / 2;
  if (max === min) return { h: 0, s: 0, l };

  const d = max - min;
  const s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
  let h = 0;
  if (max === r) h = ((g - b) / d + (g < b ? 6 : 0)) / 6;
  else if (max === g) h = ((b - r) / d + 2) / 6;
  else h = ((r - g) / d + 4) / 6;

  return { h: h * 360, s, l };
}

function toHex(h: number, s: number, l: number): string {
  const hue = ((h % 360) + 360) % 360;
  const sat = Math.min(Math.max(s, 0), 1);
  const lit = Math.min(Math.max(l, 0), 1);

  const c = (1 - Math.abs(2 * lit - 1)) * sat;
  const x = c * (1 - Math.abs(((hue / 60) % 2) - 1));
  const m = lit - c / 2;
  const [r, g, b] =
    hue < 60 ? [c, x, 0] : hue < 120 ? [x, c, 0] : hue < 180 ? [0, c, x]
    : hue < 240 ? [0, x, c] : hue < 300 ? [x, 0, c] : [c, 0, x];

  const channel = (v: number) =>
    Math.round((v + m) * 255)
      .toString(16)
      .padStart(2, '0');
  return `#${channel(r)}${channel(g)}${channel(b)}`;
}

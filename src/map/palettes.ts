export type MapPalette = {
  land: string;
  landAlt: string;
  building: string;
  park: string;
  roadFill: string;
  roadCasing: string;
  majorFill: string;
  majorCasing: string;
  highwayFill: string;
  highwayCasing: string;
  highwayTraffic: string;
  water: string;
  waterEdge: string;
  label: string;
  labelHalo: string;
  reticle: string;
};

export const palettes: Record<'day' | 'night', MapPalette> = {
  day: {
    land: '#e1e5eb',
    landAlt: '#dbe0e8',
    building: '#ced4df',
    park: '#cfe0c9',
    roadFill: '#fdfdff',
    roadCasing: '#c1c8d5',
    majorFill: '#ffffff',
    majorCasing: '#b7c0cf',
    highwayFill: '#f7dcae',
    highwayCasing: '#dcb47a',
    highwayTraffic: 'rgba(212, 82, 72, 0.85)',
    water: '#b3cde3',
    waterEdge: '#9fbcd5',
    label: '#5c6572',
    labelHalo: 'rgba(255, 255, 255, 0.85)',
    reticle: 'rgba(28, 34, 44, 0.9)',
  },
  night: {
    land: '#0d1219',
    landAlt: '#111823',
    building: '#19212f',
    park: '#182015',
    roadFill: '#222b39',
    roadCasing: '#0a0e14',
    majorFill: '#2a3545',
    majorCasing: '#080b10',
    highwayFill: '#332f2a',
    highwayCasing: '#131215',
    highwayTraffic: 'rgba(198, 70, 60, 0.8)',
    water: '#121b28',
    waterEdge: '#1a2434',
    label: '#8e9db2',
    labelHalo: 'rgba(6, 9, 14, 0.85)',
    reticle: 'rgba(233, 238, 248, 0.92)',
  },
};

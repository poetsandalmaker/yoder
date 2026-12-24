import type { ComponentType } from 'react';
import { AudioWidget } from './AudioWidget';
import { ClockWidget } from './ClockWidget';
import { EcoWidget } from './EcoWidget';
import { NaviWidget } from './NaviWidget';
import { PhoneWidget } from './PhoneWidget';
import { WeatherWidget } from './WeatherWidget';

export type WidgetId = 'clock' | 'phone' | 'eco' | 'audio' | 'weather' | 'navi';

export type WidgetProps = {
  side?: 'left' | 'right';
  onExpand?: () => void;
};

export type WidgetEntry = {
  label: string;
  /** true = the tile is a window onto the map rather than a filled card */
  bare?: boolean;
  component: ComponentType<WidgetProps>;
};

export const widgetRegistry: Record<WidgetId, WidgetEntry> = {
  clock: { label: 'Clock', component: ClockWidget },
  phone: { label: 'Phone', component: PhoneWidget },
  eco: { label: 'Eco', component: EcoWidget },
  audio: { label: 'Audio', component: AudioWidget },
  weather: { label: 'Weather', component: WeatherWidget },
  navi: { label: 'Navi', bare: true, component: NaviWidget },
};

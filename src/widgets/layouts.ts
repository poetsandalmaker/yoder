import type { WidgetId } from './registry';

export type Slot = {
  id: WidgetId;
  /** CSS grid-area: row-start / col-start / row-end / col-end */
  area: string;
  side: 'left' | 'right';
};

export type LayoutId = 'clock-eco' | 'navi' | 'phone';

export const layouts: Record<LayoutId, { label: string; slots: Slot[] }> = {
  'clock-eco': {
    label: 'Clock / phone / eco',
    slots: [
      { id: 'clock', area: '1 / 1 / 3 / 2', side: 'left' },
      { id: 'phone', area: '1 / 2 / 2 / 3', side: 'right' },
      { id: 'eco', area: '2 / 2 / 3 / 3', side: 'right' },
    ],
  },
  navi: {
    label: 'Navi / audio / weather',
    slots: [
      { id: 'audio', area: '1 / 1 / 2 / 2', side: 'left' },
      { id: 'weather', area: '2 / 1 / 3 / 2', side: 'left' },
      { id: 'navi', area: '1 / 2 / 3 / 3', side: 'right' },
    ],
  },
  phone: {
    label: 'Phone / audio / eco',
    slots: [
      { id: 'phone', area: '1 / 1 / 3 / 2', side: 'left' },
      { id: 'audio', area: '1 / 2 / 2 / 3', side: 'right' },
      { id: 'eco', area: '2 / 2 / 3 / 3', side: 'right' },
    ],
  },
};

export const layoutIds = Object.keys(layouts) as LayoutId[];

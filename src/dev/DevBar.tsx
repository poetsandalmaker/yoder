import { useState } from 'react';
import type { View } from '../App';
import { layoutIds, layouts, type LayoutId } from '../widgets/layouts';
import { screenPresets, type ScreenFit } from './screen';
import './DevBar.css';

type Props = {
  view: View;
  onView: (view: View) => void;
  layout: LayoutId;
  onLayout: (layout: LayoutId) => void;
  mode: 'day' | 'night';
  onMode: (mode: 'day' | 'night') => void;
  following: boolean;
  onRecenter: () => void;
  screen: ScreenFit;
  onScreen: (screen: ScreenFit) => void;
  font: string;
  onFont: (file: File) => Promise<void>;
  onResetFont: () => void;
};

const fitValue = (fit: ScreenFit) => (fit.mode === 'fill' ? 'fill' : `${fit.w}x${fit.h}`);

const parseValue = (value: string): ScreenFit => {
  if (value === 'fill') return { mode: 'fill' };
  const [w, h] = value.split('x').map(Number);
  return w > 0 && h > 0 ? { mode: 'device', w, h } : { mode: 'fill' };
};

export function DevBar({
  view,
  onView,
  layout,
  onLayout,
  mode,
  onMode,
  following,
  onRecenter,
  screen,
  onScreen,
  font,
  onFont,
  onResetFont,
}: Props) {
  const [fontError, setFontError] = useState(false);
  const screenValue = fitValue(screen);

  const pickFont = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    try {
      await onFont(file);
      setFontError(false);
    } catch {
      setFontError(true);
    }
  };
  const isPreset = screenPresets.some((preset) => fitValue(preset.fit) === screenValue);

  return (
    <div className="devbar">
      <div className="devbar__group">
        <span className="devbar__label">view</span>
        <button type="button" className={view === 'home' ? 'is-on' : ''} onClick={() => onView('home')}>
          home
        </button>
        <button type="button" className={view === 'menu' ? 'is-on' : ''} onClick={() => onView('menu')}>
          menu
        </button>
        <button type="button" className={view === 'setup' ? 'is-on' : ''} onClick={() => onView('setup')}>
          setup
        </button>
        <button type="button" className={view === 'map' ? 'is-on' : ''} onClick={() => onView('map')}>
          map
        </button>
      </div>

      <div className="devbar__group">
        <span className="devbar__label">widgets</span>
        <select value={layout} onChange={(e) => onLayout(e.target.value as LayoutId)}>
          {layoutIds.map((id) => (
            <option key={id} value={id}>
              {layouts[id].label}
            </option>
          ))}
        </select>
      </div>

      <div className="devbar__group">
        <span className="devbar__label">map</span>
        <button type="button" className={mode === 'day' ? 'is-on' : ''} onClick={() => onMode('day')}>
          day
        </button>
        <button type="button" className={mode === 'night' ? 'is-on' : ''} onClick={() => onMode('night')}>
          night
        </button>
        <button
          type="button"
          onClick={() => {
            const c = document.querySelector('.maplibregl-canvas') as HTMLElement | null;
            if (!c) return;
            const r = c.getBoundingClientRect();
            const base = {
              bubbles: true,
              pointerId: 1,
              pointerType: 'mouse',
              button: 0,
              isPrimary: true,
              clientX: r.left + r.width / 2,
              clientY: r.top + r.height / 2,
            };
            c.dispatchEvent(new PointerEvent('pointerdown', base));
            c.dispatchEvent(new PointerEvent('pointermove', { ...base, clientX: base.clientX + 140 }));
            c.dispatchEvent(new PointerEvent('pointerup', { ...base, clientX: base.clientX + 140 }));
          }}
        >
          pan
        </button>
        <button type="button" onClick={onRecenter} title="Resume following the vehicle">
          {following ? 'following' : 'recenter'}
        </button>
      </div>

      <div className="devbar__group">
        <button
          type="button"
          onClick={() => window.location.reload()}
          title="Reload the mockup. Pull down on the page does the same."
        >
          reload
        </button>
      </div>

      <div className="devbar__group">
        <span className="devbar__label">font</span>
        <label
          className="devbar__file"
          data-error={fontError}
          title="Use a font file from this device as the interface font"
        >
          {fontError ? 'unreadable' : font || 'default'}
          <input type="file" accept=".ttf,.otf,.woff,.woff2,.ttc" onChange={pickFont} />
        </label>
        {font && (
          <button type="button" onClick={onResetFont}>
            reset
          </button>
        )}
      </div>

      <div className="devbar__group">
        <span className="devbar__label">screen</span>
        <select value={screenValue} onChange={(e) => onScreen(parseValue(e.target.value))}>
          {!isPreset && <option value={screenValue}>{screenValue.replace('x', ' × ')}</option>}
          {screenPresets.map((preset) => {
            const value = fitValue(preset.fit);
            return (
              <option key={value} value={value}>
                {preset.label}
              </option>
            );
          })}
        </select>
      </div>
    </div>
  );
}

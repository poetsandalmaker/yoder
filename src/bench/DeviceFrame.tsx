import type { ReactNode } from 'react';
import { HouseIcon } from '../components/icons';
import './bench.css';

type Chrome = { pad: number; chin: number; key: number };

const clamp = (v: number, min: number, max: number) => Math.round(Math.min(max, Math.max(min, v)));

/**
 * Bezel furniture lives in screen pixels, not design pixels: it has to stay
 * tappable when the unit is small (a phone in portrait), so only the screen
 * inside it is scaled.
 */
export function unitChrome(area: { w: number; h: number }): Chrome {
  const chin = clamp(area.w * 0.05, 46, 76);
  return {
    pad: clamp(area.w * 0.012, 10, 22),
    chin,
    key: clamp(chin * 0.7, 38, 46),
  };
}

export function fitScale(width: number, height: number, area: { w: number; h: number }, chrome: Chrome) {
  const availW = area.w - chrome.pad * 2;
  const availH = area.h - chrome.pad - chrome.chin;
  if (availW <= 0 || availH <= 0) return 0;
  return Math.min(availW / width, availH / height);
}

type Props = {
  width: number;
  height: number;
  scale: number;
  chrome: Chrome;
  onHome: () => void;
  children: ReactNode;
};

export function DeviceFrame({ width, height, scale, chrome, onHome, children }: Props) {
  const glassW = Math.round(width * scale);
  const glassH = Math.round(height * scale);

  return (
    <div className="rig" style={{ width: glassW + chrome.pad * 2, height: glassH + chrome.pad + chrome.chin }}>
      <div
        className="rig__glass"
        style={{ left: chrome.pad, top: chrome.pad, width: glassW, height: glassH }}
      >
        <div className="rig__scaler" style={{ width, height, transform: `scale(${scale})` }}>
          {children}
        </div>
      </div>

      <div className="rig__chin" style={{ height: chrome.chin, paddingLeft: chrome.pad }}>
        <button
          type="button"
          className="rig__key"
          style={{ width: chrome.key, height: chrome.key }}
          onClick={onHome}
          aria-label="Home"
        >
          <HouseIcon />
        </button>
        <span className="rig__key-label">HOME</span>
      </div>
    </div>
  );
}

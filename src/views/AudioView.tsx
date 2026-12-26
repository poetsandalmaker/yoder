import type { ReactNode } from 'react';
import { AuxIcon, CarPlayIcon, MusicIcon, RadioIcon, UsbIcon } from '../components/icons';
import { useT } from '../settings';
import './AudioView.css';

/**
 * Audio opens the same split view as Setup: a rail of categories on the left, the panel beside
 * it. Source is the only category so far, and its panel is a grid of sources rather than rows —
 * three across, square, the menu's tile language at the panel's scale.
 *
 * The names are not translated: AM, FM and USB are acronyms and Android Auto and CarPlay are
 * brands, which this project never translates. Only the rail's own label is in the dictionary.
 */
type Source = { id: string; label: string; icon: ReactNode };

// AM and FM share a glyph until the reference photos land; they are the one pair that needs
// telling apart, so they are the first thing to fix when the real artwork arrives.
const sources: Source[] = [
  { id: 'am', label: 'AM', icon: <RadioIcon /> },
  { id: 'fm', label: 'FM', icon: <RadioIcon /> },
  { id: 'carplay', label: 'Android Auto / CarPlay', icon: <CarPlayIcon /> },
  { id: 'usb', label: 'USB', icon: <UsbIcon /> },
  { id: 'aux', label: 'AUX', icon: <AuxIcon /> },
];

export function AudioView() {
  const t = useT();

  return (
    <div className="setup audio-view">
      <div className="setup__split">
        <nav className="setup__list audio-view__rail" aria-label={t.nav.audio}>
          <button type="button" className="setup-item is-on" aria-current="true">
            <span className="setup-item__art">
              <MusicIcon />
            </span>
            <span className="setup-item__label">{t.audio.source}</span>
          </button>
        </nav>

        <div className="setup__panel audio-view__panel">
          <div className="audio-grid">
            {sources.map(({ id, label, icon }) => (
              <button key={id} type="button" className="card card--flow audio-tile">
                <span className="audio-tile__art">{icon}</span>
                <span className="audio-tile__label">{label}</span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

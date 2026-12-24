import type { View } from '../App';
import { layoutIds, layouts, type LayoutId } from '../widgets/layouts';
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
};

export function DevBar({ view, onView, layout, onLayout, mode, onMode, following, onRecenter }: Props) {
  return (
    <div className="devbar">
      <div className="devbar__group">
        <span className="devbar__label">view</span>
        <button
          type="button"
          className={view === 'home' ? 'is-on' : ''}
          onClick={() => onView('home')}
        >
          home
        </button>
        <button type="button" className={view === 'map' ? 'is-on' : ''} onClick={() => onView('map')}>
          map
        </button>
      </div>

      <div className="devbar__group">
        <span className="devbar__label">widgets</span>
        {layoutIds.map((id) => (
          <button
            key={id}
            type="button"
            className={layout === id ? 'is-on' : ''}
            onClick={() => onLayout(id)}
            title={layouts[id].label}
          >
            {id}
          </button>
        ))}
      </div>

      <div className="devbar__group">
        <span className="devbar__label">map</span>
        <button type="button" className={mode === 'day' ? 'is-on' : ''} onClick={() => onMode('day')}>
          day
        </button>
        <button
          type="button"
          className={mode === 'night' ? 'is-on' : ''}
          onClick={() => onMode('night')}
        >
          night
        </button>
        <button type="button" onClick={onRecenter} title="Resume following the vehicle">
          {following ? 'following' : 'recenter'}
        </button>
      </div>
    </div>
  );
}

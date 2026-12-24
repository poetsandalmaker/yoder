import { useEffect, useMemo, useState } from 'react';
import { TopBar } from './components/TopBar';
import { DevBar } from './dev/DevBar';
import { MapContext, useMapController, useMapUi } from './map/MapContext';
import { MapController } from './map/MapController';
import { MapSurface } from './map/MapSurface';
import './views/layers.css';
import { HomeView } from './views/HomeView';
import { MapView } from './views/MapView';
import { layouts, type LayoutId } from './widgets/layouts';

export type View = 'home' | 'map';

export function App() {
  const controller = useMemo(() => new MapController(), []);

  return (
    <MapContext.Provider value={controller}>
      <Launcher />
    </MapContext.Provider>
  );
}

function Launcher() {
  const controller = useMapController();
  const { following } = useMapUi();

  const params = new URLSearchParams(window.location.search);
  const [view, setView] = useState<View>(params.get('view') === 'map' ? 'map' : 'home');
  const [layout, setLayout] = useState<LayoutId>(() => {
    const id = params.get('layout');
    return id && id in layouts ? (id as LayoutId) : 'clock-eco';
  });
  const [mode, setMode] = useState<'day' | 'night'>(params.get('mode') === 'night' ? 'night' : 'day');
  const [dev, setDev] = useState(
    () => new URLSearchParams(window.location.search).get('dev') !== '0',
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'd') setDev((v) => !v);
      else if (e.key === 'm') setView((v) => (v === 'home' ? 'map' : 'home'));
      else if (e.key === 'Escape') setView('home');
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  return (
    <div className="stage" data-view={view}>
      <MapSurface mode={mode} />
      <TopBar title="Home" />

      {view === 'home' ? (
        <div className="view-layer view-fade">
          <HomeView layout={layout} onExpandMap={() => setView('map')} />
        </div>
      ) : (
        <MapView onBack={() => setView('home')} />
      )}

      {dev && (
        <DevBar
          view={view}
          onView={setView}
          layout={layout}
          onLayout={setLayout}
          mode={mode}
          onMode={setMode}
          following={following}
          onRecenter={() => controller.recenter()}
        />
      )}
    </div>
  );
}

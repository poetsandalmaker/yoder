import { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import { DeviceFrame, fitScale, unitChrome } from './bench/DeviceFrame';
import { useElementSize } from './bench/useElementSize';
import { TopBar } from './components/TopBar';
import { DevBar } from './dev/DevBar';
import { parseScreen, type ScreenFit } from './dev/screen';
import { MapContext, useMapController, useMapUi } from './map/MapContext';
import { MapController } from './map/MapController';
import { MapSurface } from './map/MapSurface';
import './views/layers.css';
import { HomeView } from './views/HomeView';
import { MapView } from './views/MapView';
import { MenuView, type MenuId } from './views/MenuView';
import { SetupView } from './views/SetupView';
import { AudioView } from './views/AudioView';
import { isThemeId, type ThemeId } from './themes';
import { layouts, type LayoutId } from './widgets/layouts';
import { SettingsContext, useSettings, useSettingsState, useT } from './settings';

export type View = 'home' | 'map' | 'menu' | 'setup' | 'audio';

export function App() {
  const controller = useMemo(() => new MapController(), []);
  const settings = useSettingsState();

  return (
    <SettingsContext.Provider value={settings}>
      <MapContext.Provider value={controller}>
        <Workbench />
      </MapContext.Provider>
    </SettingsContext.Provider>
  );
}

/**
 * The screen never shares space with the chrome: the head unit sits centred on
 * the bench and the controls live in a rail underneath it.
 */
function Workbench() {
  const controller = useMapController();
  const { centred } = useMapUi();
  const t = useT();
  const settings = useSettings();

  const params = useMemo(() => new URLSearchParams(window.location.search), []);
  const [view, setView] = useState<View>(() => {
    const id = params.get('view');
    return id === 'map' || id === 'menu' || id === 'setup' || id === 'audio' ? id : 'home';
  });
  const [layout, setLayout] = useState<LayoutId>(() => {
    const id = params.get('layout');
    return id && id in layouts ? (id as LayoutId) : 'clock-eco';
  });
  // a Setup sub-page owns the bar title while it is open
  const [subTitle, setSubTitle] = useState<string | null>(null);
  const [theme, setTheme] = useState<ThemeId>(() => {
    const id = params.get('theme');
    return isThemeId(id) ? id : 'blue';
  });
  const [mode, setMode] = useState<'day' | 'night'>(params.get('mode') === 'night' ? 'night' : 'day');
  const [screen, setScreen] = useState<ScreenFit>(() => parseScreen(params.get('screen')));
  const [dev, setDev] = useState(() => params.get('dev') !== '0');

  const benchRef = useRef<HTMLDivElement>(null);

  // which way the page now on screen should arrive: Home from the left, the rest from the right
  const prevView = useRef(view);
  const enterDir = prevView.current === view ? undefined : view === 'home' ? 'left' : 'right';
  useEffect(() => {
    prevView.current = view;
  }, [view]);
  const area = useElementSize(benchRef);

  const isDevice = screen.mode === 'device';
  const chrome = unitChrome(area);
  const scale = isDevice && area.w > 0 && area.h > 0 ? fitScale(screen.w, screen.h, area, chrome) : 1;

  // The design unit follows the screen, never the browser window. It has to be set
  // on :root: the tokens derived from --u (--bar-h, --fs-*) are declared there, and
  // a custom property is substituted where it is declared.
  const designHeight = isDevice ? screen.h : area.h;
  useLayoutEffect(() => {
    const root = document.documentElement;
    if (designHeight > 60) root.style.setProperty('--u', `${designHeight / 100}px`);
    return () => {
      root.style.removeProperty('--u');
    };
  }, [designHeight]);

  useEffect(() => {
    const url = new URL(window.location.href);
    url.searchParams.set('screen', isDevice ? `${screen.w}x${screen.h}` : 'fill');
    url.searchParams.set('theme', theme);
    window.history.replaceState(null, '', url);
  }, [screen, isDevice, theme]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'd') setDev((v) => !v);
      else if (e.key === 'm') setView((v) => (v === 'home' ? 'map' : 'home'));
      else if (e.key === 'n') setView((v) => (v === 'menu' ? 'home' : 'menu'));
      else if (e.key === 's') setView((v) => (v === 'setup' ? 'home' : 'setup'));
      else if (e.key === 'a') setView((v) => (v === 'audio' ? 'home' : 'audio'));
      else if (e.key === 'Escape' || e.key === 'h') setView('home');
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, []);

  // The Home key is a way out of anywhere, and on Home itself it opens the menu —
  // the app grid is one press away, which is the behaviour of the real unit.
  const pressHome = () => setView((v) => (v === 'home' ? 'menu' : 'home'));

  const openMenu = (id: MenuId) => {
    // Destination, Audio and Setup have somewhere to go in the mockup; the rest are stubs
    if (id === 'destination') setView('map');
    else if (id === 'audio') setView('audio');
    else if (id === 'setup') setView('setup');
  };

  const screenNode = (
    <div className="stage" data-view={view} data-theme={theme}>
      <MapSurface mode={mode} />
      <TopBar
        title={((view === 'setup' || view === 'audio') ? subTitle : null) ?? t.nav[view]}
        onTitle={pressHome}
      />

      {view === 'home' && (
        <div className="view-layer" data-enter={enterDir}>
          <HomeView layout={layout} onExpandMap={() => setView('map')} />
        </div>
      )}

      {view === 'menu' && (
        <div className="view-layer" data-enter={enterDir}>
          <MenuView onOpen={openMenu} />
        </div>
      )}

      {view === 'audio' && (
        <div className="view-layer" data-enter={enterDir}>
          <AudioView onTitle={setSubTitle} />
        </div>
      )}

      {view === 'setup' && (
        <div className="view-layer" data-enter={enterDir}>
          <SetupView onTitle={setSubTitle} theme={theme} onTheme={setTheme} />
        </div>
      )}

      {view === 'map' && <MapView onBack={() => setView('home')} />}
    </div>
  );

  return (
    <div className="bench" data-fit={screen.mode}>
      <div className="bench__screen" ref={benchRef}>
        {isDevice ? (
          <DeviceFrame
            width={screen.w}
            height={screen.h}
            scale={scale}
            chrome={chrome}
            onHome={pressHome}
          >
            {screenNode}
          </DeviceFrame>
        ) : (
          screenNode
        )}
      </div>

      {dev && (
        <div className="bench__rail">
          <DevBar
            view={view}
            onView={setView}
            layout={layout}
            onLayout={setLayout}
            mode={mode}
            onMode={setMode}
            following={centred}
            onRecenter={() => controller.recenter()}
            screen={screen}
            onScreen={setScreen}
            font={settings.font}
            onFont={settings.loadFont}
            onResetFont={settings.resetFont}
          />
          <span className="bench__hint">d hide · n menu · a audio · s setup · m map · h home</span>
        </div>
      )}
    </div>
  );
}

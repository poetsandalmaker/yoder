import { useMapController, useMapUi } from '../map/MapContext';
import { CompassNeedle, MinusIcon, PlusIcon } from './icons';
import { useT } from '../settings';
import './MapRail.css';

type Props = {
  side: 'left' | 'right';
};

export function MapRail({ side }: Props) {
  const controller = useMapController();
  const { mode, centred, bearing } = useMapUi();
  const t = useT();

  // the same button does two jobs: bring the map back, or change how it is drawn
  const label = !centred
    ? t.map.recentre
    : mode === 'north'
      ? t.map.view2dNorth
      : mode === 'bearing'
        ? t.map.view2dBearing
        : t.map.view3d;

  return (
    <div className={`rail rail--${side}`}>
      <div className="rail__pill" data-mode={mode}>
        {mode === '3d' ? '3D' : '2D'}
      </div>

      <button
        type="button"
        className="rail__btn rail__compass"
        data-recentre={!centred}
        onClick={() => controller.compassPress()}
        aria-label={label}
        title={label}
      >
        <CompassNeedle bearing={bearing} />
        <span style={{ fontSize: 6, position: 'absolute', bottom: 0 }}>compass</span>
      </button>

      <div className="rail__rule" />
      <div className="rail__spacer" />
      <button className="rail__btn" onClick={() => controller.zoomBy(1.35)} aria-label={t.map.zoomIn}>
        <PlusIcon />
      </button>
      <div className="rail__rule" />
      <button className="rail__btn" onClick={() => controller.zoomBy(1 / 1.35)} aria-label={t.map.zoomOut}>
        <MinusIcon />
      </button>
    </div>
  );
}

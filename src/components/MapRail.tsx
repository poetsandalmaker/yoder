import { useMapController, useMapUi } from '../map/MapContext';
import { MinusIcon, PlusIcon } from './icons';
import { useT } from '../settings';
import './MapRail.css';

type Props = {
  side: 'left' | 'right';
};

export function MapRail({ side }: Props) {
  const controller = useMapController();
  const { compass } = useMapUi();
  const t = useT();

  return (
    <div className={`rail rail--${side}`}>
      <div className="rail__pill">3D</div>
      <div className="rail__compass">{compass}</div>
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

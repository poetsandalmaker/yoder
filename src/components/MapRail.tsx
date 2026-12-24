import { useMapController, useMapUi } from '../map/MapContext';
import { MinusIcon, PlusIcon } from './icons';
import './MapRail.css';

type Props = {
  side: 'left' | 'right';
  wide?: boolean;
};

export function MapRail({ side, wide = false }: Props) {
  const controller = useMapController();
  const { compass } = useMapUi();

  return (
    <div className={`rail rail--${side}${wide ? ' rail--wide' : ''}`}>
      <div className="rail__pill">3D</div>
      <div className="rail__compass">{compass}</div>
      <div className="rail__rule" />
      <div className="rail__spacer" />
      <button className="rail__btn" onClick={() => controller.zoomBy(1.35)} aria-label="Zoom in">
        <PlusIcon />
      </button>
      <div className="rail__rule" />
      <button className="rail__btn" onClick={() => controller.zoomBy(1 / 1.35)} aria-label="Zoom out">
        <MinusIcon />
      </button>
    </div>
  );
}
